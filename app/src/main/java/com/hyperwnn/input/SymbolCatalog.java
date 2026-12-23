package com.hyperwnn.input;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Pure-Java catalog for the categorized Symbol / Kaomoji / Emoji picker.
 *
 * Uses modern standard Unicode emoji (Android 7.0+ / API 24+) instead of legacy
 * Android 2.x Private Use Area (U+FE000..U+FEFFF) codepoints so every glyph
 * renders crisply without missing-glyph tofu boxes.
 */
public final class SymbolCatalog {

	public static final int CATEGORY_SYMBOL = 0;
	public static final int CATEGORY_KAOMOJI = 1;
	public static final int CATEGORY_EMOJI = 2;
	public static final int CATEGORY_COUNT = 3;

	public static final int COLS_SYMBOL = 6;
	public static final int COLS_KAOMOJI = 3;
	public static final int COLS_EMOJI = 6;

	private static final List<String> DEFAULT_FULL_SYMBOLS = Collections.unmodifiableList(Arrays.asList(
		// 句読点・基本記号（全角）
		"、", "。", "？", "！", "・", "…",
		"ー", "〜", "～", "：", "；", "＠",
		"「", "」", "『", "』", "（", "）",
		"【", "】", "［", "］", "｛", "｝",
		"＜", "＞", "《", "》", "〈", "〉",
		// 装飾・矢印・星・記号
		"♪", "♫", "★", "☆", "♥", "♡",
		"●", "○", "◎", "■", "□", "▲",
		"△", "▼", "▽", "◆", "◇", "※",
		"→", "←", "↑", "↓", "⇒", "⇔",
		"〇", "×", "✔", "☑", "〒", "〆",
		// 数学・単位・通貨（全角）
		"＋", "－", "±", "÷", "＝", "≠",
		"≦", "≧", "∞", "％", "℃", "￥",
		"＄", "€", "£", "°", "′", "″",
		"＃", "＆", "＊", "／", "＼", "｜",
		"＿", "＾", "｀", "゛", "゜", "々"
	));

	private static final List<String> DEFAULT_HALF_SYMBOLS = Collections.unmodifiableList(Arrays.asList(
		// 基本半角記号
		"!", "?", ".", ",", "@", "#",
		"$", "%", "&", "*", "(", ")",
		"-", "_", "+", "=", "/", "\\",
		":", ";", "'", "\"", "<", ">",
		"[", "]", "{", "}", "|", "~",
		"^", "`", "¥", "¢", "£", "€",
		"±", "×", "÷", "°", "§", "¶",
		"©", "®", "™", "•", "…", "—",
		"«", "»", "‹", "›", "¡", "¿"
	));

	private static final List<String> DEFAULT_KAOMOJI = Collections.unmodifiableList(Arrays.asList(
		"(^-^)", "(*^^*)", "(^_^)",
		"(^o^)", "(^▽^)", "(*'▽')",
		"( ´ ▽ ` )", "(´∀｀)", "(≧▽≦)",
		"＼(^o^)／", "ヽ(´▽｀)/", "(o^^o)",
		"(^_^;)", "(^^;", "(；´∀｀)",
		"(´・ω・｀)", "(・ω・)", "(´･_･`)",
		"(-_-;)", "(-_-)", "(--;)",
		"(>_<)", "(ToT)", "(ﾉД`)",
		"(;_;)", "(´;ω;`)", "(T_T)",
		"(´Д`)", "(-_-#)", "(`Д´)",
		"m(_ _)m", "(人'∀')", "(*´ω`*)",
		"(´ω｀)", "( ˘ω˘ )", "(-.-)Zzz",
		"(ﾟ∀ﾟ)", "(°_°)", "(；ﾟДﾟ)",
		"(?_?)", "(・∀・)", "( ´∀`)b",
		"(*•̀ᴗ•́*)و", "( •̀ .̫ •́ )✧", "(｡･ω･｡)",
		"( *´艸｀)", "(ﾉ´∀｀*)", "(´▽`)ﾉ"
	));

	public static final int EMOJI_SUBCAT_SMILEYS_PEOPLE = 0;
	public static final int EMOJI_SUBCAT_ANIMALS_NATURE = 1;
	public static final int EMOJI_SUBCAT_FOOD_DRINK = 2;
	public static final int EMOJI_SUBCAT_TRAVEL_PLACES = 3;
	public static final int EMOJI_SUBCAT_ACTIVITIES = 4;
	public static final int EMOJI_SUBCAT_OBJECTS = 5;
	public static final int EMOJI_SUBCAT_SYMBOLS = 6;
	public static final int EMOJI_SUBCAT_FLAGS = 7;
	public static final int EMOJI_SUBCAT_COUNT = 8;

	private static final String[] EMOJI_SUBCAT_TITLES = {
		"表情・人",
		"動物・自然",
		"食べ物・飲み物",
		"旅行・場所",
		"遊び",
		"物と道具",
		"記号",
		"旗"
	};

	private static final String[] EMOJI_SUBCAT_ICONS = {
		"😀", "🐶", "🍎", "🚗", "⚽", "📱", "❤️", "🇯🇵"
	};

	private static final List<String> EMOJI_SMILEYS_PEOPLE = Collections.unmodifiableList(Arrays.asList(
		"😀", "😃", "😄", "😁", "😆", "😅",
		"😂", "🤣", "😊", "😇", "🙂", "😉",
		"😌", "😍", "🥰", "😘", "😋", "😜",
		"🤪", "😎", "🤩", "🥳", "😏", "😒",
		"😞", "😔", "😟", "😕", "🙁", "😣",
		"😖", "😫", "😩", "🥺", "😢", "😭",
		"😤", "😠", "😡", "😳", "🥵", "🥶",
		"😱", "😨", "😰", "😥", "😓", "🤗",
		"🤔", "🤭", "🤫", "🤥", "😶", "😐",
		"😑", "😬", "🙄", "😯", "😮", "😲",
		"😴", "🤤", "😪", "😵", "🤐", "😷",
		"🤒", "🤕", "🤢", "🤮", "🤧", "🤠",
		"👍", "👎", "👌", "✌️", "🤞", "🤘",
		"👋", "👏", "🙌", "👐", "🤲", "🙏",
		"💪", "🤝", "👆", "👇", "👈", "👉",
		"☝️", "✋", "🤚", "🖐️", "✊", "👊",
		"👶", "👦", "👧", "👨", "👩", "👴",
		"👵", "🙆", "🙅", "💁", "🙋", "🙇",
		"🏃", "🚶", "💃", "🕺", "👯", "🧑‍💻"
	));

	private static final List<String> EMOJI_ANIMALS_NATURE = Collections.unmodifiableList(Arrays.asList(
		"🐶", "🐱", "🐭", "🐹", "🐰", "🦊",
		"🐻", "🐼", "🐨", "🐯", "🦁", "🐮",
		"🐷", "🐸", "🐵", "🙈", "🙉", "🙊",
		"🐔", "🐧", "🐦", "🐤", "🦆", "🦅",
		"🦉", "🐴", "🦄", "🐝", "🦋", "🐌",
		"🐞", "🐢", "🐍", "🐙", "🦑", "🦐",
		"🐟", "🐠", "🐡", "🐬", "🐳", "🐋",
		"🦈", "🐊", "🐘", "🦒", "🐕", "🐈",
		"🌸", "🌺", "🌻", "🌹", "🌷", "🌼",
		"💐", "🌱", "🌿", "☘️", "🍀", "🍁",
		"🍂", "🍃", "🌲", "🌳", "🌴", "🌵",
		"☀️", "🌤️", "⛅", "☁️", "🌧️", "⛈️",
		"❄️", "🌈", "☔", "⚡", "🔥", "💧",
		"🌊", "🌙", "⭐", "🌟", "✨", "🌍"
	));

	private static final List<String> EMOJI_FOOD_DRINK = Collections.unmodifiableList(Arrays.asList(
		"🍎", "🍐", "🍊", "🍋", "🍌", "🍉",
		"🍇", "🍓", "🍒", "🍑", "🥭", "🍍",
		"🥝", "🍅", "🥑", "🍆", "🥔", "🥕",
		"🌽", "🥦", "🍞", "🥐", "🥖", "🧀",
		"🥚", "🍳", "🥓", "🥩", "🍗", "🍖",
		"🍔", "🍟", "🍕", "🌭", "🥪", "🌮",
		"🍙", "🍚", "🍛", "🍜", "🍝", "🍠",
		"🍢", "🍣", "🍤", "🍥", "🍡", "🥟",
		"🍱", "🍲", "🥗", "🍿", "🧂", "🥫",
		"🍦", "🍧", "🍨", "🍩", "🍪", "🎂",
		"🍰", "🧁", "🍫", "🍬", "🍭", "🍮",
		"🍯", "🍼", "🥛", "☕", "🍵", "🍶",
		"🍾", "🍷", "🍸", "🍹", "🍺", "🍻",
		"🥂", "🥃", "🥤", "🧃", "🍴", "🍽️"
	));

	private static final List<String> EMOJI_TRAVEL_PLACES = Collections.unmodifiableList(Arrays.asList(
		"🚗", "🚕", "🚙", "🚌", "🚎", "🏎️",
		"🚓", "🚑", "🚒", "🚐", "🚚", "🚛",
		"🚜", "🚲", "🛴", "🛵", "🏍️", "🚨",
		"🚃", "🚋", "🚞", "🚝", "🚄", "🚅",
		"🚈", "🚂", "🚆", "🚇", "🚊", "🚉",
		"✈️", "🛫", "🛬", "🚀", "🛸", "🚁",
		"⛵", "🚤", "🛳️", "⛴️", "🚢", "⚓",
		"⛽", "🚧", "🚦", "🚥", "🗺️", "🧭",
		"🏠", "🏡", "🏢", "🏣", "🏥", "🏦",
		"🏨", "🏩", "🏪", "🏫", "🏬", "🏭",
		"🏯", "🏰", "💒", "🗼", "🗽", "⛪",
		"⛩️", "⛲", "⛺", "🌁", "🌃", "🏙️",
		"🌄", "🌅", "🌆", "🌇", "🌉", "🗻",
		"🌋", "🏔️", "🏕️", "🏖️", "🏜️", "🏝️"
	));

	private static final List<String> EMOJI_ACTIVITIES = Collections.unmodifiableList(Arrays.asList(
		"⚽", "🏀", "🏈", "⚾", "🥎", "🎾",
		"🏐", "🏉", "🥏", "🎱", "🏓", "🏸",
		"🏒", "🏑", "🥍", "🏏", "⛳", "🏹",
		"🎣", "🤿", "🥊", "🥋", "⛸️", "🎿",
		"🛷", "🏂", "🏋️", "🤸", "🏊", "🚴",
		"🏆", "🥇", "🥈", "🥉", "🏅", "🎖️",
		"🎫", "🎟️", "🎪", "🎭", "🎨", "🎬",
		"🎤", "🎧", "🎼", "🎹", "🥁", "🎷",
		"🎺", "🎸", "🎻", "🎲", "♟️", "🎯",
		"🎳", "🎮", "🕹️", "🎰", "🧩", "🪁",
		"🎉", "🎊", "🎈", "🎁", "🎀", "🎆",
		"🎇", "🧨", "🎄", "🎃", "🎍", "🎋"
	));

	private static final List<String> EMOJI_OBJECTS = Collections.unmodifiableList(Arrays.asList(
		"📱", "📲", "💻", "⌨️", "🖥️", "🖨️",
		"🖱️", "💾", "💿", "📀", "📷", "📸",
		"📹", "🎥", "📞", "☎️", "📺", "📻",
		"⏰", "⏱️", "⏲️", "🕰️", "⌚", "🔋",
		"🔌", "💡", "🔦", "🕯️", "🧯", "🛢️",
		"💸", "💵", "💴", "💶", "💷", "💰",
		"💳", "💎", "⚖️", "🔧", "🔨", "⚒️",
		"🛠️", "⛏️", "🔩", "⚙️", "🔗", "⛓️",
		"🧲", "🔫", "💣", "🔪", "⚔️", "🛡️",
		"💊", "💉", "🩺", "🩹", "🌡️", "🧹",
		"🧺", "🧻", "🧼", "🧽", "🔑", "🗝️",
		"🔒", "🔓", "🔏", "🔐", "✉️", "📧",
		"📨", "📩", "📤", "📥", "📦", "📫",
		"📝", "✏️", "✒️", "🖊️", "🖍️", "📁",
		"📂", "📅", "📆", "📇", "📈", "📉",
		"📊", "📋", "📌", "📍", "📎", "📏",
		"📐", "✂️", "🗑️", "📖", "📚", "🔍"
	));

	private static final List<String> EMOJI_SYMBOLS = Collections.unmodifiableList(Arrays.asList(
		"❤️", "🧡", "💛", "💚", "💙", "💜",
		"🖤", "🤍", "🤎", "💔", "❣️", "💕",
		"💞", "💓", "💗", "💖", "💘", "💝",
		"💟", "☮️", "✝️", "☪️", "🕉️", "☸️",
		"✡️", "🔯", "🕎", "☯️", "☦️", "🛐",
		"💢", "💥", "💫", "💦", "💨", "💤",
		"💬", "💭", "🗯️", "💯", "🎵", "🎶",
		"✅", "☑️", "✔️", "❌", "❎", "⭕",
		"❗", "❕", "❓", "❔", "‼️", "⁉️",
		"➕", "➖", "➗", "✖️", "♾️", "💲",
		"♻️", "🔱", "📛", "🔰", "⚠️", "🚸",
		"⛔", "🚫", "🚳", "🚭", "🚯", "🚱",
		"⬆️", "↗️", "➡️", "↘️", "⬇️", "↙️",
		"⬅️", "↖️", "↕️", "↔️", "↩️", "↪️",
		"🔄", "🔃", "🔁", "🔂", "▶️", "⏩",
		"◀️", "⏪", "🔼", "🔽", "⏸️", "⏹️",
		"🔴", "🟠", "🟡", "🟢", "🔵", "🟣",
		"⚫", "⚪", "🟤", "🔺", "🔻", "🔶",
		"🔷", "🔸", "🔹", "💠", "🔘", "🔳",
		"🔲", "🆕", "🆙", "🆒", "🆓", "🆗"
	));

	private static final List<String> EMOJI_FLAGS = Collections.unmodifiableList(Arrays.asList(
		"🇯🇵", "🇺🇸", "🇬🇧", "🇫🇷", "🇩🇪", "🇮🇹",
		"🇪🇸", "🇵🇹", "🇳🇱", "🇧🇪", "🇨🇭", "🇦🇹",
		"🇸🇪", "🇳🇴", "🇩🇰", "🇫🇮", "🇵🇱", "🇨🇿",
		"🇬🇷", "🇹🇷", "🇷🇺", "🇺🇦", "🇰🇷", "🇨🇳",
		"🇹🇼", "🇭🇰", "🇸🇬", "🇹🇭", "🇻🇳", "🇲🇾",
		"🇮🇩", "🇵🇭", "🇮🇳", "🇦🇺", "🇳🇿", "🇨🇦",
		"🇲🇽", "🇧🇷", "🇦🇷", "🇨🇱", "🇨🇴", "🇵🇪",
		"🇪🇬", "🇿🇦", "🇦🇪", "🇸🇦", "🇮🇱", "🇺🇳",
		"🇪🇺", "🏁", "🚩", "🎌", "🏴", "🏳️",
		"🏳️‍🌈", "🏴‍☠️"
	));

	@SuppressWarnings("unchecked")
	private static final List<String>[] EMOJI_SUBCAT_LISTS = new List[] {
		EMOJI_SMILEYS_PEOPLE,
		EMOJI_ANIMALS_NATURE,
		EMOJI_FOOD_DRINK,
		EMOJI_TRAVEL_PLACES,
		EMOJI_ACTIVITIES,
		EMOJI_OBJECTS,
		EMOJI_SYMBOLS,
		EMOJI_FLAGS
	};

	private SymbolCatalog() {
	}

	public static int getColumnCount(final int category) {
		switch (category) {
			case CATEGORY_KAOMOJI:
				return COLS_KAOMOJI;
			case CATEGORY_EMOJI:
				return COLS_EMOJI;
			case CATEGORY_SYMBOL:
			default:
				return COLS_SYMBOL;
		}
	}

	public static String getCategoryTitle(final int category) {
		return getCategoryTitle(category, false);
	}

	public static String getCategoryTitle(final int category, final boolean halfWidth) {
		switch (category) {
			case CATEGORY_KAOMOJI:
				return "顔文字";
			case CATEGORY_EMOJI:
				return "絵文字";
			case CATEGORY_SYMBOL:
			default:
				return halfWidth ? "記号（半角）" : "記号（全角）";
		}
	}

	public static String getCategoryTabLabel(final int category) {
		return getCategoryTabLabel(category, false);
	}

	public static String getCategoryTabLabel(final int category, final boolean halfWidth) {
		switch (category) {
			case CATEGORY_KAOMOJI:
				return "(^-^) 顔文字";
			case CATEGORY_EMOJI:
				return "😄 絵文字";
			case CATEGORY_SYMBOL:
			default:
				return halfWidth ? "?& 記号(半)" : "？！ 記号(全)";
		}
	}

	public static int getNextCategory(final int category) {
		return (normalizeCategory(category) + 1) % CATEGORY_COUNT;
	}

	public static int getPrevCategory(final int category) {
		return (normalizeCategory(category) - 1 + CATEGORY_COUNT) % CATEGORY_COUNT;
	}

	public static int normalizeCategory(final int category) {
		if (category < 0 || category >= CATEGORY_COUNT) {
			return CATEGORY_SYMBOL;
		}
		return category;
	}

	public static int getEmojiSubcategoryCount() {
		return EMOJI_SUBCAT_COUNT;
	}

	public static int normalizeEmojiSubcategory(final int subcategory) {
		if (subcategory < 0 || subcategory >= EMOJI_SUBCAT_COUNT) {
			return EMOJI_SUBCAT_SMILEYS_PEOPLE;
		}
		return subcategory;
	}

	public static int getNextEmojiSubcategory(final int subcategory) {
		return (normalizeEmojiSubcategory(subcategory) + 1) % EMOJI_SUBCAT_COUNT;
	}

	public static int getPrevEmojiSubcategory(final int subcategory) {
		return (normalizeEmojiSubcategory(subcategory) - 1 + EMOJI_SUBCAT_COUNT) % EMOJI_SUBCAT_COUNT;
	}

	public static String getEmojiSubcategoryTitle(final int subcategory) {
		return EMOJI_SUBCAT_TITLES[normalizeEmojiSubcategory(subcategory)];
	}

	public static String getEmojiSubcategoryIcon(final int subcategory) {
		return EMOJI_SUBCAT_ICONS[normalizeEmojiSubcategory(subcategory)];
	}

	public static List<String> getEmojiSubcategoryItems(final int subcategory) {
		return new ArrayList<String>(EMOJI_SUBCAT_LISTS[normalizeEmojiSubcategory(subcategory)]);
	}

	/**
	 * Returns deduplicated items for a category using full-width symbols by default.
	 */
	public static List<String> getItems(final int category, final List<String> extraItems) {
		return getItems(category, false, EMOJI_SUBCAT_SMILEYS_PEOPLE, extraItems);
	}

	/**
	 * Returns deduplicated items for a category, selecting full-width or half-width symbol set
	 * according to {@code halfWidth} when {@code category == CATEGORY_SYMBOL}.
	 */
	public static List<String> getItems(final int category, final boolean halfWidth, final List<String> extraItems) {
		return getItems(category, halfWidth, EMOJI_SUBCAT_SMILEYS_PEOPLE, extraItems);
	}

	/**
	 * Returns deduplicated items for a category, selecting full-width/half-width symbol set
	 * or the requested emoji subcategory.
	 */
	public static List<String> getItems(
			final int category,
			final boolean halfWidth,
			final int emojiSubcategory,
			final List<String> extraItems) {
		final LinkedHashSet<String> merged = new LinkedHashSet<String>();
		switch (normalizeCategory(category)) {
			case CATEGORY_KAOMOJI:
				merged.addAll(DEFAULT_KAOMOJI);
				break;
			case CATEGORY_EMOJI:
				merged.addAll(EMOJI_SUBCAT_LISTS[normalizeEmojiSubcategory(emojiSubcategory)]);
				break;
			case CATEGORY_SYMBOL:
			default:
				merged.addAll(halfWidth ? DEFAULT_HALF_SYMBOLS : DEFAULT_FULL_SYMBOLS);
				break;
		}
		if (extraItems != null) {
			for (final String item : extraItems) {
				if (item != null && !item.isEmpty() && !containsLegacyPua(item)) {
					merged.add(item);
				}
			}
		}
		return new ArrayList<String>(merged);
	}

	public static List<String> getDefaultUnicodeEmojiList() {
		final LinkedHashSet<String> all = new LinkedHashSet<String>();
		for (final List<String> list : EMOJI_SUBCAT_LISTS) {
			all.addAll(list);
		}
		return new ArrayList<String>(all);
	}

	/**
	 * Checks whether a string contains legacy Android 2.x Private Use Area emoji
	 * codepoints (U+FE000..U+FEFFF or U+E000..U+F8FF) that render as tofu on modern Android.
	 */
	public static boolean containsLegacyPua(final String s) {
		if (s == null) {
			return false;
		}
		int i = 0;
		final int len = s.length();
		while (i < len) {
			final int cp = s.codePointAt(i);
			if ((cp >= 0xFE000 && cp <= 0xFEFFF) || (cp >= 0xE000 && cp <= 0xF8FF)) {
				return true;
			}
			i += Character.charCount(cp);
		}
		return false;
	}
}
