package com.hyperwnn.input;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link SymbolCatalog}, {@link SymbolHistoryStore}, and {@link SymbolPickerNavigation}.
 */
public class SymbolPickerTest {

	@Test
	public void catalog_providesThreeCategoriesWithNoLegacyPuaEmoji() {
		final List<String> symbols = SymbolCatalog.getItems(SymbolCatalog.CATEGORY_SYMBOL, null);
		final List<String> kaomoji = SymbolCatalog.getItems(SymbolCatalog.CATEGORY_KAOMOJI, null);
		final List<String> emoji = SymbolCatalog.getItems(SymbolCatalog.CATEGORY_EMOJI, null);

		assertTrue(symbols.size() >= 60);
		assertTrue(kaomoji.size() >= 30);
		assertTrue(emoji.size() >= 100);

		assertEquals(6, SymbolCatalog.getColumnCount(SymbolCatalog.CATEGORY_SYMBOL));
		assertEquals(3, SymbolCatalog.getColumnCount(SymbolCatalog.CATEGORY_KAOMOJI));
		assertEquals(6, SymbolCatalog.getColumnCount(SymbolCatalog.CATEGORY_EMOJI));

		for (final String e : emoji) {
			assertFalse("Emoji must not contain legacy PUA codepoints: " + e, SymbolCatalog.containsLegacyPua(e));
		}

		// Legacy PUA entries passed via extras are filtered out
		final String legacyPua = "\udbba\udf29"; // U+FEB29
		assertTrue(SymbolCatalog.containsLegacyPua(legacyPua));
		final List<String> merged = SymbolCatalog.getItems(
				SymbolCatalog.CATEGORY_SYMBOL,
				Arrays.asList("★", "⌘", legacyPua));
		assertTrue(merged.contains("⌘"));
		assertFalse(merged.contains(legacyPua));
		assertEquals(merged.indexOf("★"), merged.lastIndexOf("★"));
	}

	@Test
	public void catalog_categoryCyclingWrapsCleanly() {
		assertEquals(SymbolCatalog.CATEGORY_KAOMOJI, SymbolCatalog.getNextCategory(SymbolCatalog.CATEGORY_SYMBOL));
		assertEquals(SymbolCatalog.CATEGORY_EMOJI, SymbolCatalog.getNextCategory(SymbolCatalog.CATEGORY_KAOMOJI));
		assertEquals(SymbolCatalog.CATEGORY_SYMBOL, SymbolCatalog.getNextCategory(SymbolCatalog.CATEGORY_EMOJI));

		assertEquals(SymbolCatalog.CATEGORY_EMOJI, SymbolCatalog.getPrevCategory(SymbolCatalog.CATEGORY_SYMBOL));
		assertEquals(SymbolCatalog.CATEGORY_SYMBOL, SymbolCatalog.getPrevCategory(SymbolCatalog.CATEGORY_KAOMOJI));
	}

	@Test
	public void historyStore_mruDedupLimitAndRoundTrip() {
		List<String> history = Collections.emptyList();
		history = SymbolHistoryStore.addToHistoryList(history, "★", 4);
		history = SymbolHistoryStore.addToHistoryList(history, "(^-^)", 4);
		history = SymbolHistoryStore.addToHistoryList(history, "😄", 4);
		history = SymbolHistoryStore.addToHistoryList(history, "★", 4); // Move existing to front

		assertEquals(Arrays.asList("★", "😄", "(^-^)"), history);

		history = SymbolHistoryStore.addToHistoryList(history, "❤️", 4);
		history = SymbolHistoryStore.addToHistoryList(history, "♪", 4); // Evicts oldest "(^-^)"
		assertEquals(Arrays.asList("♪", "❤️", "★", "😄"), history);

		final String serialized = SymbolHistoryStore.serialize(history);
		final List<String> restored = SymbolHistoryStore.deserialize(serialized);
		assertEquals(history, restored);
	}

	@Test
	public void navigation_skipsEmptyHistoryAndTraversesAllZones() {
		final SymbolPickerNavigation nav = new SymbolPickerNavigation(SymbolPickerNavigation.ZONE_GRID, 0);

		// When history is empty, opening focuses grid[0]
		nav.resetForOpen(0, 18);
		assertEquals(SymbolPickerNavigation.ZONE_GRID, nav.zone);
		assertEquals(0, nav.index);

		// Moving up from first grid row with empty history goes straight to active category tab
		nav.moveUp(SymbolCatalog.CATEGORY_KAOMOJI, 0, 18, 3);
		assertEquals(SymbolPickerNavigation.ZONE_CATEGORY, nav.zone);
		assertEquals(SymbolCatalog.CATEGORY_KAOMOJI, nav.index);

		// Moving right on category wraps 1 -> 2 -> 0
		nav.moveRight(0, 18, 3);
		assertEquals(SymbolCatalog.CATEGORY_EMOJI, nav.index);
		nav.moveRight(0, 18, 3);
		assertEquals(SymbolCatalog.CATEGORY_SYMBOL, nav.index);

		// When history has items, opening focuses history[0]
		nav.resetForOpen(5, 18);
		assertEquals(SymbolPickerNavigation.ZONE_HISTORY, nav.zone);
		assertEquals(0, nav.index);

		// Right on history moves to index 1, then Down moves to grid row 0
		nav.moveRight(5, 18, 6);
		assertEquals(1, nav.index);
		nav.moveDown(SymbolCatalog.CATEGORY_SYMBOL, 5, 18, 6);
		assertEquals(SymbolPickerNavigation.ZONE_GRID, nav.zone);
		assertEquals(1, nav.index);

		// Down across rows: 1 -> 7 -> 13 -> footer
		nav.moveDown(SymbolCatalog.CATEGORY_SYMBOL, 5, 18, 6);
		assertEquals(7, nav.index);
		nav.moveDown(SymbolCatalog.CATEGORY_SYMBOL, 5, 18, 6);
		assertEquals(13, nav.index);
		nav.moveDown(SymbolCatalog.CATEGORY_SYMBOL, 5, 18, 6);
		assertEquals(SymbolPickerNavigation.ZONE_FOOTER, nav.zone);

		// Up from footer returns to last grid row
		nav.moveUp(SymbolCatalog.CATEGORY_SYMBOL, 5, 18, 6);
		assertEquals(SymbolPickerNavigation.ZONE_GRID, nav.zone);
		assertTrue(nav.index >= 12 && nav.index < 18);
	}

	@Test
	public void catalog_switchesBetweenFullWidthAndHalfWidthSymbols() {
		final List<String> full = SymbolCatalog.getItems(SymbolCatalog.CATEGORY_SYMBOL, false, null);
		final List<String> half = SymbolCatalog.getItems(SymbolCatalog.CATEGORY_SYMBOL, true, null);

		assertTrue("Full-width mode should include full-width symbols", full.contains("？") && full.contains("！"));
		assertFalse("Full-width default list should not mix ASCII half-width ?", full.contains("?"));

		assertTrue("Half-width mode should include ASCII half-width symbols", half.contains("?") && half.contains("!"));
		assertFalse("Half-width default list should not mix full-width ？", half.contains("？"));

		assertEquals("記号（全角）", SymbolCatalog.getCategoryTitle(SymbolCatalog.CATEGORY_SYMBOL, false));
		assertEquals("記号（半角）", SymbolCatalog.getCategoryTitle(SymbolCatalog.CATEGORY_SYMBOL, true));
		assertEquals("？！ 記号(全)", SymbolCatalog.getCategoryTabLabel(SymbolCatalog.CATEGORY_SYMBOL, false));
		assertEquals("?& 記号(半)", SymbolCatalog.getCategoryTabLabel(SymbolCatalog.CATEGORY_SYMBOL, true));
	}

	@Test
	public void candidateBar_matchesSymbolPickerDefaultTypography() {
		// Default index 2 in TextCandidatesViewManager matches SymbolPickerView (16sp text, 38dp cell height)
		assertEquals(16, TextCandidatesViewManager.candidateTextSizeTable[2]);
		assertEquals(38, TextCandidatesViewManager.candidateViewDataTable[2]);
	}

	@Test
	public void emojiSubcategories_hasEightDistinctEmojiOnlyCategories() {
		assertEquals(8, SymbolCatalog.getEmojiSubcategoryCount());
		final String[] expectedTitles = {
			"表情・人", "動物・自然", "食べ物・飲み物", "旅行・場所",
			"遊び", "物と道具", "記号", "旗"
		};
		for (int i = 0; i < expectedTitles.length; i++) {
			assertEquals(expectedTitles[i], SymbolCatalog.getEmojiSubcategoryTitle(i));
			final List<String> items = SymbolCatalog.getEmojiSubcategoryItems(i);
			assertTrue("Emoji subcategory " + expectedTitles[i] + " should have >= 24 items", items.size() >= 24);
			for (final String e : items) {
				assertFalse("Emoji must not contain legacy PUA: " + e, SymbolCatalog.containsLegacyPua(e));
			}
		}
		assertEquals(1, SymbolCatalog.getNextEmojiSubcategory(0));
		assertEquals(0, SymbolCatalog.getNextEmojiSubcategory(7));
		assertTrue(SymbolCatalog.getEmojiSubcategoryItems(SymbolCatalog.EMOJI_SUBCAT_FLAGS).contains("🇯🇵"));
	}

	@Test
	public void fullViewVerticalNavigation_tracksClosestColumnAcrossRows() {
		// Row 0: [0(occ=1), 1(occ=2), 2(occ=3)] -> centers: 0.5, 2.0, 4.5 (div=6)
		// Row 1: [3(occ=3), 4(occ=3)]           -> centers: 1.5, 4.5
		// Row 2: [5(occ=2), 6(occ=2), 7(occ=2)] -> centers: 1.0, 3.0, 5.0
		final List<Integer> occ = Arrays.asList(1, 2, 3, 3, 3, 2, 2, 2);
		// From index 0 (row 0, center 0.5) DOWN -> row 1 left item (index 3, center 1.5)
		assertEquals(3, TextCandidatesViewManager.computeFullViewVerticalTarget(occ, 6, 0, 1));
		// From index 2 (row 0, center 4.5) DOWN -> row 1 right item (index 4, center 4.5)
		assertEquals(4, TextCandidatesViewManager.computeFullViewVerticalTarget(occ, 6, 2, 1));
		// From index 4 (row 1, center 4.5) DOWN -> row 2 right item (index 7, center 5.0)
		assertEquals(7, TextCandidatesViewManager.computeFullViewVerticalTarget(occ, 6, 4, 1));
		// From index 7 (row 2) DOWN wraps to row 0 right item (index 2)
		assertEquals(2, TextCandidatesViewManager.computeFullViewVerticalTarget(occ, 6, 7, 1));
		// From index 0 (row 0) UP wraps to row 2 left item (index 5)
		assertEquals(5, TextCandidatesViewManager.computeFullViewVerticalTarget(occ, 6, 0, -1));
	}

	@Test
	public void candidateBar_verticalScrollTriggersAtThreeOrMoreLines() {
		assertFalse(TextCandidatesViewManager.shouldUseVerticalScrollNormalMode(1));
		assertFalse(TextCandidatesViewManager.shouldUseVerticalScrollNormalMode(2));
		assertTrue(TextCandidatesViewManager.shouldUseVerticalScrollNormalMode(3));
		assertTrue(TextCandidatesViewManager.shouldUseVerticalScrollNormalMode(4));
		assertTrue(TextCandidatesViewManager.shouldUseVerticalScrollNormalMode(5));
	}

	@Test
	public void softKeyDynamicLabels_switchByComposingState() {
		// Condition 1: Space key displays "スペース" unless composing ("変換")
		assertEquals("スペース", SoftKeyIconDrawable.getSpaceKeyLabel(false));
		assertEquals("変換", SoftKeyIconDrawable.getSpaceKeyLabel(true));

		// Condition 2: Enter key displays "確定" while composing, return symbol otherwise
		assertEquals("↵", SoftKeyIconDrawable.getEnterKeyLabel(false));
		assertEquals("確定", SoftKeyIconDrawable.getEnterKeyLabel(true));
	}

	@Test
	public void candidateBar_clampsSoftKeyboardLinesToMaxTwo() {
		// Software keyboard mode: 1..2 only (default 1)
		assertEquals(1, TextCandidatesViewManager.clampCandidateLines(0, true));
		assertEquals(1, TextCandidatesViewManager.clampCandidateLines(1, true));
		assertEquals(2, TextCandidatesViewManager.clampCandidateLines(2, true));
		assertEquals(2, TextCandidatesViewManager.clampCandidateLines(3, true));
		assertEquals(2, TextCandidatesViewManager.clampCandidateLines(5, true));

		// Hardware-key priority mode: 1..5
		assertEquals(1, TextCandidatesViewManager.clampCandidateLines(0, false));
		assertEquals(1, TextCandidatesViewManager.clampCandidateLines(1, false));
		assertEquals(3, TextCandidatesViewManager.clampCandidateLines(3, false));
		assertEquals(5, TextCandidatesViewManager.clampCandidateLines(5, false));
		assertEquals(5, TextCandidatesViewManager.clampCandidateLines(7, false));
	}

	@Test
	public void qwertyKanaMode_normalizesLegacyModesToModernLayouts() {
		assertEquals(DefaultSoftKeyboard.KANAMODE_ROMAN, DefaultSoftKeyboard.normalizeQwertyKanaMode(0));
		assertEquals(DefaultSoftKeyboard.KANAMODE_ROMAN_MINI, DefaultSoftKeyboard.normalizeQwertyKanaMode(3));
		assertEquals(DefaultSoftKeyboard.KANAMODE_ROMAN_MINI, DefaultSoftKeyboard.normalizeQwertyKanaMode(7));
		// Retired legacy layouts safely map back to the modernized 5-row layout
		assertEquals(DefaultSoftKeyboard.KANAMODE_ROMAN, DefaultSoftKeyboard.normalizeQwertyKanaMode(4));
		assertEquals(DefaultSoftKeyboard.KANAMODE_ROMAN, DefaultSoftKeyboard.normalizeQwertyKanaMode(8));
	}

	@Test
	public void picker_alwaysOpensOnSymbolCategory() {
		assertEquals(SymbolCatalog.CATEGORY_SYMBOL, SymbolPickerView.getInitialOpenCategory());
	}

	@Test
	public void historyStore_removesSingleItemAndClearsAll() {
		final List<String> initial = Arrays.asList("★", "😄", "(^-^)", "♪");
		assertEquals(Arrays.asList("★", "(^-^)", "♪"),
				SymbolHistoryStore.removeFromHistoryList(initial, "😄"));
		assertEquals(initial,
				SymbolHistoryStore.removeFromHistoryList(initial, "存在しない"));
		assertTrue(SymbolHistoryStore.removeFromHistoryList(Collections.singletonList("★"), "★").isEmpty());

		final android.content.SharedPreferences prefs = new android.content.SharedPreferences() {
			final java.util.Map<String, Object> m = new java.util.HashMap<String, Object>();
			@Override public java.util.Map<String, ?> getAll() { return new java.util.HashMap<String, Object>(m); }
			@Override public String getString(String k, String d) { Object v = m.get(k); return (v instanceof String) ? (String) v : d; }
			@Override public java.util.Set<String> getStringSet(String k, java.util.Set<String> d) { return d; }
			@Override public int getInt(String k, int d) { Object v = m.get(k); return (v instanceof Integer) ? (Integer) v : d; }
			@Override public long getLong(String k, long d) { return d; }
			@Override public float getFloat(String k, float d) { return d; }
			@Override public boolean getBoolean(String k, boolean d) { return d; }
			@Override public boolean contains(String k) { return m.containsKey(k); }
			@Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
			@Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
			@Override public Editor edit() {
				return new Editor() {
					@Override public Editor putString(String k, String v) { m.put(k, v); return this; }
					@Override public Editor putStringSet(String k, java.util.Set<String> v) { return this; }
					@Override public Editor putInt(String k, int v) { m.put(k, v); return this; }
					@Override public Editor putLong(String k, long v) { return this; }
					@Override public Editor putFloat(String k, float v) { return this; }
					@Override public Editor putBoolean(String k, boolean v) { return this; }
					@Override public Editor remove(String k) { m.remove(k); return this; }
					@Override public Editor clear() { m.clear(); return this; }
					@Override public boolean commit() { return true; }
					@Override public void apply() {}
				};
			}
		};

		SymbolHistoryStore.recordUsage(prefs, "★");
		SymbolHistoryStore.recordUsage(prefs, "♪");
		SymbolHistoryStore.recordUsage(prefs, "😄");
		assertEquals(Arrays.asList("😄", "♪", "★"), SymbolHistoryStore.loadHistory(prefs));

		assertEquals(Arrays.asList("😄", "★"), SymbolHistoryStore.removeItem(prefs, "♪"));
		assertEquals(Arrays.asList("😄", "★"), SymbolHistoryStore.loadHistory(prefs));

		SymbolHistoryStore.clearHistory(prefs);
		assertTrue(SymbolHistoryStore.loadHistory(prefs).isEmpty());
	}
}
