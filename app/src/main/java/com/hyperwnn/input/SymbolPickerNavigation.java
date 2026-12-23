package com.hyperwnn.input;

/**
 * Pure-Java focus navigation state machine for hardware D-pad control in {@link SymbolPickerView}.
 *
 * Zones (top to bottom):
 * - {@link #ZONE_CATEGORY}: 3 category tabs (Symbol / Kaomoji / Emoji)
 * - {@link #ZONE_HISTORY}:  MRU history strip (skipped automatically when empty)
 * - {@link #ZONE_GRID}:     Category character grid ({@code cols} columns)
 * - {@link #ZONE_FOOTER}:   3 action buttons (Continuous / Close / Next Category)
 */
public final class SymbolPickerNavigation {

	public static final int ZONE_CATEGORY = 0;
	public static final int ZONE_HISTORY = 1;
	public static final int ZONE_GRID = 2;
	public static final int ZONE_FOOTER = 3;

	public static final int FOOTER_COUNT = 3;

	public int zone;
	public int index;

	public SymbolPickerNavigation(final int zone, final int index) {
		this.zone = zone;
		this.index = index;
	}

	public void resetForOpen(final int historyCount, final int gridCount) {
		if (historyCount > 0) {
			zone = ZONE_HISTORY;
			index = 0;
		} else if (gridCount > 0) {
			zone = ZONE_GRID;
			index = 0;
		} else {
			zone = ZONE_CATEGORY;
			index = 0;
		}
	}

	public void clamp(final int historyCount, final int gridCount) {
		if (zone == ZONE_HISTORY && historyCount <= 0) {
			zone = (gridCount > 0) ? ZONE_GRID : ZONE_CATEGORY;
			index = 0;
		} else if (zone == ZONE_GRID && gridCount <= 0) {
			zone = ZONE_CATEGORY;
			index = 0;
		}
		final int max = getZoneItemCount(zone, historyCount, gridCount);
		if (max <= 0) {
			index = 0;
		} else if (index < 0) {
			index = 0;
		} else if (index >= max) {
			index = max - 1;
		}
	}

	public void moveLeft(final int historyCount, final int gridCount, final int cols) {
		clamp(historyCount, gridCount);
		final int count = getZoneItemCount(zone, historyCount, gridCount);
		if (count <= 1) {
			return;
		}
		if (zone == ZONE_GRID) {
			index = (index > 0) ? (index - 1) : (count - 1);
		} else {
			index = (index - 1 + count) % count;
		}
	}

	public void moveRight(final int historyCount, final int gridCount, final int cols) {
		clamp(historyCount, gridCount);
		final int count = getZoneItemCount(zone, historyCount, gridCount);
		if (count <= 1) {
			return;
		}
		if (zone == ZONE_GRID) {
			index = (index + 1 < count) ? (index + 1) : 0;
		} else {
			index = (index + 1) % count;
		}
	}

	public void moveUp(final int activeCategory, final int historyCount, final int gridCount, final int cols) {
		clamp(historyCount, gridCount);
		final int safeCols = Math.max(1, cols);
		switch (zone) {
			case ZONE_CATEGORY:
				zone = ZONE_FOOTER;
				index = Math.min(index, FOOTER_COUNT - 1);
				break;

			case ZONE_HISTORY:
				zone = ZONE_CATEGORY;
				index = SymbolCatalog.normalizeCategory(activeCategory);
				break;

			case ZONE_GRID:
				if (index >= safeCols) {
					index -= safeCols;
				} else if (historyCount > 0) {
					zone = ZONE_HISTORY;
					index = Math.min(index, historyCount - 1);
				} else {
					zone = ZONE_CATEGORY;
					index = SymbolCatalog.normalizeCategory(activeCategory);
				}
				break;

			case ZONE_FOOTER:
				if (gridCount > 0) {
					zone = ZONE_GRID;
					final int lastRowStart = ((gridCount - 1) / safeCols) * safeCols;
					final int mappedCol = (index * safeCols) / FOOTER_COUNT;
					index = Math.min(gridCount - 1, lastRowStart + mappedCol);
				} else if (historyCount > 0) {
					zone = ZONE_HISTORY;
					index = 0;
				} else {
					zone = ZONE_CATEGORY;
					index = SymbolCatalog.normalizeCategory(activeCategory);
				}
				break;

			default:
				break;
		}
	}

	public void moveDown(final int activeCategory, final int historyCount, final int gridCount, final int cols) {
		clamp(historyCount, gridCount);
		final int safeCols = Math.max(1, cols);
		switch (zone) {
			case ZONE_CATEGORY:
				if (historyCount > 0) {
					zone = ZONE_HISTORY;
					index = 0;
				} else if (gridCount > 0) {
					zone = ZONE_GRID;
					index = 0;
				} else {
					zone = ZONE_FOOTER;
					index = Math.min(index, FOOTER_COUNT - 1);
				}
				break;

			case ZONE_HISTORY:
				if (gridCount > 0) {
					zone = ZONE_GRID;
					index = Math.min(index, Math.min(safeCols - 1, gridCount - 1));
				} else {
					zone = ZONE_FOOTER;
					index = 0;
				}
				break;

			case ZONE_GRID:
				if (index + safeCols < gridCount) {
					index += safeCols;
				} else {
					final int col = index % safeCols;
					zone = ZONE_FOOTER;
					index = Math.min(FOOTER_COUNT - 1, (col * FOOTER_COUNT) / safeCols);
				}
				break;

			case ZONE_FOOTER:
				zone = ZONE_CATEGORY;
				index = SymbolCatalog.normalizeCategory(activeCategory);
				break;

			default:
				break;
		}
	}

	private static int getZoneItemCount(final int zone, final int historyCount, final int gridCount) {
		switch (zone) {
			case ZONE_CATEGORY:
				return SymbolCatalog.CATEGORY_COUNT;
			case ZONE_HISTORY:
				return historyCount;
			case ZONE_GRID:
				return gridCount;
			case ZONE_FOOTER:
				return FOOTER_COUNT;
			default:
				return 0;
		}
	}
}
