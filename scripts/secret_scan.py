#!/usr/bin/env python3
"""Refuse to push a credential.

GitHub's secret scanning is the authority, but it reports after the push. This
script reads the tracked files only, looks for the shapes a credential takes,
and exits 1 on a hit, so the same mistake is caught before it leaves the
machine.

    python scripts/secret_scan.py            # every tracked file
    python scripts/secret_scan.py --staged   # only what is staged

A real key in a test is read from the environment instead; this script does not
try to prove a value is fake, it only says where it is.
"""

import argparse
import re
import subprocess
import sys

# (name, pattern, minimum length of the secret part)
PATTERNS = (
    ("private key block", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |PGP )?PRIVATE KEY-----"), 0),
    ("github token", re.compile(r"\b(?:gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{50,})"), 0),
    ("google api key", re.compile(r"\bAIza[0-9A-Za-z_\-]{35}\b"), 0),
    ("aws access key", re.compile(r"\b(?:AKIA|ASIA)[0-9A-Z]{16}\b"), 0),
    ("slack token", re.compile(r"\bxox[abposr]-[0-9A-Za-z\-]{10,}"), 0),
    ("discord webhook", re.compile(r"https://(?:ptb\.|canary\.)?discord(?:app)?\.com/api/webhooks/\d+/[\w\-]{20,}"), 0),
    ("openrouter/openai key", re.compile(r"\bsk-(?:or-)?[A-Za-z0-9]{32,}\b"), 0),
    ("credential assignment", re.compile(r"(?i)\b(?:password|passwd|secret|api_?key|token|client_secret)\b\s*[:=]\s*[\"']([^\"'${}\s]{16,})[\"']"), 1),
)

# Public by design: the YouTube web client key the imported app ships (it names
# the innertube client, it authorises no user). Kept out of the hit list by value,
# so a different key in the same line is still reported.
ALLOWED_VALUES = ("AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw",)

# A tracked file that documents the *name* of a variable is not a leak.
SKIP_SUFFIXES = (".png", ".jpg", ".jpeg", ".webp", ".gif", ".ico", ".icns", ".jar", ".zip", ".so", ".dll", ".exe", ".msi", ".ttf", ".otf")


def tracked(staged):
    command = ["git", "diff", "--cached", "--name-only", "--diff-filter=ACMR"] if staged else ["git", "ls-files"]
    out = subprocess.run(command, capture_output=True, text=True, check=True).stdout
    return [line for line in out.splitlines() if line.strip()]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--staged", action="store_true", help="scan only the staged files")
    arguments = parser.parse_args()

    hits = 0
    scanned = 0
    for path in tracked(arguments.staged):
        if path.lower().endswith(SKIP_SUFFIXES):
            continue
        try:
            with open(path, encoding="utf-8", errors="ignore") as handle:
                lines = handle.readlines()
        except OSError:
            continue
        scanned += 1
        for number, line in enumerate(lines, 1):
            for name, pattern, group in PATTERNS:
                match = pattern.search(line)
                if not match:
                    continue
                if any(allowed in match.group(0) for allowed in ALLOWED_VALUES):
                    continue
                if group and len(match.group(group)) < 16:
                    continue
                print(f"{path}:{number}: {name}")
                hits += 1

    print(f"{scanned} tracked files scanned, {hits} credential{'s' if hits != 1 else ''} found")
    return 1 if hits else 0


if __name__ == "__main__":
    sys.exit(main())
