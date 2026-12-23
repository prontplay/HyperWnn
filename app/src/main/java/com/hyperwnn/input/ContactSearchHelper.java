/*
 * Copyright (C) 2026 HyperWnn Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.hyperwnn.input;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java contact normalization, Gojuon (五十音) indexing, accurate text/phone filtering,
 * and a 10-key multi-tap toggle input buffer (Japanese Hiragana / Alphabet / Number)
 * matching HyperWnn's normal text input behavior.
 */
public final class ContactSearchHelper {

	public static final int GROUP_ALL = 0;
	public static final int GROUP_A = 1;
	public static final int GROUP_KA = 2;
	public static final int GROUP_SA = 3;
	public static final int GROUP_TA = 4;
	public static final int GROUP_NA = 5;
	public static final int GROUP_HA = 6;
	public static final int GROUP_MA = 7;
	public static final int GROUP_YA = 8;
	public static final int GROUP_RA = 9;
	public static final int GROUP_WA = 10;
	public static final int GROUP_ALPHA = 11;

	public static final String[] GOJUON_LABELS = {
		"全", "あ", "か", "さ", "た", "な", "は", "ま", "や", "ら", "わ", "英"
	};

	public static final int INPUT_MODE_KANA = 0;
	public static final int INPUT_MODE_ALPHA = 1;
	public static final int INPUT_MODE_NUM = 2;

	private static final String[][] KANA_TOGGLE_TABLE = {
		{ "わ", "を", "ん", "ー" },         // 0
		{ "あ", "い", "う", "え", "お" },   // 1
		{ "か", "き", "く", "け", "こ" },   // 2
		{ "さ", "し", "す", "せ", "そ" },   // 3
		{ "た", "ち", "つ", "て", "と" },   // 4
		{ "な", "に", "ぬ", "ね", "の" },   // 5
		{ "は", "ひ", "ふ", "へ", "ほ" },   // 6
		{ "ま", "み", "む", "め", "も" },   // 7
		{ "や", "ゆ", "よ" },               // 8
		{ "ら", "り", "る", "れ", "ろ" }    // 9
	};

	private static final String[][] ALPHA_TOGGLE_TABLE = {
		{ "0", " " },                       // 0
		{ ".", "@", "-", "_" },             // 1
		{ "a", "b", "c" },                  // 2
		{ "d", "e", "f" },                  // 3
		{ "g", "h", "i" },                  // 4
		{ "j", "k", "l" },                  // 5
		{ "m", "n", "o" },                  // 6
		{ "p", "q", "r", "s" },             // 7
		{ "t", "u", "v" },                  // 8
		{ "w", "x", "y", "z" }              // 9
	};

	private static final String[][] KANA_VARIANT_CYCLES = {
		{ "あ", "ぁ" }, { "い", "ぃ" }, { "う", "ぅ", "ゔ" }, { "え", "ぇ" }, { "お", "ぉ" },
		{ "か", "が" }, { "き", "ぎ" }, { "く", "ぐ" }, { "け", "げ" }, { "こ", "ご" },
		{ "さ", "ざ" }, { "し", "じ" }, { "す", "ず" }, { "せ", "ぜ" }, { "そ", "ぞ" },
		{ "た", "だ" }, { "ち", "ぢ" }, { "つ", "っ", "づ" }, { "て", "で" }, { "と", "ど" },
		{ "は", "ば", "ぱ" }, { "ひ", "び", "ぴ" }, { "ふ", "ぶ", "ぷ" }, { "へ", "べ", "ぺ" }, { "ほ", "ぼ", "ぽ" },
		{ "や", "ゃ" }, { "ゆ", "ゅ" }, { "よ", "ょ" },
		{ "わ", "ゎ" }
	};

	// Half-width katakana U+FF66..U+FF9F mapped to full-width hiragana
	private static final char[] HALFWIDTH_KANA_TO_HIRAGANA = {
		'を', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'ゃ', 'ゅ', 'ょ', 'っ',
		'ー', 'あ', 'い', 'う', 'え', 'お', 'か', 'き', 'く', 'け',
		'こ', 'さ', 'し', 'す', 'せ', 'そ', 'た', 'ち', 'つ', 'て',
		'と', 'な', 'に', 'ぬ', 'ね', 'の', 'は', 'ひ', 'ふ', 'へ',
		'ほ', 'ま', 'み', 'む', 'め', 'も', 'や', 'ゆ', 'よ', 'ら',
		'り', 'る', 'れ', 'ろ', 'わ', 'ん', '゛', '゜'
	};

	private ContactSearchHelper() {
	}

	/**
	 * Stateful 10-key toggle input buffer for the inline contact search bar.
	 * Supports Japanese Hiragana multi-tap (with dakuten/small-kana '*' and reverse toggle),
	 * Alphabet multi-tap, and direct Number input.
	 */
	public static final class SearchInputBuffer {
		private static final int MAX_LEN = 24;

		private String mText = "";
		private int mMode = INPUT_MODE_KANA;
		private int mActiveKey = -1;
		private int mCycleIndex = 0;

		public String getText() {
			return mText;
		}

		public boolean isEmpty() {
			return mText.isEmpty();
		}

		public int getMode() {
			return mMode;
		}

		public String getModeBadgeLabel() {
			switch (mMode) {
				case INPUT_MODE_ALPHA:
					return "A";
				case INPUT_MODE_NUM:
					return "1";
				case INPUT_MODE_KANA:
				default:
					return "あ";
			}
		}

		public String getModeFullLabel() {
			switch (mMode) {
				case INPUT_MODE_ALPHA:
					return "英字";
				case INPUT_MODE_NUM:
					return "数字";
				case INPUT_MODE_KANA:
				default:
					return "かな";
			}
		}

		public boolean isToggleActive() {
			return mActiveKey >= 0 && !mText.isEmpty();
		}

		public void setMode(final int mode) {
			commitToggle();
			if (mode == INPUT_MODE_ALPHA || mode == INPUT_MODE_NUM) {
				mMode = mode;
			} else {
				mMode = INPUT_MODE_KANA;
			}
		}

		public void cycleMode() {
			commitToggle();
			mMode = (mMode + 1) % 3;
		}

		public boolean commitToggle() {
			if (mActiveKey >= 0) {
				mActiveKey = -1;
				mCycleIndex = 0;
				return true;
			}
			return false;
		}

		/**
		 * Processes a 0..9 key press according to the active mode (あ / A / 1).
		 * Returns {@code true} if an active toggle cycle was started/advanced (autoforward timer should be reset).
		 */
		public boolean pressDigit(final int digit) {
			if (digit < 0 || digit > 9) {
				return false;
			}
			if (mMode == INPUT_MODE_NUM) {
				commitToggle();
				if (mText.length() < MAX_LEN) {
					mText = mText + (char) ('0' + digit);
				}
				return false;
			}

			final String[][] table = (mMode == INPUT_MODE_ALPHA) ? ALPHA_TOGGLE_TABLE : KANA_TOGGLE_TABLE;
			final String[] cycle = table[digit];
			if (mActiveKey == digit && !mText.isEmpty()) {
				mCycleIndex = (mCycleIndex + 1) % cycle.length;
				mText = mText.substring(0, mText.length() - 1) + cycle[mCycleIndex];
				return true;
			}
			commitToggle();
			if (mText.length() >= MAX_LEN) {
				return false;
			}
			mActiveKey = digit;
			mCycleIndex = 0;
			mText = mText + cycle[0];
			return true;
		}

		/**
		 * Steps the current or trailing character backward in its toggle cycle (reverse toggle).
		 */
		public boolean pressReverseToggle() {
			if (mText.isEmpty() || mMode == INPUT_MODE_NUM) {
				return false;
			}
			final String[][] table = (mMode == INPUT_MODE_ALPHA) ? ALPHA_TOGGLE_TABLE : KANA_TOGGLE_TABLE;
			if (mActiveKey >= 0 && mActiveKey < table.length) {
				final String[] cycle = table[mActiveKey];
				mCycleIndex = (mCycleIndex - 1 + cycle.length) % cycle.length;
				mText = mText.substring(0, mText.length() - 1) + cycle[mCycleIndex];
				return true;
			}
			// Post-commit reverse toggle: resolve cycle from trailing character
			final String last = mText.substring(mText.length() - 1);
			final String base = toBaseKanaIfVariant(last);
			for (int d = 0; d < table.length; d++) {
				final String[] cycle = table[d];
				for (int i = 0; i < cycle.length; i++) {
					if (cycle[i].equals(last) || cycle[i].equals(base)) {
						final int prev = (i - 1 + cycle.length) % cycle.length;
						mText = mText.substring(0, mText.length() - 1) + cycle[prev];
						mActiveKey = d;
						mCycleIndex = prev;
						return true;
					}
				}
			}
			return false;
		}

		/**
		 * Cycles dakuten / handakuten / small-kana on the trailing hiragana character ('*' key).
		 */
		public boolean pressDakutenOrSmall() {
			if (mText.isEmpty() || mMode != INPUT_MODE_KANA) {
				return false;
			}
			final String last = mText.substring(mText.length() - 1);
			for (int i = 0; i < KANA_VARIANT_CYCLES.length; i++) {
				final String[] cycle = KANA_VARIANT_CYCLES[i];
				for (int j = 0; j < cycle.length; j++) {
					if (cycle[j].equals(last)) {
						final String next = cycle[(j + 1) % cycle.length];
						mText = mText.substring(0, mText.length() - 1) + next;
						return true;
					}
				}
			}
			return false;
		}

		/**
		 * Appends a direct character from a physical QWERTY keyboard.
		 */
		public void pressDirectChar(final char ch) {
			commitToggle();
			if (mText.length() < MAX_LEN) {
				mText = mText + ch;
			}
		}

		public boolean backspace() {
			mActiveKey = -1;
			mCycleIndex = 0;
			if (!mText.isEmpty()) {
				mText = mText.substring(0, mText.length() - 1);
				return true;
			}
			return false;
		}

		public void clear() {
			mText = "";
			mActiveKey = -1;
			mCycleIndex = 0;
		}

		public void resetAll() {
			clear();
			mMode = INPUT_MODE_KANA;
		}

		private static String toBaseKanaIfVariant(final String ch) {
			for (int i = 0; i < KANA_VARIANT_CYCLES.length; i++) {
				final String[] cycle = KANA_VARIANT_CYCLES[i];
				for (int j = 1; j < cycle.length; j++) {
					if (cycle[j].equals(ch)) {
						return cycle[0];
					}
				}
			}
			return ch;
		}
	}

	/**
	 * Immutable-for-search contact entry with precomputed normalized search keys.
	 */
	public static final class ContactEntry {
		public final String name;
		public final String phonetic;
		public final String company;
		public final List<String> phones;
		public final List<String> emails;

		final String normalizedName;
		final String normalizedPhonetic;
		final String compactName;
		final String compactPhonetic;
		final String normalizedExtra; // lowercase company + emails
		final List<String> phoneDigits;
		final int gojuonGroup;

		public ContactEntry(
				final String name,
				final String phonetic,
				final String company,
				final List<String> phones,
				final List<String> emails) {
			this.name = (name != null) ? name.trim() : "";
			this.phonetic = (phonetic != null) ? phonetic.trim() : "";
			this.company = (company != null) ? company.trim() : "";
			this.phones = (phones != null) ? new ArrayList<String>(phones) : new ArrayList<String>();
			this.emails = (emails != null) ? new ArrayList<String>(emails) : new ArrayList<String>();

			this.normalizedName = normalizeText(this.name);
			this.normalizedPhonetic = normalizeText(this.phonetic);
			this.compactName = stripWhitespace(this.normalizedName);
			this.compactPhonetic = stripWhitespace(this.normalizedPhonetic);

			final StringBuilder extraSb = new StringBuilder();
			if (!this.company.isEmpty()) {
				extraSb.append(normalizeText(this.company));
			}
			for (int i = 0; i < this.emails.size(); i++) {
				if (extraSb.length() > 0) {
					extraSb.append(' ');
				}
				extraSb.append(normalizeText(this.emails.get(i)));
			}
			this.normalizedExtra = extraSb.toString();

			this.phoneDigits = new ArrayList<String>(this.phones.size());
			for (int i = 0; i < this.phones.size(); i++) {
				final String digits = extractDigits(this.phones.get(i));
				if (!digits.isEmpty()) {
					this.phoneDigits.add(digits);
				}
			}

			this.gojuonGroup = resolveGojuonGroup(this.compactPhonetic, this.compactName);
		}
	}

	private static final class ScoredContact {
		final ContactEntry entry;
		final int score;
		final int originalIndex;

		ScoredContact(final ContactEntry entry, final int score, final int originalIndex) {
			this.entry = entry;
			this.score = score;
			this.originalIndex = originalIndex;
		}
	}

	/**
	 * Filters and ranks contacts by Gojuon row tab and/or exact kana/text/phone query.
	 */
	public static List<ContactEntry> filterContacts(
			final List<ContactEntry> allContacts,
			final int gojuonGroup,
			final String rawQuery) {
		if (allContacts == null || allContacts.isEmpty()) {
			return new ArrayList<ContactEntry>();
		}

		final String query = normalizeText(rawQuery);
		final String compactQuery = stripWhitespace(query);
		final boolean hasGroup = (gojuonGroup > GROUP_ALL && gojuonGroup <= GROUP_ALPHA);
		final boolean hasQuery = !compactQuery.isEmpty();

		if (!hasGroup && !hasQuery) {
			return new ArrayList<ContactEntry>(allContacts);
		}

		final boolean allDigitsQuery = hasQuery && isAllAsciiDigits(compactQuery);
		final String queryDigits = extractDigits(compactQuery);
		final List<ScoredContact> matched = new ArrayList<ScoredContact>();

		for (int i = 0; i < allContacts.size(); i++) {
			final ContactEntry rec = allContacts.get(i);
			if (hasGroup && rec.gojuonGroup != gojuonGroup) {
				continue;
			}
			if (!hasQuery) {
				matched.add(new ScoredContact(rec, 0, i));
				continue;
			}

			final int score = allDigitsQuery
					? scoreNumberQuery(rec, compactQuery)
					: scoreTextQuery(rec, compactQuery, queryDigits);
			if (score >= 0) {
				matched.add(new ScoredContact(rec, score, i));
			}
		}

		Collections.sort(matched, new Comparator<ScoredContact>() {
			@Override
			public int compare(final ScoredContact a, final ScoredContact b) {
				if (a.score != b.score) {
					return (a.score < b.score) ? -1 : 1;
				}
				return (a.originalIndex < b.originalIndex) ? -1 : ((a.originalIndex > b.originalIndex) ? 1 : 0);
			}
		});

		final List<ContactEntry> result = new ArrayList<ContactEntry>(matched.size());
		for (int i = 0; i < matched.size(); i++) {
			result.add(matched.get(i).entry);
		}
		return result;
	}

	private static int scoreNumberQuery(final ContactEntry rec, final String q) {
		for (int i = 0; i < rec.phoneDigits.size(); i++) {
			if (rec.phoneDigits.get(i).startsWith(q)) {
				return 10;
			}
		}
		for (int i = 0; i < rec.phoneDigits.size(); i++) {
			if (rec.phoneDigits.get(i).contains(q)) {
				return 20;
			}
		}
		if (!rec.compactName.isEmpty() && rec.compactName.contains(q)) {
			return 30;
		}
		if (!rec.normalizedExtra.isEmpty() && rec.normalizedExtra.contains(q)) {
			return 35;
		}
		return -1;
	}

	private static int scoreTextQuery(final ContactEntry rec, final String q, final String queryDigits) {
		if (!rec.compactPhonetic.isEmpty() && rec.compactPhonetic.startsWith(q)) {
			return 10;
		}
		if (!rec.compactName.isEmpty() && rec.compactName.startsWith(q)) {
			return 12;
		}
		if (!rec.normalizedPhonetic.isEmpty() && rec.normalizedPhonetic.contains(" " + q)) {
			return 15;
		}
		if (!rec.compactPhonetic.isEmpty() && rec.compactPhonetic.contains(q)) {
			return 20;
		}
		if (!rec.compactName.isEmpty() && rec.compactName.contains(q)) {
			return 22;
		}
		if (!rec.normalizedExtra.isEmpty() && rec.normalizedExtra.contains(q)) {
			return 30;
		}
		if (!queryDigits.isEmpty()) {
			for (int i = 0; i < rec.phoneDigits.size(); i++) {
				if (rec.phoneDigits.get(i).contains(queryDigits)) {
					return 35;
				}
			}
		}
		return -1;
	}

	/**
	 * Normalizes text for Japanese + English search while preserving dakuten / handakuten
	 * (including combining half-width dakuten/handakuten marks such as ｶﾞ -> が, ﾊﾟ -> ぱ).
	 */
	public static String normalizeText(final String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder(raw.length());
		for (int i = 0; i < raw.length(); i++) {
			final char c = raw.charAt(i);
			if (c >= '\u30A1' && c <= '\u30F6') {
				// Full-width katakana -> hiragana (preserves dakuten/handakuten)
				sb.append((char) (c - 0x60));
			} else if (c >= '\uFF66' && c <= '\uFF9F') {
				final char mapped = HALFWIDTH_KANA_TO_HIRAGANA[c - '\uFF66'];
				if (mapped == '゛' && sb.length() > 0) {
					final char voiced = applyVoicedMark(sb.charAt(sb.length() - 1));
					if (voiced != '\0') {
						sb.setCharAt(sb.length() - 1, voiced);
					}
				} else if (mapped == '゜' && sb.length() > 0) {
					final char semi = applySemiVoicedMark(sb.charAt(sb.length() - 1));
					if (semi != '\0') {
						sb.setCharAt(sb.length() - 1, semi);
					}
				} else if (mapped != '゛' && mapped != '゜') {
					sb.append(mapped);
				}
			} else if (c >= '\uFF10' && c <= '\uFF19') {
				sb.append((char) ('0' + (c - '\uFF10')));
			} else if (c >= '\uFF21' && c <= '\uFF3A') {
				sb.append((char) ('a' + (c - '\uFF21')));
			} else if (c >= '\uFF41' && c <= '\uFF5A') {
				sb.append((char) ('a' + (c - '\uFF41')));
			} else if (c >= 'A' && c <= 'Z') {
				sb.append((char) (c + ('a' - 'A')));
			} else if (c == '\u3000') {
				sb.append(' ');
			} else {
				sb.append(c);
			}
		}
		return sb.toString().toLowerCase(Locale.ROOT);
	}

	private static char applyVoicedMark(final char base) {
		switch (base) {
			case 'う': return 'ゔ';
			case 'か': return 'が';
			case 'き': return 'ぎ';
			case 'く': return 'ぐ';
			case 'け': return 'げ';
			case 'こ': return 'ご';
			case 'さ': return 'ざ';
			case 'し': return 'じ';
			case 'す': return 'ず';
			case 'せ': return 'ぜ';
			case 'そ': return 'ぞ';
			case 'た': return 'だ';
			case 'ち': return 'ぢ';
			case 'つ': return 'づ';
			case 'て': return 'で';
			case 'と': return 'ど';
			case 'は': return 'ば';
			case 'ひ': return 'び';
			case 'ふ': return 'ぶ';
			case 'へ': return 'べ';
			case 'ほ': return 'ぼ';
			default: return '\0';
		}
	}

	private static char applySemiVoicedMark(final char base) {
		switch (base) {
			case 'は': return 'ぱ';
			case 'ひ': return 'ぴ';
			case 'ふ': return 'ぷ';
			case 'へ': return 'ぺ';
			case 'ほ': return 'ぽ';
			default: return '\0';
		}
	}

	/**
	 * Maps a normalized hiragana character to its standard Japanese 10-key row digit ('1'..'9', '0').
	 */
	public static char kanaCharToRowDigit(final char ch) {
		final char c = (ch >= '\u30A1' && ch <= '\u30F6') ? (char) (ch - 0x60) : ch;
		if (c >= 'ぁ' && c <= 'お' || c == 'ゔ') {
			return '1';
		}
		if ((c >= 'か' && c <= 'ご') || c == 'ゕ' || c == 'ゖ') {
			return '2';
		}
		if (c >= 'さ' && c <= 'ぞ') {
			return '3';
		}
		if (c >= 'た' && c <= 'ど') {
			return '4';
		}
		if (c >= 'な' && c <= 'の') {
			return '5';
		}
		if (c >= 'は' && c <= 'ぽ') {
			return '6';
		}
		if (c >= 'ま' && c <= 'も') {
			return '7';
		}
		if (c >= 'ゃ' && c <= 'よ') {
			return '8';
		}
		if (c >= 'ら' && c <= 'ろ') {
			return '9';
		}
		if ((c >= 'ゎ' && c <= 'ん') || c == 'ー') {
			return '0';
		}
		return '\0';
	}

	public static int resolveGojuonGroup(final String compactPhonetic, final String compactName) {
		final String primary = !compactPhonetic.isEmpty() ? compactPhonetic : compactName;
		int group = groupFromFirstChar(primary);
		if (group != GROUP_ALL) {
			return group;
		}
		if (!compactName.isEmpty() && !compactName.equals(primary)) {
			group = groupFromFirstChar(compactName);
			if (group != GROUP_ALL) {
				return group;
			}
		}
		return GROUP_ALL;
	}

	private static int groupFromFirstChar(final String s) {
		if (s == null || s.isEmpty()) {
			return GROUP_ALL;
		}
		final char first = s.charAt(0);
		final char rowDigit = kanaCharToRowDigit(first);
		if (rowDigit >= '1' && rowDigit <= '9') {
			return (rowDigit - '1') + GROUP_A;
		}
		if (rowDigit == '0') {
			return GROUP_WA;
		}
		if ((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z')) {
			return GROUP_ALPHA;
		}
		return GROUP_ALL;
	}

	public static String extractDigits(final String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			final char c = s.charAt(i);
			if (c >= '0' && c <= '9') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private static String stripWhitespace(final String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		final StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			final char c = s.charAt(i);
			if (!Character.isWhitespace(c) && c != '\u3000') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	public static boolean isAllAsciiDigits(final String s) {
		if (s == null || s.isEmpty()) {
			return false;
		}
		for (int i = 0; i < s.length(); i++) {
			final char c = s.charAt(i);
			if (c < '0' || c > '9') {
				return false;
			}
		}
		return true;
	}
}
