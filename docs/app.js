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
  // 2. Authentic HyperWnn Cycle Tables, Romaji Converter, Symbol Catalog & Dict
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

  // Authentic Romaji-to-Hiragana table for QWERTY Japanese input
  var ROMAJI_TABLE = {
    "a": "あ", "i": "い", "u": "う", "e": "え", "o": "お",
    "ka": "か", "ki": "き", "ku": "く", "ke": "け", "ko": "こ",
    "sa": "さ", "si": "し", "shi": "し", "su": "す", "se": "せ", "so": "そ",
    "ta": "た", "ti": "ち", "chi": "ち", "tu": "つ", "tsu": "つ", "te": "て", "to": "と",
    "na": "な", "ni": "に", "nu": "ぬ", "ne": "ね", "no": "の",
    "ha": "は", "hi": "ひ", "hu": "ふ", "fu": "ふ", "he": "へ", "ho": "ほ",
    "ma": "ま", "mi": "み", "mu": "む", "me": "め", "mo": "も",
    "ya": "や", "yu": "ゆ", "yo": "よ",
    "ra": "ら", "ri": "り", "ru": "る", "re": "れ", "ro": "ろ",
    "wa": "わ", "wo": "を", "nn": "ん", "xn": "ん",
    "ga": "が", "gi": "ぎ", "gu": "ぐ", "ge": "げ", "go": "ご",
    "za": "ざ", "zi": "じ", "ji": "じ", "zu": "ず", "ze": "ぜ", "zo": "ぞ",
    "da": "だ", "di": "ぢ", "du": "づ", "de": "で", "do": "ど",
    "ba": "ば", "bi": "び", "bu": "ぶ", "be": "べ", "bo": "ぼ",
    "pa": "ぱ", "pi": "ぴ", "pu": "ぷ", "pe": "ぺ", "po": "ぽ",
    "kya": "きゃ", "kyu": "きゅ", "kyo": "きょ",
    "sya": "しゃ", "syu": "しゅ", "syo": "しょ", "sha": "しゃ", "shu": "しゅ", "sho": "しょ",
    "tya": "ちゃ", "tyu": "ちゅ", "tyo": "ちょ", "cha": "ちゃ", "chu": "ちゅ", "cho": "ちょ",
    "nya": "にゃ", "nyu": "にゅ", "nyo": "にょ",
    "hya": "ひゃ", "hyu": "ひゅ", "hyo": "ひょ",
    "mya": "みゃ", "myu": "みゅ", "myo": "みょ",
    "rya": "りゃ", "ryu": "りゅ", "ryo": "りょ",
    "gya": "ぎゃ", "gyu": "ぎゅ", "gyo": "ぎょ",
    "zya": "じゃ", "zyu": "じゅ", "zyo": "じょ", "ja": "じゃ", "ju": "じゅ", "jo": "じょ",
    "bya": "びゃ", "byu": "びゅ", "byo": "びょ",
    "pya": "ぴゃ", "pyu": "ぴゅ", "pyo": "ぴょ",
    "xa": "ぁ", "xi": "ぃ", "xu": "ぅ", "xe": "ぇ", "xo": "ぉ", "xtu": "っ", "xtsu": "っ", "ltu": "っ",
    "xya": "ゃ", "xyu": "ゅ", "xyo": "ょ",
    "-": "ー"
  };

  var MINI_DICT = {
    "あ": ["あ", "明日", "ありがとう", "亜", "阿", "愛", "青", "朝", "雨"],
    "あし": ["足", "脚", "味", "明日", "アジア", "あし", "アシ", "芦", "葦"],
    "あした": ["明日", "あした", "アシタ", "明日の天気"],
    "あい": ["愛", "会い", "合い", "AI", "あい", "相"],
    "ありがとう": ["ありがとう", "有難う", "ありがとうございます", "アリガトウ"],
    "か": ["か", "蚊", "可", "火", "花", "日", "課", "家", "果"],
    "かさ": ["傘", "かさ", "笠", "嵩", "カサ", "重"],
    "こさ": ["濃さ", "こさ", "小佐", "コサ"],
    "けさ": ["今朝", "けさ", "袈裟", "ケサ"],
    "くさ": ["草", "くさ", "臭", "クサ"],
    "きさ": ["木さ", "きさ", "気さ", "キサ"],
    "かな": ["かな", "仮名", "カナ", "叶", "奏"],
    "かんじ": ["漢字", "感じ", "幹事", "監事", "かんじ"],
    "き": ["木", "気", "来", "黄", "機", "期", "記"],
    "きょう": ["今日", "京", "強", "教", "きょう", "共", "協"],
    "こ": ["子", "小", "個", "弧", "こ", "古", "故"],
    "こん": ["今", "紺", "こん", "こんにちは", "今回", "今度"],
    "こんにちは": ["こんにちは", "今日は", "コンニチハ"],
    "さ": ["さ", "差", "左", "佐", "作"],
    "せってい": ["設定", "せってい", "セッテイ"],
    "た": ["た", "田", "他", "多", "太"],
    "てんき": ["天気", "転機", "転記", "てんき", "テンキ"],
    "てんきー": ["テンキー", "てんきー", "物理テンキー"],
    "でんわ": ["電話", "でんわ", "デンワ"],
    "な": ["な", "名", "菜", "無", "夏"],
    "に": ["に", "二", "荷", "似", "日"],
    "にほん": ["日本", "二本", "にほん", "ニホン"],
    "にほんご": ["日本語", "にほんご", "ニホンゴ"],
    "は": ["は", "葉", "歯", "派", "羽", "春"],
    "はいぱー": ["ハイパー", "HyperWnn", "はいぱー"],
    "へんかん": ["変換", "返還", "へんかん", "ヘンカン"],
    "ま": ["ま", "間", "真", "魔", "前"],
    "めーる": ["メール", "めーる", "mail"],
    "もじ": ["文字", "もじ", "文字種"],
    "や": ["や", "矢", "屋", "野", "山"],
    "ら": ["ら", "等", "羅", "来"],
    "わ": ["わ", "和", "輪", "話", "私"],
    "てすと": ["テスト", "てすと", "TEST", "test"]
  };

  // Authentic Symbol / Kaomoji / 8-Category Emoji Catalog (mirrors SymbolCatalog.java)
  var SYMBOL_FULL = [
    "、", "。", "？", "！", "・", "…",
    "ー", "〜", "：", "；", "＠", "＃",
    "「", "」", "『", "』", "（", "）",
    "【", "】", "♪", "★", "☆", "♥",
    "●", "○", "◎", "■", "□", "※",
    "→", "←", "↑", "↓", "⇒", "⇔",
    "〇", "×", "✔", "〒", "＋", "＝"
  ];

  var SYMBOL_HALF = [
    "!", "?", ".", ",", "@", "#",
    "$", "%", "&", "*", "(", ")",
    "-", "_", "+", "=", "/", "\\",
    ":", ";", "'", "\"", "<", ">",
    "[", "]", "{", "}", "|", "~",
    "^", "`", "¥", "€", "±", "×"
  ];

  var KAOMOJI_LIST = [
    "(^-^)", "(*^^*)", "(^_^)",
    "(^o^)", "(^▽^)", "(≧▽≦)",
    "＼(^o^)／", "(o^^o)", "(^_^;)",
    "(´・ω・｀)", "(・ω・)", "(-_-;)",
    "(>_<)", "(ToT)", "(T_T)",
    "m(_ _)m", "(人'∀')", "(*´ω`*)",
    "( ˘ω˘ )", "(ﾟ∀ﾟ)", "(・∀・)",
    "(*•̀ᴗ•́*)و", "(｡･ω･｡)", "(´▽`)ﾉ"
  ];

  var EMOJI_SUBCATS = [
    {
      title: "表情・人", icon: "😀",
      items: ["😀", "😄", "😁", "😂", "🤣", "😊", "😍", "🥰", "😎", "🥳", "😢", "😭", "🤔", "🤗", "😴", "👍", "👏", "🙏"]
    },
    {
      title: "動物・自然", icon: "🐶",
      items: ["🐶", "🐱", "🐰", "🦊", "🐻", "🐼", "🐧", "🦉", "🌸", "🌻", "🍀", "🍁", "☀️", "⛅", "☔", "❄️", "🌈", "✨"]
    },
    {
      title: "食べ物・飲み物", icon: "🍎",
      items: ["🍎", "🍓", "🍇", "🍞", "🍔", "🍕", "🍙", "🍜", "🍣", "🍱", "🍰", "🍩", "☕", "🍵", "🍺", "🍷", "🥤", "🍽️"]
    },
    {
      title: "旅行・場所", icon: "🚗",
      items: ["🚗", "🚕", "🚌", "🚃", "🚄", "✈️", "🚢", "🚲", "🏠", "🏢", "🏥", "🏫", "🗼", "🗻", "🏖️", "🏕️", "🗺️", "⛽"]
    },
    {
      title: "遊び", icon: "⚽",
      items: ["⚽", "⚾", "🏀", "🎾", "⛳", "🎳", "🎮", "🎲", "🎯", "🎵", "🎸", "🎹", "🎬", "🎨", "🎉", "🎊", "🎁", "🏆"]
    },
    {
      title: "物と道具", icon: "📱",
      items: ["📱", "💻", "⌨️", "📷", "🎧", "📺", "🔋", "💡", "🔑", "🔒", "📝", "📎", "📅", "⏰", "📧", "📦", "🔧", "🍄"]
    },
    {
      title: "記号", icon: "❤️",
      items: ["❤️", "🧡", "💛", "💚", "💙", "💜", "⭐", "🔥", "💯", "💢", "💤", "✅", "❌", "⚠️", "❓", "❗", "⭕", "🔔"]
    },
    {
      title: "旗", icon: "🇯🇵",
      items: ["🇯🇵", "🇺🇸", "🇬🇧", "🇫🇷", "🇩🇪", "🇮🇹", "🇰🇷", "🇨🇳", "🇹🇼", "🇨🇦", "🇦🇺", "🇧🇷", "🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈"]
    }
  ];

  var MODE_META = {
    hiragana:      { glyph: "あ", label: "ひらがな", trio: "kana",  pidx: 0, group: "kana",  halfSym: false },
    katakana:      { glyph: "カ", label: "全角カタカナ", trio: "kana", pidx: 1, group: "kana",  halfSym: false },
    half_alpha:    { glyph: "A",  label: "半角英字", trio: "alpha", pidx: 2, group: "alpha", halfSym: true },
    half_num:      { glyph: "1",  label: "半角数字", trio: "num",   pidx: 3, group: "num",   halfSym: true },
    half_katakana: { glyph: "ｶ",  label: "半角カタカナ", trio: "kana", pidx: 6, group: "kana",  halfSym: true },
    full_alpha:    { glyph: "Ａ", label: "全角英字", trio: "alpha", pidx: 7, group: "alpha", halfSym: false },
    full_num:      { glyph: "１", label: "全角数字", trio: "num",   pidx: 8, group: "num",   halfSym: false }
  };

  var SHORT_CYCLE_MODES = ["hiragana", "half_alpha", "half_num"];

  function toKatakana(str) {
    return str.replace(/[\u3041-\u3096]/g, function (ch) {
      return String.fromCharCode(ch.charCodeAt(0) + 0x60);
    });
  }

  function toHalfWidthKana(str) {
    var full = "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをんぁぃぅぇぉっゃゅょー";
    var half = "ｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾉﾊﾋﾌﾍﾎﾏﾐﾑﾒﾓﾔﾕﾖﾗﾘﾙﾚﾛﾜｦﾝｧｨｩｪｫｯｬｭｮｰ";
    var out = "";
    for (var i = 0; i < str.length; i++) {
      var idx = full.indexOf(str[i]);
      out += idx >= 0 ? half[idx] : str[i];
    }
    return out;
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
  var viewWizard = document.getElementById("lcd-view-wizard");
  var inputDisplay = document.getElementById("lcd-input-display");
  var statusStackEl = document.getElementById("lcd-status-stack");
  var statusModeEl = document.getElementById("lcd-status-mode");
  var candBarEl = document.getElementById("lcd-cand-bar");
  var candListEl = document.getElementById("lcd-cand-list");
  var candGridEl = document.getElementById("lcd-cand-grid");
  var candMoreBtn = document.getElementById("lcd-cand-more");
  var symPickerEl = document.getElementById("lcd-sym-picker");
  var symSubcatsEl = document.getElementById("lcd-sym-subcats");
  var symHistStripEl = document.getElementById("lcd-sym-hist-strip");
  var symHeadTitleEl = document.getElementById("lcd-sym-head-title");
  var symGridScrollEl = document.getElementById("lcd-sym-grid-scroll");
  var symGridBodyEl = document.getElementById("lcd-sym-grid-body");
  var symHistClearBtn = document.getElementById("sym-hist-clear");
  var symBtnCont = document.getElementById("sym-btn-cont");
  var symBtnClose = document.getElementById("sym-btn-close");
  var symBtnNext = document.getElementById("sym-btn-next");
  var clipOverlayEl = document.getElementById("lcd-mm-clip-overlay");
  var clipOverlayTitleEl = document.getElementById("lcd-mm-clip-title");
  var clipOverlayPinBtn = document.getElementById("lcd-mm-clip-pin");
  var clipOverlayDelBtn = document.getElementById("lcd-mm-clip-del");
  var minikeyEl = document.getElementById("lcd-minikey");
  var soft12El = document.getElementById("lcd-soft12");
  var qwertyEl = document.getElementById("lcd-qwerty");
  var popupBackdrop = document.getElementById("lcd-popup-backdrop");
  var popupButtons = document.querySelectorAll("#lcd-popup-grid .lcd-pkey");
  var settingsTitleEl = document.getElementById("lcd-settings-title");
  var settingsListEl = document.getElementById("lcd-settings-list");
  var settingsBackBtn = document.getElementById("lcd-settings-back");
  var wizBadgeEl = document.getElementById("lcd-wiz-badge");
  var wizProgressFillEl = document.getElementById("lcd-wiz-progress-fill");
  var wizBodyEl = document.getElementById("lcd-wiz-body");
  var wizPrevBtn = document.getElementById("lcd-wiz-prev");
  var wizNextBtn = document.getElementById("lcd-wiz-next");
  var wizSkipBtn = document.getElementById("lcd-wiz-skip");
  var imeDialog = document.getElementById("lcd-ime-dialog");
  var modeTrioSpans = document.querySelectorAll("#soft-mode-trio span");
  var statusTextEl = document.getElementById("sim-status-text");
  var lastKeyEl = document.getElementById("sim-last-key");
  var sceneButtons = document.querySelectorAll("[data-sim-scene]");
  var lcdThemeButtons = document.querySelectorAll("[data-lcd-theme-btn]");

  var state = {
    view: "input",           // "input" | "settings" | "wizard"
    kbdLayout: "minikey",    // "minikey" | "soft12" | "qwerty"
    mode: "hiragana",
    committed: "",
    composing: ["あ", "し"],
    romajiBuf: "",
    cursor: 2,
    toggling: false,
    lastCycleRow: null,
    candidates: [],
    candIndex: -1,
    candExpanded: false,
    // Symbol picker state (mirrors SymbolPickerView.java)
    symbolOpen: false,
    symbolCat: 0,            // 0: 記号, 1: 顔文字, 2: 絵文字
    emojiSubcat: 0,          // 0..7
    symbolContinuous: false,
    symbolFocusIdx: 0,
    symbolHistory: ["😊", "♪", "(^-^)", "✨"],
    symbolFlatItems: [],
    symbolSubcatStarts: [],
    // Mini-bar utility menu state (mirrors MiniBarMenuView.java)
    miniMenuOpen: false,
    miniMenuPage: "main",    // "main" | "clipboard" | "callup" | "contacts" | "calllog" | "templates"
    miniMenuIdx: 0,
    clipHistory: ["よろしくお願いします。", "https://prontplay.github.io/HyperWnn/", "090-1234-5678"],
    clipPinned: ["よろしくお願いします。"],
    clipOverlayOpen: false,
    clipOverlayTarget: null,
    clipOverlayIdx: 0,
    // Popup & Dialogs
    popupOpen: false,
    popupIndex: 0,
    imeDialogOpen: false,
    // Settings drill-down (2-layer + detail subpages)
    settingsSub: null,       // null | "detail" | "detail_input" | "detail_keys" | "detail_appearance" | "detail_dict" | "detail_advanced"
    settingsIndex: 0,
    // Shift hold & one-handed Shift lock (mirrors CustomHardKeyHook.java)
    shiftHeld: false,
    shiftLatched: false,
    shiftOtherKeyUsed: false,
    autoForwardTimer: null,
    // Setup Wizard config (mirrors SetupWizardConfig.java)
    wizStep: 2,              // 0..5 (start at Step 3 when opened from scene button, or 0 from Settings)
    wiz: {
      kanaStyle: "minikey",
      kanaLines: 5,
      kanaHardKey: true,
      kanaInputMode: "input_normal",
      alphaStyle: "minikey",
      alphaLines: 5,
      alphaHardKey: true,
      numStyle: "minikey",
      numHardKey: true,
      hooks: {
        backDel: true,
        backLongBack: true,
        menuMode: true,
        menuPopup: true,
        zeroSpace: true,
        callReverse: true,
        callShift: true,
        callShiftLatch: true
      }
    }
  };

  function isShiftActive() {
    return state.shiftHeld || state.shiftLatched;
  }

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
    var reading = state.composing.join("");
    if (!reading) {
      state.candidates = [];
      state.candIndex = -1;
      state.candExpanded = false;
      return;
    }
    var list = [];
    if (MINI_DICT[reading]) {
      list = MINI_DICT[reading].slice();
    } else {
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
    state.candidates = list.slice(0, 12);
    if (state.candIndex >= state.candidates.length) {
      state.candIndex = 0;
    }
  }

  function flushRomaji() {
    if (!state.romajiBuf) return;
    var out = state.romajiBuf === "n" ? "ん" : state.romajiBuf;
    state.romajiBuf = "";
    insertKanaString(out);
  }

  function commitText(textToCommit) {
    clearAutoForward();
    state.romajiBuf = "";
    state.committed += textToCommit;
    state.composing = [];
    state.cursor = 0;
    state.lastCycleRow = null;
    state.candidates = [];
    state.candIndex = -1;
    state.candExpanded = false;
  }

  function commitCurrentComposing() {
    flushRomaji();
    if (state.composing.length === 0) return false;
    var text = (state.candIndex >= 0 && state.candidates[state.candIndex])
      ? state.candidates[state.candIndex]
      : state.composing.join("");
    commitText(text);
    return true;
  }

  function escapeHtml(s) {
    return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  }

  function applyModeKeyboardFromWizard(modeKey) {
    var meta = MODE_META[modeKey] || MODE_META.hiragana;
    var style = state.wiz.kanaStyle;
    if (meta.group === "alpha") style = state.wiz.alphaStyle;
    else if (meta.group === "num") style = state.wiz.numStyle;
    if (style === "12key") state.kbdLayout = "soft12";
    else if (style === "qwerty") state.kbdLayout = "qwerty";
    else state.kbdLayout = "minikey";
  }

  // =========================================================================
  // 4. Symbol Picker Rendering & Navigation (mirrors SymbolPickerView.java)
  // =========================================================================
  function isHalfWidthSymbolMode() {
    var meta = MODE_META[state.mode] || MODE_META.hiragana;
    return !!meta.halfSym;
  }

  function getSymbolCols() {
    return state.symbolCat === 1 ? 3 : 6;
  }

  function openSymbolPicker(categoryIndex) {
    commitCurrentComposing();
    state.view = "input";
    state.popupOpen = false;
    state.imeDialogOpen = false;
    state.candExpanded = false;
    state.symbolOpen = true;
    state.symbolCat = (typeof categoryIndex === "number") ? categoryIndex : 0;
    state.symbolEmojiSubcat = 0;
    state.symbolFocusIdx = 0;
    var tabName = state.symbolCat === 0 ? (isHalfWidthSymbolMode() ? "記号(半角)" : "記号(全角)")
      : (state.symbolCat === 1 ? "顔文字" : "絵文字（8カテゴリ一括）");
    setFeedback("記号ピッカー", tabName + " を開きました（十字キー・[メニュー]タブ切替・[発話]絵文字分類切替）");
    renderAll();
    if (symGridScrollEl) symGridScrollEl.scrollTop = 0;
  }

  function closeSymbolPicker() {
    state.symbolOpen = false;
    renderAll();
  }

  function selectSymbolItem(sym) {
    state.committed += sym;
    // Update MRU history
    var idx = state.symbolHistory.indexOf(sym);
    if (idx !== -1) state.symbolHistory.splice(idx, 1);
    state.symbolHistory.unshift(sym);
    if (state.symbolHistory.length > 16) state.symbolHistory.pop();

    if (!state.symbolContinuous) {
      state.symbolOpen = false;
      setFeedback("記号入力", "「" + sym + "」を入力してピッカーを閉じました（履歴に保存）");
    } else {
      setFeedback("連続入力", "「" + sym + "」を入力しました（連続入力 ON）");
    }
    renderAll();
  }

  function scrollEmojiSubcatIntoView(subIdx) {
    if (!symGridBodyEl || !symGridScrollEl) return;
    if (subIdx === 0) {
      symGridScrollEl.scrollTop = 0;
      return;
    }
    var grid = symGridBodyEl.querySelector('[data-emoji-grid="' + subIdx + '"]');
    if (grid) {
      symGridScrollEl.scrollTop = Math.max(0, grid.offsetTop - 2);
    }
  }

  function renderSymbolPicker() {
    if (!symPickerEl) return;
    symPickerEl.classList.toggle("is-open", state.symbolOpen && state.view === "input");
    if (!state.symbolOpen || state.view !== "input") return;

    var half = isHalfWidthSymbolMode();
    var tab0 = document.getElementById("sym-tab-0");
    var tab1 = document.getElementById("sym-tab-1");
    var tab2 = document.getElementById("sym-tab-2");
    if (tab0) {
      tab0.textContent = half ? "記号(半角)" : "記号(全角)";
      tab0.classList.toggle("is-active", state.symbolCat === 0);
    }
    if (tab1) tab1.classList.toggle("is-active", state.symbolCat === 1);
    if (tab2) tab2.classList.toggle("is-active", state.symbolCat === 2);

    // Emoji 8-category jump strip
    if (symSubcatsEl) {
      symSubcatsEl.classList.toggle("is-visible", state.symbolCat === 2);
      if (state.symbolCat === 2) {
        symSubcatsEl.innerHTML = "";
        EMOJI_SUBCATS.forEach(function (sc, idx) {
          var chip = document.createElement("button");
          chip.type = "button";
          chip.className = "lcd-sym-subchip" + (idx === state.emojiSubcat ? " is-active" : "");
          chip.textContent = sc.icon + " " + sc.title;
          chip.addEventListener("click", function () {
            state.emojiSubcat = idx;
            state.symbolFocusIdx = state.symbolSubcatStarts[idx] || 0;
            setFeedback("絵文字分類", "「" + sc.title + "」へジャンプしました");
            renderSymbolPicker();
            scrollEmojiSubcatIntoView(idx);
          });
          symSubcatsEl.appendChild(chip);
        });
      }
    }

    // MRU history strip
    if (symHistClearBtn) {
      symHistClearBtn.disabled = state.symbolHistory.length === 0;
    }
    if (symHistStripEl) {
      symHistStripEl.innerHTML = "";
      if (state.symbolHistory.length === 0) {
        var empty = document.createElement("span");
        empty.className = "lcd-sym-hist-empty";
        empty.textContent = "入力した記号・顔文字・絵文字がここに表示されます";
        symHistStripEl.appendChild(empty);
      } else {
        state.symbolHistory.forEach(function (sym, hIdx) {
          var hb = document.createElement("button");
          hb.type = "button";
          hb.className = "lcd-sym-hist-item";
          hb.title = "タップ：入力 / 長押し・右クリック：履歴から削除";
          hb.textContent = sym;
          var hTimer = null;
          var hLong = false;
          hb.addEventListener("pointerdown", function () {
            hLong = false;
            hTimer = setTimeout(function () {
              hTimer = null;
              hLong = true;
              state.symbolHistory.splice(hIdx, 1);
              setFeedback("記号履歴", "「" + sym + "」を履歴から削除しました");
              renderSymbolPicker();
            }, 480);
          });
          ["pointerup", "pointerleave", "pointercancel"].forEach(function (evName) {
            hb.addEventListener(evName, function () {
              if (hTimer) { clearTimeout(hTimer); hTimer = null; }
            });
          });
          hb.addEventListener("contextmenu", function (ev) {
            ev.preventDefault();
            if (hTimer) { clearTimeout(hTimer); hTimer = null; }
            state.symbolHistory.splice(hIdx, 1);
            setFeedback("記号履歴", "「" + sym + "」を履歴から削除しました");
            renderSymbolPicker();
          });
          hb.addEventListener("click", function () {
            if (hLong) { hLong = false; return; }
            selectSymbolItem(sym);
          });
          symHistStripEl.appendChild(hb);
        });
      }
    }

    // Header label
    if (symHeadTitleEl) {
      if (state.symbolCat === 0) symHeadTitleEl.textContent = half ? "記号（半角）" : "記号（全角）";
      else if (state.symbolCat === 1) symHeadTitleEl.textContent = "顔文字";
      else symHeadTitleEl.textContent = "絵文字：" + EMOJI_SUBCATS[state.emojiSubcat].title;
    }

    // Grid items (all 8 emoji subcategories concatenated for seamless vertical scrolling!)
    state.symbolFlatItems = [];
    state.symbolSubcatStarts = [];
    if (symGridBodyEl) {
      symGridBodyEl.innerHTML = "";
      var cols = getSymbolCols();
      if (state.symbolCat === 0 || state.symbolCat === 1) {
        var src = state.symbolCat === 0 ? (half ? SYMBOL_HALF : SYMBOL_FULL) : KAOMOJI_LIST;
        var grid = document.createElement("div");
        grid.className = "lcd-sym-grid cols-" + cols;
        src.forEach(function (sym, idx) {
          state.symbolFlatItems.push(sym);
          var cell = document.createElement("button");
          cell.type = "button";
          cell.className = "lcd-sym-cell" + (idx === state.symbolFocusIdx ? " is-focused" : "");
          cell.setAttribute("data-sym-idx", String(idx));
          cell.textContent = sym;
          cell.addEventListener("click", function () {
            state.symbolFocusIdx = idx;
            selectSymbolItem(sym);
          });
          grid.appendChild(cell);
        });
        symGridBodyEl.appendChild(grid);
      } else {
        var runningIdx = 0;
        EMOJI_SUBCATS.forEach(function (sc, sIdx) {
          state.symbolSubcatStarts.push(runningIdx);
          if (sIdx > 0) {
            var secHead = document.createElement("div");
            secHead.className = "lcd-sym-sec-title";
            secHead.setAttribute("data-emoji-sec", String(sIdx));
            secHead.textContent = sc.icon + " " + sc.title;
            symGridBodyEl.appendChild(secHead);
          }

          var grid = document.createElement("div");
          grid.className = "lcd-sym-grid cols-6";
          grid.setAttribute("data-emoji-grid", String(sIdx));
          sc.items.forEach(function (em) {
            var myIdx = runningIdx++;
            state.symbolFlatItems.push(em);
            var cell = document.createElement("button");
            cell.type = "button";
            cell.className = "lcd-sym-cell" + (myIdx === state.symbolFocusIdx ? " is-focused" : "");
            cell.setAttribute("data-sym-idx", String(myIdx));
            cell.textContent = em;
            cell.addEventListener("click", function () {
              state.symbolFocusIdx = myIdx;
              state.emojiSubcat = sIdx;
              selectSymbolItem(em);
            });
            grid.appendChild(cell);
          });
          symGridBodyEl.appendChild(grid);
        });
      }
      if (state.symbolFocusIdx >= state.symbolFlatItems.length) {
        state.symbolFocusIdx = Math.max(0, state.symbolFlatItems.length - 1);
      }
    }

    // Footer buttons
    if (symBtnCont) {
      symBtnCont.textContent = state.symbolContinuous ? "連続入力: ON" : "連続入力: OFF";
      symBtnCont.classList.toggle("is-on", state.symbolContinuous);
    }
    if (symBtnNext) {
      var nextCat = (state.symbolCat + 1) % 3;
      symBtnNext.textContent = nextCat === 0 ? "→記号" : (nextCat === 1 ? "→顔文字" : "→絵文字");
    }
  }

  function updateEmojiSubcatFromFocusIdx() {
    if (state.symbolCat !== 2) return;
    for (var i = state.symbolSubcatStarts.length - 1; i >= 0; i--) {
      if (state.symbolFocusIdx >= state.symbolSubcatStarts[i]) {
        state.emojiSubcat = i;
        return;
      }
    }
  }

  function scrollFocusedSymbolIntoView() {
    if (!symGridBodyEl || !symGridScrollEl) return;
    var el = symGridBodyEl.querySelector('[data-sym-idx="' + state.symbolFocusIdx + '"]');
    if (el) {
      var top = el.offsetTop;
      var bottom = top + el.offsetHeight;
      if (top < symGridScrollEl.scrollTop) {
        symGridScrollEl.scrollTop = Math.max(0, top - 16);
      } else if (bottom > symGridScrollEl.scrollTop + symGridScrollEl.clientHeight) {
        symGridScrollEl.scrollTop = bottom - symGridScrollEl.clientHeight + 6;
      }
    }
  }

  // =========================================================================
  // 5. Authentic Settings Drill-Down & Setup Wizard inside LCD
  // =========================================================================
  function getSettingsItems() {
    if (!state.settingsSub) {
      return [
        { type: "status", title: "使用するキーボードを選択", sum: "✓ HyperWnn を選択中（タップして切替）", act: "ime_picker" },
        { title: "初期設定ウィザード", sum: "キーボード選択・候補行数・ハードキーを対話形式で再設定", act: "open_wizard_start" },
        { type: "cat", title: "よく使う入力・物理キー設定" },
        { title: "カスタムハードキー割り当て", sum: "全7項目（戻る・メニュー・0・発話逆トグル・Shiftロック）500ms", act: "open_wizard_step6" },
        { title: "トグル入力自動確定", sum: "ON（待機時間：1.0秒 / 0.3〜2.0秒）", act: "info:トグル入力の自動カーソル移動（1.0秒）が有効です" },
        { title: "予測変換・候補学習", sum: "Mozc OSS 由来システム辞書 / 学習 ON", act: "info:予測変換と候補学習が有効です" },
        { type: "cat", title: "外観・辞書" },
        { title: "テーマ（ライト／ダーク切替）", sum: "現在：" + (lcdEl && lcdEl.getAttribute("data-lcd-theme") === "dark" ? "ダーク" : "ライト") + "（タップで切替）", act: "toggle_lcd_theme" },
        { title: "日本語ユーザー辞書", sum: "単語の登録・編集・削除（オフライン保存）", act: "info:オフラインで端末内に保存されます" },
        { type: "cat", title: "詳細・その他" },
        { title: "詳細設定", sum: "入力・配列・外観・辞書・高度な設定（5カテゴリ）", act: "sub:detail" },
        { title: "HyperWnnについて", sum: "バージョン 1.0.0-beta.6・オープンソースライセンス", act: "info:HyperWnn v1.0.0-beta.6 / Apache 2.0 / Mozc BSD-3-Clause / IPAdic / ICOT 準拠" }
      ];
    }
    if (state.settingsSub === "detail") {
      return [
        { type: "cat", title: "詳細設定（2階層目）" },
        { title: "入力・変換の詳細", sum: "確定後予測・誤入力補正・全角スペース／英語予測統合", act: "sub:detail_input" },
        { title: "入力方式・配列・ハードキー", sum: "12キー・QWERTY・[Ctrl/Alt]+AXCV・ハードキー接続時設定", act: "sub:detail_keys" },
        { title: "外観・候補バー・フィードバック", sum: "候補バー（ハード／ソフト別）・キー高さスライダー・音／バイブ", act: "sub:detail_appearance" },
        { title: "辞書・記号・バックアップ", sum: "英語辞書・ユーザー記号・学習リセット・設定入出力", act: "sub:detail_dict" },
        { title: "高度な設定（互換・診断）", sum: "12キー初期配列・マッシュルーム待ち時間・キーコードテスト", act: "sub:detail_advanced" }
      ];
    }
    if (state.settingsSub === "detail_input") {
      return [
        { type: "cat", title: "かな漢字変換・英数字入力" },
        { title: "確定後予測変換 / 入力ミス補正", sum: "ON（濁点スコア補正含む）", act: "info:確定後予測変換・誤入力補正が有効です" },
        { title: "全角モードで全角スペース入力", sum: "12キー／QWERTY 統合スイッチ（ON）", act: "info:12キー・QWERTY 両キーを同期更新します" },
        { title: "英語予測変換", sum: "12キー／QWERTY 統合スイッチ（ON）", act: "info:両キーの英語予測変換を一括で切り替えます" }
      ];
    }
    if (state.settingsSub === "detail_keys") {
      return [
        { type: "cat", title: "配列・ハードキー" },
        { title: "入力方式・配列", sum: "トグル／ニコタッチ／ニコ２／ベル／２タッチ・フリック感度(1〜10)", act: "info:フリックOFF時は感度・ガイドを自動グレーアウト" },
        { title: "12キー / QWERTY 配列", sum: "Shift・ミニモード・[Ctrl/Alt]+AXCV 編集ショートカット", act: "info:トグル／ニコ２時は2タッチ専用項目を自動グレーアウト" },
        { title: "ハードキー接続時のみの設定", sum: "スライド式キーボード展開時専用設定＋自動ミニキー化", act: "info:ウィザード設定と開閉切替を両立" }
      ];
    }
    if (state.settingsSub === "detail_appearance") {
      return [
        { type: "cat", title: "候補バー・キー高さ" },
        { title: "候補バー表示（ハードウェアキー）", sum: "現在：" + state.wiz.kanaLines + "行（高さ・サイズ1〜10スライダー）", act: "toggle_cand_expand_demo" },
        { title: "候補バー表示（ソフトウェアキー）", sum: "現在：1行（最大2行・個別管理）", act: "info:ソフトキーボード表示時は最大2行・既定1行" },
        { title: "キーの高さ / 音・バイブ", sum: "縦横共通スライダー（1〜10）・打鍵音・振動", act: "info:縦横分岐を廃止しスライダーで直感的に調整" }
      ];
    }
    if (state.settingsSub === "detail_dict") {
      return [
        { type: "cat", title: "辞書・ユーザー記号・バックアップ" },
        { title: "英語ユーザー辞書 / 学習リセット", sum: "英単語登録・学習データ初期化", act: "info:オフラインで端末内に保存されます" },
        { title: "ユーザー記号の編集", sum: "書き出し／読み込み／初期化は編集画面右上メニューへ統合", act: "info:旧「[@!?]キー」を「ユーザー記号」表記へ統一" },
        { title: "設定の書き出し／読み込み", sum: "端末ストレージへバックアップ・復元", act: "info:全設定をファイルへ保存・復元できます" }
      ];
    }
    return [
      { type: "cat", title: "高度な設定（互換・診断）" },
      { title: "通常時の12キー初期配列 / スキップ", sum: "かな・英字・数字の初期配列、フリック操作設定", act: "info:詳細互換設定" },
      { title: "キーコードテスト", sum: "物理キーのキーコード・スキャンコード・メタ状態を診断", act: "info:物理キーのイベントをリアルタイム確認できます" }
    ];
  }

  function renderSettingsView() {
    if (!settingsListEl) return;
    var titleMap = {
      detail: "詳細設定",
      detail_input: "入力・変換の詳細",
      detail_keys: "入力方式・配列・ハードキー",
      detail_appearance: "外観・候補バー・フィードバック",
      detail_dict: "辞書・記号・バックアップ",
      detail_advanced: "高度な設定（互換・診断）"
    };
    if (settingsTitleEl) {
      settingsTitleEl.textContent = state.settingsSub ? (titleMap[state.settingsSub] || "詳細設定") : "HyperWnn";
    }
    var rawItems = getSettingsItems();
    var selectable = rawItems.filter(function (it) { return it.type !== "cat"; });
    if (state.settingsIndex >= selectable.length) state.settingsIndex = 0;
    settingsListEl.innerHTML = "";
    var focusCursor = 0;
    rawItems.forEach(function (it) {
      if (it.type === "cat") {
        var cat = document.createElement("div");
        cat.className = "lcd-pref-cat";
        cat.textContent = it.title;
        settingsListEl.appendChild(cat);
        return;
      }
      var idx = focusCursor++;
      var btn = document.createElement("button");
      btn.type = "button";
      btn.className = "lcd-pref-row"
        + (it.type === "status" ? " is-status-card" : " is-card")
        + (idx === state.settingsIndex ? " is-focused" : "");
      btn.innerHTML = '<div class="lcd-pref-title">' + escapeHtml(it.title) + '</div>'
        + '<div class="lcd-pref-sum">' + escapeHtml(it.sum) + "</div>";
      btn.addEventListener("click", function () {
        state.settingsIndex = idx;
        executeSettingsAction(it.act);
      });
      settingsListEl.appendChild(btn);
    });
  }

  function executeSettingsAction(act) {
    if (act === "ime_picker") {
      state.imeDialogOpen = true;
      setFeedback("設定", "OS の「入力方法の選択」ダイアログを表示しました");
    } else if (act.indexOf("sub:") === 0) {
      state.settingsSub = act.slice(4);
      state.settingsIndex = 0;
      setFeedback("設定", "カテゴリを開きました（戻るでトップへ）");
    } else if (act === "toggle_lcd_theme") {
      var next = lcdEl.getAttribute("data-lcd-theme") === "dark" ? "light" : "dark";
      setLcdTheme(next);
      setFeedback("外観・テーマ", "端末画面を" + (next === "dark" ? "ダーク" : "ライト") + "モードに切り替えました");
    } else if (act === "open_wizard_start") {
      openWizard(0);
      return;
    } else if (act === "open_wizard_step6") {
      openWizard(5);
      return;
    } else if (act === "toggle_cand_expand_demo") {
      state.view = "input";
      state.kbdLayout = "minikey";
      state.symbolOpen = false;
      if (state.composing.length === 0) {
        state.composing = ["あ", "し"];
        state.cursor = 2;
        recomputeCandidates();
      }
      state.candExpanded = true;
      state.candIndex = 0;
      setFeedback("候補バー", "ハードウェアキー用の複数行グリッド展開を表示しました");
    } else if (act.indexOf("info:") === 0) {
      setFeedback("設定項目", act.slice(5));
    }
    renderAll();
  }

  function wizShouldShowStep6() {
    var w = state.wiz;
    return (w.kanaStyle === "minikey" && w.kanaHardKey)
      || (w.alphaStyle === "minikey" && w.alphaHardKey)
      || (w.numStyle === "minikey" && w.numHardKey);
  }

  function openWizard(startStep) {
    state.view = "wizard";
    state.popupOpen = false;
    state.imeDialogOpen = false;
    state.symbolOpen = false;
    state.wizStep = typeof startStep === "number" ? startStep : 2;
    if (state.wizStep === 5 && !wizShouldShowStep6()) {
      state.wiz.kanaStyle = "minikey";
      state.wiz.kanaHardKey = true;
    }
    setFeedback("初期設定ウィザード", "実機準拠の初期設定ウィザードを表示しました（完了すると選択内容が反映されます）");
    renderAll();
  }

  function makeMiniPreviewHtml(style, group) {
    if (style === "qwerty") {
      return '<div class="lcd-wiz-mini-preview">'
        + '<div class="lcd-wiz-mp-row">' + "QWERTYUIOP".split("").map(function (c) { return '<span class="lcd-wiz-mp-key">' + c + "</span>"; }).join("") + "</div>"
        + '<div class="lcd-wiz-mp-row">' + "ASDFGHJKL".split("").map(function (c) { return '<span class="lcd-wiz-mp-key">' + c + "</span>"; }).join("") + "</div>"
        + '<div class="lcd-wiz-mp-row"><span class="lcd-wiz-mp-key">あA1</span><span class="lcd-wiz-mp-key is-wide">スペース</span><span class="lcd-wiz-mp-key is-accent">↵</span></div>'
        + "</div>";
    }
    if (style === "12key") {
      var r1 = group === "alpha" ? ["←", "ABC", "DEF", "⌫"] : (group === "num" ? ["1", "2", "3", "⌫"] : ["あ", "か", "さ", "⌫"]);
      var r2 = group === "alpha" ? ["GHI", "JKL", "MNO", "→"] : (group === "num" ? ["4", "5", "6", "空白"] : ["た", "な", "は", "→"]);
      var r3 = group === "alpha" ? ["PQRS", "TUV", "WXYZ", "↵"] : (group === "num" ? ["7", "8", "9", "↵"] : ["ま", "や", "ら", "↵"]);
      return '<div class="lcd-wiz-mini-preview">'
        + '<div class="lcd-wiz-mp-row">' + r1.map(function (c) { return '<span class="lcd-wiz-mp-key">' + c + "</span>"; }).join("") + "</div>"
        + '<div class="lcd-wiz-mp-row">' + r2.map(function (c) { return '<span class="lcd-wiz-mp-key">' + c + "</span>"; }).join("") + "</div>"
        + '<div class="lcd-wiz-mp-row">' + r3.map(function (c, i) { return '<span class="lcd-wiz-mp-key' + (i === 3 ? " is-accent" : "") + '">' + c + "</span>"; }).join("") + "</div>"
        + "</div>";
    }
    return '<div class="lcd-wiz-mini-preview">'
      + '<div class="lcd-wiz-mp-row"><span class="lcd-wiz-mp-key">≡ メニュー</span><span class="lcd-wiz-mp-key is-accent">あ A 1</span><span class="lcd-wiz-mp-key">記号・☺</span></div>'
      + "</div>";
  }

  function renderWizardView() {
    if (!wizBodyEl || state.view !== "wizard") return;
    var total = wizShouldShowStep6() ? 6 : 5;
    var step = Math.min(state.wizStep, total - 1);
    state.wizStep = step;

    if (wizBadgeEl) wizBadgeEl.textContent = "ステップ " + (step + 1) + " / " + total;
    if (wizProgressFillEl) wizProgressFillEl.style.width = Math.round(((step + 1) / total) * 100) + "%";
    if (wizPrevBtn) wizPrevBtn.disabled = (step === 0);
    if (wizNextBtn) {
      var isLast = (step === total - 1);
      wizNextBtn.textContent = isLast ? "設定を完了する" : "次へ";
    }

    wizBodyEl.innerHTML = "";
    var w = state.wiz;

    if (step === 0) {
      wizBodyEl.innerHTML = '<div class="lcd-wiz-title">1. キーボードの有効化</div>'
        + '<div class="lcd-wiz-sub">OSのキーボード設定で HyperWnn を有効にします。</div>'
        + '<div class="lcd-wiz-card is-selected"><div class="lcd-wiz-card-head"><span>✓ 有効化済み</span></div>'
        + '<div class="lcd-wiz-card-desc">HyperWnn は有効になっています。「次へ」でキーボードの選択に進みます。</div></div>';
      return;
    }
    if (step === 1) {
      wizBodyEl.innerHTML = '<div class="lcd-wiz-title">2. 使用するキーボードの選択</div>'
        + '<div class="lcd-wiz-sub">入力方法の選択ピッカーから HyperWnn を選択します。</div>'
        + '<div class="lcd-wiz-card is-selected"><div class="lcd-wiz-card-head"><span>✓ HyperWnn を選択中</span></div>'
        + '<div class="lcd-wiz-card-desc">次のステップから、日本語・英字・数字ごとのキーボードをサンプルから選べます。</div></div>';
      return;
    }

    if (step === 2 || step === 3 || step === 4) {
      var group = step === 2 ? "kana" : (step === 3 ? "alpha" : "num");
      var gTitle = step === 2 ? "3. 日本語入力時のキーボード" : (step === 3 ? "4. 英字入力時のキーボード" : "5. 数字入力時のキーボード");
      var curStyle = group === "kana" ? w.kanaStyle : (group === "alpha" ? w.alphaStyle : w.numStyle);
      var curLines = group === "kana" ? w.kanaLines : w.alphaLines;
      var curHk = group === "kana" ? w.kanaHardKey : (group === "alpha" ? w.alphaHardKey : w.numHardKey);

      var head = document.createElement("div");
      head.innerHTML = '<div class="lcd-wiz-title">' + gTitle + '</div><div class="lcd-wiz-sub">横にスクロール、または上のタブから選択してください。</div>';
      wizBodyEl.appendChild(head);

      var styleOpts = [
        { id: "qwerty", shortLabel: "QWERTY", label: "ソフトウェアQWERTY", desc: "モダンな10列キーボード" },
        { id: "12key",  shortLabel: "10キー",  label: "ソフトウェア10キー", desc: "フリック・トグル対応10キー" },
        { id: "minikey", shortLabel: "ミニキー", label: "ミニキー（物理テンキー向け）", desc: "1行ミニバー＋物理テンキー最適化" }
      ];

      var qTabs = document.createElement("div");
      qTabs.className = "lcd-wiz-pills";
      styleOpts.forEach(function (opt) {
        var tb = document.createElement("button");
        tb.type = "button";
        tb.className = "lcd-wiz-pill" + (curStyle === opt.id ? " is-active" : "");
        tb.textContent = opt.shortLabel;
        tb.addEventListener("click", function () {
          var defLines = opt.id === "minikey" ? 5 : 1;
          if (group === "kana") { w.kanaStyle = opt.id; w.kanaLines = defLines; }
          else if (group === "alpha") { w.alphaStyle = opt.id; w.alphaLines = defLines; }
          else { w.numStyle = opt.id; }
          renderWizardView();
        });
        qTabs.appendChild(tb);
      });
      wizBodyEl.appendChild(qTabs);

      var carousel = document.createElement("div");
      carousel.className = "lcd-wiz-carousel";
      var activeCardEl = null;
      styleOpts.forEach(function (opt) {
        var card = document.createElement("button");
        card.type = "button";
        card.className = "lcd-wiz-card" + (curStyle === opt.id ? " is-selected" : "");
        card.innerHTML = '<div class="lcd-wiz-card-head"><span>' + opt.label + '</span>'
          + (curStyle === opt.id ? '<span class="lcd-wiz-check">✓</span>' : "") + "</div>"
          + '<div class="lcd-wiz-card-desc">' + opt.desc + "</div>"
          + makeMiniPreviewHtml(opt.id, group);
        card.addEventListener("click", function () {
          var defLines = opt.id === "minikey" ? 5 : 1;
          if (group === "kana") { w.kanaStyle = opt.id; w.kanaLines = defLines; }
          else if (group === "alpha") { w.alphaStyle = opt.id; w.alphaLines = defLines; }
          else { w.numStyle = opt.id; }
          renderWizardView();
        });
        if (curStyle === opt.id) activeCardEl = card;
        carousel.appendChild(card);
      });
      wizBodyEl.appendChild(carousel);
      if (activeCardEl) {
        setTimeout(function () {
          carousel.scrollLeft = Math.max(0, activeCardEl.offsetLeft - (carousel.clientWidth - activeCardEl.clientWidth) / 2);
        }, 0);
      }

      // Candidate lines selector (Steps 3 & 4)
      if (step === 2 || step === 3) {
        var maxL = curStyle === "minikey" ? 5 : 2;
        var lCard = document.createElement("div");
        lCard.className = "lcd-wiz-card";
        lCard.innerHTML = '<div class="lcd-wiz-card-head"><span>変換候補の行数（既定 ' + (curStyle === "minikey" ? "5行" : "1行") + "）</span></div>";
        var pills = document.createElement("div");
        pills.className = "lcd-wiz-pills";
        for (var n = 1; n <= maxL; n++) {
          (function (num) {
            var p = document.createElement("button");
            p.type = "button";
            p.className = "lcd-wiz-pill" + (curLines === num ? " is-active" : "");
            p.textContent = num + "行";
            p.addEventListener("click", function () {
              if (group === "kana") w.kanaLines = num;
              else w.alphaLines = num;
              renderWizardView();
            });
            pills.appendChild(p);
          })(n);
        }
        lCard.appendChild(pills);
        wizBodyEl.appendChild(lCard);
      }

      // Step 3 Mini-key Japanese Input Mode dropdown
      if (step === 2 && curStyle === "minikey") {
        var mCard = document.createElement("div");
        mCard.className = "lcd-wiz-card";
        mCard.innerHTML = '<div class="lcd-wiz-card-head"><span>入力方式（ミニキー）</span></div>';
        var sel = document.createElement("select");
        sel.className = "lcd-wiz-select";
        [
          { v: "input_normal", l: "トグル入力（初期設定）" },
          { v: "input_nico",   l: "ニコタッチ入力" },
          { v: "input_nico2",  l: "ニコ２入力" },
          { v: "input_bell",   l: "ベル入力" },
          { v: "input_2touch", l: "２タッチ入力" }
        ].forEach(function (m) {
          var o = document.createElement("option");
          o.value = m.v;
          o.textContent = m.l;
          if (w.kanaInputMode === m.v) o.selected = true;
          sel.appendChild(o);
        });
        sel.addEventListener("change", function () {
          w.kanaInputMode = sel.value;
        });
        mCard.appendChild(sel);
        wizBodyEl.appendChild(mCard);
      }

      // Mini-key Custom Hard-Key checkbox
      if (curStyle === "minikey") {
        var hkCard = document.createElement("label");
        hkCard.className = "lcd-wiz-card";
        var chkRow = document.createElement("div");
        chkRow.className = "lcd-wiz-chk-row";
        var cb = document.createElement("input");
        cb.type = "checkbox";
        cb.checked = curHk;
        cb.addEventListener("change", function () {
          if (group === "kana") w.kanaHardKey = cb.checked;
          else if (group === "alpha") w.alphaHardKey = cb.checked;
          else w.numHardKey = cb.checked;
          renderWizardView();
        });
        chkRow.appendChild(cb);
        var span = document.createElement("span");
        span.textContent = "カスタムハードキー割り当てを有効化";
        chkRow.appendChild(span);
        hkCard.appendChild(chkRow);
        var desc = document.createElement("div");
        desc.className = "lcd-wiz-card-desc";
        desc.textContent = "ON時はステップ5のあとに1回だけ個別設定画面を表示します。";
        hkCard.appendChild(desc);
        wizBodyEl.appendChild(hkCard);
      }
      return;
    }

    // Step 6: Custom Hard-Key Assignment (shown at most once)
    var s6Head = document.createElement("div");
    s6Head.innerHTML = '<div class="lcd-wiz-title">6. カスタムハードキー割り当て</div>'
      + '<div class="lcd-wiz-sub">物理キーの個別ON/OFFを確認して完了します（最大1回表示）。</div>';
    wizBodyEl.appendChild(s6Head);

    var s6Card = document.createElement("div");
    s6Card.className = "lcd-wiz-card";
    [
      { k: "backDel",        l: "戻る｜短押し：1文字削除" },
      { k: "backLongBack",   l: "戻る｜長押し：通常の「戻る」" },
      { k: "menuMode",       l: "メニュー｜短押し：文字種切替" },
      { k: "menuPopup",      l: "メニュー｜長押し：簡易メニュー" },
      { k: "callReverse",    l: "発話｜短押し：逆トグル" },
      { k: "callShift",      l: "発話｜長押し：Shift" },
      { k: "callShiftLatch", l: "発話｜Shift 長押しロック" },
      { k: "zeroSpace",      l: "0キー｜長押し：スペース" }
    ].forEach(function (item) {
      var row = document.createElement("label");
      row.className = "lcd-wiz-switch-row";
      var txt = document.createElement("span");
      txt.textContent = item.l;
      var cb = document.createElement("input");
      cb.type = "checkbox";
      cb.checked = !!w.hooks[item.k];
      cb.addEventListener("change", function () {
        w.hooks[item.k] = cb.checked;
      });
      row.appendChild(txt);
      row.appendChild(cb);
      s6Card.appendChild(row);
    });
    wizBodyEl.appendChild(s6Card);
  }

  function finishWizard() {
    state.view = "input";
    applyModeKeyboardFromWizard(state.mode);
    state.candExpanded = (state.kbdLayout === "minikey" && state.wiz.kanaLines >= 3 && state.candidates.length > 0);
    setFeedback("初期設定完了", "選択したキーボード構成（" + state.wiz.kanaStyle + " / 候補" + state.wiz.kanaLines + "行）をシミュレーターへ反映しました");
    renderAll();
  }

  // =========================================================================
  // 6. Main Render Function
  // =========================================================================
  function syncSceneButtons() {
    var activeScene = "minikey";
    if (state.view === "wizard") activeScene = "wizard";
    else if (state.view === "settings") activeScene = "settings";
    else if (state.popupOpen) activeScene = "popup";
    else if (state.miniMenuOpen) activeScene = (state.miniMenuPage === "contacts") ? "contacts" : "minimenu";
    else if (state.symbolOpen) activeScene = "symbol";
    else if (state.kbdLayout === "qwerty") activeScene = "qwerty";
    else if (state.kbdLayout === "soft12") activeScene = "soft12";

    sceneButtons.forEach(function (btn) {
      btn.classList.toggle("is-active", btn.getAttribute("data-sim-scene") === activeScene);
    });
  }

  function updateSoft12Labels() {
    if (!soft12El) return;
    var map;
    if (state.mode === "half_alpha" || state.mode === "full_alpha") {
      map = { "1": ".@-", "2": "ABC", "3": "DEF", "4": "GHI", "5": "JKL", "6": "MNO", "7": "PQRS", "8": "TUV", "9": "WXYZ", "0": "-", "STAR": "a/A", "HASH": ",.?!" };
    } else if (state.mode === "half_num" || state.mode === "full_num") {
      map = { "1": "1", "2": "2", "3": "3", "4": "4", "5": "5", "6": "6", "7": "7", "8": "8", "9": "9", "0": "0", "STAR": "*", "HASH": "#" };
    } else if (state.mode === "katakana" || state.mode === "half_katakana") {
      map = { "1": "ア", "2": "カ", "3": "サ", "4": "タ", "5": "ナ", "6": "ハ", "7": "マ", "8": "ヤ", "9": "ラ", "0": "ワ", "STAR": "゛゜小", "HASH": "、。?!" };
    } else {
      map = { "1": "あ", "2": "か", "3": "さ", "4": "た", "5": "な", "6": "は", "7": "ま", "8": "や", "9": "ら", "0": "わ", "STAR": "゛゜小", "HASH": "、。?!" };
    }
    soft12El.querySelectorAll("[data-s12hw]").forEach(function (b) {
      var k = b.getAttribute("data-s12hw");
      if (map[k]) b.textContent = map[k];
    });
    var hasComp = state.composing.length > 0 || state.romajiBuf.length > 0;
    var s12Space = document.getElementById("s12-space-key");
    var s12Enter = document.getElementById("s12-enter-key");
    if (s12Space) s12Space.textContent = hasComp ? "変換" : "空白";
    if (s12Enter) s12Enter.textContent = hasComp ? "確定" : "↵";
  }

  function renderAll() {
    var meta = MODE_META[state.mode] || MODE_META.hiragana;
    if (statusModeEl) statusModeEl.textContent = meta.glyph;
    if (statusStackEl) statusStackEl.classList.toggle("is-shift", isShiftActive());

    modeTrioSpans.forEach(function (sp) {
      sp.classList.toggle("is-active", sp.getAttribute("data-trio") === meta.trio);
    });

    if (viewInput) viewInput.classList.toggle("is-active", state.view === "input");
    if (viewSettings) viewSettings.classList.toggle("is-active", state.view === "settings");
    if (viewWizard) viewWizard.classList.toggle("is-active", state.view === "wizard");

    var hideKbdForOverlay = (state.symbolOpen || state.miniMenuOpen) && state.view === "input";
    if (minikeyEl) minikeyEl.classList.toggle("is-hidden", hideKbdForOverlay || state.kbdLayout !== "minikey");
    if (soft12El) soft12El.classList.toggle("is-visible", !hideKbdForOverlay && state.kbdLayout === "soft12");
    if (qwertyEl) qwertyEl.classList.toggle("is-visible", !hideKbdForOverlay && state.kbdLayout === "qwerty");
    renderMiniMenu();
    if (popupBackdrop) popupBackdrop.classList.toggle("is-open", state.popupOpen);
    if (imeDialog) imeDialog.classList.toggle("is-open", state.imeDialogOpen);

    updateSoft12Labels();

    // Dynamic QWERTY space / enter labels matching HyperWnn app behavior
    var qSpaceBtn = document.getElementById("qwerty-space-key");
    var qEnterBtn = document.getElementById("qwerty-enter-key");
    var hasComposing = state.composing.length > 0 || state.romajiBuf.length > 0;
    if (qSpaceBtn) qSpaceBtn.textContent = hasComposing ? "変換" : "スペース";
    if (qEnterBtn) qEnterBtn.textContent = hasComposing ? "確定" : "↵";

    // Input text display
    if (inputDisplay) {
      if (!state.committed && state.composing.length === 0 && !state.romajiBuf) {
        inputDisplay.innerHTML = '<span class="lcd-placeholder">テンキーやソフトキーで入力…</span>';
      } else {
        var html = escapeHtml(state.committed);
        if (state.composing.length > 0 || state.romajiBuf) {
          html += '<span class="lcd-composing">';
          for (var i = 0; i < state.composing.length; i++) {
            if (i === state.cursor) {
              if (state.romajiBuf) html += escapeHtml(state.romajiBuf);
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
            if (state.romajiBuf) html += escapeHtml(state.romajiBuf);
            html += '<span class="lcd-caret"></span>';
          }
          html += "</span>";
        } else {
          html += '<span class="lcd-caret"></span>';
        }
        inputDisplay.innerHTML = html;
      }
    }

    // Candidate bar (horizontal scroll vs expanded vertical grid)
    if (candBarEl && candListEl && candGridEl) {
      var showCands = state.candidates.length > 0 && state.view === "input" && !state.symbolOpen;
      candBarEl.classList.toggle("is-visible", showCands);
      candBarEl.classList.toggle("is-expanded", showCands && state.candExpanded);
      if (candMoreBtn) {
        candMoreBtn.textContent = state.candExpanded ? "∨" : "∧";
      }
      if (showCands) {
        candListEl.innerHTML = "";
        candGridEl.innerHTML = "";
        state.candidates.forEach(function (word, idx) {
          var makeBtn = function () {
            var btn = document.createElement("button");
            btn.type = "button";
            btn.className = "lcd-cand-item" + (idx === state.candIndex ? " is-selected" : "");
            btn.textContent = word;
            btn.addEventListener("click", function () {
              commitText(word);
              setFeedback("候補選択", "「" + word + "」を確定しました");
              renderAll();
            });
            return btn;
          };
          candListEl.appendChild(makeBtn());
          candGridEl.appendChild(makeBtn());
        });
      }
    }

    renderSymbolPicker();

    if (state.view === "settings") {
      renderSettingsView();
    } else if (state.view === "wizard") {
      renderWizardView();
    }

    // Popup focus
    popupButtons.forEach(function (btn, idx) {
      btn.classList.toggle("is-focused", idx === state.popupIndex);
    });

    syncSceneButtons();
  }

  // =========================================================================
  // 7. Key Execution Logic (Faithful to HyperWnnJAJP + CustomHardKeyHook)
  // =========================================================================
  function setMode(newMode) {
    if (state.composing.length > 0 || state.romajiBuf) {
      commitCurrentComposing();
    }
    state.mode = newMode;
    state.lastCycleRow = null;
    var meta = MODE_META[newMode];
    if (meta) {
      state.popupIndex = meta.pidx;
    }
  }

  function insertKanaString(str) {
    var out = str;
    if (state.mode === "katakana") out = toKatakana(str);
    else if (state.mode === "half_katakana") out = toHalfWidthKana(str);
    for (var i = 0; i < out.length; i++) {
      state.composing.splice(state.cursor, 0, out[i]);
      state.cursor += 1;
    }
    state.candIndex = -1;
    recomputeCandidates();
  }

  function handleQwertyChar(ch) {
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen || state.symbolOpen) return;
    clearAutoForward();

    // Number modes
    if (state.mode === "half_num" || state.mode === "full_num") {
      if (/^[0-9]$/.test(ch)) {
        var d = state.mode === "full_num" ? String.fromCharCode(ch.charCodeAt(0) + 0xFEE0) : ch;
        commitText(d);
        setFeedback("QWERTY", "数字入力「" + d + "」");
        renderAll();
      }
      return;
    }

    // Alphabet modes
    if (state.mode === "half_alpha" || state.mode === "full_alpha") {
      var out = ch;
      if (isShiftActive() && /^[a-z]$/.test(out)) out = out.toUpperCase();
      if (state.mode === "full_alpha" && /^[a-zA-Z0-9-]$/.test(out)) {
        out = String.fromCharCode(out.charCodeAt(0) + 0xFEE0);
      }
      state.composing.splice(state.cursor, 0, out);
      state.cursor += 1;
      state.candIndex = -1;
      recomputeCandidates();
      setFeedback("QWERTY", "英字入力 → 「" + out + "」");
      renderAll();
      return;
    }

    // Japanese modes: Romaji -> Kana real-time conversion
    if (/^[0-9、。]$/.test(ch)) {
      flushRomaji();
      insertKanaString(ch);
      setFeedback("QWERTY", "「" + ch + "」を入力しました");
      renderAll();
      return;
    }

    var lower = ch.toLowerCase();
    var buf = state.romajiBuf + lower;

    // Direct match (e.g., a, ka, shi, tsu, kya, nn, -)
    if (ROMAJI_TABLE[buf]) {
      state.romajiBuf = "";
      insertKanaString(ROMAJI_TABLE[buf]);
      setFeedback("QWERTY ローマ字", buf + " → 「" + ROMAJI_TABLE[buf] + "」");
      renderAll();
      return;
    }

    // Sokuon (double consonant like kk, tt, ss, pp except n)
    if (buf.length === 2 && buf[0] === buf[1] && "bcdfghjklmpqrstvwxyz".indexOf(buf[0]) !== -1) {
      state.romajiBuf = buf[1];
      insertKanaString("っ");
      setFeedback("QWERTY ローマ字", "促音「っ」＋ " + state.romajiBuf);
      renderAll();
      return;
    }

    // 'n' followed by consonant (not y, n, vowel) -> 'ん' + consonant
    if (buf.length === 2 && buf[0] === "n" && "aiueony".indexOf(buf[1]) === -1) {
      insertKanaString("ん");
      state.romajiBuf = buf[1];
      if (ROMAJI_TABLE[state.romajiBuf]) {
        var r2 = ROMAJI_TABLE[state.romajiBuf];
        state.romajiBuf = "";
        insertKanaString(r2);
      }
      setFeedback("QWERTY ローマ字", "「ん」＋ " + state.romajiBuf);
      renderAll();
      return;
    }

    // Check if buf is a valid prefix of any romaji entry
    var isPrefix = false;
    for (var rk in ROMAJI_TABLE) {
      if (Object.prototype.hasOwnProperty.call(ROMAJI_TABLE, rk) && rk.indexOf(buf) === 0) {
        isPrefix = true;
        break;
      }
    }
    if (isPrefix) {
      state.romajiBuf = buf;
      setFeedback("QWERTY ローマ字", "入力中：" + buf);
    } else if (ROMAJI_TABLE[lower]) {
      state.romajiBuf = "";
      insertKanaString(ROMAJI_TABLE[lower]);
      setFeedback("QWERTY ローマ字", lower + " → 「" + ROMAJI_TABLE[lower] + "」");
    } else {
      state.romajiBuf = lower;
      setFeedback("QWERTY ローマ字", "入力中：" + lower);
    }
    renderAll();
  }

  function handleNumericKey(keyId) {
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen || state.symbolOpen) return;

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
      if (isShiftActive() && /^[a-z]$/.test(ch)) {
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

    // Symbol Picker open: [発話] short press cycles Emoji 8 subcategories ONLY on Emoji tab
    if (state.symbolOpen) {
      if (state.symbolCat !== 2) {
        return;
      }
      state.emojiSubcat = (state.emojiSubcat + 1) % EMOJI_SUBCATS.length;
      renderSymbolPicker();
      state.symbolFocusIdx = state.symbolSubcatStarts[state.emojiSubcat] || 0;
      renderSymbolPicker();
      scrollEmojiSubcatIntoView(state.emojiSubcat);
      setFeedback("[逆トグル] 分類切替", "絵文字カテゴリ → 「" + EMOJI_SUBCATS[state.emojiSubcat].title + "」");
      return;
    }

    if (state.candidates.length > 0 && state.candIndex >= 0) {
      state.candIndex = (state.candIndex - 1 + state.candidates.length) % state.candidates.length;
      setFeedback("[発話] 短押し", "前の候補を選択 → 「" + state.candidates[state.candIndex] + "」");
      renderAll();
      return;
    }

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
    if (state.view !== "input" || state.popupOpen || state.imeDialogOpen || state.symbolOpen) return;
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
      var order = ["minikey", "soft12", "qwerty"];
      state.kbdLayout = order[(order.indexOf(state.kbdLayout) + 1) % order.length];
      var klabel = state.kbdLayout === "qwerty" ? "QWERTY キーボード" : (state.kbdLayout === "soft12" ? "ソフトウェア10キー" : "ミニキー");
      if (state.kbdLayout !== "minikey") state.candExpanded = false;
      setFeedback("キーボード切替", klabel + " に切り替えました");
    } else if (action === "open_settings") {
      state.view = "settings";
      state.settingsSub = null;
      state.settingsIndex = 0;
      setFeedback("設定", "HyperWnn の設定画面を開きました（十字キー・戻るキー対応）");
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

    if (state.view === "wizard") {
      if (dir === "RIGHT" || dir === "CENTER") {
        if (wizNextBtn) wizNextBtn.click();
      } else if (dir === "LEFT") {
        if (wizPrevBtn && !wizPrevBtn.disabled) wizPrevBtn.click();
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
      var items = getSettingsItems().filter(function (it) { return it.type !== "cat"; });
      if (dir === "UP") state.settingsIndex = (state.settingsIndex - 1 + items.length) % items.length;
      else if (dir === "DOWN") state.settingsIndex = (state.settingsIndex + 1) % items.length;
      else if (dir === "CENTER") {
        if (items[state.settingsIndex]) executeSettingsAction(items[state.settingsIndex].act);
        return;
      }
      setFeedback("[十字キー]", "設定項目を選択中（決定キーで開く / 戻るで戻る）");
      renderAll();
      return;
    }

    if (state.miniMenuOpen) {
      if (state.clipOverlayOpen) {
        if (dir === "UP" || dir === "DOWN") {
          state.clipOverlayIdx = state.clipOverlayIdx === 0 ? 1 : 0;
          renderClipOverlay();
        } else if (dir === "CENTER") {
          executeClipOverlayAction(state.clipOverlayIdx);
        } else if (dir === "LEFT") {
          closeClipOverlay();
        }
        return;
      }
      if (state.miniMenuPage === "contacts") {
        if (dir === "LEFT") {
          stepSimContactGroup(-1);
          return;
        }
        if (dir === "RIGHT") {
          if (state.contactToggleKey !== null && state.contactToggleKey !== undefined) {
            commitSimContactToggle();
            renderMiniMenu();
          } else {
            stepSimContactGroup(1);
          }
          return;
        }
      }
      var mEntries = getMiniMenuEntries();
      var mLen = mEntries.length;
      if (mLen > 0) {
        if (dir === "UP") state.miniMenuIdx = (state.miniMenuIdx - 1 + mLen) % mLen;
        else if (dir === "DOWN") state.miniMenuIdx = (state.miniMenuIdx + 1) % mLen;
        else if (dir === "LEFT") {
          navigateMiniMenuBack();
          return;
        } else if (dir === "RIGHT") {
          var curR = mEntries[state.miniMenuIdx];
          if (curR && curR.trail && curR.trail === "›" && curR.act) curR.act();
          else if (curR && curR.longAct) curR.longAct();
          return;
        } else if (dir === "CENTER") {
          var curC = mEntries[state.miniMenuIdx];
          if (curC && curC.act) curC.act();
          return;
        }
        renderMiniMenu();
      }
      return;
    }

    // Symbol Picker D-pad navigation (6 cols for Symbol/Emoji, 3 cols for Kaomoji)
    if (state.symbolOpen) {
      var len = state.symbolFlatItems.length;
      if (len === 0) return;
      var cols = getSymbolCols();
      if (dir === "LEFT") state.symbolFocusIdx = (state.symbolFocusIdx - 1 + len) % len;
      else if (dir === "RIGHT") state.symbolFocusIdx = (state.symbolFocusIdx + 1) % len;
      else if (dir === "UP") state.symbolFocusIdx = Math.max(0, state.symbolFocusIdx - cols);
      else if (dir === "DOWN") state.symbolFocusIdx = Math.min(len - 1, state.symbolFocusIdx + cols);
      else if (dir === "CENTER") {
        selectSymbolItem(state.symbolFlatItems[state.symbolFocusIdx]);
        return;
      }
      updateEmojiSubcatFromFocusIdx();
      renderSymbolPicker();
      scrollFocusedSymbolIntoView();
      setFeedback("[十字キー]", "記号ピッカー選択中 → 「" + state.symbolFlatItems[state.symbolFocusIdx] + "」（決定で入力）");
      return;
    }

    // Candidate grid 2D navigation when expanded!
    if (state.candExpanded && state.candidates.length > 0) {
      var clen = state.candidates.length;
      var ccols = 3;
      if (state.candIndex < 0) state.candIndex = 0;
      else if (dir === "LEFT") state.candIndex = (state.candIndex - 1 + clen) % clen;
      else if (dir === "RIGHT") state.candIndex = (state.candIndex + 1) % clen;
      else if (dir === "UP") state.candIndex = Math.max(0, state.candIndex - ccols);
      else if (dir === "DOWN") state.candIndex = Math.min(clen - 1, state.candIndex + ccols);
      else if (dir === "CENTER") {
        var chosenGrid = state.candidates[state.candIndex];
        commitText(chosenGrid);
        setFeedback("[決定]", "展開候補から「" + chosenGrid + "」を確定しました");
        renderAll();
        return;
      }
      setFeedback("[十字キー]", "展開候補グリッド移動 → 「" + state.candidates[state.candIndex] + "」");
      renderAll();
      return;
    }

    // Normal input view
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
      if (state.composing.length > 0 || state.romajiBuf) {
        flushRomaji();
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
    // If Shift was latched and user presses CALL again -> unlock Shift!
    if (hw === "CALL" && state.shiftLatched) {
      state.shiftLatched = false;
      setFeedback("[発話] Shiftロック解除", "片手 Shift ロックを解除しました（通知バー通常表示へ）");
      renderAll();
      return;
    }

    if (state.shiftHeld && hw !== "CALL") {
      state.shiftOtherKeyUsed = true;
    }

    if (hw === "MENU") {
      if (state.view !== "input" || state.imeDialogOpen) return;
      if (state.popupOpen) {
        state.popupOpen = false;
        setFeedback("[メニュー] 短押し", "簡易メニューを閉じました");
        renderAll();
        return;
      }
      if (state.miniMenuOpen && state.miniMenuPage === "contacts") {
        cycleSimContactMode();
        return;
      }
      // Symbol Picker open -> switch tabs!
      if (state.symbolOpen) {
        state.symbolCat = (state.symbolCat + 1) % 3;
        state.symbolFocusIdx = 0;
        var label = state.symbolCat === 0 ? "記号" : (state.symbolCat === 1 ? "顔文字" : "絵文字");
        setFeedback("[メニュー] タブ切替", "記号ピッカータブ → 「" + label + "」");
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
      if (state.view === "wizard") {
        state.view = "input";
        setFeedback("[戻る] 短押し", "初期設定ウィザードを閉じました");
        renderAll();
        return;
      }
      if (state.view === "settings") {
        if (state.settingsSub) {
          if (state.settingsSub.indexOf("detail_") === 0) {
            state.settingsSub = "detail";
            state.settingsIndex = 0;
            setFeedback("[戻る] 短押し", "詳細設定へ戻りました");
          } else {
            state.settingsSub = null;
            state.settingsIndex = 0;
            setFeedback("[戻る] 短押し", "設定トップへ戻りました");
          }
        } else {
          state.view = "input";
          setFeedback("[戻る] 短押し", "入力画面へ戻りました");
        }
        renderAll();
        return;
      }
      if (state.miniMenuOpen) {
        if (state.clipOverlayOpen) {
          closeClipOverlay();
          return;
        }
        navigateMiniMenuBack();
        return;
      }
      if (state.symbolOpen) {
        closeSymbolPicker();
        setFeedback("[戻る] 短押し", "記号ピッカーを閉じました");
        return;
      }
      if (state.candExpanded) {
        state.candExpanded = false;
        setFeedback("[戻る] 短押し", "展開していた変換候補グリッドを格納しました");
        renderAll();
        return;
      }
      clearAutoForward();
      if (state.romajiBuf.length > 0) {
        state.romajiBuf = state.romajiBuf.slice(0, -1);
        setFeedback("[戻る] 短押し", "ローマ字バッファを1文字削除");
      } else if (state.composing.length > 0 && state.cursor > 0) {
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
      state.romajiBuf = "";
      state.cursor = 0;
      state.candidates = [];
      state.candIndex = -1;
      state.candExpanded = false;
      state.symbolOpen = false;
      state.popupOpen = false;
      state.imeDialogOpen = false;
      state.shiftHeld = false;
      state.shiftLatched = false;
      state.view = "input";
      setFeedback("[終話]", "入力欄をクリアしました");
      renderAll();
      return;
    }

    if (hw === "UP" || hw === "DOWN" || hw === "LEFT" || hw === "RIGHT" || hw === "CENTER") {
      handleDpad(hw);
      return;
    }

    if (state.miniMenuOpen && state.miniMenuPage === "contacts") {
      if (/^[0-9]$/.test(hw)) {
        pressSimContactDigit(Number(hw));
        return;
      }
      if (hw === "STAR") {
        pressSimContactDakuten();
        return;
      }
      if (hw === "HASH") {
        commitSimContactToggle();
        renderMiniMenu();
        setFeedback("連絡先検索", "入力文字を確定しました（続けて次の文字を入力できます）");
        return;
      }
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
      if (state.view !== "input") {
        state.view = "input";
      }
      state.imeDialogOpen = false;
      state.symbolOpen = false;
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
      else if (state.symbolOpen) state.symbolOpen = false;
      else if (state.view !== "input") state.view = "input";
      setFeedback("[戻る] 長押し", "通常の「戻る」操作を実行しました");
      renderAll();
      return true;
    }

    if (hw === "0") {
      if (state.view === "input" && !state.popupOpen && !state.imeDialogOpen && !state.symbolOpen) {
        commitCurrentComposing();
        state.committed += (state.mode === "half_alpha" || state.mode === "half_num") ? " " : "　";
        setFeedback("[0] 長押し", "スペースを入力しました");
        renderAll();
        return true;
      }
    }

    if (hw === "CALL") {
      state.shiftHeld = true;
      state.shiftOtherKeyUsed = false;
      setFeedback("[発話] 長押し", "Shift ON（このまま離すと片手Shiftロック、別キーと同時押しでホールド動作）");
      renderAll();
      return true;
    }

    if (hw === "CENTER") {
      if (state.miniMenuOpen && state.miniMenuPage === "clipboard" && !state.clipOverlayOpen) {
        var entries = getMiniMenuEntries();
        var cur = entries[state.miniMenuIdx];
        if (cur && cur.longAct) {
          cur.longAct();
          setFeedback("[決定] 長押し", "クリップボード操作メニューを開きました");
          return true;
        }
      }
    }

    return false;
  }

  // =========================================================================
  // 8. Wire Hardware Keys, Soft Keys, Symbol Picker, Wizard & Companion Controls
  // =========================================================================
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

      if (hw === "MENU" || hw === "BACK" || hw === "0" || hw === "CALL" || hw === "CENTER") {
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
        if (!state.shiftOtherKeyUsed && state.wiz.hooks.callShiftLatch) {
          state.shiftLatched = true;
          setFeedback("[発話] Shiftロック", "片手 Shift ロック ON（通知バー下段バッジ表示／もう一度 [発話] で解除）");
        } else {
          setFeedback("[発話] 解除", "Shift を解除しました");
        }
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

  function wireModeKeyWithLongPress(el) {
    if (!el) return;
    var t = null;
    var longFired = false;
    el.addEventListener("pointerdown", function (ev) {
      ev.preventDefault();
      longFired = false;
      t = setTimeout(function () {
        t = null;
        longFired = true;
        handleLongPress("MENU");
      }, LONG_PRESS_MS);
    });
    el.addEventListener("pointerup", function () {
      if (t) { clearTimeout(t); t = null; }
      if (!longFired) handleShortPress("MENU");
    });
    el.addEventListener("pointerleave", function () {
      if (t) { clearTimeout(t); t = null; }
    });
  }

  wireModeKeyWithLongPress(document.getElementById("soft-mode-key"));
  wireModeKeyWithLongPress(document.getElementById("s12-mode-key"));
  wireModeKeyWithLongPress(document.getElementById("qwerty-mode-key"));

  var miniMenuEl = document.getElementById("lcd-mini-menu");
  var miniMenuTitleEl = document.getElementById("lcd-mm-title");
  var miniMenuHintEl = document.getElementById("lcd-mm-hint");
  var miniMenuSearchEl = document.getElementById("lcd-mm-search");
  var miniMenuListEl = document.getElementById("lcd-mm-list");
  var miniMenuFooterEl = document.getElementById("lcd-mm-footer");

  var CONTACT_GOJUON = ["全", "あ", "か", "さ", "た", "な", "は", "ま", "や", "ら", "わ", "英"];
  var SIM_CONTACT_KANA = [
    ["わ", "を", "ん", "ー"],
    ["あ", "い", "う", "え", "お"],
    ["か", "き", "く", "け", "こ"],
    ["さ", "し", "す", "せ", "そ"],
    ["た", "ち", "つ", "て", "と"],
    ["な", "に", "ぬ", "ね", "の"],
    ["は", "ひ", "ふ", "へ", "ほ"],
    ["ま", "み", "む", "め", "も"],
    ["や", "ゆ", "よ"],
    ["ら", "り", "る", "れ", "ろ"]
  ];
  var SIM_CONTACT_ALPHA = [
    ["0", " "], [".", "@", "-", "_"], ["a", "b", "c"], ["d", "e", "f"], ["g", "h", "i"],
    ["j", "k", "l"], ["m", "n", "o"], ["p", "q", "r", "s"], ["t", "u", "v"], ["w", "x", "y", "z"]
  ];
  var SIM_CONTACT_DAKU = [
    ["あ", "ぁ"], ["い", "ぃ"], ["う", "ぅ", "ゔ"], ["え", "ぇ"], ["お", "ぉ"],
    ["か", "が"], ["き", "ぎ"], ["く", "ぐ"], ["け", "げ"], ["こ", "ご"],
    ["さ", "ざ"], ["し", "じ"], ["す", "ず"], ["せ", "ぜ"], ["そ", "ぞ"],
    ["た", "だ"], ["ち", "ぢ"], ["つ", "っ", "づ"], ["て", "で"], ["と", "ど"],
    ["は", "ば", "ぱ"], ["ひ", "び", "ぴ"], ["ふ", "ぶ", "ぷ"], ["へ", "べ", "ぺ"], ["ほ", "ぼ", "ぽ"],
    ["や", "ゃ"], ["ゆ", "ゅ"], ["よ", "ょ"], ["わ", "ゎ"]
  ];
  var simContactAfTimer = null;
  var DEMO_CONTACTS = [
    { name: "佐々木 健", reading: "ささき けん", group: 3, sub: "090-3333-4444 / sasaki@example.jp", val: "090-3333-4444" },
    { name: "佐藤 花子", reading: "さとう はなこ", group: 3, sub: "080-9876-5432", val: "080-9876-5432" },
    { name: "鈴木 一郎", reading: "すずき いちろう", group: 3, sub: "ichiro@example.jp", val: "ichiro@example.jp" },
    { name: "田中 太郎", reading: "たなか たろう", group: 4, sub: "090-1234-5678 / tanaka@example.jp", val: "090-1234-5678" },
    { name: "高橋 健太", reading: "たかはし けんた", group: 4, sub: "070-2222-3333", val: "070-2222-3333" },
    { name: "山田 太郎", reading: "やまだ たろう", group: 8, sub: "090-5555-6666 / yamada@example.jp", val: "090-5555-6666" },
    { name: "Alice Kim", reading: "alice kim", group: 11, sub: "alice@example.com", val: "alice@example.com" }
  ];
  var DEMO_CALLLOG = [
    { name: "山田 太郎", sub: "↗発信 090-1234-5678  12/23 09:15", val: "090-1234-5678" },
    { name: "03-1234-5678", sub: "↙着信  12/22 18:40", val: "03-1234-5678" },
    { name: "佐藤 花子", sub: "✕不在 080-9876-5432  12/22 14:05", val: "080-9876-5432" }
  ];
  var DEMO_TEMPLATES = [
    "よろしくお願いします。",
    "ありがとうございます。",
    "お疲れ様です。",
    "承知いたしました。",
    "今向かっています。"
  ];

  function clearSimContactAfTimer() {
    if (simContactAfTimer) {
      clearTimeout(simContactAfTimer);
      simContactAfTimer = null;
    }
  }

  function commitSimContactToggle() {
    clearSimContactAfTimer();
    state.contactToggleKey = null;
    state.contactToggleIdx = 0;
  }

  function scheduleSimContactAf() {
    clearSimContactAfTimer();
    simContactAfTimer = setTimeout(function () {
      simContactAfTimer = null;
      if (state.miniMenuOpen && state.miniMenuPage === "contacts" && state.contactToggleKey !== null) {
        state.contactToggleKey = null;
        state.contactToggleIdx = 0;
        renderMiniMenu();
      }
    }, 900);
  }

  function stepSimContactGroup(delta) {
    commitSimContactToggle();
    state.contactQuery = "";
    var n = CONTACT_GOJUON.length;
    state.contactGroup = (((state.contactGroup || 0) + delta) % n + n) % n;
    state.miniMenuIdx = 0;
    renderMiniMenu();
    setFeedback("連絡先検索", "五十音タブ → 「" + CONTACT_GOJUON[state.contactGroup] + "」");
  }

  function cycleSimContactMode() {
    commitSimContactToggle();
    state.contactMode = ((state.contactMode || 0) + 1) % 3;
    renderMiniMenu();
    var mLbl = state.contactMode === 0 ? "かな（あ）" : (state.contactMode === 1 ? "英字（A）" : "数字（1）");
    setFeedback("検索モード切替", "連絡先検索の入力モード → " + mLbl);
  }

  function pressSimContactDigit(digit) {
    state.contactGroup = 0;
    var mode = state.contactMode || 0;
    var q = state.contactQuery || "";
    if (mode === 2) {
      commitSimContactToggle();
      if (q.length < 24) state.contactQuery = q + String(digit);
    } else {
      var tbl = mode === 1 ? SIM_CONTACT_ALPHA : SIM_CONTACT_KANA;
      var cyc = tbl[digit];
      if (state.contactToggleKey === digit && q.length > 0) {
        state.contactToggleIdx = ((state.contactToggleIdx || 0) + 1) % cyc.length;
        state.contactQuery = q.slice(0, -1) + cyc[state.contactToggleIdx];
      } else {
        commitSimContactToggle();
        if (q.length < 24) {
          state.contactQuery = q + cyc[0];
          state.contactToggleKey = digit;
          state.contactToggleIdx = 0;
        }
      }
      scheduleSimContactAf();
    }
    state.miniMenuIdx = 0;
    renderMiniMenu();
    setFeedback("連絡先検索", "「" + state.contactQuery + "」で連絡先を絞り込み中");
  }

  function pressSimContactDakuten() {
    if ((state.contactMode || 0) !== 0 || !state.contactQuery) return;
    var last = state.contactQuery.slice(-1);
    for (var i = 0; i < SIM_CONTACT_DAKU.length; i++) {
      var idx = SIM_CONTACT_DAKU[i].indexOf(last);
      if (idx >= 0) {
        var next = SIM_CONTACT_DAKU[i][(idx + 1) % SIM_CONTACT_DAKU[i].length];
        state.contactQuery = state.contactQuery.slice(0, -1) + next;
        if (state.contactToggleKey !== null) scheduleSimContactAf();
        state.miniMenuIdx = 0;
        renderMiniMenu();
        return;
      }
    }
  }

  function openClipOverlay(text) {
    state.clipOverlayOpen = true;
    state.clipOverlayTarget = text;
    state.clipOverlayIdx = 0;
    renderClipOverlay();
  }

  function closeClipOverlay() {
    state.clipOverlayOpen = false;
    state.clipOverlayTarget = null;
    renderClipOverlay();
  }

  function renderClipOverlay() {
    if (!clipOverlayEl) return;
    var show = state.miniMenuOpen && state.clipOverlayOpen && state.clipOverlayTarget !== null;
    clipOverlayEl.classList.toggle("is-open", show);
    if (!show) return;
    var isPinned = state.clipPinned.indexOf(state.clipOverlayTarget) !== -1;
    if (clipOverlayTitleEl) {
      var t = state.clipOverlayTarget;
      clipOverlayTitleEl.textContent = "「" + (t.length > 20 ? t.slice(0, 19) + "…" : t) + "」";
    }
    if (clipOverlayPinBtn) {
      clipOverlayPinBtn.textContent = isPinned ? "📌 固定を解除" : "📌 固定";
      clipOverlayPinBtn.classList.toggle("is-focused", state.clipOverlayIdx === 0);
    }
    if (clipOverlayDelBtn) {
      clipOverlayDelBtn.classList.toggle("is-focused", state.clipOverlayIdx === 1);
    }
  }

  function executeClipOverlayAction(actionIdx) {
    var target = state.clipOverlayTarget;
    closeClipOverlay();
    if (target === null) return;
    if (actionIdx === 0) {
      var pIdx = state.clipPinned.indexOf(target);
      if (pIdx !== -1) state.clipPinned.splice(pIdx, 1);
      else state.clipPinned.unshift(target);
    } else {
      state.clipPinned = state.clipPinned.filter(function (x) { return x !== target; });
      state.clipHistory = state.clipHistory.filter(function (x) { return x !== target; });
    }
    renderMiniMenu();
  }

  function getOrderedClipHistory() {
    var pinnedList = [];
    var normalList = [];
    state.clipHistory.forEach(function (t) {
      if (state.clipPinned.indexOf(t) !== -1) pinnedList.push(t);
      else normalList.push(t);
    });
    return pinnedList.concat(normalList);
  }

  function openMiniMenu(page) {
    state.symbolOpen = false;
    state.popupOpen = false;
    state.clipOverlayOpen = false;
    state.clipOverlayTarget = null;
    state.miniMenuOpen = true;
    state.miniMenuPage = page || "main";
    state.miniMenuIdx = 0;
    if (state.miniMenuPage === "contacts" || state.miniMenuPage === "main") {
      commitSimContactToggle();
      state.contactQuery = "";
      state.contactGroup = 0;
      state.contactMode = 0;
    }
    renderAll();
  }

  function closeMiniMenu() {
    commitSimContactToggle();
    state.clipOverlayOpen = false;
    state.clipOverlayTarget = null;
    state.miniMenuOpen = false;
    renderAll();
  }

  function navigateMiniMenuBack() {
    if (state.miniMenuPage === "contacts") {
      commitSimContactToggle();
      if (state.contactQuery && state.contactQuery.length > 0) {
        state.contactQuery = state.contactQuery.slice(0, -1);
        state.miniMenuIdx = 0;
        renderMiniMenu();
        return;
      }
      if (state.contactGroup && state.contactGroup > 0) {
        state.contactGroup = 0;
        state.miniMenuIdx = 0;
        renderMiniMenu();
        return;
      }
    }
    if (state.miniMenuPage === "contacts" || state.miniMenuPage === "calllog" || state.miniMenuPage === "templates") {
      commitSimContactToggle();
      state.contactQuery = "";
      state.contactGroup = 0;
      state.miniMenuPage = "callup";
      state.miniMenuIdx = 0;
      renderMiniMenu();
    } else if (state.miniMenuPage !== "main") {
      state.miniMenuPage = "main";
      state.miniMenuIdx = 0;
      renderMiniMenu();
    } else {
      closeMiniMenu();
      setFeedback("メニュー", "ミニキーメニューを閉じました");
    }
  }

  function getFilteredDemoContacts() {
    var q = (state.contactQuery || "").trim().toLowerCase().replace(/\s+/g, "");
    var g = state.contactGroup || 0;
    return DEMO_CONTACTS.filter(function (c) {
      if (g > 0 && c.group !== g) return false;
      if (!q) return true;
      var phoneDigits = c.sub.replace(/[^0-9]/g, "");
      if (/^[0-9]+$/.test(q)) {
        return phoneDigits.indexOf(q) >= 0 || c.name.toLowerCase().indexOf(q) >= 0;
      }
      var rCompact = (c.reading || "").replace(/\s+/g, "").toLowerCase();
      var nCompact = c.name.replace(/\s+/g, "").toLowerCase();
      return rCompact.indexOf(q) >= 0 || nCompact.indexOf(q) >= 0 || c.sub.toLowerCase().indexOf(q) >= 0;
    });
  }

  function insertFromMiniMenu(text, label) {
    if (state.composing.length > 0) {
      commitText(state.composing.join(""));
    }
    state.committed += text;
    state.miniMenuOpen = false;
    setFeedback(label || "メニュー入力", "「" + text + "」を挿入しました");
    renderAll();
  }

  function getMiniMenuEntries() {
    if (state.miniMenuPage === "clipboard") {
      return getOrderedClipHistory().map(function (txt) {
        var isPinned = state.clipPinned.indexOf(txt) !== -1;
        return {
          title: txt,
          sub: "",
          trail: isPinned ? "📌 固定" : "",
          act: function () { insertFromMiniMenu(txt, "クリップボード"); },
          longAct: function () { openClipOverlay(txt); }
        };
      });
    }
    if (state.miniMenuPage === "callup") {
      return [
        { title: "連絡先", sub: "名前・フリガナ・番号で検索して入力", trail: "›", act: function () { openMiniMenu("contacts"); } },
        { title: "通話履歴", sub: "直近の発着信履歴から番号を呼出", trail: "›", act: function () { openMiniMenu("calllog"); } },
        { title: "定型文", sub: "登録済みの定型文を一覧から入力", trail: "›", act: function () { openMiniMenu("templates"); } }
      ];
    }
    if (state.miniMenuPage === "contacts") {
      return getFilteredDemoContacts().map(function (c) {
        return {
          title: c.name,
          sub: c.sub,
          trail: "",
          act: function () { insertFromMiniMenu(c.val, "呼出 › 連絡先"); }
        };
      });
    }
    if (state.miniMenuPage === "calllog") {
      return DEMO_CALLLOG.map(function (c) {
        return {
          title: c.name,
          sub: c.sub,
          trail: "",
          act: function () { insertFromMiniMenu(c.val, "呼出 › 通話履歴"); }
        };
      });
    }
    if (state.miniMenuPage === "templates") {
      return DEMO_TEMPLATES.map(function (t) {
        return {
          title: t,
          sub: "",
          trail: "",
          act: function () { insertFromMiniMenu(t, "呼出 › 定型文"); }
        };
      });
    }
    if (state.miniMenuPage === "userdict") {
      return [
        {
          title: "ユーザー辞書登録（日）",
          sub: "日本語の単語と読みを登録",
          trail: "",
          act: function () {
            closeMiniMenu();
            setFeedback("ユーザー辞書登録（日）", "日本語ユーザー辞書登録画面を開きます（選択中テキストを自動セット）");
          }
        },
        {
          title: "ユーザー辞書登録（英）",
          sub: "英語の単語をユーザー辞書へ登録",
          trail: "",
          act: function () {
            closeMiniMenu();
            setFeedback("ユーザー辞書登録（英）", "英語ユーザー辞書登録画面を開きます（選択中テキストを自動セット）");
          }
        }
      ];
    }
    var clipSub = state.clipHistory.length > 0
      ? "履歴 " + state.clipHistory.length + "件（最新: " + state.clipHistory[0].slice(0, 12) + "）"
      : "履歴なし";
    return [
      {
        title: "コピー",
        sub: "選択中のテキストをコピー",
        trail: "",
        act: function () {
          var sample = state.committed || state.composing.join("") || "HyperWnn";
          state.clipHistory = [sample].concat(state.clipHistory.filter(function (x) { return x !== sample; })).slice(0, 20);
          closeMiniMenu();
          setFeedback("コピー", "「" + sample + "」をクリップボードへコピーしました");
        }
      },
      { title: "クリップボード", sub: clipSub, trail: "›", act: function () { openMiniMenu("clipboard"); } },
      { title: "呼出", sub: "連絡先・通話履歴・定型文", trail: "›", act: function () { openMiniMenu("callup"); } },
      { title: "ユーザー辞書登録", sub: "日本語・英語のユーザー辞書へ登録", trail: "›", act: function () { openMiniMenu("userdict"); } }
    ];
  }

  function renderMiniMenu() {
    if (!miniMenuEl) return;
    var show = state.miniMenuOpen && state.view === "input";
    miniMenuEl.classList.toggle("is-open", show);
    if (!show) return;

    var titles = {
      main: "メニュー",
      clipboard: "← クリップボード",
      callup: "← 呼出",
      contacts: "← 連絡先",
      calllog: "← 呼出 › 通話履歴",
      templates: "← 呼出 › 定型文",
      userdict: "← ユーザー辞書登録"
    };
    if (miniMenuTitleEl) miniMenuTitleEl.textContent = titles[state.miniMenuPage] || "メニュー";
    if (miniMenuHintEl) {
      miniMenuHintEl.textContent = state.miniMenuPage === "contacts"
        ? "[←→]行　[メニュー]あA1　[決定]選択"
        : (state.miniMenuPage === "clipboard"
          ? "[決定]貼付　[長押し/右]操作　[戻る]戻る"
          : (state.miniMenuPage === "main" ? "[十字キー]選択　[戻る]閉じる" : "[決定]選択　[戻る]戻る"));
    }

    var entries = getMiniMenuEntries();
    if (state.miniMenuIdx >= entries.length) state.miniMenuIdx = Math.max(0, entries.length - 1);

    if (miniMenuSearchEl) {
      var showSearch = (state.miniMenuPage === "contacts");
      miniMenuSearchEl.classList.toggle("is-visible", showSearch);
      miniMenuSearchEl.innerHTML = "";
      if (showSearch) {
        var q = state.contactQuery || "";
        var g = state.contactGroup || 0;
        var mode = state.contactMode || 0;
        var sbar = document.createElement("div");
        sbar.className = "lcd-mm-sbar";

        var modeBtn = document.createElement("button");
        modeBtn.type = "button";
        modeBtn.className = "lcd-mm-mode-badge";
        modeBtn.textContent = mode === 0 ? "あ" : (mode === 1 ? "A" : "1");
        modeBtn.addEventListener("click", function () {
          cycleSimContactMode();
        });
        sbar.appendChild(modeBtn);

        var sText = document.createElement("span");
        sText.className = "lcd-mm-sbar-text" + ((q || g > 0) ? " is-active" : "");
        if (q) {
          sText.textContent = q + " (" + entries.length + "件)";
        } else if (g > 0) {
          sText.textContent = CONTACT_GOJUON[g] + (g === 11 ? "字" : "行") + "（" + entries.length + "件）";
        } else {
          var mName = mode === 0 ? "かな" : (mode === 1 ? "英字" : "数字");
          sText.textContent = "🔍 " + mName + "検索（全" + DEMO_CONTACTS.length + "件）";
        }
        sbar.appendChild(sText);
        if (q || g > 0) {
          var clrBtn = document.createElement("button");
          clrBtn.type = "button";
          clrBtn.className = "lcd-mm-sbtn";
          clrBtn.textContent = "×";
          clrBtn.addEventListener("click", function () {
            commitSimContactToggle();
            state.contactQuery = "";
            state.contactGroup = 0;
            state.miniMenuIdx = 0;
            renderMiniMenu();
          });
          sbar.appendChild(clrBtn);
        }
        miniMenuSearchEl.appendChild(sbar);

        var chips = document.createElement("div");
        chips.className = "lcd-mm-chips";
        CONTACT_GOJUON.forEach(function (lbl, idx) {
          var chip = document.createElement("button");
          chip.type = "button";
          chip.className = "lcd-mm-chip" + (!q && g === idx ? " is-active" : "");
          chip.textContent = lbl;
          chip.addEventListener("click", function () {
            commitSimContactToggle();
            state.contactQuery = "";
            state.contactGroup = idx;
            state.miniMenuIdx = 0;
            renderMiniMenu();
          });
          chips.appendChild(chip);
        });
        miniMenuSearchEl.appendChild(chips);
      }
    }

    if (miniMenuListEl) {
      miniMenuListEl.classList.toggle("is-main-grid", state.miniMenuPage === "main" && entries.length === 4);
      miniMenuListEl.innerHTML = "";
      entries.forEach(function (e, idx) {
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "lcd-mm-row" + (idx === state.miniMenuIdx ? " is-focused" : "");
        btn.innerHTML = '<span class="lcd-mm-row-main"><span class="lcd-mm-row-title"></span>'
          + (e.sub ? '<span class="lcd-mm-row-sub"></span>' : "")
          + "</span>"
          + (e.trail ? '<span class="lcd-mm-row-trail">' + e.trail + "</span>" : "");
        btn.querySelector(".lcd-mm-row-title").textContent = e.title;
        if (e.sub) btn.querySelector(".lcd-mm-row-sub").textContent = e.sub;
        btn.addEventListener("click", function () {
          if (rowLong) { rowLong = false; return; }
          state.miniMenuIdx = idx;
          if (e.act) e.act();
        });
        var rowLong = false;
        if (e.longAct) {
          var rTimer = null;
          btn.title = "タップ：貼付 / 長押し・右クリック：固定・消去";
          btn.addEventListener("pointerdown", function () {
            rowLong = false;
            rTimer = setTimeout(function () {
              rTimer = null;
              rowLong = true;
              state.miniMenuIdx = idx;
              e.longAct();
            }, 480);
          });
          ["pointerup", "pointerleave", "pointercancel"].forEach(function (evName) {
            btn.addEventListener(evName, function () {
              if (rTimer) { clearTimeout(rTimer); rTimer = null; }
            });
          });
          btn.addEventListener("contextmenu", function (ev) {
            ev.preventDefault();
            if (rTimer) { clearTimeout(rTimer); rTimer = null; }
            state.miniMenuIdx = idx;
            e.longAct();
          });
        }
        miniMenuListEl.appendChild(btn);
      });
    }

    if (miniMenuFooterEl) {
      miniMenuFooterEl.innerHTML = "";
      if (state.miniMenuPage === "clipboard" && state.clipHistory.length > 0) {
        miniMenuFooterEl.style.display = "flex";
        var clrAllBtn = document.createElement("button");
        clrAllBtn.type = "button";
        clrAllBtn.className = "lcd-mm-fbtn";
        clrAllBtn.textContent = "履歴をすべてクリア";
        clrAllBtn.addEventListener("click", function () {
          state.clipHistory = state.clipHistory.filter(function (x) {
            return state.clipPinned.indexOf(x) !== -1;
          });
          state.miniMenuIdx = 0;
          renderMiniMenu();
        });
        miniMenuFooterEl.appendChild(clrAllBtn);
      } else {
        miniMenuFooterEl.style.display = "none";
      }
    }
    renderClipOverlay();
  }

  if (clipOverlayEl) {
    clipOverlayEl.addEventListener("click", function (ev) {
      if (ev.target === clipOverlayEl) closeClipOverlay();
    });
  }
  if (clipOverlayPinBtn) {
    clipOverlayPinBtn.addEventListener("click", function () {
      executeClipOverlayAction(0);
    });
  }
  if (clipOverlayDelBtn) {
    clipOverlayDelBtn.addEventListener("click", function () {
      executeClipOverlayAction(1);
    });
  }

  var miniMenuHeadEl = miniMenuEl ? miniMenuEl.querySelector(".lcd-mm-head") : null;
  if (miniMenuHeadEl) {
    miniMenuHeadEl.style.cursor = "pointer";
    miniMenuHeadEl.addEventListener("click", function () {
      if (state.miniMenuPage !== "main") navigateMiniMenuBack();
    });
  }

  var softMenuKey = document.getElementById("soft-menu-key");
  if (softMenuKey) {
    softMenuKey.addEventListener("click", function () {
      if (state.miniMenuOpen) closeMiniMenu();
      else openMiniMenu("main");
      setFeedback("メニュー", "ミニキーメニュー（コピー・クリップボード・呼出・ユーザー辞書登録）を表示しました");
    });
  }

  var softSymbolKey = document.getElementById("soft-symbol-key");
  if (softSymbolKey) {
    softSymbolKey.addEventListener("click", function () {
      openSymbolPicker(0);
    });
  }

  // Symbol Picker UI buttons
  document.querySelectorAll(".lcd-sym-tab[data-sym-cat]").forEach(function (tab) {
    tab.addEventListener("click", function () {
      state.symbolCat = parseInt(tab.getAttribute("data-sym-cat"), 10) || 0;
      state.symbolFocusIdx = 0;
      renderAll();
    });
  });

  if (symHistClearBtn) {
    symHistClearBtn.addEventListener("click", function () {
      if (state.symbolHistory.length === 0) return;
      state.symbolHistory = [];
      renderSymbolPicker();
    });
  }

  if (symBtnCont) {
    symBtnCont.addEventListener("click", function () {
      state.symbolContinuous = !state.symbolContinuous;
      setFeedback("記号ピッカー", "連続入力を " + (state.symbolContinuous ? "ON" : "OFF") + " にしました");
      renderSymbolPicker();
    });
  }

  if (symBtnClose) {
    symBtnClose.addEventListener("click", function () {
      closeSymbolPicker();
      setFeedback("記号ピッカー", "記号ピッカーを閉じました");
    });
  }

  if (symBtnNext) {
    symBtnNext.addEventListener("click", function () {
      handleShortPress("MENU");
    });
  }

  if (candMoreBtn) {
    candMoreBtn.addEventListener("click", function () {
      if (state.candidates.length === 0) return;
      state.candExpanded = !state.candExpanded;
      if (state.candExpanded && state.candIndex < 0) state.candIndex = 0;
      setFeedback(state.candExpanded ? "候補展開" : "候補格納", state.candExpanded
        ? "候補を縦スクロールグリッドへ展開しました（十字キー上下左右で選択可能）"
        : "候補バーを1行表示へ格納しました");
      renderAll();
    });
  }

  var candHeadEl = document.getElementById("lcd-cand-head");
  if (candHeadEl) {
    candHeadEl.style.cursor = "pointer";
    candHeadEl.addEventListener("click", function () {
      if (!state.candExpanded) return;
      state.candExpanded = false;
      setFeedback("候補格納", "候補バーを1行表示へ格納しました");
      renderAll();
    });
  }

  var lcdClearBtn = document.getElementById("lcd-clear-btn");
  if (lcdClearBtn) {
    lcdClearBtn.addEventListener("click", function () {
      handleShortPress("END");
    });
  }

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

  if (settingsBackBtn) {
    settingsBackBtn.addEventListener("click", function () {
      handleShortPress("BACK");
    });
  }

  if (wizPrevBtn) {
    wizPrevBtn.addEventListener("click", function () {
      if (state.wizStep > 0) {
        state.wizStep -= 1;
        renderWizardView();
      }
    });
  }

  if (wizNextBtn) {
    wizNextBtn.addEventListener("click", function () {
      var total = wizShouldShowStep6() ? 6 : 5;
      if (state.wizStep < total - 1) {
        state.wizStep += 1;
        renderWizardView();
      } else {
        finishWizard();
      }
    });
  }

  if (wizSkipBtn) {
    wizSkipBtn.addEventListener("click", function () {
      state.view = "input";
      setFeedback("初期設定", "ウィザードをスキップして入力画面へ戻りました");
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

  // Software 10-Key buttons
  if (soft12El) {
    soft12El.querySelectorAll(".lcd-s12-key").forEach(function (btn) {
      var hw = btn.getAttribute("data-s12hw");
      var act = btn.getAttribute("data-s12act");
      if (act === "mode") return; // handled by wireModeKeyWithLongPress
      btn.addEventListener("click", function () {
        if (hw) {
          handleShortPress(hw);
        } else if (act === "reverse") {
          handleReverseToggle();
        } else if (act === "del") {
          handleShortPress("BACK");
        } else if (act === "left") {
          handleDpad("LEFT");
        } else if (act === "right") {
          handleDpad("RIGHT");
        } else if (act === "symbol") {
          openSymbolPicker(0);
        } else if (act === "space") {
          if (state.composing.length > 0) {
            handleDpad("DOWN");
          } else {
            state.committed += (state.mode === "half_alpha" || state.mode === "half_num") ? " " : "　";
            setFeedback("ソフト10キー", "スペースを入力しました");
            renderAll();
          }
        } else if (act === "enter") {
          handleDpad("CENTER");
        }
      });
    });
  }

  // QWERTY soft keys inside LCD
  document.querySelectorAll("#lcd-qwerty .lcd-qkey").forEach(function (qbtn) {
    var act = qbtn.getAttribute("data-qact");
    if (act === "mode") return; // handled by wireModeKeyWithLongPress
    qbtn.addEventListener("click", function () {
      var ch = qbtn.getAttribute("data-qchar");
      if (ch) {
        handleQwertyChar(ch);
      } else if (act === "del") {
        handleShortPress("BACK");
      } else if (act === "symbol") {
        openSymbolPicker(0);
      } else if (act === "space") {
        if (state.composing.length > 0 || state.romajiBuf) {
          flushRomaji();
          handleDpad("DOWN");
        } else {
          state.committed += (state.mode === "half_alpha" || state.mode === "half_num") ? " " : "　";
          setFeedback("QWERTY", "スペースを入力しました");
          renderAll();
        }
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
      if (state.view === "settings") renderSettingsView();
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
        state.symbolOpen = false;
        state.miniMenuOpen = false;
        setFeedback("ミニキー", "物理テンキー向け1列ミニキー（≡ メニュー / あA1 / 記号・☺）を表示しました");
      } else if (sc === "minimenu") {
        state.view = "input";
        state.kbdLayout = "minikey";
        openMiniMenu("main");
        setFeedback("メニュー", "ミニキーメニュー（コピー／クリップボード／呼出／ユーザー辞書登録）を表示しました");
        return;
      } else if (sc === "contacts") {
        state.view = "input";
        state.kbdLayout = "minikey";
        openMiniMenu("contacts");
        setFeedback("連絡先検索", "連絡先呼出を表示（←→で五十音移動、テンキーで「ささき」等のトグル検索、[メニュー]であ/A/1切替）");
        return;
      } else if (sc === "soft12") {
        state.view = "input";
        state.kbdLayout = "soft12";
        state.popupOpen = false;
        state.symbolOpen = false;
        state.miniMenuOpen = false;
        state.candExpanded = false;
        setFeedback("ソフト10キー", "ソフトウェア10キー（候補バーは省スペース1行表示）へ切り替えました");
      } else if (sc === "qwerty") {
        state.view = "input";
        state.kbdLayout = "qwerty";
        state.popupOpen = false;
        state.symbolOpen = false;
        state.miniMenuOpen = false;
        state.candExpanded = false;
        setFeedback("QWERTY", "モダン10列QWERTY（ローマ字入力・変換/スペース＆確定/↵動的切替）を表示しました");
      } else if (sc === "symbol") {
        state.miniMenuOpen = false;
        openSymbolPicker(0);
        return;
      } else if (sc === "popup") {
        state.view = "input";
        state.symbolOpen = false;
        state.miniMenuOpen = false;
        state.popupOpen = true;
        var meta = MODE_META[state.mode];
        state.popupIndex = meta ? meta.pidx : 0;
        setFeedback("簡易メニュー", "入力モード簡易メニューを表示しました（十字キーで選択できます）");
      } else if (sc === "settings") {
        state.view = "settings";
        state.settingsSub = null;
        state.popupOpen = false;
        state.symbolOpen = false;
        state.miniMenuOpen = false;
        state.settingsIndex = 0;
        setFeedback("設定画面", "HyperWnn の設定画面を表示しました（各項目をタップで詳細表示）");
      } else if (sc === "wizard") {
        state.miniMenuOpen = false;
        openWizard(2);
        return;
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
      state.symbolOpen = false;
      state.candExpanded = false;
      state.mode = "hiragana";
      state.committed = "";
      state.romajiBuf = "";
      state.composing = ["か", "さ"];
      state.cursor = 1;
      state.lastCycleRow = CYCLE_TABLES.hiragana["3"];
      state.candIndex = -1;
      recomputeCandidates();
      handleReverseToggle();
    });
  }

  var demoShiftLockBtn = document.getElementById("demo-shift-lock-btn");
  if (demoShiftLockBtn) {
    demoShiftLockBtn.addEventListener("click", function () {
      state.shiftHeld = false;
      state.shiftLatched = !state.shiftLatched;
      setFeedback("[発話] Shiftロック", state.shiftLatched
        ? "片手 Shift ロック ON（ステータスバー右上に丸角 Shift バッジ表示）"
        : "Shift ロックを解除しました");
      renderAll();
    });
  }

  var demoCandExpandBtn = document.getElementById("demo-cand-expand-btn");
  if (demoCandExpandBtn) {
    demoCandExpandBtn.addEventListener("click", function () {
      state.view = "input";
      state.kbdLayout = "minikey";
      state.popupOpen = false;
      state.symbolOpen = false;
      if (state.composing.length === 0) {
        state.composing = ["あ", "し"];
        state.cursor = 2;
        recomputeCandidates();
      }
      state.candExpanded = !state.candExpanded;
      if (state.candExpanded && state.candIndex < 0) state.candIndex = 0;
      setFeedback(state.candExpanded ? "候補グリッド展開" : "候補バー格納", state.candExpanded
        ? "縦スクロール候補グリッドを展開しました（十字キー上下左右で選択→決定）"
        : "候補バーを1行表示へ戻しました");
      renderAll();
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
      state.romajiBuf = "";
      state.composing = ["あ", "し"];
      state.cursor = 2;
      state.lastCycleRow = CYCLE_TABLES.hiragana["3"];
      state.symbolOpen = false;
      state.candIndex = -1;
      state.candExpanded = false;
      state.popupOpen = false;
      state.imeDialogOpen = false;
      state.shiftHeld = false;
      state.shiftLatched = false;
      recomputeCandidates();
      setFeedback("リセット", "初期状態（「あし」入力中）に戻しました");
      renderAll();
    });
  }

  // Optional physical PC keyboard control when device shell is focused
  var deviceShell = document.getElementById("device-shell");
  if (deviceShell) {
    deviceShell.addEventListener("keydown", function (ev) {
      if (state.kbdLayout === "qwerty" && state.view === "input" && !state.symbolOpen && !state.popupOpen && /^[a-zA-Z-]$/.test(ev.key)) {
        ev.preventDefault();
        handleQwertyChar(ev.key);
        return;
      }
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
  // 9. Physical Keypad Reference Table Highlighter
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
  // 10. Auto-sync Latest GitHub Release (graceful static fallback)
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
