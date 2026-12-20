/* Axolotl Music: progressive enhancement.
 *
 * The pages are complete without this file: every version, note and download
 * link is in the HTML. This script refreshes them from data/releases.json,
 * which the release workflow rebuilds on every release and every hour. When the
 * data file is missing or older than 75 minutes (for example while a deploy is
 * pending), the script asks the GitHub Releases API directly, so download links
 * never stay behind a release. A failure in both leaves the static HTML intact.
 */
(() => {
  "use strict";

  const DATA_URL = "data/releases.json";
  const API_URL = "https://api.github.com/repos/PiBOH/axolotl-music/releases?per_page=60";
  const REPO = "PiBOH/axolotl-music";
  const FRESH_FOR_MS = 75 * 60 * 1000;

  /* ---------------------------------------------------------------- helpers */
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const esc = (value) =>
    String(value == null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");

  const bytes = (size) => {
    if (!size) return "n/a";
    const units = ["B", "KB", "MB", "GB"];
    let value = size;
    let unit = 0;
    while (value >= 1024 && unit < units.length - 1) {
      value /= 1024;
      unit += 1;
    }
    const digits = value >= 100 || unit === 0 ? 0 : 1;
    return `${value.toFixed(digits)} ${units[unit]}`;
  };

  const day = (iso) => {
    if (!iso) return "n/a";
    const date = new Date(iso);
    if (Number.isNaN(date.getTime())) return String(iso).slice(0, 10);
    return date.toLocaleDateString("en-GB", { year: "numeric", month: "short", day: "numeric" });
  };

  const monthName = (key) => {
    const [year, month] = key.split("-");
    const date = new Date(Date.UTC(Number(year), Number(month) - 1, 1));
    return date.toLocaleDateString("en-GB", { month: "long", year: "numeric" });
  };

  const platformOf = (name) => {
    const n = String(name).toLowerCase();
    if (n.endsWith(".apk")) return "android";
    if (n.endsWith(".exe") || n.endsWith(".msi")) return "windows";
    if (n.endsWith(".dmg") || n.endsWith(".pkg")) return "macos";
    if (n.endsWith(".appimage") || n.endsWith(".deb") || n.endsWith(".rpm") || n.endsWith("-aur.tar.gz"))
      return "linux";
    return "other";
  };

  const labelOf = (name) => {
    const n = String(name).toLowerCase();
    const table = [
      ["-aur.tar.gz", "Arch (AUR)"],
      [".appimage", "AppImage"],
      [".deb", "Debian/Ubuntu"],
      [".rpm", "Fedora/RHEL"],
      ["setup.exe", "Installer"],
      [".msi", "MSI package"],
      ["arm64.dmg", "Apple silicon"],
      ["arm64.pkg", "Apple silicon (pkg)"],
      ["x64.dmg", "Intel"],
      ["x64.pkg", "Intel (pkg)"],
      ["-gms.apk", "GMS build"],
      ["-foss.apk", "FOSS build"],
    ];
    for (const [suffix, label] of table) if (n.endsWith(suffix)) return label;
    if (n === "sha256sums") return "Checksums";
    if (n.endsWith(".md")) return "Guide";
    return "Release file";
  };

  /* ------------------------------------------------------- release manifest */
  const normalize = (raw) => {
    if (!raw) return null;
    const releases = Array.isArray(raw.releases) ? raw.releases : null;
    if (releases && releases.length) return { ...raw, releases };
    // A bare array (the API answer) becomes the same shape as the manifest.
    if (Array.isArray(raw) && raw.length) {
      return {
        source: "api.github.com",
        version: {},
        latest: null,
        releases: raw.map((entry) => ({
          tag: entry.tag_name || entry.tag,
          name: entry.name || entry.tag_name,
          published: entry.published_at || entry.published,
          prerelease: Boolean(entry.prerelease),
          url: entry.html_url || entry.url,
          body: entry.body || "",
          assets: (entry.assets || []).map((asset) => ({
            name: asset.name,
            size: asset.size,
            sha256: String(asset.digest || "").replace(/^sha256:/, ""),
            url: asset.browser_download_url || asset.url,
            downloads: asset.download_count || 0,
            platform: asset.platform || platformOf(asset.name),
            label: asset.label || labelOf(asset.name),
          })),
        })),
      };
    }
    return null;
  };

  const loadManifest = async () => {
    let local = null;
    try {
      const response = await fetch(DATA_URL, { cache: "no-store" });
      if (response.ok) {
        const parsed = normalize(await response.json());
        if (parsed) local = { ...parsed, origin: "local" };
      }
    } catch (error) {
      /* keep going: the live API below covers a missing or broken file */
    }
    const generated = local && local.generated_at ? Date.parse(local.generated_at) : NaN;
    const fresh = Number.isFinite(generated) && Date.now() - generated < FRESH_FOR_MS;
    if (local && fresh) return local;
    try {
      const live = await fetch(API_URL, {
        cache: "no-store",
        headers: { Accept: "application/vnd.github+json" },
      });
      if (live.ok) {
        const parsed = normalize(await live.json());
        if (parsed) {
          const liveTag = parsed.releases[0] && parsed.releases[0].tag;
          const version = local && local.version && local.version.release === liveTag ? local.version : {};
          return { ...parsed, version, origin: "live" };
        }
      }
    } catch (error) {
      /* keep the local manifest when the API is unreachable or rate limited */
    }
    return local;
  };

  const versionOf = (manifest) => {
    const version = { ...(manifest.version || {}) };
    const latest = manifest.releases[0] || {};
    if (!version.release && latest.tag) version.release = latest.tag;
    if ((!version.apk_version || !version.de_version) && version.release) {
      const [apk, rest = ""] = String(version.release).split("_DE-");
      const [de, channel] = rest.split("-");
      version.apk_version = version.apk_version || apk;
      version.de_version = version.de_version || de;
      version.de_channel = version.de_channel || channel || "";
    }
    return version;
  };

  const releaseLabel = (version) => {
    if (!version) return "the latest release";
    return version.release || `${version.apk_version}_DE-${version.de_version}-${version.de_channel}`;
  };

  const desktopVersion = (version) =>
    version && version.de_version
      ? `${version.de_version}${version.de_channel ? `-${version.de_channel}` : ""}`
      : "latest";

  /* --------------------------------------------------------------- markdown */
  const inline = (text) =>
    esc(text)
      .replace(/`([^`]+)`/g, "<code>$1</code>")
      .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>")
      .replace(/(^|[\s(])\*([^*\n]+)\*/g, "$1<em>$2</em>")
      .replace(/\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g, '<a href="$2" rel="noopener">$1</a>');

  const renderNotes = (body) => {
    const source = String(body || "")
      .split(/^###\s*📝/m)[0]
      .split(/^\s*---\s*$/m)[0]
      .trim();
    if (!source) return '<p class="muted small">No notes were attached to this release.</p>';

    const out = [];
    let list = null;
    const closeList = () => {
      if (list) {
        out.push(`<ul>${list.join("")}</ul>`);
        list = null;
      }
    };

    for (const raw of source.split(/\r?\n/)) {
      const line = raw.trim();
      if (!line) {
        closeList();
        continue;
      }
      if (/^#{2,4}\s+/.test(line)) {
        closeList();
        out.push(`<h4>${inline(line.replace(/^#{2,4}\s+/, ""))}</h4>`);
        continue;
      }
      if (/^[-*]\s+/.test(line)) {
        list = list || [];
        list.push(`<li>${inline(line.replace(/^[-*]\s+/, ""))}</li>`);
        continue;
      }
      closeList();
      out.push(`<p>${inline(line)}</p>`);
    }
    closeList();
    return out.join("");
  };

  /* ----------------------------------------------------------------- theme */
  const root = document.documentElement;
  const stored = localStorage.getItem("axolotl-theme");
  if (stored === "light" || stored === "dark") root.dataset.theme = stored;

  $$("[data-theme-toggle]").forEach((button) => {
    button.addEventListener("click", () => {
      const current =
        root.dataset.theme || (matchMedia("(prefers-color-scheme: light)").matches ? "light" : "dark");
      const next = current === "dark" ? "light" : "dark";
      root.dataset.theme = next;
      localStorage.setItem("axolotl-theme", next);
    });
  });

  /* ------------------------------------------------------------- app bar */
  const bar = $("[data-appbar]");
  if (bar) {
    const onScroll = () => {
      bar.dataset.stuck = window.scrollY > 8 ? "true" : "false";
    };
    onScroll();
    addEventListener("scroll", onScroll, { passive: true });
  }

  const toggle = $("#nav-toggle");
  if (toggle) {
    $$(".nav a").forEach((link) =>
      link.addEventListener("click", () => {
        toggle.checked = false;
      })
    );
  }

  /* -------------------------------------------------------------- showcase */
  $$(".showcase").forEach((showcase) => {
    const tabs = $$("[data-tab]", showcase);
    const panels = $$("[data-panel]", showcase);
    const select = (index) => {
      tabs.forEach((tab, position) => {
        const active = position === index;
        tab.setAttribute("aria-selected", String(active));
        tab.tabIndex = active ? 0 : -1;
      });
      panels.forEach((panel, position) => {
        panel.hidden = position !== index;
      });
    };
    tabs.forEach((tab, index) => {
      tab.addEventListener("click", () => select(index));
      tab.addEventListener("keydown", (event) => {
        const keys = ["ArrowRight", "ArrowLeft", "Home", "End"];
        if (!keys.includes(event.key)) return;
        event.preventDefault();
        const last = tabs.length - 1;
        const next =
          event.key === "ArrowRight"
            ? (index + 1) % tabs.length
            : event.key === "ArrowLeft"
              ? (index + last) % tabs.length
              : event.key === "Home"
                ? 0
                : last;
        select(next);
        tabs[next].focus();
      });
    });
  });

  /* --------------------------------------------------------------- reveal */
  const revealables = $$("[data-reveal]");
  if (revealables.length && "IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          entry.target.classList.add("is-in");
          observer.unobserve(entry.target);
        });
      },
      { rootMargin: "0px 0px -8% 0px", threshold: 0.06 }
    );
    revealables.forEach((node) => observer.observe(node));
  } else {
    revealables.forEach((node) => node.classList.add("is-in"));
  }

  /* ------------------------------------------------------------- accordion */
  /* One open at a time, and the panel animates its own height: the answer is
     measured, expanded from 0 to that height and handed back to `auto` when the
     transition ends, so a resize never clips it. */
  const faqItems = $$(".faq-item");
  const closeFaq = (item) => {
    const button = $(".faq-q", item);
    const panel = $(".faq-a", item);
    item.classList.remove("is-open");
    if (button) button.setAttribute("aria-expanded", "false");
    if (!panel) return;
    panel.style.height = `${panel.scrollHeight}px`;
    requestAnimationFrame(() => {
      panel.style.height = "0px";
    });
  };

  faqItems.forEach((item) => {
    const button = $(".faq-q", item);
    const panel = $(".faq-a", item);
    if (!button || !panel) return;
    panel.style.height = "0px";
    button.addEventListener("click", () => {
      const wasOpen = item.classList.contains("is-open");
      faqItems.forEach((other) => {
        if (other !== item && other.classList.contains("is-open")) closeFaq(other);
      });
      if (wasOpen) {
        closeFaq(item);
        return;
      }
      item.classList.add("is-open");
      button.setAttribute("aria-expanded", "true");
      panel.style.height = `${panel.scrollHeight}px`;
    });
    panel.addEventListener("transitionend", (event) => {
      if (event.propertyName !== "height") return;
      if (item.classList.contains("is-open")) panel.style.height = "auto";
    });
  });

  /* ---------------------------------------------------------------- errors */
  /* The error index is a document, not a page: it is read from ERRORS.md in the
     repository, so the codes are maintained in one place and the site never
     keeps a second copy that could disagree. */
  const errorsHost = $("#errors-body");
  if (errorsHost) {
    const status = $("#errors-status");
    const SOURCE =
      "https://raw.githubusercontent.com/PiBOH/axolotl-music/axolotl-music-de/ERRORS.md";
    const BLOCK = /^(#{1,6})\s+(.*)$/;

    const renderDocument = (markdown) => {
      const lines = String(markdown || "").replace(/\r\n?/g, "\n").split("\n");
      const out = [];
      let paragraph = [];
      let list = null;
      let table = null;
      let fence = null;
      let first = true;

      const flushParagraph = () => {
        if (paragraph.length) {
          out.push(`<p>${inline(paragraph.join(" "))}</p>`);
          paragraph = [];
        }
      };
      const flushList = () => {
        if (list) {
          out.push(`<ul>${list.map((item) => `<li>${inline(item)}</li>`).join("")}</ul>`);
          list = null;
        }
      };
      const flushTable = () => {
        if (!table) return;
        const [head, ...body] = table;
        const rows = body.filter((row) => !row.every((cell) => /^:?-{2,}:?$/.test(cell)));
        out.push(
          `<div class="table-wrap"><table><thead><tr>${head
            .map((cell) => `<th>${inline(cell)}</th>`)
            .join("")}</tr></thead><tbody>${rows
            .map((row) => `<tr>${row.map((cell) => `<td>${inline(cell)}</td>`).join("")}</tr>`)
            .join("")}</tbody></table></div>`
        );
        table = null;
      };

      for (const raw of lines) {
        const line = raw.replace(/\s+$/, "");
        if (fence) {
          if (/^```/.test(line.trim())) {
            out.push(`<pre><code>${esc(fence.lines.join("\n"))}</code></pre>`);
            fence = null;
          } else {
            fence.lines.push(raw);
          }
          continue;
        }
        if (/^```/.test(line.trim())) {
          flushParagraph();
          flushList();
          flushTable();
          fence = { lines: [] };
          continue;
        }
        const cells = line.trim().startsWith("|")
          ? line.trim().replace(/^\||\|$/g, "").split("|").map((cell) => cell.trim())
          : null;
        if (cells) {
          flushParagraph();
          flushList();
          table = table || [];
          table.push(cells);
          continue;
        }
        flushTable();
        if (!line.trim()) {
          flushParagraph();
          flushList();
          continue;
        }
        const heading = line.match(BLOCK);
        if (heading) {
          flushParagraph();
          flushList();
          if (first && heading[1].length === 1) {
            first = false;
            continue;
          }
          first = false;
          const level = Math.min(Math.max(heading[1].length, 2), 4);
          out.push(`<h${level}>${inline(heading[2])}</h${level}>`);
          continue;
        }
        first = false;
        if (/^-{3,}$/.test(line.trim())) {
          flushParagraph();
          flushList();
          out.push("<hr>");
          continue;
        }
        if (/^\s*[-*]\s+/.test(line)) {
          flushParagraph();
          list = list || [];
          list.push(line.replace(/^\s*[-*]\s+/, ""));
          continue;
        }
        flushList();
        paragraph.push(line.trim());
      }
      flushParagraph();
      flushList();
      flushTable();
      if (fence) out.push(`<pre><code>${esc(fence.lines.join("\n"))}</code></pre>`);
      return out.join("");
    };

    fetch(SOURCE, { cache: "no-cache" })
      .then((response) => {
        if (!response.ok) throw new Error(String(response.status));
        return response.text();
      })
      .then((text) => {
        errorsHost.innerHTML = renderDocument(text);
        if (status) status.textContent = "";
      })
      .catch(() => {
        if (status) {
          status.innerHTML =
            'The index could not be read from here. <a href="https://github.com/PiBOH/axolotl-music/blob/axolotl-music-de/ERRORS.md">Open ERRORS.md on GitHub</a>.';
        }
      });
  }

  /* -------------------------------------------------------------- clipboard */
  document.addEventListener("click", async (event) => {
    const cell = event.target.closest("td.sha code");
    if (!cell) return;
    const value = cell.textContent.trim();
    if (!/^[0-9a-f]{64}$/i.test(value)) return;
    try {
      await navigator.clipboard.writeText(value);
      const previous = cell.textContent;
      cell.dataset.copied = "1";
      cell.textContent = "copied to the clipboard";
      setTimeout(() => {
        cell.textContent = previous;
        delete cell.dataset.copied;
      }, 1100);
    } catch (error) {
      /* the value stays selectable when the clipboard is denied */
    }
  });

  /* ------------------------------------------------------------- rendering */
  const svg = {
    windows:
      '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="3" y="3" width="8" height="8" rx="1.6"/><rect x="13" y="3" width="8" height="8" rx="1.6"/><rect x="3" y="13" width="8" height="8" rx="1.6"/><rect x="13" y="13" width="8" height="8" rx="1.6"/></svg>',
    macos:
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="4" y="4" width="16" height="10.5" rx="1.8"/><path d="M2.5 18.5h19"/></svg>',
    linux:
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4.5" width="18" height="15" rx="2.4"/><path d="M7 9.5l3 2.5-3 2.5M13 15.5h4"/></svg>',
    android:
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="6" y="2.5" width="12" height="19" rx="3"/><path d="M10.5 18.5h3"/></svg>',
    file:
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13.5 3H7a2 2 0 00-2 2v14a2 2 0 002 2h10a2 2 0 002-2V8.5z"/><path d="M13.5 3v5.5H19"/></svg>',
    arrow:
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 4.5v15M6.5 13.5L12 19l5.5-5.5"/></svg>',
  };

  const fillVersions = (manifest) => {
    const version = versionOf(manifest);
    const latest = manifest.releases[0] || {};
    const values = {
      release: releaseLabel(version),
      de: desktopVersion(version),
      apk: version.apk_version || "",
      "apk-code": version.apk_code || "",
      channel: version.de_channel || "",
      date: day(latest.published),
      short: day(latest.published),
      files: String((latest.assets || []).length || ""),
      count: String(manifest.releases.length),
    };
    $$("[data-version]").forEach((node) => {
      const value = values[node.dataset.version];
      if (value) node.textContent = value;
    });
    $$("[data-release-link]").forEach((node) => {
      if (latest.url) node.href = latest.url;
    });
    if (values.release && /(?:^|\/)download\.html$/.test(location.pathname)) {
      document.title = `Download · Axolotl Music ${values.release}`;
    }
  };

  const renderHomeNotes = (manifest) => {
    const host = $("#home-notes");
    if (!host) return;
    const latest = manifest.releases[0] || {};
    host.innerHTML = `<h3>${esc(latest.tag || "Latest changes")}</h3>
      <div class="release-body prose">${renderNotes(latest.body)}</div>`;
  };

  const renderDownloads = (manifest) => {
    const host = $("#dl-latest");
    if (!host) return;
    const latest = manifest.releases[0] || {};
    const assets = latest.assets || [];
    const version = versionOf(manifest);

    const head = $("#dl-head");
    if (head) {
      head.innerHTML = `<p class="section-label">Latest release</p>
        <h1>Axolotl Music <span data-version="release">${esc(releaseLabel(version))}</span></h1>
        <p>Published <time datetime="${esc(latest.published || "")}">${esc(day(latest.published))}</time> ·
          Desktop <b data-version="de">${esc(desktopVersion(version))}</b> ·
          Android <b data-version="apk">${esc(version.apk_version || "n/a")}</b>${version.apk_channel ? ` (${esc(version.apk_channel)})` : ""} ·
          <a href="${esc(latest.url || `https://github.com/${REPO}/releases`)}" rel="noopener">on GitHub</a></p>`;
    }

    const group = (keys, pattern) =>
      assets.filter((asset) => keys.includes(asset.platform) && (!pattern || pattern.test(asset.name)));
    const card = (title, keys, icon, note, pattern) => {
      const list = group(keys, pattern);
      if (!list.length) return "";
      return `<article class="feature">
          <div class="feature-top"><span class="icon-tile">${svg[icon] || svg.file}</span><span class="feature-label">${esc(title)}</span></div>
          <div><p>${esc(note)}</p><ul class="asset-list">${list
            .map(
              (asset) => `<li class="asset"><a href="${esc(asset.url)}" rel="noopener">${esc(asset.name)}</a><span class="tag">${esc(asset.label)}</span><span class="size">${esc(bytes(asset.size))}</span></li>`
            )
            .join("")}</ul></div>
        </article>`;
    };

    host.innerHTML = `<div class="dl-section" id="desktop">
        <div class="dl-section-head"><h2>Desktop</h2><p>Windows, macOS and Linux in one release.</p></div>
        <div class="grid grid--3">
          ${card("Windows", ["windows"], "windows", "Windows 10 and newer, x64.")}
          ${card("macOS", ["macos"], "macos", "Apple silicon and Intel, signed packages.")}
          ${card("Linux", ["linux"], "linux", "AppImage, Debian/Ubuntu, Fedora/RHEL and AUR.")}
        </div>
      </div>
      <div class="dl-section" id="android">
        <div class="dl-section-head"><h2>Android</h2><p>Two signed APKs, <code>com.piboh.axolotl</code>, in the same release.</p></div>
        <div class="grid grid--2">
          ${card("GMS build", ["android"], "android", "Keeps the Android Auto descriptor; for devices with Play Services.", /-gms\.apk$/i)}
          ${card("FOSS build", ["android"], "android", "Drops the Play Services descriptor; for the rest.", /-foss\.apk$/i)}
        </div>
      </div>

      <div class="dl-section" id="files">
        <div class="dl-section-head"><h2>Every file</h2><p>Sizes and SHA-256 come from the release itself. Click a hash to copy it.</p></div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Platform</th><th>File</th><th class="num">Size</th><th>SHA-256</th></tr></thead>
            <tbody>${assets
              .map(
                (asset) => `<tr>
                  <td><span class="platform-tag">${esc(asset.platform === "other" ? "Release" : asset.platform)}</span></td>
                  <td><a href="${esc(asset.url)}" rel="noopener">${esc(asset.name)}</a>
                    <span class="muted small">${esc(asset.label)}</span></td>
                  <td class="num">${esc(bytes(asset.size))}</td>
                  <td class="sha"><code>${esc(asset.sha256 || "not published")}</code></td>
                </tr>`
              )
              .join("")}</tbody>
          </table>
        </div>
        <p class="muted small">Click a hash to copy it. <code>SHA256SUMS</code> in the release lists every file.</p>
      </div>`;
  };

  const renderChangelog = (manifest) => {
    const host = $("#changelog-list");
    if (!host) return;
    const releases = manifest.releases.slice();
    const status = $("#changelog-status");
    if (status) {
      const generated = manifest.generated_at ? new Date(manifest.generated_at) : null;
      status.textContent = manifest.origin === "live"
        ? "Read live from the GitHub Releases API because the site's data file was out of date."
        : `Read from this site's release data${
            generated ? `, refreshed ${generated.toLocaleString()}` : ""
          }.`;
    }

    const months = [...new Set(releases.map((release) => String(release.published || "").slice(0, 7)))]
      .filter(Boolean)
      .sort()
      .reverse();

    const chips = $("#changelog-months");
    if (chips) {
      chips.innerHTML = `<button type="button" data-month="all" aria-pressed="true">All</button>` +
        months
          .map((month) => `<button type="button" data-month="${month}" aria-pressed="false">${esc(monthName(month))}</button>`)
          .join("");
    }

    const entry = (release) => {
      const version = String(release.tag || "");
      const channel = version.split("-").pop();
      const chipsHtml = [
        release.prerelease ? `<span class="chip chip--primary">${esc(channel || "pre-release")}</span>` : "",
        `<span class="chip">${(release.assets || []).length} files</span>`,
      ]
        .filter(Boolean)
        .join("");
      return `<article class="release" id="${esc(version.replace(/[^\w-]/g, "-"))}" data-release>
        <header class="release-head">
          <h3>${esc(version)}</h3>
          <time datetime="${esc(release.published || "")}">${esc(day(release.published))}</time>
          ${chipsHtml}
        </header>
        <div class="release-body">${renderNotes(release.body)}</div>
        <footer class="release-foot">
          <a href="${esc(release.url || `https://github.com/${REPO}/releases`)}" rel="noopener">Release on GitHub</a>
          <a href="download.html#desktop">Download this build</a>
        </footer>
      </article>`;
    };

    const grouped = months
      .map((month) => {
        const entries = releases.filter((release) => String(release.published || "").startsWith(month));
        if (!entries.length) return "";
        return `<section class="month" data-month-group="${month}">
          <h2>${esc(monthName(month))}</h2>
          ${entries.map(entry).join("")}
        </section>`;
      })
      .join("");

    host.innerHTML = grouped;

    const filter = (month, query) => {
      const needle = String(query || "").trim().toLowerCase();
      $$("[data-release]", host).forEach((node) => {
        const inMonth = month === "all" || node.closest("[data-month-group]").dataset.monthGroup === month;
        const matches = !needle || node.textContent.toLowerCase().includes(needle);
        node.hidden = !(inMonth && matches);
      });
      $$("[data-month-group]", host).forEach((group) => {
        const visible = $$("[data-release]:not([hidden])", group).length > 0;
        group.hidden = !visible;
      });
      $$("[data-month]", chips || document).forEach((button) =>
        button.setAttribute("aria-pressed", String(button.dataset.month === month))
      );
    };

    let currentMonth = "all";
    if (chips) {
      chips.addEventListener("click", (event) => {
        const button = event.target.closest("[data-month]");
        if (!button) return;
        currentMonth = button.dataset.month;
        filter(currentMonth, $("#changelog-search")?.value);
      });
    }
    const search = $("#changelog-search");
    if (search) {
      search.addEventListener("input", () => filter(currentMonth, search.value));
    }
  };

  /* ------------------------------------------------------------------ boot */
  const targets = ["#home-notes", "#dl-latest", "#changelog-list"];
  if (targets.some((selector) => $(selector))) {
    loadManifest().then((manifest) => {
      if (!manifest) {
        const status = $("#changelog-status");
        if (status) {
          status.textContent =
            "The release data could not be read. The list below is the one published with this page; the complete history is on GitHub.";
        }
        return;
      }
      fillVersions(manifest);
      renderHomeNotes(manifest);
      renderDownloads(manifest);
      renderChangelog(manifest);
    });
  }
})();
