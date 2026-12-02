// Small progressive enhancements: nothing here is required to read the site.
(() => {
  const status = document.createElement("p");
  status.className = "muted small";
  status.setAttribute("role", "status");
  status.style.minHeight = "1.2em";

  // A SHA-256 cell copies its own hash, so a download can be checked without
  // selecting 64 characters by hand.
  document.querySelectorAll("td.sha code").forEach((cell) => {
    const value = cell.textContent.trim();
    if (!/^[0-9a-f]{64}$/i.test(value)) return;
    cell.style.cursor = "copy";
    cell.title = "Click to copy the SHA-256";
    cell.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(value);
        cell.dataset.copied = "1";
        const previous = cell.textContent;
        cell.textContent = "copied";
        setTimeout(() => { cell.textContent = previous; }, 900);
      } catch {
        /* clipboard denied: the text stays selectable */
      }
    });
  });

  // The mobile menu is a checkbox; following a link should close it again.
  const toggle = document.getElementById("nav-toggle");
  if (toggle) {
    document.querySelectorAll(".nav a").forEach((link) =>
      link.addEventListener("click", () => { toggle.checked = false; })
    );
  }

  // Say which release the page is describing, from the data file the build
  // wrote, so a stale copy is visible at a glance.
  fetch("data/release.json")
    .then((r) => (r.ok ? r.json() : null))
    .then((data) => {
      if (!data) return;
      const stamp = new Date(data.generated_at);
      status.textContent = `Site data built ${stamp.toLocaleString()} from ${data.source}.`;
    })
    .catch(() => {});

  // Theme: the OS preference is the default; the button overrides and remembers.
  const root = document.documentElement;
  const storedTheme = localStorage.getItem("axolotl-theme");
  if (storedTheme === "light" || storedTheme === "dark") root.dataset.theme = storedTheme;
  document.querySelectorAll("[data-theme-toggle]").forEach((button) => {
    button.addEventListener("click", () => {
      const current =
        root.dataset.theme || (matchMedia("(prefers-color-scheme: light)").matches ? "light" : "dark");
      const next = current === "dark" ? "light" : "dark";
      root.dataset.theme = next;
      localStorage.setItem("axolotl-theme", next);
    });
  });

  // Showcase: one panel at a time, arrow keys move between the tabs.
  document.querySelectorAll(".showcase").forEach((showcase) => {
    const tabs = [...showcase.querySelectorAll("[data-showcase-tab]")];
    const panels = [...showcase.querySelectorAll("[data-showcase-panel]")];
    const select = (index) => {
      tabs.forEach((tab, position) => tab.setAttribute("aria-selected", String(position === index)));
      panels.forEach((panel, position) => {
        panel.hidden = position !== index;
      });
    };
    tabs.forEach((tab, index) => {
      tab.addEventListener("click", () => select(index));
      tab.addEventListener("keydown", (event) => {
        if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;
        event.preventDefault();
        const next = (index + (event.key === "ArrowRight" ? 1 : tabs.length - 1)) % tabs.length;
        tabs[next].focus();
        select(next);
      });
    });
  });
})();
