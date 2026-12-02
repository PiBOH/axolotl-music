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
})();
