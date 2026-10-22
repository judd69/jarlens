/* JarLens landing page interactions */
(function () {
  "use strict";

  /* ---- animated hero treemap: blocks gently reshuffle ---- */
  const map = document.getElementById("heroMap");
  const palettes = [
    ["com.fasterxml.jackson", 34, "#0e7490"],
    ["org.springframework", 26, "#6d28d9"],
    ["com.google.common", 18, "#1d4ed8"],
    ["org.apache.tomcat", 12, "#9a3412"],
    ["META-INF", 6, "#3f3f46"],
    ["static", 4, "#155e75"],
  ];
  function layout() {
    const W = map.clientWidth, H = map.clientHeight;
    // simple weighted column layout
    const total = palettes.reduce((s, p) => s + p[1], 0);
    let x = 0;
    const cols = 3;
    const perCol = Math.ceil(palettes.length / cols);
    map.querySelectorAll(".hm-block").forEach((b) => b.remove());
    for (let c = 0; c < cols; c++) {
      const slice = palettes.slice(c * perCol, (c + 1) * perCol);
      const colTotal = slice.reduce((s, p) => s + p[1], 0);
      const cw = (W * colTotal) / total;
      let y = 0;
      slice.forEach(([name, v, color]) => {
        const h = (H * v) / colTotal;
        const d = document.createElement("div");
        d.className = "hm-block";
        d.style.cssText =
          "left:" + x + "px;top:" + y + "px;width:" + cw + "px;height:" + h +
          "px;background:linear-gradient(135deg," + color + "dd," + color + "88)";
        const label = document.createElement("span");
        label.textContent = name.split(".").pop() + " · " + v + "%";
        if (cw > 90 && h > 30) d.appendChild(label);
        map.appendChild(d);
        y += h;
      });
      x += cw;
    }
  }
  layout();
  // subtle live reshuffle every few seconds: jitter the weights
  setInterval(() => {
    palettes.forEach((p) => {
      p[1] = Math.max(3, p[1] + (Math.random() * 4 - 2));
    });
    layout();
  }, 3800);
  window.addEventListener("resize", layout);

  /* ---- count-up stats ---- */
  const counters = document.querySelectorAll("[data-count]");
  const io = new IntersectionObserver(
    (entries) => {
      entries.forEach((e) => {
        if (!e.isIntersecting) return;
        const el = e.target, target = +el.dataset.count, t0 = performance.now();
        (function tick(t) {
          const p = Math.min(1, (t - t0) / 1200);
          el.textContent = Math.round(target * (1 - Math.pow(1 - p, 3)));
          if (p < 1) requestAnimationFrame(tick);
        })(t0);
        io.unobserve(el);
      });
    },
    { threshold: 0.5 }
  );
  counters.forEach((el) => io.observe(el));

  /* ---- reveal on scroll ---- */
  document.querySelectorAll(".card, .step, .stat, .terminal").forEach((el) => el.classList.add("reveal"));
  const rio = new IntersectionObserver(
    (entries) => entries.forEach((e) => e.isIntersecting && e.target.classList.add("in")),
    { threshold: 0.12 }
  );
  document.querySelectorAll(".reveal").forEach((el) => rio.observe(el));

  /* ---- copy usage ---- */
  const btn = document.getElementById("copyBtn");
  btn.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(document.getElementById("usageCode").textContent);
      btn.textContent = "Copied!";
    } catch {
      btn.textContent = "Select & copy";
    }
    setTimeout(() => (btn.textContent = "Copy"), 1600);
  });
})();
