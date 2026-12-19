package com.hyperwnn.input.JAJP;

/**
 * Pure-Java helper for 12-key toggle cycle tables and reverse-toggle lookup.
 *
 * Allows reverse toggling even after cursor movement or automatic cursor advance
 * by resolving the cycle table row directly from the character before the cursor
 * whenever the last active row does not contain that character.
 */
public final class ToggleCycleHelper {

	/** Result of resolving a reverse-toggle transition for a character. */
	public static final class ReverseToggleResult {
		public final String nextChar;
		public final String[] matchedRow;

		public ReverseToggleResult(final String nextChar, final String[] matchedRow) {
			this.nextChar = nextChar;
			this.matchedRow = matchedRow;
		}
	}

	/** Toggle cycle table for full-width HIRAGANA */
	public static final String[][] JP_FULL_HIRAGANA_CYCLE_TABLE = {
		{"\u3042", "\u3044", "\u3046", "\u3048", "\u304a", "\u3041", "\u3043", "\u3045", "\u3047", "\u3049"},
		{"\u304b", "\u304d", "\u304f", "\u3051", "\u3053"},
		{"\u3055", "\u3057", "\u3059", "\u305b", "\u305d"},
		{"\u305f", "\u3061", "\u3064", "\u3066", "\u3068", "\u3063"},
		{"\u306a", "\u306b", "\u306c", "\u306d", "\u306e"},
		{"\u306f", "\u3072", "\u3075", "\u3078", "\u307b"},
		{"\u307e", "\u307f", "\u3080", "\u3081", "\u3082"},
		{"\u3084", "\u3086", "\u3088", "\u3083", "\u3085", "\u3087"},
		{"\u3089", "\u308a", "\u308b", "\u308c", "\u308d"},
		{"\u308f", "\u3092", "\u3093", "\u308e", "\u30fc"},
		{"\u3001", "\u3002", "\uff1f", "\uff01", "\u30fb", "\u3000"},
	};

	/** Toggle cycle table for full-width KATAKANA */
	public static final String[][] JP_FULL_KATAKANA_CYCLE_TABLE = {
		{"\u30a2", "\u30a4", "\u30a6", "\u30a8", "\u30aa", "\u30a1", "\u30a3",
			"\u30a5", "\u30a7", "\u30a9"},
		{"\u30ab", "\u30ad", "\u30af", "\u30b1", "\u30b3"},
		{"\u30b5", "\u30b7", "\u30b9", "\u30bb", "\u30bd"},
		{"\u30bf", "\u30c1", "\u30c4", "\u30c6", "\u30c8", "\u30c3"},
		{"\u30ca", "\u30cb", "\u30cc", "\u30cd", "\u30ce"},
		{"\u30cf", "\u30d2", "\u30d5", "\u30d8", "\u30db"},
		{"\u30de", "\u30df", "\u30e0", "\u30e1", "\u30e2"},
		{"\u30e4", "\u30e6", "\u30e8", "\u30e3", "\u30e5", "\u30e7"},
		{"\u30e9", "\u30ea", "\u30eb", "\u30ec", "\u30ed"},
		{"\u30ef", "\u30f2", "\u30f3", "\u30ee", "\u30fc"},
		{"\u3001", "\u3002", "\uff1f", "\uff01", "\u30fb", "\u3000"}
	};

	/** Toggle cycle table for half-width KATAKANA */
	public static final String[][] JP_HALF_KATAKANA_CYCLE_TABLE = {
		{"\uff71", "\uff72", "\uff73", "\uff74", "\uff75", "\uff67", "\uff68", "\uff69", "\uff6a", "\uff6b"},
		{"\uff76", "\uff77", "\uff78", "\uff79", "\uff7a"},
		{"\uff7b", "\uff7c", "\uff7d", "\uff7e", "\uff7f"},
		{"\uff80", "\uff81", "\uff82", "\uff83", "\uff84", "\uff6f"},
		{"\uff85", "\uff86", "\uff87", "\uff88", "\uff89"},
		{"\uff8a", "\uff8b", "\uff8c", "\uff8d", "\uff8e"},
		{"\uff8f", "\uff90", "\uff91", "\uff92", "\uff93"},
		{"\uff94", "\uff95", "\uff96", "\uff6c", "\uff6d", "\uff6e"},
		{"\uff97", "\uff98", "\uff99", "\uff9a", "\uff9b"},
		{"\uff9c", "\uff66", "\uff9d", "\uff70"},
		{"\uff64", "\uff61", "?", "!", "\uff65", " "},
	};

	/** Toggle cycle table for full-width alphabet */
	public static final String[][] JP_FULL_ALPHABET_CYCLE_TABLE = {
		{"\uff0e", "\uff20", "\uff0d", "\uff3f", "\uff0f", "\uff1a", "\uff5e", "\uff11"},
		{"\uff41", "\uff42", "\uff43", "\uff21", "\uff22", "\uff23", "\uff12"},
		{"\uff44", "\uff45", "\uff46", "\uff24", "\uff25", "\uff26", "\uff13"},
		{"\uff47", "\uff48", "\uff49", "\uff27", "\uff28", "\uff29", "\uff14"},
		{"\uff4a", "\uff4b", "\uff4c", "\uff2a", "\uff2b", "\uff2c", "\uff15"},
		{"\uff4d", "\uff4e", "\uff4f", "\uff2d", "\uff2e", "\uff2f", "\uff16"},
		{"\uff50", "\uff51", "\uff52", "\uff53", "\uff30", "\uff31", "\uff32", "\uff33", "\uff17"},
		{"\uff54", "\uff55", "\uff56", "\uff34", "\uff35", "\uff36", "\uff18"},
		{"\uff57", "\uff58", "\uff59", "\uff5a", "\uff37", "\uff38", "\uff39", "\uff3a", "\uff19"},
		{"\uff0d", "\uff10"},
		{"\uff0c", "\uff0e", "\uff1f", "\uff01", "\u30fb", "\u3000"}
	};

	/** Toggle cycle table for half-width alphabet */
	public static final String[][] JP_HALF_ALPHABET_CYCLE_TABLE = {
		{".", "@", "-", "_", "/", ":", "~", "1"},
		{"a", "b", "c", "A", "B", "C", "2"},
		{"d", "e", "f", "D", "E", "F", "3"},
		{"g", "h", "i", "G", "H", "I", "4"},
		{"j", "k", "l", "J", "K", "L", "5"},
		{"m", "n", "o", "M", "N", "O", "6"},
		{"p", "q", "r", "s", "P", "Q", "R", "S", "7"},
		{"t", "u", "v", "T", "U", "V", "8"},
		{"w", "x", "y", "z", "W", "X", "Y", "Z", "9"},
		{"-", "0"},
		{",", ".", "?", "!", ";", " "},
		{"*", "\"", " ", "'", " "},
	};

	private static final String[][][] ALL_CYCLE_TABLES = {
		JP_FULL_HIRAGANA_CYCLE_TABLE,
		JP_FULL_KATAKANA_CYCLE_TABLE,
		JP_HALF_KATAKANA_CYCLE_TABLE,
		JP_HALF_ALPHABET_CYCLE_TABLE,
		JP_FULL_ALPHABET_CYCLE_TABLE,
	};

	private ToggleCycleHelper() {
	}

	/**
	 * Search a character in a single toggle row in forward or reverse order.
	 */
	public static String searchToggleCharacter(final String prevChar, final String[] toggleTable, final boolean reverse) {
		if (prevChar == null || toggleTable == null) {
			return null;
		}
		for (int i = 0; i < toggleTable.length; i++) {
			if (prevChar.equals(toggleTable[i])) {
				if (reverse) {
					return (i == 0) ? toggleTable[toggleTable.length - 1] : toggleTable[i - 1];
				} else {
					return (i + 1 == toggleTable.length) ? toggleTable[0] : toggleTable[i + 1];
				}
			}
		}
		return null;
	}

	/**
	 * Find the toggle cycle table row containing {@code ch}, preferring {@code primaryTable}
	 * and falling back to all standard JA toggle tables.
	 */
	public static String[] findCycleTableRow(final String ch, final String[][] primaryTable) {
		if (ch == null || ch.isEmpty()) {
			return null;
		}
		String[] found = findRowInTable(ch, primaryTable);
		if (found != null) {
			return found;
		}
		for (final String[][] table : ALL_CYCLE_TABLES) {
			if (table == primaryTable) {
				continue;
			}
			found = findRowInTable(ch, table);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Resolve a reverse-toggle character for {@code prevChar}, checking {@code currentRow} first
	 * and falling back to {@code primaryTable} and all standard JA cycle tables.
	 */
	public static ReverseToggleResult resolveReverseToggle(
			final String prevChar,
			final String[] currentRow,
			final String[][] primaryTable) {
		if (prevChar == null || prevChar.isEmpty()) {
			return null;
		}
		String next = searchToggleCharacter(prevChar, currentRow, true);
		if (next != null) {
			return new ReverseToggleResult(next, currentRow);
		}
		final String[] resolvedRow = findCycleTableRow(prevChar, primaryTable);
		if (resolvedRow != null) {
			next = searchToggleCharacter(prevChar, resolvedRow, true);
			if (next != null) {
				return new ReverseToggleResult(next, resolvedRow);
			}
		}
		return null;
	}

	private static String[] findRowInTable(final String ch, final String[][] table) {
		if (table == null) {
			return null;
		}
		for (final String[] row : table) {
			if (row == null) {
				continue;
			}
			for (final String item : row) {
				if (ch.equals(item)) {
					return row;
				}
			}
		}
		return null;
	}
}
