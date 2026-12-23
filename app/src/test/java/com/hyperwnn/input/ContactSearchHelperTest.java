package com.hyperwnn.input;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link ContactSearchHelper} and {@link ContactSearchHelper.SearchInputBuffer}:
 * 10-key toggle input (Hiragana / Alphabet / Number), dakuten/small-kana, reverse toggle,
 * Gojuon grouping, and exact contact search filtering.
 */
public class ContactSearchHelperTest {

	private List<ContactSearchHelper.ContactEntry> sampleContacts() {
		return Arrays.asList(
				new ContactSearchHelper.ContactEntry(
						"佐々木 健", "ササキ ケン", "サンプル株式会社",
						Collections.singletonList("090-3333-4444"),
						Collections.singletonList("sasaki@example.jp")),
				new ContactSearchHelper.ContactEntry(
						"佐藤 花子", "ｻﾄｳ ﾊﾅｺ", "",
						Collections.singletonList("080-9876-5432"),
						Collections.emptyList()),
				new ContactSearchHelper.ContactEntry(
						"鈴木 一郎", "スズキ イチロウ", "",
						Collections.emptyList(),
						Collections.singletonList("ichiro.suzuki@example.jp")),
				new ContactSearchHelper.ContactEntry(
						"田中 太郎", "タナカ タロウ", "未来商事",
						Collections.singletonList("090-1234-5678"),
						Collections.singletonList("taro.tanaka@example.jp")),
				new ContactSearchHelper.ContactEntry(
						"田川 剛", "ﾀｶﾞﾜ ﾂﾖｼ", "",
						Collections.singletonList("070-2222-3333"),
						Collections.emptyList()),
				new ContactSearchHelper.ContactEntry(
						"Alice Kim", "", "Global Tech",
						Collections.singletonList("03-4520-9999"),
						Collections.singletonList("alice@example.com"))
		);
	}

	@Test
	public void normalizeText_preservesVoicedAndSemiVoicedHalfwidthKana() {
		assertEquals("ささき けん", ContactSearchHelper.normalizeText("ササキ　ケン"));
		assertEquals("さとう はなこ", ContactSearchHelper.normalizeText("ｻﾄｳ ﾊﾅｺ"));
		assertEquals("たがわ つよし", ContactSearchHelper.normalizeText("ﾀｶﾞﾜ ﾂﾖｼ"));
		assertEquals("ぱぴぷぺぽ", ContactSearchHelper.normalizeText("ﾊﾟﾋﾟﾌﾟﾍﾟﾎﾟ"));
		assertEquals("abc123", ContactSearchHelper.normalizeText("ＡＢＣ１２３"));
	}

	@Test
	public void toggleInputBuffer_typesSasakiWithAutoforwardOrRightCommitAndFindsExactContact() {
		final ContactSearchHelper.SearchInputBuffer buf = new ContactSearchHelper.SearchInputBuffer();
		assertEquals(ContactSearchHelper.INPUT_MODE_KANA, buf.getMode());
		assertEquals("あ", buf.getModeBadgeLabel());

		// Type "ささき": 3(さ) -> commit -> 3(さ) -> 2(か) -> 2(き)
		assertTrue(buf.pressDigit(3));
		assertEquals("さ", buf.getText());
		assertTrue(buf.isToggleActive());

		assertTrue(buf.commitToggle());
		assertFalse(buf.isToggleActive());

		assertTrue(buf.pressDigit(3));
		assertEquals("ささ", buf.getText());

		assertTrue(buf.pressDigit(2));
		assertEquals("ささか", buf.getText());

		assertTrue(buf.pressDigit(2));
		assertEquals("ささき", buf.getText());

		final List<ContactSearchHelper.ContactEntry> hits = ContactSearchHelper.filterContacts(
				sampleContacts(), ContactSearchHelper.GROUP_ALL, buf.getText());
		assertEquals(1, hits.size());
		assertEquals("佐々木 健", hits.get(0).name);
	}

	@Test
	public void toggleInputBuffer_supportsDakutenReverseToggleAndModeSwitching() {
		final ContactSearchHelper.SearchInputBuffer buf = new ContactSearchHelper.SearchInputBuffer();

		// Type "たがわ": 4(た) -> 2(か) -> *(が) -> 0(わ)
		buf.pressDigit(4);
		buf.pressDigit(2);
		assertTrue(buf.pressDakutenOrSmall());
		assertEquals("たが", buf.getText());
		buf.pressDigit(0);
		assertEquals("たがわ", buf.getText());

		final List<ContactSearchHelper.ContactEntry> voicedHits = ContactSearchHelper.filterContacts(
				sampleContacts(), ContactSearchHelper.GROUP_ALL, buf.getText());
		assertEquals(1, voicedHits.size());
		assertEquals("田川 剛", voicedHits.get(0).name);

		// Reverse toggle: わ -> ー
		assertTrue(buf.pressReverseToggle());
		assertEquals("たがー", buf.getText());

		// Switch to Alphabet mode ("A") and type "ali"
		buf.clear();
		buf.cycleMode();
		assertEquals(ContactSearchHelper.INPUT_MODE_ALPHA, buf.getMode());
		assertEquals("A", buf.getModeBadgeLabel());
		buf.pressDigit(2); // a
		buf.pressDigit(5); buf.pressDigit(5); buf.pressDigit(5); // l
		buf.pressDigit(4); buf.pressDigit(4); buf.pressDigit(4); // i
		assertEquals("ali", buf.getText());

		final List<ContactSearchHelper.ContactEntry> alphaHits = ContactSearchHelper.filterContacts(
				sampleContacts(), ContactSearchHelper.GROUP_ALL, buf.getText());
		assertEquals(1, alphaHits.size());
		assertEquals("Alice Kim", alphaHits.get(0).name);

		// Switch to Number mode ("1") and type "5432"
		buf.clear();
		buf.cycleMode();
		assertEquals(ContactSearchHelper.INPUT_MODE_NUM, buf.getMode());
		assertEquals("1", buf.getModeBadgeLabel());
		assertFalse(buf.pressDigit(5));
		buf.pressDigit(4);
		buf.pressDigit(3);
		buf.pressDigit(2);
		assertEquals("5432", buf.getText());
		assertFalse(buf.isToggleActive());

		final List<ContactSearchHelper.ContactEntry> phoneHits = ContactSearchHelper.filterContacts(
				sampleContacts(), ContactSearchHelper.GROUP_ALL, buf.getText());
		assertEquals(1, phoneHits.size());
		assertEquals("佐藤 花子", phoneHits.get(0).name);

		// Cycle back to Kana mode ("あ")
		buf.cycleMode();
		assertEquals(ContactSearchHelper.INPUT_MODE_KANA, buf.getMode());
	}

	@Test
	public void gojuonFiltering_groupsJapaneseAndAlphabetContactsAccurately() {
		final List<ContactSearchHelper.ContactEntry> all = sampleContacts();

		final List<ContactSearchHelper.ContactEntry> saGroup = ContactSearchHelper.filterContacts(
				all, ContactSearchHelper.GROUP_SA, "");
		assertEquals(3, saGroup.size());
		assertEquals("佐々木 健", saGroup.get(0).name);
		assertEquals("佐藤 花子", saGroup.get(1).name);
		assertEquals("鈴木 一郎", saGroup.get(2).name);

		final List<ContactSearchHelper.ContactEntry> taGroup = ContactSearchHelper.filterContacts(
				all, ContactSearchHelper.GROUP_TA, "");
		assertEquals(2, taGroup.size());
		assertEquals("田中 太郎", taGroup.get(0).name);
		assertEquals("田川 剛", taGroup.get(1).name);

		final List<ContactSearchHelper.ContactEntry> alphaGroup = ContactSearchHelper.filterContacts(
				all, ContactSearchHelper.GROUP_ALPHA, "");
		assertEquals(1, alphaGroup.size());
		assertEquals("Alice Kim", alphaGroup.get(0).name);
	}
}
