#!/usr/bin/env python3
"""Audit the Android settings registry against the code that consumes it.

Every preference the registry reads or writes is a `settings.<name>` access. This
script maps each one to the source files, outside the code that only *declares*
rows, that read the value, and flags the cases that would make a row dishonest:

  * NO CONSUMER       - the row writes a value nothing ever reads;
  * DESKTOP-ONLY      - only the desktop target reads it, so the row has to sit
                        behind a platform guard and never show on Android;
  * UNREACHABLE PAGE  - a SettingsPageId that no row, root group or host page
                        navigates to;
  * DUPLICATE ROW ID  - the same row id in two branches (fine when the branches
                        are mutually exclusive, which the script leaves to the
                        reader to confirm at the reported lines).

A preference read through a computed property (`val isX get() = a && b`) or a
property delegate (`var x by Settings.shared::x`) counts as consumed when that
property itself is read outside the settings code. Test sources are not
consumers: a preference only a test touches does not act in the running app.

Run from the repository root:

    python android/scripts/settings_audit.py                  # summary
    python android/scripts/settings_audit.py --markdown FILE  # evidence table

Exit code is 1 when a decision is required.
"""

import argparse
import collections
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SETTINGS_DIR = os.path.join(ROOT, "shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings")

# Rows are declared in these files; a mention here is the row, not a consumer.
DECLARATIONS = (
    "Registration.kt",
    "MetrolistSettingsRegistry.kt",
    "SettingsRegistrySchema.kt",
    "SettingsFeatureControls.kt",
    "SettingsUiRegistry.kt",
    "SettingsOrdering.kt",
    "SettingsOrganization.kt",
    "SettingsSearch.kt",
)
# UI that only renders the registry or hosts the pages.
RENDERING = (
    "shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings/SharedSettingsScreen.kt",
    "shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings/SharedIntegrationsScreen.kt",
    "androidApp/src/main/kotlin/com/metrolist/android/ui/screens/SettingsScreen.kt",
)
PHONE = ("shared/src/commonMain", "shared/src/androidMain", "androidApp/src")
TEST_MARKERS = ("/commonTest/", "/desktopTest/", "/androidHostTest/", "/androidUnitTest/", "/test/")

OPTION_READ = re.compile(r"(?<![\w.])settings\.([a-zA-Z][a-zA-Z0-9_]*)")
DECLARATION = re.compile(r"^\s*(?:\w+\s+)*(?:val|var)\s+(.+)$")
OTHER_DECLARATION = re.compile(
    r"^\s*(?:\w+\s+)*(?:val|var|fun|class|object|interface)\s"
)


def read(path):
    with open(path, encoding="utf-8", errors="ignore") as handle:
        return handle.read()


def relative(path):
    return os.path.relpath(path, ROOT).replace("\\", "/")


def source_files():
    """Every project Kotlin file, skipping build output and hidden directories."""
    for base, dirs, files in os.walk(ROOT):
        dirs[:] = [name for name in dirs if not name.startswith(".") and name != "build"]
        for name in files:
            if name.endswith(".kt"):
                yield os.path.join(base, name)


def is_declaration_or_renderer(path):
    return path.endswith(DECLARATIONS) or path in RENDERING


def is_test(path):
    return any(marker in f"/{path}" for marker in TEST_MARKERS)


def usable(path):
    return not is_declaration_or_renderer(path) and not is_test(path)


def exposed():
    """Preference name -> registry files that read or write it."""
    result = collections.OrderedDict()
    for name in sorted(os.listdir(SETTINGS_DIR)):
        if not name.endswith(".kt") or not any(part in name for part in
                                              ("Registration", "MetrolistSettingsRegistry",
                                               "SettingsFeatureControls", "SharedIntegrationsScreen")):
            continue
        text = read(os.path.join(SETTINGS_DIR, name))
        for match in OPTION_READ.finditer(text):
            if text[match.end() : match.end() + 1] == "(":
                continue  # method call on the settings facade, not a preference
            result.setdefault(match.group(1), set()).add(name)
    return result


def scan(names):
    """Preference -> [(file, line, code)] for every read outside the rows."""
    alternation = "|".join(sorted(names))
    # `settings.<x>` in shared code, `Settings.shared.<x>` in the app, and the
    # property reference `<x>` in `by Settings.shared::<x>` delegates.
    readers = (
        re.compile(r"(?<![\w.])settings\.(" + alternation + r")\b"),
        re.compile(r"\bSettings\.shared\.(" + alternation + r")\b"),
        re.compile(r"::(" + alternation + r")\b"),
    )
    found = collections.defaultdict(list)
    for path in source_files():
        relative_path = relative(path)
        if not usable(relative_path):
            continue
        for number, line in enumerate(read(path).splitlines(), 1):
            for reader in readers:
                for match in reader.finditer(line):
                    found[match.group(1)].append((relative_path, number, line.strip()))
    return found


def computed_properties(names):
    """Property -> (file, line, preferences its body reads)."""
    alternation = "|".join(sorted(names))
    mention = re.compile(r"\b(" + alternation + r")\b")
    result = {}
    for path in source_files():
        relative_path = relative(path)
        if not usable(relative_path):
            continue
        lines = read(path).splitlines()
        for index, line in enumerate(lines):
            declaration = DECLARATION.match(line)
            if not declaration:
                continue
            # `val name: T`, `val name = ..`, `val Receiver.name by ..`: the
            # captured tail starts with the declared name.
            declared = re.split(r"\s*[:=]\s|\s+by\s", declaration.group(1), maxsplit=1)[0]
            property_name = declared.split(".")[-1].strip()
            if not property_name.isidentifier():
                continue
            body = [line]
            for following in lines[index + 1 : index + 16]:
                if OTHER_DECLARATION.match(following):
                    break
                body.append(following)
            joined = "\n".join(body)
            mentioned = set(mention.findall(joined))
            if mentioned and ("get()" in joined or line.rstrip().endswith("=")):
                result.setdefault(property_name, (relative_path, index + 1, mentioned))
    return result


def readers_of(property_name, declaring_file):
    """Where a computed property is read, outside the file that declares it."""
    pattern = re.compile(r"\b" + re.escape(property_name) + r"\b")
    hits = []
    for path in source_files():
        relative_path = relative(path)
        if not usable(relative_path) or relative_path == declaring_file:
            continue
        for number, line in enumerate(read(path).splitlines(), 1):
            if pattern.search(line):
                hits.append((relative_path, number, line.strip()))
    return hits


def pages_report():
    definitions = collections.Counter()
    mentions = collections.Counter()
    for path in source_files():
        relative_path = relative(path)
        if not (relative_path.startswith("shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings")
                or relative_path.startswith("androidApp/src")):
            continue
        text = read(path)
        mentions.update(re.findall(r"SettingsPageId\.([A-Z_]+)", text))
        definitions.update(re.findall(r"\bid = SettingsPageId\.([A-Z_]+)", text))
    unreachable = sorted(page for page in definitions if mentions[page] <= definitions[page])
    return sorted(definitions), unreachable


def duplicates():
    seen = collections.defaultdict(list)
    for name in sorted(os.listdir(SETTINGS_DIR)):
        if not name.endswith(".kt"):
            continue
        for number, line in enumerate(read(os.path.join(SETTINGS_DIR, name)).splitlines(), 1):
            for match in re.finditer(r'\bid = "([a-zA-Z0-9_.:]+)"', line):
                if match.group(1) != "empty":
                    seen[match.group(1)].append((name, number))
    return {key: value for key, value in seen.items() if len(value) > 1}


def audit(markdown_path):
    options = exposed()
    reads = scan(options)
    computed = computed_properties(options)
    rows, orphans, desktop_only, indirect = [], [], [], collections.OrderedDict()

    for option, registry_files in options.items():
        hits = reads.get(option, [])
        accessors = collections.OrderedDict()
        if not hits:
            for property_name, (file, line, mentioned) in computed.items():
                if option not in mentioned:
                    continue
                readers = readers_of(property_name, file)
                if readers:
                    accessors[property_name] = (file, line, readers)
        effective = hits or [hit for _, _, readers in accessors.values() for hit in readers]
        rows.append((option, sorted(registry_files), hits, accessors))
        if not effective:
            orphans.append(option)
        elif not any(hit[0].startswith(PHONE) for hit in effective):
            desktop_only.append((option, effective))

    pages, unreachable = pages_report()
    repeated = duplicates()

    print(f"{len(options)} preferences wired by the registry, {len(rows)} audited")
    print(f"{sum(1 for row in rows if row[3])} resolved through a computed property, "
          f"{len(options) - len(orphans) - len(desktop_only)} act on the phone")
    for option, registry_files, hits, accessors in rows:
        print(f"\n- `{option}` ({', '.join(registry_files)})")
        for file, line, code in hits[:4]:
            print(f"  - {file}:{line}  {code[:120]}")
        for property_name, (file, line, readers) in accessors.items():
            indirect[option] = property_name
            print(f"  - via `{property_name}` ({file}:{line}):")
            for reader, reader_line, code in readers[:3]:
                print(f"    - {reader}:{reader_line}  {code[:110]}")
    if orphans:
        print("\nNO CONSUMER:", ", ".join(orphans))
    if desktop_only:
        print("\nDESKTOP-ONLY (must be hidden on Android):")
        for option, hits in desktop_only:
            print(f"  {option} -> {', '.join(sorted({hit[0] for hit in hits}))}")
    if unreachable:
        print("\nUNREACHABLE PAGE:", ", ".join(unreachable))
    if repeated:
        print("\nDUPLICATE ROW ID (confirm the branches are mutually exclusive):")
        for key, value in repeated.items():
            print(f"  {key}: {value}")

    if markdown_path:
        on_phone = len(options) - len(orphans) - len(desktop_only)
        with open(markdown_path, "w", encoding="utf-8", newline="\n") as out:
            out.write("# Android settings: preference to consumer\n\n")
            out.write("Generated by `python android/scripts/settings_audit.py "
                      "--markdown android/SETTINGS-AUDIT.md`.\n\n")
            out.write(f"{len(options)} preferences wired by the registry: "
                      f"{on_phone} act on the phone, {len(desktop_only)} are desktop-only "
                      f"and sit behind a platform guard, {len(orphans)} have no consumer.\n\n")
            out.write("`row` is where the preference is declared. `read` is code that reads the\n")
            out.write("value at `file:line`; a preference read through a computed property lists\n")
            out.write("the property and the places that read it. Test sources are excluded: a\n")
            out.write("preference only a test touches does not act in the running app.\n\n")
            for option, registry_files, hits, accessors in rows:
                out.write(f"## `{option}`\n\n")
                out.write(f"- row: {', '.join(f'`{name}`' for name in registry_files)}\n")
                for file, line, code in hits:
                    out.write(f"- read: `{file}:{line}` — `{code[:160]}`\n")
                for property_name, (file, line, readers) in accessors.items():
                    out.write(f"- computed `{property_name}`: `{file}:{line}`\n")
                    for reader, reader_line, code in readers:
                        out.write(f"  - read: `{reader}:{reader_line}` — `{code[:160]}`\n")
                if not hits and not accessors:
                    out.write("- **no consumer**\n")
                out.write("\n")
            out.write("## Pages\n\n")
            for page in pages:
                out.write(f"- `{page}`: {'unreachable' if page in unreachable else 'reached'}\n")

    return 1 if orphans or unreachable else 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--markdown", help="write the evidence table to this path")
    sys.exit(audit(parser.parse_args().markdown))
