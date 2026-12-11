/* MEJV Player landing — small, dependency-free enhancements. */
(() => {
  "use strict";

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const reduced = window.matchMedia("(prefers-reduced-motion: reduce)");

  /* ---------------------------------------------------------------- nav */
  const nav = $("#nav");
  const onScroll = () => nav.classList.toggle("is-stuck", window.scrollY > 8);
  onScroll();
  addEventListener("scroll", onScroll, { passive: true });

  /* ------------------------------------------------------------- reveal */
  const reveal = $$(".reveal");
  if ("IntersectionObserver" in window && !reduced.matches) {
    const io = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            io.unobserve(entry.target);
          }
        }
      },
      { rootMargin: "0px 0px -8% 0px", threshold: 0.12 }
    );
    reveal.forEach((el) => io.observe(el));
  } else {
    reveal.forEach((el) => el.classList.add("is-visible"));
  }

  /* ------------------------------------------------------- card spotlight */
  if (window.matchMedia("(pointer: fine)").matches) {
    $$(".card").forEach((card) => {
      card.addEventListener("pointermove", (event) => {
        const rect = card.getBoundingClientRect();
        card.style.setProperty("--mx", `${event.clientX - rect.left}px`);
        card.style.setProperty("--my", `${event.clientY - rect.top}px`);
      });
    });
  }

  /* ---------------------------------------------------------------- toast */
  const toast = $("#toast");
  let toastTimer;
  const say = (message) => {
    if (!toast) return;
    toast.textContent = message;
    toast.hidden = false;
    requestAnimationFrame(() => toast.classList.add("is-on"));
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toast.classList.remove("is-on");
      setTimeout(() => { toast.hidden = true; }, 250);
    }, 2400);
  };

  /* -------------------------------------------------------------- copy SHA */
  const shaEl = $("#sha");
  const copyBtn = $("#copy");
  if (shaEl && copyBtn) {
    copyBtn.addEventListener("click", async () => {
      const value = shaEl.textContent.trim();
      try {
        await navigator.clipboard.writeText(value);
      } catch {
        const area = document.createElement("textarea");
        area.value = value;
        area.setAttribute("readonly", "");
        area.style.cssText = "position:fixed;top:-1000px;opacity:0";
        document.body.appendChild(area);
        area.select();
        try { document.execCommand("copy"); } catch { /* no clipboard access */ }
        area.remove();
      }
      copyBtn.classList.add("is-done");
      setTimeout(() => copyBtn.classList.remove("is-done"), 1600);
      say("SHA-256 copiado");
    });
  }

  /* ---------------------------------------------------------------- share */
  const shareBtn = $("#share");
  if (shareBtn) {
    shareBtn.addEventListener("click", async () => {
      const data = {
        title: "MEJV Player",
        text: "MEJV Player: YouTube Music gratis, sin anuncios y con temas. Para Android y TV.",
        url: location.href,
      };
      if (navigator.share) {
        try { await navigator.share(data); return; } catch (error) {
          if (error && error.name === "AbortError") return;
        }
      }
      try {
        await navigator.clipboard.writeText(location.href);
        say("Enlace copiado");
      } catch {
        say("Copia el enlace de la barra de direcciones");
      }
    });
  }

  /* ---------------------------------------------------------------- clock */
  const clock = $("#clock");
  if (clock) {
    const tick = () => {
      clock.textContent = new Date().toLocaleTimeString("es-ES", {
        hour: "2-digit", minute: "2-digit", hour12: false,
      });
    };
    tick();
    setInterval(tick, 30_000);
  }

  /* ----------------------------------------------------------------- year */
  const year = $("#year");
  if (year) year.textContent = String(new Date().getFullYear());

  /* --------------------------------------------- live release info (GitHub) */
  const REPO = "DrkBotBase/mejv_player";
  const API = `https://api.github.com/repos/${REPO}/releases/latest`;
  const FALLBACK = {
    version: "v1.0.0",
    size: "32,5 MB",
    url: `https://github.com/${REPO}/releases/latest/download/MEJVPlayer.apk`,
    sha: "683233685355db08e4d5223a9a4ddb61b655f0b770112f4a60b3903b250342b8",
  };

  const setText = (sel, value) => $$(sel).forEach((el) => { el.textContent = value; });

  const applyRelease = ({ version, size, url, sha }) => {
    setText("#version", version);
    setText("#version2", version);
    setText("#size", size);
    setText("#size2", size);
    setText("#size3", size);
    const finalMeta = $("#final-meta");
    if (finalMeta) finalMeta.textContent = `${version} · ${size} · Android 8.0+`;
    if (url) {
      $$('a[href*="releases/latest/download/MEJVPlayer.apk"]').forEach((a) => { a.href = url; });
    }
    if (sha && shaEl) shaEl.textContent = sha;
  };

  const formatSize = (bytes) => {
    if (!Number.isFinite(bytes) || bytes <= 0) return FALLBACK.size;
    const mb = bytes / 1_000_000;
    const value = mb >= 100 ? String(Math.round(mb)) : mb.toFixed(1).replace(".", ",");
    return `${value} MB`;
  };

  const loadRelease = async () => {
    let cached = null;
    try {
      cached = JSON.parse(sessionStorage.getItem("mejv:release") || "null");
      if (cached && Date.now() - cached.at < 3_600_000 && cached.data) {
        applyRelease(cached.data);
        return;
      }
    } catch { /* storage unavailable */ }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 7000);
    try {
      const response = await fetch(API, {
        signal: controller.signal,
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const release = await response.json();
      const asset = (release.assets || []).find((item) =>
        /\.apk$/i.test(item.name)
      );
      if (!release.tag_name || !asset) throw new Error("unexpected payload");

      const digest = typeof asset.digest === "string" && asset.digest.startsWith("sha256:")
        ? asset.digest.slice(7).toLowerCase()
        : null;

      const data = {
        version: release.tag_name.startsWith("v") ? release.tag_name : `v${release.tag_name}`,
        size: formatSize(asset.size),
        url: asset.browser_download_url,
        sha: digest || undefined,
      };
      applyRelease(data);
      try {
        sessionStorage.setItem("mejv:release", JSON.stringify({ at: Date.now(), data }));
      } catch { /* storage unavailable */ }
    } catch {
      applyRelease(FALLBACK);
    } finally {
      clearTimeout(timer);
    }
  };

  loadRelease();
})();
