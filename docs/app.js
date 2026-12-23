(function () {
  "use strict";

  // =========================================================================
  // 1. Site-wide Light / Dark Theme Switcher
  // =========================================================================
  var root = document.documentElement;
  var themeToggle = document.getElementById("site-theme-toggle");
  var themeLabel = document.getElementById("site-theme-label");
  var storageKey = "hyperwnn-site-theme";

  function getEffectiveTheme() {
    var explicit = root.getAttribute("data-theme");
    if (explicit === "dark" || explicit === "light") return explicit;
    return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches
      ? "dark"
      : "light";
  }

  function applySiteTheme(theme, persist) {
    if (theme === "dark" || theme === "light") {
      root.setAttribute("data-theme", theme);
      if (persist) {
        try { localStorage.setItem(storageKey, theme); } catch (e) {}
      }
    }
    var effective = getEffectiveTheme();
    if (themeLabel) themeLabel.textContent = effective === "dark" ? "ライト" : "ダーク";
    if (themeToggle) themeToggle.setAttribute("aria-pressed", String(effective === "dark"));
  }

  try {
    var saved = localStorage.getItem(storageKey);
    applySiteTheme(saved === "dark" || saved === "light" ? saved : null, false);
  } catch (e) {
    applySiteTheme(null, false);
  }

  if (themeToggle) {
    themeToggle.addEventListener("click", function () {
      applySiteTheme(getEffectiveTheme() === "dark" ? "light" : "dark", true);
    });
  }

  // =========================================================================
  // 2. Authentic HyperWnn Cycle Tables, Dakuten Replace & Mini Dictionary
  //    (Mirrors ToggleCycleHelper.java & DefaultSoftKeyboardJAJP.java)
  // =========================================================================
  var CYCLE_TABLES = {
    hiragana: {
      "1": ["あ", "い", "う", "え", "お", "ぁ", "ぃ", "ぅ", "ぇ", "ぉ"],
      "2": ["か", "き", "く", "け", "こ"],
      "3": ["さ", "し", "す", "せ", "そ"],
      "4": ["た", "ち", "つ", "て", "と", "っ"],
      "5": ["な", "に", "ぬ", "ね", "の"],
      "6": ["は", "ひ", "ふ", "へ", "ほ"],
      "7": ["ま", "み", "む", "め", "も"],
      "8": ["や", "ゆ", "よ", "ゃ", "ゅ", "ょ"],
      "9": ["ら", "り", "る", "れ", "ろ"],
      "0": ["わ", "を", "ん", "ゎ", "ー"],
      "HASH": ["、", "。", "？", "！", "・", "　"]
    },
    katakana: {
      "1": ["ア", "イ", "ウ", "エ", "オ", "ァ", "ィ", "ゥ", "ェ", "ォ"],
      "2": ["カ", "キ", "ク", "ケ", "コ"],
      "3": ["サ", "シ", "ス", "セ", "ソ"],
      "4": ["タ", "チ", "ツ", "テ", "ト", "ッ"],
      "5": ["ナ", "ニ", "ヌ", "ネ", "ノ"],
      "6": ["ハ", "ヒ", "フ", "ヘ", "ホ"],
      "7": ["マ", "ミ", "ム", "メ", "モ"],
      "8": ["ヤ", "ユ", "ヨ", "ャ", "ュ", "ョ"],
      "9": ["ラ", "リ", "ル", "レ", "ロ"],
      "0": ["ワ", "ヲ", "ン", "ヮ", "ー"],
      "HASH": ["、", "。", "？", "！", "・", "　"]
    },
    half_katakana: {
      "1": ["ｱ", "ｲ", "ｳ", "ｴ", "ｵ", "ｧ", "ｨ", "ｩ", "ｪ", "ｫ"],
      "2": ["ｶ", "ｷ", "ｸ", "ｹ", "ｺ"],
      "3": ["ｻ", "ｼ", "ｽ", "ｾ", "ｿ"],
      "4": ["ﾀ", "ﾁ", "ﾂ", "ﾃ", "ﾄ", "ｯ"],
      "5": ["ﾅ", "ﾆ", "ﾇ", "ﾈ", "ﾉ"],
      "6": ["ﾊ", "ﾋ", "ﾌ", "ﾍ", "ﾎ"],
      "7": ["ﾏ", "ﾐ", "ﾑ", "ﾒ", "ﾓ"],
      "8": ["ﾔ", "ﾕ", "ﾖ", "ｬ", "ｭ", "ｮ"],
      "9": ["ﾗ", "ﾘ", "ﾙ", "ﾚ", "ﾛ"],
      "0": ["ﾜ", "ｦ", "ﾝ", "ｰ"],
      "HASH": ["､", "｡", "?", "!", "･", " "]
    },
    half_alpha: {
      "1": [".", "@", "-", "_", "/", ":", "~", "1"],
      "2": ["a", "b", "c", "A", "B", "C", "2"],
      "3": ["d", "e", "f", "D", "E", "F", "3"],
      "4": ["g", "h", "i", "G", "H", "I", "4"],
      "5": ["j", "k", "l", "J", "K", "L", "5"],
      "6": ["m", "n", "o", "M", "N", "O", "6"],
      "7": ["p", "q", "r", "s", "P", "Q", "R", "S", "7"],
      "8": ["t", "u", "v", "T", "U", "V", "8"],
      "9": ["w", "x", "y", "z", "W", "X", "Y", "Z", "9"],
      "0": ["-", "0"],
      "HASH": [",", ".", "?", "!", ";", " "]
    },
    full_alpha: {
      "1": ["．", "＠", "－", "＿", "／", "：", "～", "１"],
      "2": ["ａ", "ｂ", "ｃ", "Ａ", "Ｂ", "Ｃ", "２"],
      "3": ["ｄ", "ｅ", "ｆ", "Ｄ", "Ｅ", "Ｆ", "３"],
      "4": ["ｇ", "ｈ", "ｉ", "Ｇ", "Ｈ", "Ｉ", "４"],
      "5": ["ｊ", "ｋ", "ｌ", "Ｊ", "Ｋ", "Ｌ", "５"],
      "6": ["ｍ", "ｎ", "ｏ", "Ｍ", "Ｎ", "Ｏ", "６"],
      "7": ["ｐ", "ｑ", "ｒ", "ｓ", "Ｐ", "Ｑ", "Ｒ", "Ｓ", "７"],
      "8": ["ｔ", "ｕ", "ｖ", "Ｔ", "Ｕ", "Ｖ", "８"],
      "9": ["ｗ", "ｘ", "ｙ", "ｚ", "Ｗ", "Ｘ", "Ｙ", "Ｚ", "９"],
      "0": ["－", "０"],
      "HASH": ["，", "．", "？", "！", "・", "　"]
    }
  };

  var REPLACE_MAP = {
    "あ": "ぁ", "ぁ": "あ", "い": "ぃ", "ぃ": "い", "う": "ぅ", "ぅ": "ゔ", "ゔ": "う",
    "え": "ぇ", "ぇ": "え", "お": "ぉ", "ぉ": "お",
    "か": "が", "が": "か", "き": "ぎ", "ぎ": "き", "く": "ぐ", "ぐ": "く", "け": "げ", "げ": "け", "こ": "ご", "ご": "こ",
    "さ": "ざ", "ざ": "さ", "し": "じ", "じ": "し", "す": "ず", "ず": "す", "せ": "ぜ", "ぜ": "せ", "そ": "ぞ", "ぞ": "そ",
    "た": "だ", "だ": "た", "ち": "ぢ", "ぢ": "ち", "つ": "っ", "っ": "づ", "づ": "つ", "て": "で", "で": "て", "と": "ど", "ど": "と",
    "は": "ば", "ば": "ぱ", "ぱ": "は", "ひ": "び", "び": "ぴ", "ぴ": "ひ", "ふ": "ぶ", "ぶ": "ぷ", "ぷ": "ふ",
    "へ": "べ", "べ": "ぺ", "ぺ": "へ", "ほ": "ぼ", "ぼ": "ぽ", "ぽ": "ほ",
    "や": "ゃ", "ゃ": "や", "ゆ": "ゅ", "ゅ": "ゆ", "よ": "ょ", "ょ": "よ", "わ": "ゎ", "ゎ": "わ",
    "カ": "ガ", "ガ": "カ", "キ": "ギ", "ギ": "キ", "ク": "グ", "グ": "ク", "ケ": "ゲ", "ゲ": "ケ", "コ": "ゴ", "ゴ": "コ",
    "サ": "ザ", "ザ": "サ", "シ": "ジ", "ジ": "シ", "ス": "ズ", "ズ": "ス", "セ": "ゼ", "ゼ": "セ", "ソ": "ゾ", "ゾ": "ソ",
    "タ": "ダ", "ダ": "タ", "チ": "ヂ", "ヂ": "チ", "ツ": "ッ", "ッ": "ヅ", "ヅ": "ツ", "テ": "デ", "デ": "テ", "ト": "ド", "ド": "ト",
    "ハ": "バ", "バ": "パ", "パ": "ハ", "ヒ": "ビ", "ビ": "ピ", "ピ": "ヒ", "フ": "ブ", "ブ": "プ", "プ": "フ",
    "ヘ": "ベ", "ベ": "ペ", "ペ": "ヘ", "ホ": "ボ", "ボ": "ポ", "ポ": "ホ"
  };

  var MINI_DICT = {
    "あ": ["あ", "明日", "ありがとう", "亜", "阿"],
    "あし": ["足", "脚", "味", "明日", "アジア", "あし"],
    "あした": ["明日", "あした", "アシタ"],
    "あい": ["愛", "会い", "合い", "AI", "あい"],
    "ありがとう": ["ありがとう", "有難う", "ありがとうございます"],
    "か": ["か", "蚊", "可", "火", "花", "日"],
    "かさ": ["傘", "かさ", "笠", "嵩", "カサ"],
    "こさ": ["濃さ", "こさ", "小佐", "コサ"],
    "けさ": ["今朝", "けさ", "袈裟", "ケサ"],
    "くさ": ["草", "くさ", "臭", "クサ"],
    "きさ": ["木さ", "きさ", "気さ", "キサ"],
    "かな": ["かな", "仮名", "カナ", "叶"],
    "かんじ": ["漢字", "感じ", "幹事", "監事"],
    "き": ["木", "気", "来", "黄", "機"],
    "きょう": ["今日", "京", "強", "教", "きょう"],
    "こ": ["子", "小", "個", "弧", "こ"],
    "こん": ["今", "紺", "こん", "こんにちは"],
    "こんにちは": ["こんにちは", "今日は", "コンニチハ"],
    "さ": ["さ", "差", "左", "佐"],
    "せってい": ["設定", "せってい"],
    "た": ["た", "田", "他", "多"],
    "てんき": ["天気", "転機", "転記", "てんき"],
    "てんきー": ["テンキー", "てんきー"],
    "でんわ": ["電話", "でんわ"],
    "な": ["な", "名", "菜", "無"],
    "に": ["に", "二", "荷", "似"],
    "にほん": ["日本", "二本", "にほん"],
    "にほんご": ["日本語", "にほんご"],
    "は": ["は", "葉", "歯", "派", "羽"],
    "はいぱー": ["ハイパー", "HyperWnn", "はいぱー"],
    "へんかん": ["変換", "返還", "へんかん"],
    "ま": ["ま", "間", "真", "魔"],
    "めーる": ["メール", "めーる"],
    "もじ": ["文字", "もじ"],
    "や": ["や", "矢", "屋", "野"],
    "ら": ["ら", "等", "羅"],
    "わ": ["わ", "和", "輪", "話"],
    "てすと": ["テスト", "てすと", "TEST"]
  };

  var MODE_META = {
    hiragana:      { glyph: "あ", label: "ひらがな", trio: "kana",  pidx: 0 },
    katakana:      { glyph: "カ", label: "全角カタカナ", trio: "kana", pidx: 1 },
    half_alpha:    { glyph: "A",  label: "半角英字", trio: "alpha", pidx: 2 },
    half_num:      { glyph: "1",  label: "半角数字", trio: "num",   pidx: 3 },
    half_katakana: { glyph: "ｶ",  label: "半角カタカナ", trio: "kana", pidx: 6 },
    full_alpha:    { glyph: "Ａ", label: "全角英字", trio: "alpha", pidx: 7 },
    full_num:      { glyph: "１", label: "全角数字", trio: "num",   pidx: 8 }
  };

  var SHORT_CYCLE_MODES = ["hiragana", "half_alpha", "half_num"];

  function toKatakana(str) {
    return str.replace(/[\u3041-\u3096]/g, function (ch) {
      return String.fromCharCode(ch.charCodeAt(0) + 0x60);
    });
  }

  function findCycleRowForChar(ch, mode) {
    var order = [mode, "hiragana", "katakana", "half_katakana", "half_alpha", "full_alpha"];
    var seen = {};
    for (var i = 0; i < order.length; i++) {
      var m = order[i];
      if (!m || seen[m] || !CYCLE_TABLES[m]) continue;
      seen[m] = true;
      var tbl = CYCLE_TABLES[m];
      for (var k in tbl) {
        if (Object.prototype.hasOwnProperty.call(tbl, k)) {
          if (tbl[k].indexOf(ch) !== -1) {
            return tbl[k];
          }
        }
      }
    }
    return null;
  }

  function stepInRow(ch, row, reverse) {
    if (!row) return null;
    var idx = row.indexOf(ch);
    if (idx === -1) return null;
    if (reverse) {
      return row[(idx - 1 + row.length) % row.length];
    }
    return row[(idx + 1) % row.length];
  }

  // =========================================================================
  // 3. Real Device Simulator State & DOM References
  // =========================================================================
  var lcdEl = document.getElementById("device-lcd");
  var viewInput = document.getElementById("lcd-view-input");
  var viewSettings = document.getElementById("lcd-view-settings");
  var inputDisplay = document.getElementById("lcd-input-display");
  var statusModeEl = document.getElementById("lcd-status-mode");
  var shiftTagEl = document.getElementById("lcd-shift-tag");
  var candBarEl = document.getElementById("lcd-cand-bar");
  var candListEl = document.getElementById("lcd-cand-list");
  var minikeyEl = document.getElementById("lcd-minikey");
  var qwertyEl = document.getElementById("lcd-qwerty");
  var popupBackdrop = document.getElementById("lcd-popup-backdrop");
  var popupButtons = document.querySelectorAll("#lcd-popup-grid .lcd-pkey");
  var settingsRows = document.querySelectorAll("#lcd-settings-list .lcd-pref-row");
  var imeDialog = document.getElementById("lcd-ime-dialog");
  var modeTrioSpans = document.querySelectorAll("#soft-mode-trio span");
  var statusTextEl = document.getElementById("sim-status-text");
  var lastKeyEl = document.getElementById("sim-last-key");
  var sceneButtons = document.querySelectorAll("[data-sim-scene]");
  var lcdThemeButtons = document.querySelectorAll("[data-lcd-theme-btn]");

  var state = {
    view: "input",           // "input" | "settings"
    kbdLayout: "minikey",    // "minikey" | "qwerty"
    mode: "hiragana",
    committed: "",
    composing: ["あ", "し"], // Pre-populated like Screenshot_20261219-085303.png so users see real UI immediately!
    cursor: 2,
    toggling: false,         // true while auto-forward timer is active
    lastCycleRow: null,
    candidates: [],
    candIndex: -1,           // -1 = not navigating candidates yet; >= 0 = highlighted candidate
    symbolMode: false,
    popupOpen: false,
    popupIndex: 0,
    settingsIndex: 0,
    imeDialogOpen: false,
    shiftHeld: false,
    autoForwardTimer: null
  };

  function setFeedback(keyLabel, message) {
    if (lastKeyEl) lastKeyEl.textContent = keyLabel;
    if (statusTextEl) statusTextEl.textContent = message;
  }

  function clearAutoForward() {
    if (state.autoForwardTimer) {
      clearTimeout(state.autoForwardTimer);
      state.autoForwardTimer = null;
    }
    state.toggling = false;
  }

  function armAutoForward() {
    clearAutoForward();
    state.toggling = true;
    state.autoForwardTimer = setTimeout(function () {
      state.autoForwardTimer = null;
      state.toggling = false;
      renderAll();
      if (state.composing.length > 0) {
        setFeedback("自動移動", "1.0秒経過で自動カーソル移動（このまま [発話] 短押しで逆トグル可能）");
      }
    }, 1000);
  }

  function recomputeCandidates() {
    if (state.symbolMode) {
      return;
    }
    var reading = state.composing.join("");
    if (!reading) {
      state.candidates = [];
      state.candIndex = -1;
      return;
    }
    var list = [];
    if (MINI_DICT[reading]) {
      list = MINI_DICT[reading].slice();
    } else {
      // Prefix matches from mini dictionary
      for (var key in MINI_DICT) {
        if (Object.prototype.hasOwnProperty.call(MINI_DICT, key) && key.indexOf(reading) === 0) {
          MINI_DICT[key].forEach(function (w) {
            if (list.indexOf(w) === -1) list.push(w);
          });
        }
      }
      if (list.indexOf(reading) === -1) {
        list.unshift(reading);
      }
      var kata = toKatakana(reading);
      if (kata !== reading && list.indexOf(kata) === -1) {
        list.push(kata);
      }
    }
    state.candidates = list.slice(0, 8);
    if (state.candIndex >= state.candidates.length) {
      state.candIndex = 0;
    }
  }

  function commitText(textToCommit) {
    clearAutoForward();
    state.committed += textToCommit;
    state.composing = [];
    state.cursor = 0;
    state.lastCycleRow = null;
    state.symbolMode = false;
    state.candidates = [];
    state.candIndex = -1;
  }

  function commitCurrentComposing() {
    if (state.composing.length === 0) return false;
    var text = (state.candIndex >= 0 && state.candidates[state.candIndex])
      ? state.candidates[state.candIndex]
      : state.composing.join("");
    commitText(text);
    return true;
  }

  function escapeHtml(s) {
    return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  }

  function syncSceneButtons() {
    var activeScene = "minikey";
    if (state.view === "settings") activeScene = "settings";
    else if (state.popupOpen) activeScene = "popup";
    else if (state.kbdLayout === "qwerty") activeScene = "qwerty";

    sceneButtons.forEach(function (btn) {
      btn.classList.toggle("is-active", btn.getAttribute("data-sim-scene") === activeScene);
    });
  }

  function renderAll() {
    var meta = MODE_META[state.mode] || MODE_META.hiragana;
    if (statusModeEl) statusModeEl.textContent = meta.glyph;
    if (shiftTagEl) shiftTagEl.classList.toggle("is-on", state.shiftHeld);

    modeTrioSpans.forEach(function (sp) {
      sp.classList.toggle("is-active", sp.getAttribute("data-trio") === meta.trio);
    });

    if (viewInput) viewInput.classList.toggle("is-active", state.view === "input");
    if (viewSettings) viewSettings.classList.toggle("is-active", state.view === "settings");
    if (minikeyEl) minikeyEl.classList.toggle("is-hidden", state.kbdLayout !== "minikey");
    if (qwertyEl) qwertyEl.classList.toggle("is-visible", state.kbdLayout === "qwerty");
    if (popupBackdrop) popupBackdrop.classList.toggle("is-open", state.popupOpen);
    if (imeDialog) imeDialog.classList.toggle("is-open", state.imeDialogOpen);

    // Input text display
    if (inputDisplay) {
      if (!state.committed && state.composing.length === 0) {
        inputDisplay.innerHTML = '<span class="lcd-placeholder">テンキーを押して入力…</span>';
      } else {
        var html = escapeHtml(state.committed);
        if (state.composing.length > 0) {
          html += '<span class="lcd-composing">';
          for (var i = 0; i < state.composing.length; i++) {
            if (i === state.cursor) {
              html += '<span class="lcd-caret"></span>';
            }
            var chHtml = escapeHtml(state.composing[i]);
            if (state.toggling && i === state.cursor - 1) {
              html += '<span class="lcd-composing-hl">' + chHtml + "</span>";
            } else {
              html += chHtml;
            }
          }
          if (state.cursor === state.composing.length) {
            html += '<span class="lcd-caret"></span>';
          }
          html += "</span>";
        } else {
          html += '<span class="lcd-caret"></span>';
        }
        inputDisplay.innerHTML = html;
      }
    }

    // Candidate bar
    if (candBarEl && candListEl) {
      var showCands = state.candidates.length > 0 && state.view === "input";
      candBarEl.classList.toggle("is-visible", showCands);
      if (showCands) {
        candListEl.innerHTML = "";
        state.candidates.forEach(function (word, idx) {
          var btn = document.createElement("button");
          btn.type = "button";
          btn.className = "lcd-cand-item" + (idx === state.candIndex ? " is-selected" : "");
          btn.textContent = word;
          btn.addEventListener("click", function () {
            commitText(word);
            setFeedback("候補選択", "「" + word + "」を確定しました");
            renderAll();
          });
          candListEl.appendChild(btn);
        });
      }
    }

    // Dynamic QWERTY space / enter labels matching HyperWnn app behavior
    var qSpaceBtn = document.querySelector('.lcd-qkey[data-qact="space"]');
    var qEnterBtn = document.querySelector('.lcd-qkey[data-qact="enter"]');
    var hasComposing = state.composing.length > 0;
    if (qSpaceBtn) qSpaceBtn.textContent = hasComposing ? "変換" : "スペース";
    if (qEnterBtn) qEnterBtn.textContent = hasComposing ? "確定" : "↵";

    // Popup focus
    popupButtons.forEach(function (btn, idx) {
      btn.classList.toggle("is-focused", idx === state.popupIndex);
    });

    // Settings focus
    settingsRows.forEach(function (row, idx) {
      row.classList.toggle("is-focused", idx === state.settingsIndex);
    });

    syncSceneButtons();
  }

  // =========================================================================
  // 4. Key Execution Logic (Faithful to HyperWnnJAJP + CustomHardKeyHook)
  // =========================================================================
  function setMode(newMode) {
    if (state.composing.length > 0) {
      commitCurrentComposing();
    }
    state.mode = newMode;
    state.symbolMode = false;
    state.lastCycleRow = null;
    var meta = MODE_META[newMode];
    if (meta) {
      state.popupIndex = meta.pidx;
    }
  }

  function openSymbolList(list, label) {
    commitCurrentComposing();
    state.symbolMode = true;
    state.candidates = list.slice();
    state.candIndex = 0;
    setFeedback(label, label + "を表示しました（十字キーまたはタップで入力）");
    renderAll();
  }

  function handleNumericKey(keyId) {
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen) return;
    if (state.symbolMode) {
      state.symbolMode = false;
      state.candidates = [];
      state.candIndex = -1;
    }

    // Direct number modes
    if (state.mode === "half_num" || state.mode === "full_num") {
      if (keyId === "HASH") {
        commitText(state.mode === "full_num" ? "＃" : "#");
      } else {
        var digit = state.mode === "full_num"
          ? String.fromCharCode(keyId.charCodeAt(0) + 0xFEE0)
          : keyId;
        commitText(digit);
      }
      setFeedback("[" + keyId + "]", "数字入力（" + MODE_META[state.mode].label + "）");
      renderAll();
      return;
    }

    var tbl = CYCLE_TABLES[state.mode];
    if (!tbl || !tbl[keyId]) return;
    var row = tbl[keyId];

    // If user was navigating candidates, commit selected candidate first
    if (state.candIndex >= 0 && state.composing.length > 0) {
      commitCurrentComposing();
    }

    var toggled = false;
    if (state.toggling && state.cursor > 0) {
      var prev = state.composing[state.cursor - 1];
      var next = stepInRow(prev, row, false);
      if (next !== null) {
        state.composing[state.cursor - 1] = next;
        toggled = true;
      }
    }

    if (!toggled) {
      var ch = row[0];
      if (state.shiftHeld && /^[a-z]$/.test(ch)) {
        ch = ch.toUpperCase();
      }
      state.composing.splice(state.cursor, 0, ch);
      state.cursor += 1;
    }

    state.lastCycleRow = row;
    state.candIndex = -1;
    armAutoForward();
    recomputeCandidates();
    setFeedback("[" + keyId + "]", toggled
      ? "トグル入力 → 「" + state.composing[state.cursor - 1] + "」"
      : "文字入力 → 「" + state.composing[state.cursor - 1] + "」（1.0秒で自動カーソル移動）");
    renderAll();
  }

  function handleReverseToggle() {
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen) return;

    // Candidate navigation mode -> previous candidate
    if (state.candidates.length > 0 && state.candIndex >= 0) {
      state.candIndex = (state.candIndex - 1 + state.candidates.length) % state.candidates.length;
      setFeedback("[発話] 短押し", "前の候補を選択 → 「" + state.candidates[state.candIndex] + "」");
      renderAll();
      return;
    }

    // Composing text -> reverse toggle even after manual cursor move or auto-advance!
    if (state.composing.length > 0 && state.cursor > 0) {
      var prev = state.composing[state.cursor - 1];
      var row = state.lastCycleRow;
      var next = stepInRow(prev, row, true);
      if (next === null) {
        row = findCycleRowForChar(prev, state.mode);
        next = stepInRow(prev, row, true);
      }
      if (next !== null) {
        state.composing[state.cursor - 1] = next;
        state.lastCycleRow = row;
        armAutoForward();
        recomputeCandidates();
        setFeedback("[発話] 短押し", "逆トグル（" + prev + " → " + next + "）※カーソル移動後も自動解決");
        renderAll();
        return;
      }
      setFeedback("[発話] 短押し", "「" + prev + "」は逆トグル対象外（濁点・記号は * キーを使用）");
      return;
    }
    setFeedback("[発話] 短押し", "未確定文字を入力すると逆トグルできます");
  }

  function handleStarKey() {
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen) return;
    if (state.composing.length > 0 && state.cursor > 0) {
      var prev = state.composing[state.cursor - 1];
      var rep = REPLACE_MAP[prev];
      if (!rep && /^[a-zA-Z]$/.test(prev)) {
        rep = prev === prev.toLowerCase() ? prev.toUpperCase() : prev.toLowerCase();
      }
      if (rep) {
        state.composing[state.cursor - 1] = rep;
        clearAutoForward();
        recomputeCandidates();
        setFeedback("[*] 短押し", "濁点／半濁点／小文字切替（" + prev + " → " + rep + "）");
        renderAll();
        return;
      }
    }
    // Idle -> newline / enter behavior (original OpenWnn specification)
    if (state.composing.length === 0) {
      state.committed += " ";
      setFeedback("[*] 短押し", "未入力時の [*] 短押し（決定／改行動作）");
      renderAll();
    }
  }

  function executePopupAction(action) {
    state.popupOpen = false;
    if (action.indexOf("mode:") === 0) {
      var m = action.slice(5);
      setMode(m);
      setFeedback("簡易メニュー", "入力モードを「" + MODE_META[m].label + "」に切り替えました");
    } else if (action === "ime_picker") {
      state.imeDialogOpen = true;
      setFeedback("IME切替", "OS 標準の「入力方法の選択」ダイアログを表示しました");
    } else if (action === "toggle_kbd") {
      state.kbdLayout = state.kbdLayout === "minikey" ? "qwerty" : "minikey";
      setFeedback("キーボード切替", state.kbdLayout === "qwerty" ? "QWERTY キーボードに切り替えました" : "ミニキー（12キー）に切り替えました");
    } else if (action === "open_settings") {
      state.view = "settings";
      state.settingsIndex = 0;
      setFeedback("設定", "HyperWnn の設定画面を開きました（十字キー・戻るキー対応）");
    }
    renderAll();
  }

  function executeSettingsRow(idx) {
    var row = settingsRows[idx];
    if (!row) return;
    var act = row.getAttribute("data-sact") || "";
    if (act === "ime_picker") {
      state.imeDialogOpen = true;
      setFeedback("設定", "OS の「入力方法の選択」ダイアログを表示しました");
    } else if (act === "toggle_lcd_theme") {
      var next = lcdEl.getAttribute("data-lcd-theme") === "dark" ? "light" : "dark";
      setLcdTheme(next);
      setFeedback("外観・テーマ", "端末画面を" + (next === "dark" ? "ダーク" : "ライト") + "モードに切り替えました");
    } else if (act.indexOf("info:") === 0) {
      setFeedback("設定項目", act.slice(5));
    }
    renderAll();
  }

  function handleDpad(dir) {
    if (state.imeDialogOpen) {
      if (dir === "CENTER") {
        state.imeDialogOpen = false;
        setFeedback("決定", "入力方法の選択を閉じました");
        renderAll();
      }
      return;
    }

    // Mode popup menu D-pad navigation (5 cols x 2 rows)
    if (state.popupOpen) {
      if (dir === "LEFT") state.popupIndex = (state.popupIndex % 5 === 0) ? state.popupIndex + 4 : state.popupIndex - 1;
      else if (dir === "RIGHT") state.popupIndex = (state.popupIndex % 5 === 4) ? state.popupIndex - 4 : state.popupIndex + 1;
      else if (dir === "UP" || dir === "DOWN") state.popupIndex = (state.popupIndex + 5) % 10;
      else if (dir === "CENTER") {
        var focusedBtn = popupButtons[state.popupIndex];
        if (focusedBtn) executePopupAction(focusedBtn.getAttribute("data-pact"));
        return;
      }
      setFeedback("[十字キー]", "簡易メニューの選択枠を移動（決定キーで実行）");
      renderAll();
      return;
    }

    // Settings screen D-pad navigation
    if (state.view === "settings") {
      if (dir === "UP") state.settingsIndex = (state.settingsIndex - 1 + settingsRows.length) % settingsRows.length;
      else if (dir === "DOWN") state.settingsIndex = (state.settingsIndex + 1) % settingsRows.length;
      else if (dir === "CENTER") {
        executeSettingsRow(state.settingsIndex);
        return;
      }
      setFeedback("[十字キー]", "設定項目を選択中（決定キーで開く / 戻るで入力画面へ）");
      renderAll();
      return;
    }

    // Input view
    if (dir === "DOWN") {
      if (state.candidates.length > 0) {
        clearAutoForward();
        state.candIndex = (state.candIndex + 1) % state.candidates.length;
        setFeedback("[十字キー 下]", "変換候補を選択 → 「" + state.candidates[state.candIndex] + "」");
        renderAll();
      }
      return;
    }

    if (dir === "UP") {
      if (state.candidates.length > 0 && state.candIndex >= 0) {
        state.candIndex = state.candIndex > 0 ? state.candIndex - 1 : -1;
        setFeedback("[十字キー 上]", state.candIndex >= 0
          ? "前の候補を選択 → 「" + state.candidates[state.candIndex] + "」"
          : "候補選択を解除しました");
        renderAll();
      }
      return;
    }

    if (dir === "LEFT") {
      if (state.candidates.length > 0 && state.candIndex >= 0) {
        state.candIndex = (state.candIndex - 1 + state.candidates.length) % state.candidates.length;
        setFeedback("[十字キー 左]", "左の候補を選択 → 「" + state.candidates[state.candIndex] + "」");
      } else if (state.composing.length > 0 && state.cursor > 0) {
        clearAutoForward();
        state.cursor -= 1;
        setFeedback("[十字キー 左]", "カーソルを左へ移動（この位置で [発話] 短押しすると直前の文字を逆トグルできます）");
      }
      renderAll();
      return;
    }

    if (dir === "RIGHT") {
      if (state.candidates.length > 0 && state.candIndex >= 0) {
        state.candIndex = (state.candIndex + 1) % state.candidates.length;
        setFeedback("[十字キー 右]", "右の候補を選択 → 「" + state.candidates[state.candIndex] + "」");
      } else if (state.composing.length > 0 && state.cursor < state.composing.length) {
        clearAutoForward();
        state.cursor += 1;
        setFeedback("[十字キー 右]", "カーソルを右へ移動しました");
      }
      renderAll();
      return;
    }

    if (dir === "CENTER") {
      if (state.symbolMode && state.candIndex >= 0 && state.candidates[state.candIndex]) {
        var sym = state.candidates[state.candIndex];
        commitText(sym);
        setFeedback("[決定]", "「" + sym + "」を入力しました");
      } else if (state.composing.length > 0) {
        var chosen = (state.candIndex >= 0 && state.candidates[state.candIndex])
          ? state.candidates[state.candIndex]
          : state.composing.join("");
        commitText(chosen);
        setFeedback("[決定]", "「" + chosen + "」を確定しました");
      } else {
        setFeedback("[決定]", "確定済み（検索／決定）");
      }
      renderAll();
    }
  }

  function handleShortPress(hw) {
    if (hw === "MENU") {
      if (state.view === "settings" || state.imeDialogOpen) return;
      if (state.popupOpen) {
        state.popupOpen = false;
        setFeedback("[メニュー] 短押し", "簡易メニューを閉じました");
        renderAll();
        return;
      }
      var idx = SHORT_CYCLE_MODES.indexOf(state.mode);
      var nextMode = SHORT_CYCLE_MODES[(idx + 1) % SHORT_CYCLE_MODES.length];
      setMode(nextMode);
      setFeedback("[メニュー] 短押し", "文字種切替 → " + MODE_META[nextMode].label + "（ステータスバーも更新）");
      renderAll();
      return;
    }

    if (hw === "BACK") {
      if (state.imeDialogOpen) {
        state.imeDialogOpen = false;
        setFeedback("[戻る] 短押し", "ダイアログを閉じました");
        renderAll();
        return;
      }
      if (state.popupOpen) {
        state.popupOpen = false;
        setFeedback("[戻る] 短押し", "簡易メニューを閉じました");
        renderAll();
        return;
      }
      if (state.view === "settings") {
        state.view = "input";
        setFeedback("[戻る] 短押し", "入力画面へ戻りました");
        renderAll();
        return;
      }
      if (state.symbolMode) {
        state.symbolMode = false;
        state.candidates = [];
        state.candIndex = -1;
        setFeedback("[戻る] 短押し", "記号一覧を閉じました");
        renderAll();
        return;
      }
      // Custom hardkey: Back short press -> DEL!
      clearAutoForward();
      if (state.composing.length > 0 && state.cursor > 0) {
        var removed = state.composing.splice(state.cursor - 1, 1)[0];
        state.cursor -= 1;
        state.candIndex = -1;
        recomputeCandidates();
        setFeedback("[戻る] 短押し", "1文字削除（DEL：「" + removed + "」を削除）");
      } else if (state.committed.length > 0) {
        state.committed = state.committed.slice(0, -1);
        setFeedback("[戻る] 短押し", "確定文字を1文字削除（DEL）");
      } else {
        setFeedback("[戻る] 短押し", "クリア／1文字削除（DEL）");
      }
      renderAll();
      return;
    }

    if (hw === "CALL") {
      handleReverseToggle();
      return;
    }

    if (hw === "END") {
      clearAutoForward();
      state.committed = "";
      state.composing = [];
      state.cursor = 0;
      state.candidates = [];
      state.candIndex = -1;
      state.symbolMode = false;
      state.popupOpen = false;
      state.imeDialogOpen = false;
      state.view = "input";
      setFeedback("[終話]", "入力欄をクリアしました");
      renderAll();
      return;
    }

    if (hw === "UP" || hw === "DOWN" || hw === "LEFT" || hw === "RIGHT" || hw === "CENTER") {
      handleDpad(hw);
      return;
    }

    if (hw === "STAR") {
      handleStarKey();
      return;
    }

    if (/^[0-9]$/.test(hw) || hw === "HASH") {
      handleNumericKey(hw);
    }
  }

  function handleLongPress(hw) {
    if (hw === "MENU") {
      if (state.view === "settings") {
        state.view = "input";
      }
      state.imeDialogOpen = false;
      state.popupOpen = !state.popupOpen;
      if (state.popupOpen) {
        var meta = MODE_META[state.mode];
        state.popupIndex = meta ? meta.pidx : 0;
        setFeedback("[メニュー] 長押し", "入力モード簡易メニューを表示（十字キーと決定キーで操作できます）");
      } else {
        setFeedback("[メニュー] 長押し", "入力モード簡易メニューを閉じました");
      }
      renderAll();
      return true;
    }

    if (hw === "BACK") {
      if (state.imeDialogOpen) state.imeDialogOpen = false;
      else if (state.popupOpen) state.popupOpen = false;
      else if (state.view === "settings") state.view = "input";
      setFeedback("[戻る] 長押し", "通常の「戻る」操作を実行しました");
      renderAll();
      return true;
    }

    if (hw === "0") {
      if (state.view === "input" && !state.popupOpen && !state.imeDialogOpen) {
        commitCurrentComposing();
        state.committed += (state.mode === "half_alpha" || state.mode === "half_num") ? " " : "　";
        setFeedback("[0] 長押し", "スペースを入力しました");
        renderAll();
        return true;
      }
    }

    if (hw === "CALL") {
      state.shiftHeld = true;
      setFeedback("[発話] 長押し", "Shift ホールド中（英字入力で大文字になります）");
      renderAll();
      return true;
    }

    return false;
  }

  // Wire physical keypad buttons with authentic 500ms press-and-hold detection
  var LONG_PRESS_MS = 480;
  document.querySelectorAll(".hw-key[data-hw]").forEach(function (btn) {
    var hw = btn.getAttribute("data-hw");
    var pressTimer = null;
    var longTriggered = false;
    var isDown = false;

    function startPress(ev) {
      ev.preventDefault();
      if (isDown) return;
      isDown = true;
      longTriggered = false;
      btn.classList.add("is-pressed");

      if (hw === "MENU" || hw === "BACK" || hw === "0" || hw === "CALL") {
        pressTimer = setTimeout(function () {
          pressTimer = null;
          if (!isDown) return;
          longTriggered = handleLongPress(hw);
          if (longTriggered) {
            btn.classList.add("is-longpress");
          }
        }, LONG_PRESS_MS);
      }
    }

    function endPress(canceled) {
      if (!isDown) return;
      isDown = false;
      btn.classList.remove("is-pressed", "is-longpress");
      if (pressTimer) {
        clearTimeout(pressTimer);
        pressTimer = null;
      }
      if (hw === "CALL" && state.shiftHeld) {
        state.shiftHeld = false;
        setFeedback("[発話] 解除", "Shift を解除しました");
        renderAll();
        return;
      }
      if (!canceled && !longTriggered) {
        handleShortPress(hw);
      }
    }

    btn.addEventListener("pointerdown", startPress);
    btn.addEventListener("pointerup", function () { endPress(false); });
    btn.addEventListener("pointerleave", function () { endPress(true); });
    btn.addEventListener("pointercancel", function () { endPress(true); });
    btn.addEventListener("keydown", function (ev) {
      if (ev.key === "Enter" || ev.key === " ") {
        ev.preventDefault();
        handleShortPress(hw);
      }
    });
  });

  // Soft keys inside LCD
  var softModeKey = document.getElementById("soft-mode-key");
  if (softModeKey) {
    var smTimer = null;
    var smLong = false;
    softModeKey.addEventListener("pointerdown", function (ev) {
      ev.preventDefault();
      smLong = false;
      smTimer = setTimeout(function () {
        smTimer = null;
        smLong = true;
        handleLongPress("MENU");
      }, LONG_PRESS_MS);
    });
    softModeKey.addEventListener("pointerup", function () {
      if (smTimer) { clearTimeout(smTimer); smTimer = null; }
      if (!smLong) handleShortPress("MENU");
    });
    softModeKey.addEventListener("pointerleave", function () {
      if (smTimer) { clearTimeout(smTimer); smTimer = null; }
    });
  }

  var softPunctKey = document.getElementById("soft-punct-key");
  if (softPunctKey) {
    softPunctKey.addEventListener("click", function () {
      openSymbolList(["@", "!", "?", "、", "。", "・", "ー", "/", "#", "&"], "@!? 記号");
    });
  }

  var softSymbolKey = document.getElementById("soft-symbol-key");
  if (softSymbolKey) {
    softSymbolKey.addEventListener("click", function () {
      openSymbolList(["😊", "😂", "👍", "❤️", "✨", "🍄", "📱", "☀️", "☔", "🎉"], "Unicode 絵文字");
    });
  }

  var candMoreBtn = document.getElementById("lcd-cand-more");
  if (candMoreBtn) {
    candMoreBtn.addEventListener("click", function () {
      handleDpad("DOWN");
    });
  }

  var lcdClearBtn = document.getElementById("lcd-clear-btn");
  if (lcdClearBtn) {
    lcdClearBtn.addEventListener("click", function () {
      handleShortPress("END");
    });
  }

  // Popup menu buttons inside LCD
  popupButtons.forEach(function (btn) {
    btn.addEventListener("click", function () {
      state.popupIndex = parseInt(btn.getAttribute("data-pidx"), 10) || 0;
      executePopupAction(btn.getAttribute("data-pact"));
    });
  });

  var popupCloseBtn = document.getElementById("lcd-popup-close");
  if (popupCloseBtn) {
    popupCloseBtn.addEventListener("click", function () {
      state.popupOpen = false;
      setFeedback("簡易メニュー", "簡易メニューを閉じました");
      renderAll();
    });
  }

  // Settings rows inside LCD
  settingsRows.forEach(function (row) {
    row.addEventListener("click", function () {
      state.settingsIndex = parseInt(row.getAttribute("data-sidx"), 10) || 0;
      executeSettingsRow(state.settingsIndex);
    });
  });

  var settingsBackBtn = document.getElementById("lcd-settings-back");
  if (settingsBackBtn) {
    settingsBackBtn.addEventListener("click", function () {
      state.view = "input";
      setFeedback("戻る", "入力画面へ戻りました");
      renderAll();
    });
  }

  var imeDialogClose = document.getElementById("lcd-ime-dialog-close");
  if (imeDialogClose) {
    imeDialogClose.addEventListener("click", function () {
      state.imeDialogOpen = false;
      renderAll();
    });
  }

  // QWERTY soft keys inside LCD
  document.querySelectorAll("#lcd-qwerty .lcd-qkey").forEach(function (qbtn) {
    qbtn.addEventListener("click", function () {
      var ch = qbtn.getAttribute("data-qchar");
      var act = qbtn.getAttribute("data-qact");
      if (ch) {
        state.composing.splice(state.cursor, 0, ch);
        state.cursor += 1;
        state.candIndex = -1;
        recomputeCandidates();
        setFeedback("QWERTY", "「" + ch + "」を入力しました");
        renderAll();
      } else if (act === "del") {
        handleShortPress("BACK");
      } else if (act === "mode") {
        handleLongPress("MENU");
      } else if (act === "symbol") {
        openSymbolList(["😊", "😂", "👍", "❤️", "✨", "🍄", "📱"], "Unicode 絵文字");
      } else if (act === "space") {
        handleDpad("DOWN");
      } else if (act === "enter") {
        handleDpad("CENTER");
      }
    });
  });

  // Companion panel controls
  function setLcdTheme(mode) {
    if (lcdEl) lcdEl.setAttribute("data-lcd-theme", mode);
    lcdThemeButtons.forEach(function (b) {
      b.classList.toggle("is-active", b.getAttribute("data-lcd-theme-btn") === mode);
    });
  }

  lcdThemeButtons.forEach(function (btn) {
    btn.addEventListener("click", function () {
      var m = btn.getAttribute("data-lcd-theme-btn");
      setLcdTheme(m);
      setFeedback("テーマ切替", "端末画面を" + (m === "dark" ? "ダーク" : "ライト") + "モードに切り替えました");
    });
  });

  sceneButtons.forEach(function (btn) {
    btn.addEventListener("click", function () {
      var sc = btn.getAttribute("data-sim-scene");
      state.imeDialogOpen = false;
      if (sc === "minikey") {
        state.view = "input";
        state.kbdLayout = "minikey";
        state.popupOpen = false;
        setFeedback("ミニキー表示", "標準の1列ミニキー（あA1 / @!? / 記号🍄）を表示しました");
      } else if (sc === "popup") {
        state.view = "input";
        state.popupOpen = true;
        var meta = MODE_META[state.mode];
        state.popupIndex = meta ? meta.pidx : 0;
        setFeedback("簡易メニュー", "入力モード簡易メニューを表示しました（十字キーで選択できます）");
      } else if (sc === "qwerty") {
        state.view = "input";
        state.kbdLayout = "qwerty";
        state.popupOpen = false;
        setFeedback("QWERTY表示", "コンパクト QWERTY キーボードを表示しました");
      } else if (sc === "settings") {
        state.view = "settings";
        state.popupOpen = false;
        state.settingsIndex = 0;
        setFeedback("設定画面", "HyperWnn の設定画面を表示しました");
      }
      renderAll();
    });
  });

  var demoCursorReverseBtn = document.getElementById("demo-cursor-reverse-btn");
  if (demoCursorReverseBtn) {
    demoCursorReverseBtn.addEventListener("click", function () {
      clearAutoForward();
      state.view = "input";
      state.kbdLayout = "minikey";
      state.popupOpen = false;
      state.imeDialogOpen = false;
      state.symbolMode = false;
      state.mode = "hiragana";
      state.committed = "";
      state.composing = ["か", "さ"];
      state.cursor = 1; // Cursor moved left to "か|さ"
      state.lastCycleRow = CYCLE_TABLES.hiragana["3"]; // Last key was さ行
      state.candIndex = -1;
      recomputeCandidates();
      // Immediately perform reverse toggle on "か" -> "こ"
      handleReverseToggle();
    });
  }

  var demoMenuLongBtn = document.getElementById("demo-menu-long-btn");
  if (demoMenuLongBtn) {
    demoMenuLongBtn.addEventListener("click", function () {
      handleLongPress("MENU");
    });
  }

  var demoZeroLongBtn = document.getElementById("demo-zero-long-btn");
  if (demoZeroLongBtn) {
    demoZeroLongBtn.addEventListener("click", function () {
      handleLongPress("0");
    });
  }

  var demoResetBtn = document.getElementById("demo-reset-btn");
  if (demoResetBtn) {
    demoResetBtn.addEventListener("click", function () {
      clearAutoForward();
      state.view = "input";
      state.kbdLayout = "minikey";
      state.mode = "hiragana";
      state.committed = "";
      state.composing = ["あ", "し"];
      state.cursor = 2;
      state.lastCycleRow = CYCLE_TABLES.hiragana["3"];
      state.symbolMode = false;
      state.candIndex = -1;
      state.popupOpen = false;
      state.imeDialogOpen = false;
      recomputeCandidates();
      setFeedback("リセット", "初期状態（「あし」入力中）に戻しました");
      renderAll();
    });
  }

  // Optional physical PC keyboard control when device shell is focused
  var deviceShell = document.getElementById("device-shell");
  if (deviceShell) {
    deviceShell.addEventListener("keydown", function (ev) {
      if (/^[0-9]$/.test(ev.key)) { ev.preventDefault(); handleShortPress(ev.key); }
      else if (ev.key === "*") { ev.preventDefault(); handleShortPress("STAR"); }
      else if (ev.key === "#") { ev.preventDefault(); handleShortPress("HASH"); }
      else if (ev.key === "Backspace") { ev.preventDefault(); handleShortPress("BACK"); }
      else if (ev.key === "ArrowUp") { ev.preventDefault(); handleDpad("UP"); }
      else if (ev.key === "ArrowDown") { ev.preventDefault(); handleDpad("DOWN"); }
      else if (ev.key === "ArrowLeft") { ev.preventDefault(); handleDpad("LEFT"); }
      else if (ev.key === "ArrowRight") { ev.preventDefault(); handleDpad("RIGHT"); }
      else if (ev.key === "Enter") { ev.preventDefault(); handleDpad("CENTER"); }
    });
  }

  // Initial render with realistic "あし" -> 足 / 脚 / 味 / 明日 / アジア state
  recomputeCandidates();
  renderAll();

  // =========================================================================
  // 5. Physical Keypad Reference Table Highlighter
  // =========================================================================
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

  // =========================================================================
  // 6. Auto-sync Latest GitHub Release (graceful static fallback)
  // =========================================================================
  if (window.fetch) {
    fetch("https://api.github.com/repos/prontplay/HyperWnn/releases?per_page=1")
      .then(function (res) { return res.ok ? res.json() : null; })
      .then(function (list) {
        if (!Array.isArray(list) || !list.length) return;
        var latest = list[0];
        if (!latest || !latest.tag_name || !latest.html_url) return;
        var tag = latest.tag_name;
        var url = latest.html_url;
        ["header-download-btn", "hero-download-btn", "release-download-btn"].forEach(function (id) {
          var el = document.getElementById(id);
          if (el) el.href = url;
        });
        var heroLabel = document.getElementById("hero-release-label");
        var releaseTag = document.getElementById("release-tag");
        var releaseKind = document.getElementById("release-kind");
        if (heroLabel) heroLabel.textContent = tag + " APK をダウンロード";
        if (releaseTag) releaseTag.textContent = tag;
        if (releaseKind) releaseKind.textContent = latest.prerelease ? "プレリリース" : "最新リリース";
      })
      .catch(function () {});
  }
})();
