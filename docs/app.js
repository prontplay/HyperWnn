(function () {
  "use strict";

  // 1. Site Light / Dark Theme Switcher
  var root = document.documentElement;
  var themeToggle = document.getElementById("site-theme-toggle");
  var themeLabel = document.getElementById("site-theme-label");
  var storageKey = "hyperwnn-site-theme";

  function getEffectiveTheme() {
    var explicit = root.getAttribute("data-theme");
    if (explicit === "dark" || explicit === "light") {
      return explicit;
    }
    return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches
      ? "dark"
      : "light";
  }

  function applySiteTheme(theme, persist) {
    if (theme === "dark" || theme === "light") {
      root.setAttribute("data-theme", theme);
      if (persist) {
        try {
          localStorage.setItem(storageKey, theme);
        } catch (e) {
          // Ignore storage errors in restricted contexts
        }
      }
    }
    var effective = getEffectiveTheme();
    if (themeLabel) {
      themeLabel.textContent = effective === "dark" ? "ライト" : "ダーク";
    }
    if (themeToggle) {
      themeToggle.setAttribute("aria-pressed", String(effective === "dark"));
    }
  }

  try {
    var saved = localStorage.getItem(storageKey);
    if (saved === "dark" || saved === "light") {
      applySiteTheme(saved, false);
    } else {
      applySiteTheme(null, false);
    }
  } catch (e) {
    applySiteTheme(null, false);
  }

  if (themeToggle) {
    themeToggle.addEventListener("click", function () {
      var next = getEffectiveTheme() === "dark" ? "light" : "dark";
      applySiteTheme(next, true);
    });
  }

  // 2. Interactive Screen Preview Tabs & Theme Switcher
  var imeScreen = document.getElementById("ime-screen");
  var tabButtons = document.querySelectorAll("[data-preview-tab]");
  var tabPanels = document.querySelectorAll("[data-preview-panel]");
  var previewThemeButtons = document.querySelectorAll("[data-preview-theme-btn]");

  function activateTab(tabName) {
    tabButtons.forEach(function (btn) {
      var active = btn.getAttribute("data-preview-tab") === tabName;
      btn.classList.toggle("is-active", active);
      btn.setAttribute("aria-selected", String(active));
    });
    tabPanels.forEach(function (panel) {
      panel.classList.toggle("is-active", panel.getAttribute("data-preview-panel") === tabName);
    });
  }

  tabButtons.forEach(function (btn) {
    btn.addEventListener("click", function () {
      activateTab(btn.getAttribute("data-preview-tab"));
    });
  });

  document.querySelectorAll("[data-jump-tab]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      activateTab(btn.getAttribute("data-jump-tab"));
    });
  });

  previewThemeButtons.forEach(function (btn) {
    btn.addEventListener("click", function () {
      var mode = btn.getAttribute("data-preview-theme-btn");
      if (imeScreen) {
        imeScreen.setAttribute("data-preview-theme", mode);
      }
      previewThemeButtons.forEach(function (other) {
        other.classList.toggle("is-active", other === btn);
      });
    });
  });

  // 3. Interactive Reverse / Forward Toggle Demo ("か行" + "さ")
  var kaRow = [
    { ch: "か", cands: ["傘", "かさ", "笠", "カサ"] },
    { ch: "き", cands: ["木さ", "きさ", "気さ", "キサ"] },
    { ch: "く", cands: ["草", "くさ", "臭", "クサ"] },
    { ch: "け", cands: ["今朝", "けさ", "袈裟", "ケサ"] },
    { ch: "こ", cands: ["濃さ", "こさ", "小佐", "コサ"] }
  ];
  var kaIdx = 0;
  var toggleCharEl = document.getElementById("demo-toggle-char");
  var candEls = [
    document.getElementById("demo-cand-1"),
    document.getElementById("demo-cand-2"),
    document.getElementById("demo-cand-3"),
    document.getElementById("demo-cand-4")
  ];
  var cycleIndEl = document.getElementById("demo-cycle-indicator");

  function renderToggleDemo() {
    var item = kaRow[kaIdx];
    if (toggleCharEl) {
      toggleCharEl.textContent = item.ch;
    }
    item.cands.forEach(function (word, idx) {
      if (candEls[idx]) {
        candEls[idx].textContent = word;
      }
    });
    if (cycleIndEl) {
      cycleIndEl.textContent = "か行 (" + (kaIdx + 1) + "/5)";
    }
  }

  var reverseBtn = document.getElementById("demo-reverse-btn");
  var forwardBtn = document.getElementById("demo-forward-btn");
  if (reverseBtn) {
    reverseBtn.addEventListener("click", function () {
      kaIdx = (kaIdx - 1 + kaRow.length) % kaRow.length;
      renderToggleDemo();
    });
  }
  if (forwardBtn) {
    forwardBtn.addEventListener("click", function () {
      kaIdx = (kaIdx + 1) % kaRow.length;
      renderToggleDemo();
    });
  }

  // 4. Interactive Mode Popup Menu Focus Demo
  var popupItems = document.querySelectorAll("#demo-popup-grid .ime-popup-item");
  var statusGlyphEl = document.getElementById("preview-status-glyph");
  popupItems.forEach(function (item) {
    item.addEventListener("click", function () {
      popupItems.forEach(function (other) {
        other.classList.toggle("is-focused", other === item);
      });
      var glyph = item.getAttribute("data-glyph");
      if (glyph && statusGlyphEl) {
        statusGlyphEl.textContent = glyph;
      }
    });
  });

  // 5. Interactive Physical Keypad Row Highlighter
  var keyChips = document.querySelectorAll("[data-key-filter]");
  var keyRows = document.querySelectorAll("[data-key-row]");

  function highlightKeyRow(keyId) {
    keyChips.forEach(function (chip) {
      chip.classList.toggle("is-active", chip.getAttribute("data-key-filter") === keyId);
    });
    keyRows.forEach(function (row) {
      row.classList.toggle("is-highlighted", row.getAttribute("data-key-row") === keyId);
    });
  }

  keyChips.forEach(function (chip) {
    chip.addEventListener("click", function () {
      highlightKeyRow(chip.getAttribute("data-key-filter"));
    });
  });

  keyRows.forEach(function (row) {
    row.addEventListener("click", function () {
      highlightKeyRow(row.getAttribute("data-key-row"));
    });
  });

  // 6. Auto-refresh latest GitHub Release tag (graceful fallback to static v1.0.0-beta.2)
  if (window.fetch) {
    fetch("https://api.github.com/repos/prontplay/HyperWnn/releases?per_page=1")
      .then(function (res) {
        return res.ok ? res.json() : null;
      })
      .then(function (list) {
        if (!Array.isArray(list) || !list.length) {
          return;
        }
        var latest = list[0];
        if (!latest || !latest.tag_name || !latest.html_url) {
          return;
        }
        var tag = latest.tag_name;
        var url = latest.html_url;
        var heroLabel = document.getElementById("hero-release-label");
        var releaseTag = document.getElementById("release-tag");
        var releaseKind = document.getElementById("release-kind");
        ["header-download-btn", "hero-download-btn", "release-download-btn"].forEach(function (id) {
          var el = document.getElementById(id);
          if (el) {
            el.href = url;
          }
        });
        if (heroLabel) {
          heroLabel.textContent = tag + " APK をダウンロード";
        }
        if (releaseTag) {
          releaseTag.textContent = tag;
        }
        if (releaseKind) {
          releaseKind.textContent = latest.prerelease ? "プレリリース" : "最新リリース";
        }
      })
      .catch(function () {
        // Offline or rate-limited: keep static defaults
      });
  }
})();
