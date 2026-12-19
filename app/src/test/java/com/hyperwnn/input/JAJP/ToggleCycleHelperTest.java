package com.hyperwnn.input.JAJP;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link ToggleCycleHelper}, covering reverse-toggle resolution
 * after manual cursor movement, automatic cursor advance, and cross-row/cross-mode edits.
 */
public class ToggleCycleHelperTest {

	@Test
	public void reverseToggle_sameRow_wrapsAroundAndCyclesBackward() {
		final String[] kaRow = ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE[1];
		assertEquals("\u3053", ToggleCycleHelper.searchToggleCharacter("\u304b", kaRow, true)); // か -> こ
		assertEquals("\u3051", ToggleCycleHelper.searchToggleCharacter("\u3053", kaRow, true)); // こ -> け
		assertEquals("\u304f", ToggleCycleHelper.searchToggleCharacter("\u3051", kaRow, true)); // け -> く
		assertEquals("\u304d", ToggleCycleHelper.searchToggleCharacter("\u304f", kaRow, true)); // く -> き
		assertEquals("\u304b", ToggleCycleHelper.searchToggleCharacter("\u304d", kaRow, true)); // き -> か
	}

	@Test
	public void reverseToggle_afterCursorMoveToDifferentRow_resolvesTargetRow() {
		// Simulates typing "かさ" (currentRow = さ行), moving cursor left to "か|さ", and reverse-toggling "か".
		final String[] saRow = ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE[2];
		final ToggleCycleHelper.ReverseToggleResult first = ToggleCycleHelper.resolveReverseToggle(
				"\u304b", saRow, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE);
		assertNotNull(first);
		assertEquals("\u3053", first.nextChar); // か -> こ
		assertSame(ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE[1], first.matchedRow);

		// Repeated reverse toggle now uses the updated matchedRow directly.
		final ToggleCycleHelper.ReverseToggleResult second = ToggleCycleHelper.resolveReverseToggle(
				first.nextChar, first.matchedRow, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE);
		assertNotNull(second);
		assertEquals("\u3051", second.nextChar); // こ -> け
		assertSame(ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE[1], second.matchedRow);
	}

	@Test
	public void reverseToggle_withNullCurrentRow_resolvesFromPrimaryAndFallbackTables() {
		// Hiragana あ -> ぉ
		final ToggleCycleHelper.ReverseToggleResult hira = ToggleCycleHelper.resolveReverseToggle(
				"\u3042", null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE);
		assertNotNull(hira);
		assertEquals("\u3049", hira.nextChar);

		// Full-width katakana カ -> コ even if primary mode is hiragana
		final ToggleCycleHelper.ReverseToggleResult kata = ToggleCycleHelper.resolveReverseToggle(
				"\u30ab", null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE);
		assertNotNull(kata);
		assertEquals("\u30b3", kata.nextChar);

		// Half-width katakana ｶ -> ｺ
		final ToggleCycleHelper.ReverseToggleResult halfKata = ToggleCycleHelper.resolveReverseToggle(
				"\uff76", null, ToggleCycleHelper.JP_HALF_KATAKANA_CYCLE_TABLE);
		assertNotNull(halfKata);
		assertEquals("\uff7a", halfKata.nextChar);

		// Half-width alphabet a -> 2 -> C
		final ToggleCycleHelper.ReverseToggleResult alpha1 = ToggleCycleHelper.resolveReverseToggle(
				"a", null, ToggleCycleHelper.JP_HALF_ALPHABET_CYCLE_TABLE);
		assertNotNull(alpha1);
		assertEquals("2", alpha1.nextChar);
		final ToggleCycleHelper.ReverseToggleResult alpha2 = ToggleCycleHelper.resolveReverseToggle(
				alpha1.nextChar, alpha1.matchedRow, ToggleCycleHelper.JP_HALF_ALPHABET_CYCLE_TABLE);
		assertNotNull(alpha2);
		assertEquals("C", alpha2.nextChar);

		// Full-width alphabet ａ -> ２
		final ToggleCycleHelper.ReverseToggleResult fullAlpha = ToggleCycleHelper.resolveReverseToggle(
				"\uff41", null, ToggleCycleHelper.JP_FULL_ALPHABET_CYCLE_TABLE);
		assertNotNull(fullAlpha);
		assertEquals("\uff12", fullAlpha.nextChar);
	}

	@Test
	public void reverseToggle_preservesCurrentRowAffinityForSharedPunctuation() {
		// "." appears in both key 1 row (".", "@", ...) and punctuation row (",", ".", "?", ...).
		// When already on punctuation row, reverse toggle from "." must stay on punctuation row (",").
		final String[] punctRow = ToggleCycleHelper.JP_HALF_ALPHABET_CYCLE_TABLE[10];
		final ToggleCycleHelper.ReverseToggleResult res = ToggleCycleHelper.resolveReverseToggle(
				".", punctRow, ToggleCycleHelper.JP_HALF_ALPHABET_CYCLE_TABLE);
		assertNotNull(res);
		assertEquals(",", res.nextChar);
		assertSame(punctRow, res.matchedRow);
	}

	@Test
	public void reverseToggle_nonToggleableChar_returnsNull() {
		// Voiced kana (が), kanji (漢), null, and empty string are not in toggle rows.
		assertNull(ToggleCycleHelper.resolveReverseToggle("\u304c", null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE));
		assertNull(ToggleCycleHelper.resolveReverseToggle("\u6f22", null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE));
		assertNull(ToggleCycleHelper.resolveReverseToggle("", null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE));
		assertNull(ToggleCycleHelper.resolveReverseToggle(null, null, ToggleCycleHelper.JP_FULL_HIRAGANA_CYCLE_TABLE));
	}
}
