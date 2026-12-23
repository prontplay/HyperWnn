package com.hyperwnn.input;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent MRU (Most Recently Used) history store for symbols, kaomoji, and emoji.
 *
 * Stored in default SharedPreferences using a control-character delimiter so any
 * printable symbol, kaomoji, or multi-codepoint emoji sequence is preserved safely.
 */
public final class SymbolHistoryStore {

	public static final String PREF_KEY_HISTORY = "symbol_picker_history_v1";
	public static final String PREF_KEY_LAST_CATEGORY = "symbol_picker_last_category_v1";
	public static final String PREF_KEY_LAST_EMOJI_SUBCATEGORY = "symbol_picker_last_emoji_subcat_v1";
	public static final int MAX_HISTORY = 24;
	private static final String DELIMITER = "\u001F"; // ASCII Unit Separator

	private SymbolHistoryStore() {
	}

	public static List<String> loadHistory(final SharedPreferences pref) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		return deserialize(pref.getString(PREF_KEY_HISTORY, ""));
	}

	public static List<String> recordUsage(final SharedPreferences pref, final String item) {
		final List<String> list = loadHistory(pref);
		final List<String> updated = addToHistoryList(list, item, MAX_HISTORY);
		if (pref != null) {
			pref.edit().putString(PREF_KEY_HISTORY, serialize(updated)).apply();
		}
		return updated;
	}

	public static List<String> removeItem(final SharedPreferences pref, final String item) {
		final List<String> list = loadHistory(pref);
		final List<String> updated = removeFromHistoryList(list, item);
		if (pref != null) {
			if (updated.isEmpty()) {
				pref.edit().remove(PREF_KEY_HISTORY).apply();
			} else {
				pref.edit().putString(PREF_KEY_HISTORY, serialize(updated)).apply();
			}
		}
		return updated;
	}

	public static void clearHistory(final SharedPreferences pref) {
		if (pref != null) {
			pref.edit().remove(PREF_KEY_HISTORY).apply();
		}
	}

	public static int loadLastCategory(final SharedPreferences pref) {
		if (pref == null) {
			return SymbolCatalog.CATEGORY_SYMBOL;
		}
		return SymbolCatalog.normalizeCategory(pref.getInt(PREF_KEY_LAST_CATEGORY, SymbolCatalog.CATEGORY_SYMBOL));
	}

	public static void saveLastCategory(final SharedPreferences pref, final int category) {
		if (pref != null) {
			pref.edit().putInt(PREF_KEY_LAST_CATEGORY, SymbolCatalog.normalizeCategory(category)).apply();
		}
	}

	public static int loadLastEmojiSubcategory(final SharedPreferences pref) {
		if (pref == null) {
			return SymbolCatalog.EMOJI_SUBCAT_SMILEYS_PEOPLE;
		}
		return SymbolCatalog.normalizeEmojiSubcategory(
				pref.getInt(PREF_KEY_LAST_EMOJI_SUBCATEGORY, SymbolCatalog.EMOJI_SUBCAT_SMILEYS_PEOPLE));
	}

	public static void saveLastEmojiSubcategory(final SharedPreferences pref, final int subcategory) {
		if (pref != null) {
			pref.edit().putInt(
					PREF_KEY_LAST_EMOJI_SUBCATEGORY,
					SymbolCatalog.normalizeEmojiSubcategory(subcategory)).apply();
		}
	}

	public static List<String> addToHistoryList(final List<String> current, final String item, final int maxItems) {
		final List<String> result = new ArrayList<String>();
		if (item == null || item.isEmpty()) {
			if (current != null) {
				result.addAll(current);
			}
			return result;
		}
		final String sanitized = item.replace(DELIMITER, "");
		if (sanitized.isEmpty()) {
			if (current != null) {
				result.addAll(current);
			}
			return result;
		}
		result.add(sanitized);
		if (current != null) {
			for (final String existing : current) {
				if (existing != null && !existing.isEmpty() && !existing.equals(sanitized)) {
					if (result.size() >= maxItems) {
						break;
					}
					result.add(existing);
				}
			}
		}
		return result;
	}

	public static List<String> removeFromHistoryList(final List<String> current, final String item) {
		final List<String> result = new ArrayList<String>();
		if (current == null || current.isEmpty()) {
			return result;
		}
		final String sanitized = (item != null) ? item.replace(DELIMITER, "") : null;
		for (final String existing : current) {
			if (existing != null && !existing.isEmpty() && !existing.equals(sanitized)) {
				result.add(existing);
			}
		}
		return result;
	}

	public static String serialize(final List<String> items) {
		if (items == null || items.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder();
		for (int i = 0; i < items.size(); i++) {
			final String s = items.get(i);
			if (s == null || s.isEmpty()) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(DELIMITER);
			}
			sb.append(s.replace(DELIMITER, ""));
		}
		return sb.toString();
	}

	public static List<String> deserialize(final String raw) {
		final List<String> list = new ArrayList<String>();
		if (raw == null || raw.isEmpty()) {
			return list;
		}
		final String[] parts = raw.split(DELIMITER, -1);
		for (final String part : parts) {
			if (part != null && !part.isEmpty() && !list.contains(part)) {
				list.add(part);
				if (list.size() >= MAX_HISTORY) {
					break;
				}
			}
		}
		return list;
	}
}
