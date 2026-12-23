package com.hyperwnn.input;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent MRU clipboard history store backed by SharedPreferences.
 * Keeps up to {@link #MAX_ITEMS} non-blank text clips with newest-first deduplication.
 */
public final class ClipboardHistoryStore {

	public static final String PREF_KEY_HISTORY = "minibar_clipboard_history_v1";
	public static final int MAX_ITEMS = 30;
	public static final int MAX_ITEM_LENGTH = 2000;
	private static final String DELIMITER = "\u001F";

	private ClipboardHistoryStore() {}

	public static List<String> loadHistory(final SharedPreferences pref) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		return deserialize(pref.getString(PREF_KEY_HISTORY, ""));
	}

	public static List<String> recordClip(final SharedPreferences pref, final String rawText) {
		final List<String> list = loadHistory(pref);
		final String normalized = normalizeClip(rawText);
		if (normalized == null) {
			return list;
		}
		list.remove(normalized);
		list.add(0, normalized);
		while (list.size() > MAX_ITEMS) {
			list.remove(list.size() - 1);
		}
		saveHistory(pref, list);
		return list;
	}

	public static List<String> removeAt(final SharedPreferences pref, final int index) {
		final List<String> list = loadHistory(pref);
		if (index >= 0 && index < list.size()) {
			list.remove(index);
			saveHistory(pref, list);
		}
		return list;
	}

	public static void clearHistory(final SharedPreferences pref) {
		if (pref == null) {
			return;
		}
		pref.edit().remove(PREF_KEY_HISTORY).apply();
	}

	public static String captureCurrentClipboard(final Context context, final SharedPreferences pref) {
		final String current = readPrimaryClipboardText(context);
		if (current != null && pref != null) {
			recordClip(pref, current);
		}
		return current;
	}

	public static String readPrimaryClipboardText(final Context context) {
		if (context == null) {
			return null;
		}
		try {
			final ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
			if (cm == null || !cm.hasPrimaryClip()) {
				return null;
			}
			final ClipData clip = cm.getPrimaryClip();
			if (clip == null || clip.getItemCount() == 0) {
				return null;
			}
			final ClipData.Item item = clip.getItemAt(0);
			if (item == null) {
				return null;
			}
			final CharSequence cs = item.coerceToText(context);
			return (cs != null) ? normalizeClip(cs.toString()) : null;
		} catch (final Exception ignored) {
			return null;
		}
	}

	public static String normalizeClip(final String text) {
		if (text == null) {
			return null;
		}
		final String sanitized = text.replace(DELIMITER, "");
		if (sanitized.trim().isEmpty()) {
			return null;
		}
		if (sanitized.length() > MAX_ITEM_LENGTH) {
			return sanitized.substring(0, MAX_ITEM_LENGTH);
		}
		return sanitized;
	}

	public static String serialize(final List<String> list) {
		if (list == null || list.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder();
		final int limit = Math.min(list.size(), MAX_ITEMS);
		for (int i = 0; i < limit; i++) {
			final String item = normalizeClip(list.get(i));
			if (item == null) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(DELIMITER);
			}
			sb.append(item);
		}
		return sb.toString();
	}

	public static List<String> deserialize(final String raw) {
		final List<String> result = new ArrayList<String>();
		if (raw == null || raw.isEmpty()) {
			return result;
		}
		final String[] parts = raw.split(DELIMITER, -1);
		for (int i = 0; i < parts.length && result.size() < MAX_ITEMS; i++) {
			final String item = normalizeClip(parts[i]);
			if (item != null && !result.contains(item)) {
				result.add(item);
			}
		}
		return result;
	}

	private static void saveHistory(final SharedPreferences pref, final List<String> list) {
		if (pref == null) {
			return;
		}
		pref.edit().putString(PREF_KEY_HISTORY, serialize(list)).apply();
	}
}
