package com.hyperwnn.input;

import android.content.SharedPreferences;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link ClipboardHistoryStore}, {@link TemplatePhraseStore},
 * and the 1-row mini-key menu XML layout definitions.
 */
public class MiniBarMenuStoreTest {

	private static final class InMemoryPrefs implements SharedPreferences {
		private final Map<String, Object> mMap = new HashMap<String, Object>();

		@Override public Map<String, ?> getAll() { return new HashMap<String, Object>(mMap); }
		@Override public String getString(String key, String defValue) {
			final Object v = mMap.get(key);
			return (v instanceof String) ? (String) v : defValue;
		}
		@Override public Set<String> getStringSet(String key, Set<String> defValues) { return defValues; }
		@Override public int getInt(String key, int defValue) { return defValue; }
		@Override public long getLong(String key, long defValue) { return defValue; }
		@Override public float getFloat(String key, float defValue) { return defValue; }
		@Override public boolean getBoolean(String key, boolean defValue) { return defValue; }
		@Override public boolean contains(String key) { return mMap.containsKey(key); }
		@Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
		@Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

		@Override
		public Editor edit() {
			return new Editor() {
				@Override public Editor putString(String k, String v) { mMap.put(k, v); return this; }
				@Override public Editor putStringSet(String k, Set<String> v) { mMap.put(k, v); return this; }
				@Override public Editor putInt(String k, int v) { mMap.put(k, v); return this; }
				@Override public Editor putLong(String k, long v) { mMap.put(k, v); return this; }
				@Override public Editor putFloat(String k, float v) { mMap.put(k, v); return this; }
				@Override public Editor putBoolean(String k, boolean v) { mMap.put(k, v); return this; }
				@Override public Editor remove(String k) { mMap.remove(k); return this; }
				@Override public Editor clear() { mMap.clear(); return this; }
				@Override public boolean commit() { return true; }
				@Override public void apply() {}
			};
		}
	}

	@Test
	public void clipboardHistory_recordsDeduplicatesCapsAndClears() {
		final InMemoryPrefs pref = new InMemoryPrefs();
		assertTrue(ClipboardHistoryStore.loadHistory(pref).isEmpty());

		// Blank clips are ignored
		ClipboardHistoryStore.recordClip(pref, "   \n  ");
		assertTrue(ClipboardHistoryStore.loadHistory(pref).isEmpty());

		ClipboardHistoryStore.recordClip(pref, "first");
		ClipboardHistoryStore.recordClip(pref, "line1\nline2");
		ClipboardHistoryStore.recordClip(pref, "first"); // Moves to top

		assertEquals(Arrays.asList("first", "line1\nline2"), ClipboardHistoryStore.loadHistory(pref));

		// Exceeding MAX_ITEMS evicts oldest entries
		for (int i = 0; i < ClipboardHistoryStore.MAX_ITEMS + 5; i++) {
			ClipboardHistoryStore.recordClip(pref, "clip-" + i);
		}
		final List<String> capped = ClipboardHistoryStore.loadHistory(pref);
		assertEquals(ClipboardHistoryStore.MAX_ITEMS, capped.size());
		assertEquals("clip-" + (ClipboardHistoryStore.MAX_ITEMS + 4), capped.get(0));

		ClipboardHistoryStore.clearHistory(pref);
		assertTrue(ClipboardHistoryStore.loadHistory(pref).isEmpty());
	}

	@Test
	public void templatePhraseStore_defaultsCrudAndReset() {
		final InMemoryPrefs pref = new InMemoryPrefs();
		final List<String> initial = TemplatePhraseStore.loadPhrases(pref);
		assertEquals(TemplatePhraseStore.DEFAULT_PHRASES.length, initial.size());
		assertEquals("よろしくお願いします。", initial.get(0));

		// Add
		TemplatePhraseStore.addPhrase(pref, "会議室に移動しました。");
		List<String> afterAdd = TemplatePhraseStore.loadPhrases(pref);
		assertEquals("会議室に移動しました。", afterAdd.get(0));
		assertEquals(TemplatePhraseStore.DEFAULT_PHRASES.length + 1, afterAdd.size());

		// Update
		TemplatePhraseStore.updatePhrase(pref, 0, "A会議室に移動しました。");
		assertEquals("A会議室に移動しました。", TemplatePhraseStore.loadPhrases(pref).get(0));

		// Remove
		TemplatePhraseStore.removePhrase(pref, 0);
		assertEquals("よろしくお願いします。", TemplatePhraseStore.loadPhrases(pref).get(0));

		// Reset
		TemplatePhraseStore.resetToDefaults(pref);
		assertEquals(TemplatePhraseStore.DEFAULT_PHRASES.length, TemplatePhraseStore.loadPhrases(pref).size());
	}

	@Test
	public void oneRowMiniKeyXmls_replaceUserSymbolWithMenuKey() throws Exception {
		File xmlDir = new File("src/main/res/xml");
		if (!xmlDir.isDirectory()) {
			xmlDir = new File("app/src/main/res/xml");
		}
		assertTrue("xml dir should exist", xmlDir.isDirectory());
		final File[] files = xmlDir.listFiles();
		assertNotNull(files);

		int checked = 0;
		for (final File f : files) {
			if (!f.getName().startsWith("key_subten_qwerty_") || !f.getName().endsWith(".xml")) {
				continue;
			}
			checked++;
			final String content = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
			final int idxMenu = content.indexOf("android:codes=\"-290\"");
			final int idxMode = content.indexOf("android:codes=\"-237\"");
			final int idxSym = content.indexOf("android:codes=\"-106\"");
			assertTrue(f.getName() + " must contain mini-bar menu key (-290)", idxMenu >= 0);
			assertTrue(f.getName() + " must contain mode key (-237)", idxMode >= 0);
			assertTrue(f.getName() + " must contain symbol key (-106)", idxSym >= 0);
			assertTrue(f.getName() + " must order keys as Menu -> Mode -> Symbol",
				idxMenu < idxMode && idxMode < idxSym);
			assertTrue(f.getName() + " must reference key_minibar_menu icon", content.contains("@drawable/key_minibar_menu"));
			assertFalse(f.getName() + " must not contain legacy usersymbol key", content.contains("key_usersymbol_"));
		}
		assertEquals(30, checked);
	}

	@Test
	public void batchPermissions_includeContactsAndCallLog() {
		final List<String> perms = Arrays.asList(MiniMenuPermissionActivity.REQUIRED_PERMISSIONS);
		assertEquals(2, perms.size());
		assertTrue(perms.contains(android.Manifest.permission.READ_CONTACTS));
		assertTrue(perms.contains(android.Manifest.permission.READ_CALL_LOG));
	}

	@Test
	public void unifiedCandidatePanelSizing_fitsFiveRowsWithinMiniMenuHeightOnCompactScreen() {
		// Compact flip phone: 480x640, density ~1.333 (tvdpi)
		final float d = 4.0f / 3.0f;
		final int panelPx = TextCandidatesViewManager.computeUnifiedPanelHeightPx(640, false, d);
		final int miniBarPx = Math.round(50f * d);
		final int headerAndPadPx = Math.round(31f * d);
		final int gridPx = TextCandidatesViewManager.computeUnifiedGridHeightPx(640, false, d, true);

		// Panel matches MiniBarMenuView / SymbolPickerView (~236dp = ~315px)
		assertEquals(Math.round(236f * d), panelPx);
		assertEquals(panelPx - miniBarPx - headerAndPadPx, gridPx);

		// 5 rows with default 40dp preferred height should shrink cleanly to fit inside gridPx
		final int preferredRowPx = Math.round(40f * d);
		final int fittedRowPx = TextCandidatesViewManager.computeFittedRowHeightPx(preferredRowPx, gridPx, 5, d);
		assertTrue("5 fitted rows must fit inside unified grid height", fittedRowPx * 5 <= gridPx);
		assertTrue("fitted row must remain readable (>= 28dp)", fittedRowPx >= Math.round(28f * d));
		assertTrue("total height (5 rows + header + miniBar) must not exceed unified panel height",
			fittedRowPx * 5 + headerAndPadPx + miniBarPx <= panelPx);
	}

	@Test
	public void unifiedCandidatePanelSizing_preservesPreferredRowHeightOnTallPhone() {
		// Tall smartphone: 1080x2400, density 3.0 (xxhdpi)
		final float d = 3.0f;
		final int panelPx = TextCandidatesViewManager.computeUnifiedPanelHeightPx(2400, false, d);
		final int gridPx = TextCandidatesViewManager.computeUnifiedGridHeightPx(2400, false, d, true);

		assertEquals(Math.round(336f * d), panelPx);
		final int preferredRowPx = Math.round(40f * d);
		final int fittedRowPx = TextCandidatesViewManager.computeFittedRowHeightPx(preferredRowPx, gridPx, 5, d);
		assertEquals("Tall phone should keep full preferred row height", preferredRowPx, fittedRowPx);
	}

	@Test
	public void clipboardHistory_pinSurvivesClearEvictionAndCanBeDeleted() {
		final InMemoryPrefs pref = new InMemoryPrefs();
		ClipboardHistoryStore.recordClip(pref, "old");
		ClipboardHistoryStore.recordClip(pref, "important");
		ClipboardHistoryStore.recordClip(pref, "latest");

		// Pin "important" -> moves to top
		assertTrue(ClipboardHistoryStore.togglePin(pref, "important"));
		assertTrue(ClipboardHistoryStore.isPinned(pref, "important"));
		assertEquals(Arrays.asList("important", "latest", "old"), ClipboardHistoryStore.loadHistory(pref));

		// Recording > MAX_ITEMS clips must NEVER evict pinned items
		for (int i = 0; i < ClipboardHistoryStore.MAX_ITEMS + 5; i++) {
			ClipboardHistoryStore.recordClip(pref, "bulk-" + i);
		}
		final List<String> afterBulk = ClipboardHistoryStore.loadHistory(pref);
		assertEquals(ClipboardHistoryStore.MAX_ITEMS, afterBulk.size());
		assertEquals("important", afterBulk.get(0));
		assertTrue(ClipboardHistoryStore.isPinned(pref, "important"));

		// Clear history must keep pinned items and remove unpinned ones
		ClipboardHistoryStore.clearHistory(pref);
		assertEquals(Collections.singletonList("important"), ClipboardHistoryStore.loadHistory(pref));
		assertTrue(ClipboardHistoryStore.isPinned(pref, "important"));

		// Pin a second item, verify order & explicit delete of pinned item
		ClipboardHistoryStore.recordClip(pref, "temp");
		assertTrue(ClipboardHistoryStore.togglePin(pref, "temp"));
		assertEquals(Arrays.asList("temp", "important"), ClipboardHistoryStore.loadHistory(pref));

		ClipboardHistoryStore.removeItem(pref, "important");
		assertFalse(ClipboardHistoryStore.isPinned(pref, "important"));
		assertEquals(Collections.singletonList("temp"), ClipboardHistoryStore.loadHistory(pref));

		// Unpin moves item back to normal history, then clearHistory removes it
		assertFalse(ClipboardHistoryStore.togglePin(pref, "temp"));
		assertFalse(ClipboardHistoryStore.isPinned(pref, "temp"));
		assertEquals(Collections.singletonList("temp"), ClipboardHistoryStore.loadHistory(pref));
		ClipboardHistoryStore.clearHistory(pref);
		assertTrue(ClipboardHistoryStore.loadHistory(pref).isEmpty());
	}
}
