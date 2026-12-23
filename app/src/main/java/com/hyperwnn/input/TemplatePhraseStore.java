package com.hyperwnn.input;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Persistent template phrase (定型文) store with practical Japanese defaults.
 * Supports loading, adding, updating, deleting, and resetting to defaults.
 */
public final class TemplatePhraseStore {

	public static final String PREF_KEY_TEMPLATES = "minibar_template_phrases_v1";
	public static final int MAX_TEMPLATES = 50;
	private static final String DELIMITER = "\u001F";

	public static final String[] DEFAULT_PHRASES = new String[] {
		"よろしくお願いします。",
		"ありがとうございます。",
		"お疲れ様です。",
		"承知いたしました。",
		"少々お待ちください。",
		"今向かっています。",
		"後ほど折り返しご連絡いたします。",
		"申し訳ございません。",
		"お世話になっております。",
		"ご確認よろしくお願いいたします。"
	};

	private TemplatePhraseStore() {}

	public static List<String> getDefaultPhrases() {
		return new ArrayList<String>(Arrays.asList(DEFAULT_PHRASES));
	}

	public static List<String> loadPhrases(final SharedPreferences pref) {
		if (pref == null || !pref.contains(PREF_KEY_TEMPLATES)) {
			return getDefaultPhrases();
		}
		final String raw = pref.getString(PREF_KEY_TEMPLATES, null);
		if (raw == null) {
			return getDefaultPhrases();
		}
		return deserialize(raw);
	}

	public static List<String> addPhrase(final SharedPreferences pref, final String phrase) {
		final List<String> list = loadPhrases(pref);
		if (phrase == null || phrase.trim().isEmpty()) {
			return list;
		}
		final String sanitized = phrase.replace(DELIMITER, "").trim();
		if (sanitized.isEmpty()) {
			return list;
		}
		list.remove(sanitized);
		list.add(0, sanitized);
		while (list.size() > MAX_TEMPLATES) {
			list.remove(list.size() - 1);
		}
		savePhrases(pref, list);
		return list;
	}

	public static List<String> updatePhrase(final SharedPreferences pref, final int index, final String phrase) {
		final List<String> list = loadPhrases(pref);
		if (phrase == null || phrase.trim().isEmpty()) {
			return list;
		}
		final String sanitized = phrase.replace(DELIMITER, "").trim();
		if (!sanitized.isEmpty() && index >= 0 && index < list.size()) {
			list.set(index, sanitized);
			savePhrases(pref, list);
		}
		return list;
	}

	public static List<String> removePhrase(final SharedPreferences pref, final int index) {
		final List<String> list = loadPhrases(pref);
		if (index >= 0 && index < list.size()) {
			list.remove(index);
			savePhrases(pref, list);
		}
		return list;
	}

	public static List<String> resetToDefaults(final SharedPreferences pref) {
		final List<String> defaults = getDefaultPhrases();
		savePhrases(pref, defaults);
		return defaults;
	}

	public static String serialize(final List<String> list) {
		if (list == null || list.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder();
		final int limit = Math.min(list.size(), MAX_TEMPLATES);
		for (int i = 0; i < limit; i++) {
			final String raw = list.get(i);
			if (raw == null) {
				continue;
			}
			final String sanitized = raw.replace(DELIMITER, "").trim();
			if (sanitized.isEmpty()) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(DELIMITER);
			}
			sb.append(sanitized);
		}
		return sb.toString();
	}

	public static List<String> deserialize(final String raw) {
		final List<String> list = new ArrayList<String>();
		if (raw == null || raw.isEmpty()) {
			return list;
		}
		final String[] parts = raw.split(DELIMITER, -1);
		for (int i = 0; i < parts.length && list.size() < MAX_TEMPLATES; i++) {
			final String s = parts[i].trim();
			if (!s.isEmpty()) {
				list.add(s);
			}
		}
		return list;
	}

	public static void savePhrases(final SharedPreferences pref, final List<String> list) {
		if (pref == null) {
			return;
		}
		pref.edit().putString(PREF_KEY_TEMPLATES, serialize(list)).apply();
	}
}
