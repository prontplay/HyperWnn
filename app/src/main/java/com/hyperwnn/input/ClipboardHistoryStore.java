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
 * Pinned clips always appear at the top, are never evicted by normal history rotation,
 * and survive {@link #clearHistory(SharedPreferences)}.
 */
public final class ClipboardHistoryStore {

	public static final String PREF_KEY_HISTORY = "minibar_clipboard_history_v1";
	public static final String PREF_KEY_PINNED = "minibar_clipboard_pinned_v1";
	public static final int MAX_ITEMS = 30;
	public static final int MAX_ITEM_LENGTH = 2000;
	private static final String DELIMITER = "\u001F";

	private ClipboardHistoryStore() {}

	public static List<String> loadPinned(final SharedPreferences pref) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		return deserialize(pref.getString(PREF_KEY_PINNED, ""));
	}

	public static boolean isPinned(final SharedPreferences pref, final String rawText) {
		final String normalized = normalizeClip(rawText);
		if (normalized == null || pref == null) {
			return false;
		}
		return loadPinned(pref).contains(normalized);
	}

	/**
	 * Loads clipboard items with pinned clips first (MRU within pinned),
	 * followed by unpinned clips (MRU within unpinned), deduplicated and capped at {@link #MAX_ITEMS}.
	 */
	public static List<String> loadHistory(final SharedPreferences pref) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		final List<String> pinned = loadPinned(pref);
		final List<String> rawHistory = deserialize(pref.getString(PREF_KEY_HISTORY, ""));
		final List<String> merged = new ArrayList<String>();
		for (final String p : pinned) {
			if (!merged.contains(p)) {
				merged.add(p);
			}
			if (merged.size() >= MAX_ITEMS) {
				return merged;
			}
		}
		for (final String h : rawHistory) {
			if (!merged.contains(h)) {
				merged.add(h);
			}
			if (merged.size() >= MAX_ITEMS) {
				break;
			}
		}
		return merged;
	}

	private static List<String> loadUnpinned(final SharedPreferences pref, final List<String> pinned) {
		final List<String> rawHistory = (pref != null)
				? deserialize(pref.getString(PREF_KEY_HISTORY, ""))
				: new ArrayList<String>();
		final List<String> unpinned = new ArrayList<String>();
		for (final String h : rawHistory) {
			if (!pinned.contains(h) && !unpinned.contains(h)) {
				unpinned.add(h);
			}
		}
		return unpinned;
	}

	public static List<String> recordClip(final SharedPreferences pref, final String rawText) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		final String normalized = normalizeClip(rawText);
		final List<String> pinned = loadPinned(pref);
		final List<String> unpinned = loadUnpinned(pref, pinned);
		if (normalized == null) {
			return loadHistory(pref);
		}
		if (pinned.contains(normalized)) {
			pinned.remove(normalized);
			pinned.add(0, normalized);
			savePinned(pref, pinned);
		} else {
			unpinned.remove(normalized);
			unpinned.add(0, normalized);
			final int maxUnpinned = Math.max(0, MAX_ITEMS - pinned.size());
			while (unpinned.size() > maxUnpinned) {
				unpinned.remove(unpinned.size() - 1);
			}
			saveCombinedHistory(pref, pinned, unpinned);
		}
		return loadHistory(pref);
	}

	/**
	 * Toggles pin state for the given clip.
	 *
	 * @return {@code true} if the item is now pinned, {@code false} if unpinned.
	 */
	public static boolean togglePin(final SharedPreferences pref, final String rawText) {
		if (pref == null) {
			return false;
		}
		final String normalized = normalizeClip(rawText);
		if (normalized == null) {
			return false;
		}
		final List<String> pinned = loadPinned(pref);
		final List<String> unpinned = loadUnpinned(pref, pinned);
		if (pinned.contains(normalized)) {
			pinned.remove(normalized);
			unpinned.remove(normalized);
			unpinned.add(0, normalized);
			final int maxUnpinned = Math.max(0, MAX_ITEMS - pinned.size());
			while (unpinned.size() > maxUnpinned) {
				unpinned.remove(unpinned.size() - 1);
			}
			saveBoth(pref, pinned, unpinned);
			return false;
		} else {
			unpinned.remove(normalized);
			pinned.remove(normalized);
			pinned.add(0, normalized);
			while (pinned.size() > MAX_ITEMS) {
				pinned.remove(pinned.size() - 1);
			}
			final int maxUnpinned = Math.max(0, MAX_ITEMS - pinned.size());
			while (unpinned.size() > maxUnpinned) {
				unpinned.remove(unpinned.size() - 1);
			}
			saveBoth(pref, pinned, unpinned);
			return true;
		}
	}

	public static List<String> removeItem(final SharedPreferences pref, final String rawText) {
		if (pref == null) {
			return new ArrayList<String>();
		}
		final String normalized = normalizeClip(rawText);
		if (normalized == null) {
			return loadHistory(pref);
		}
		final List<String> pinned = loadPinned(pref);
		final List<String> unpinned = loadUnpinned(pref, pinned);
		final boolean changedPinned = pinned.remove(normalized);
		final boolean changedUnpinned = unpinned.remove(normalized);
		if (changedPinned || changedUnpinned) {
			saveBoth(pref, pinned, unpinned);
		}
		return loadHistory(pref);
	}

	public static List<String> removeAt(final SharedPreferences pref, final int index) {
		final List<String> list = loadHistory(pref);
		if (index >= 0 && index < list.size()) {
			return removeItem(pref, list.get(index));
		}
		return list;
	}

	/**
	 * Clears all unpinned clipboard history items while preserving pinned items.
	 */
	public static void clearHistory(final SharedPreferences pref) {
		if (pref == null) {
			return;
		}
		final List<String> pinned = loadPinned(pref);
		final SharedPreferences.Editor editor = pref.edit();
		if (pinned.isEmpty()) {
			editor.remove(PREF_KEY_HISTORY);
		} else {
			editor.putString(PREF_KEY_HISTORY, serialize(pinned));
		}
		editor.apply();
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

	private static void savePinned(final SharedPreferences pref, final List<String> pinned) {
		if (pref == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		if (pinned.isEmpty()) {
			editor.remove(PREF_KEY_PINNED);
		} else {
			editor.putString(PREF_KEY_PINNED, serialize(pinned));
		}
		editor.apply();
	}

	private static void saveCombinedHistory(final SharedPreferences pref, final List<String> pinned, final List<String> unpinned) {
		if (pref == null) {
			return;
		}
		final List<String> combined = new ArrayList<String>(pinned);
		for (final String u : unpinned) {
			if (!combined.contains(u) && combined.size() < MAX_ITEMS) {
				combined.add(u);
			}
		}
		final SharedPreferences.Editor editor = pref.edit();
		if (combined.isEmpty()) {
			editor.remove(PREF_KEY_HISTORY);
		} else {
			editor.putString(PREF_KEY_HISTORY, serialize(combined));
		}
		editor.apply();
	}

	private static void saveBoth(final SharedPreferences pref, final List<String> pinned, final List<String> unpinned) {
		if (pref == null) {
			return;
		}
		final List<String> combined = new ArrayList<String>(pinned);
		for (final String u : unpinned) {
			if (!combined.contains(u) && combined.size() < MAX_ITEMS) {
				combined.add(u);
			}
		}
		final SharedPreferences.Editor editor = pref.edit();
		if (pinned.isEmpty()) {
			editor.remove(PREF_KEY_PINNED);
		} else {
			editor.putString(PREF_KEY_PINNED, serialize(pinned));
		}
		if (combined.isEmpty()) {
			editor.remove(PREF_KEY_HISTORY);
		} else {
			editor.putString(PREF_KEY_HISTORY, serialize(combined));
		}
		editor.apply();
	}
}
