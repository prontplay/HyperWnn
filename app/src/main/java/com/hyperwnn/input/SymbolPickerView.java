package com.hyperwnn.input;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Categorized Symbol / Kaomoji / Emoji picker view rendered inside the IME input container.
 *
 * Layout (top to bottom):
 * 1. Category tabs: 記号 / 顔文字 / 絵文字
 * 2. Persistent MRU input history strip (履歴)
 * 3. Scrollable character grid matching the active category
 * 4. Bottom action bar: 連続入力 (toggle) / 閉じる / →次カテゴリ
 *
 * Supports both touch interaction and full hardware D-pad / Enter / Back / Menu navigation,
 * following the active Material DayNight light/dark palette.
 */
public class SymbolPickerView extends LinearLayout {

	public interface Listener {
		void onSymbolSelected(String symbol, boolean keepOpen);
		void onCloseRequested();
	}

	private final Context mThemedContext;
	private final SharedPreferences mPref;
	private final SymbolPickerNavigation mNav = new SymbolPickerNavigation(SymbolPickerNavigation.ZONE_GRID, 0);
	private final CenterKeyLongPressHelper mCenterKeyLongPress = new CenterKeyLongPressHelper(
			new CenterKeyLongPressHelper.Scheduler() {
				@Override
				public void schedule(final Runnable action, final long delayMs) {
					postDelayed(action, delayMs);
				}

				@Override
				public void cancel(final Runnable action) {
					removeCallbacks(action);
				}
			});

	private Listener mListener;
	private List<String> mExtraSymbols = new ArrayList<String>();
	private List<String> mExtraKaomoji = new ArrayList<String>();

	private int mCurrentCategory = SymbolCatalog.CATEGORY_SYMBOL;
	private int mCurrentEmojiSubcategory = SymbolCatalog.EMOJI_SUBCAT_SMILEYS_PEOPLE;
	private boolean mHalfWidthSymbols = false;
	private boolean mContinuousMode = false;
	private List<String> mHistoryItems = new ArrayList<String>();
	private List<String> mCurrentGridItems = new ArrayList<String>();

	private final TextView[] mCategoryTabs = new TextView[SymbolCatalog.CATEGORY_COUNT];
	private HorizontalScrollView mEmojiSubcatScroll;
	private LinearLayout mEmojiSubcatContainer;
	private final TextView[] mEmojiSubcatTabs = new TextView[SymbolCatalog.EMOJI_SUBCAT_COUNT];
	private final int[] mEmojiSubcatStartIndex = new int[SymbolCatalog.EMOJI_SUBCAT_COUNT];
	private final TextView[] mEmojiSubcatHeaderViews = new TextView[SymbolCatalog.EMOJI_SUBCAT_COUNT];
	private final View[] mEmojiSubcatFirstRowViews = new View[SymbolCatalog.EMOJI_SUBCAT_COUNT];
	private HorizontalScrollView mHistoryScroll;
	private LinearLayout mHistoryContainer;
	private TextView mHistoryEmptyView;
	private TextView mHistoryClearButton;
	private final List<TextView> mHistoryCells = new ArrayList<TextView>();

	private TextView mCategoryHeaderLabel;
	private TextView mCategoryCountLabel;
	private ScrollView mGridScroll;
	private LinearLayout mGridContainer;
	private final List<TextView> mGridCells = new ArrayList<TextView>();

	private final TextView[] mFooterButtons = new TextView[SymbolPickerNavigation.FOOTER_COUNT];

	// Theme colors resolved from themed context (values/ or values-night/)
	private int mColorSurfaceBg;
	private int mColorBarBg;
	private int mColorKeyBg;
	private int mColorKeyStroke;
	private int mColorKeyText;
	private int mColorSubText;
	private int mColorAccent;
	private int mColorSelectedBg;
	private int mColorSelectedText;
	private int mColorFocusFill;

	public SymbolPickerView(final Context themedContext) {
		super(themedContext);
		mThemedContext = themedContext;
		mPref = PreferenceManager.getDefaultSharedPreferences(themedContext.getApplicationContext());
		resolveThemeColors();
		buildLayout();
	}

	@Override
	protected void onDetachedFromWindow() {
		mCenterKeyLongPress.cancel();
		super.onDetachedFromWindow();
	}

	public void cancelPendingLongPress() {
		mCenterKeyLongPress.cancel();
	}

	public void setListener(final Listener listener) {
		mListener = listener;
	}

	public void setExtraItems(final List<String> extraSymbols, final List<String> extraKaomoji) {
		mExtraSymbols = (extraSymbols != null) ? new ArrayList<String>(extraSymbols) : new ArrayList<String>();
		mExtraKaomoji = (extraKaomoji != null) ? new ArrayList<String>(extraKaomoji) : new ArrayList<String>();
	}

	/**
	 * Returns the category tab that must be selected whenever the symbol picker opens.
	 */
	public static int getInitialOpenCategory() {
		return SymbolCatalog.CATEGORY_SYMBOL;
	}

	/**
	 * Opens/refreshes the picker with full-width symbols by default.
	 */
	public void openPicker() {
		openPicker(false);
	}

	/**
	 * Opens/refreshes the picker starting on the Symbol category tab ({@link SymbolCatalog#CATEGORY_SYMBOL})
	 * with the latest MRU history and full-width/half-width symbol set synced with the active input mode.
	 */
	public void openPicker(final boolean halfWidthSymbols) {
		mCenterKeyLongPress.cancel();
		mHalfWidthSymbols = halfWidthSymbols;
		mCurrentCategory = getInitialOpenCategory();
		mCurrentEmojiSubcategory = SymbolCatalog.EMOJI_SUBCAT_SMILEYS_PEOPLE;
		mHistoryItems = SymbolHistoryStore.loadHistory(mPref);
		mContinuousMode = false;
		if (mCategoryTabs[SymbolCatalog.CATEGORY_SYMBOL] != null) {
			mCategoryTabs[SymbolCatalog.CATEGORY_SYMBOL].setText(
					SymbolCatalog.getCategoryTabLabel(SymbolCatalog.CATEGORY_SYMBOL, mHalfWidthSymbols));
		}
		rebuildHistoryViews();
		loadCategory(mCurrentCategory, true);
		mNav.resetForOpen(mHistoryItems.size(), mCurrentGridItems.size());
		updateFocusVisuals();
		scrollFocusedIntoView();
	}

	private int dp(final float dp) {
		return Math.round(dp * mThemedContext.getResources().getDisplayMetrics().density);
	}

	private void resolveThemeColors() {
		final Resources res = mThemedContext.getResources();
		mColorSurfaceBg = res.getColor(R.color.ime_surface_bg);
		mColorBarBg = res.getColor(R.color.candidate_back);
		mColorKeyBg = res.getColor(R.color.ime_key_bg);
		mColorKeyStroke = res.getColor(R.color.ime_key_stroke);
		mColorKeyText = res.getColor(R.color.ime_key_text);
		mColorSubText = res.getColor(R.color.theme_text_secondary);
		mColorAccent = res.getColor(R.color.theme_accent);
		mColorSelectedBg = res.getColor(R.color.ime_cand_selected_bg);
		mColorSelectedText = res.getColor(R.color.ime_cand_selected_text);
		mColorFocusFill = res.getColor(R.color.ime_key_bg_checked);
	}

	private void buildLayout() {
		final int screenH = mThemedContext.getResources().getDisplayMetrics().heightPixels;
		final int screenW = mThemedContext.getResources().getDisplayMetrics().widthPixels;
		final boolean isLandscape = (screenW > screenH);
		// Keep total picker height safely inside Android's IME window height limit (~55% of screen)
		// so the bottom footer buttons are always 100% visible even on compact 480x640 keypad phones.
		final int pickerHeight = isLandscape
				? Math.max(dp(188), Math.min(dp(248), (int) (screenH * 0.54f)))
				: Math.max(dp(236), Math.min(dp(336), (int) (screenH * 0.49f)));

		setOrientation(VERTICAL);
		setLayoutParams(new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				pickerHeight));
		setBackgroundColor(mColorSurfaceBg);
		setPadding(dp(4), dp(3), dp(4), dp(4));

		// 1. Category Tabs Row (記号 / 顔文字 / 絵文字)
		final LinearLayout tabBar = new LinearLayout(mThemedContext);
		tabBar.setOrientation(HORIZONTAL);
		tabBar.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
		tabBar.setGravity(Gravity.CENTER_VERTICAL);
		for (int i = 0; i < SymbolCatalog.CATEGORY_COUNT; i++) {
			final int category = i;
			final TextView tab = new TextView(mThemedContext);
			final LayoutParams lp = new LayoutParams(0, dp(30), 1f);
			if (i > 0) {
				lp.leftMargin = dp(4);
			}
			tab.setLayoutParams(lp);
			tab.setGravity(Gravity.CENTER);
			tab.setSingleLine(true);
			tab.setEllipsize(TextUtils.TruncateAt.END);
			tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tab.setTypeface(Typeface.DEFAULT_BOLD);
			tab.setText(SymbolCatalog.getCategoryTabLabel(category));
			tab.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					selectCategory(category, false);
				}
			});
			mCategoryTabs[i] = tab;
			tabBar.addView(tab);
		}
		addView(tabBar);

		// 1b. Emoji Subcategory Strip (visible only when CATEGORY_EMOJI is selected)
		mEmojiSubcatScroll = new HorizontalScrollView(mThemedContext);
		final LayoutParams subcatScrollLp = new LayoutParams(LayoutParams.MATCH_PARENT, dp(28));
		subcatScrollLp.topMargin = dp(3);
		mEmojiSubcatScroll.setLayoutParams(subcatScrollLp);
		mEmojiSubcatScroll.setHorizontalScrollBarEnabled(false);
		mEmojiSubcatScroll.setVisibility(View.GONE);

		mEmojiSubcatContainer = new LinearLayout(mThemedContext);
		mEmojiSubcatContainer.setOrientation(HORIZONTAL);
		mEmojiSubcatContainer.setGravity(Gravity.CENTER_VERTICAL);
		for (int i = 0; i < SymbolCatalog.EMOJI_SUBCAT_COUNT; i++) {
			final int subcat = i;
			final TextView chip = new TextView(mThemedContext);
			final LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(26));
			if (i > 0) {
				lp.leftMargin = dp(3);
			}
			chip.setLayoutParams(lp);
			chip.setGravity(Gravity.CENTER);
			chip.setSingleLine(true);
			chip.setPadding(dp(7), 0, dp(7), 0);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			chip.setTypeface(Typeface.DEFAULT_BOLD);
			chip.setText(SymbolCatalog.getEmojiSubcategoryIcon(subcat) + " " + SymbolCatalog.getEmojiSubcategoryTitle(subcat));
			chip.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					selectEmojiSubcategory(subcat);
				}
			});
			mEmojiSubcatTabs[i] = chip;
			mEmojiSubcatContainer.addView(chip);
		}
		mEmojiSubcatScroll.addView(mEmojiSubcatContainer);
		addView(mEmojiSubcatScroll);

		// 2. Compact Inline History Row ("履歴" badge on left + scrollable history strip)
		final LinearLayout historyRow = new LinearLayout(mThemedContext);
		historyRow.setOrientation(HORIZONTAL);
		historyRow.setGravity(Gravity.CENTER_VERTICAL);
		final LayoutParams histRowLp = new LayoutParams(LayoutParams.MATCH_PARENT, dp(32));
		histRowLp.topMargin = dp(3);
		historyRow.setLayoutParams(histRowLp);
		historyRow.setBackgroundColor(mColorBarBg);

		final TextView historyLabel = new TextView(mThemedContext);
		historyLabel.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
		historyLabel.setGravity(Gravity.CENTER);
		historyLabel.setPadding(dp(6), 0, dp(5), 0);
		historyLabel.setText("履歴");
		historyLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		historyLabel.setTypeface(Typeface.DEFAULT_BOLD);
		historyLabel.setTextColor(mColorSubText);
		historyRow.addView(historyLabel);

		mHistoryScroll = new HorizontalScrollView(mThemedContext);
		mHistoryScroll.setLayoutParams(new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
		mHistoryScroll.setHorizontalScrollBarEnabled(false);
		mHistoryScroll.setFillViewport(true);

		mHistoryContainer = new LinearLayout(mThemedContext);
		mHistoryContainer.setOrientation(HORIZONTAL);
		mHistoryContainer.setGravity(Gravity.CENTER_VERTICAL);
		mHistoryContainer.setPadding(dp(2), dp(2), dp(3), dp(2));
		mHistoryScroll.addView(mHistoryContainer);

		mHistoryEmptyView = new TextView(mThemedContext);
		mHistoryEmptyView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
		mHistoryEmptyView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
		mHistoryEmptyView.setPadding(dp(4), 0, dp(6), 0);
		mHistoryEmptyView.setText("入力した記号・顔文字・絵文字がここに表示されます");
		mHistoryEmptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		mHistoryEmptyView.setTextColor(mColorSubText);
		mHistoryEmptyView.setSingleLine(true);
		mHistoryEmptyView.setEllipsize(TextUtils.TruncateAt.END);
		historyRow.addView(mHistoryScroll);

		mHistoryClearButton = new TextView(mThemedContext);
		final LayoutParams clearLp = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(26));
		clearLp.leftMargin = dp(3);
		clearLp.rightMargin = dp(3);
		mHistoryClearButton.setLayoutParams(clearLp);
		mHistoryClearButton.setGravity(Gravity.CENTER);
		mHistoryClearButton.setPadding(dp(7), 0, dp(7), 0);
		mHistoryClearButton.setText("クリア");
		mHistoryClearButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		mHistoryClearButton.setTypeface(Typeface.DEFAULT_BOLD);
		mHistoryClearButton.setSingleLine(true);
		mHistoryClearButton.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, dp(1), dp(6)));
		mHistoryClearButton.setTextColor(mColorSubText);
		mHistoryClearButton.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				if (!mHistoryItems.isEmpty()) {
					clearAllHistory();
				}
			}
		});
		historyRow.addView(mHistoryClearButton);
		updateHistoryClearButtonState();
		addView(historyRow);

		// 3. Category Header Row + Flexible Scrollable Grid (weight=1f so footer never clips)
		final LinearLayout catHeaderRow = new LinearLayout(mThemedContext);
		catHeaderRow.setOrientation(HORIZONTAL);
		final LayoutParams catHeaderLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
		catHeaderLp.topMargin = dp(3);
		catHeaderLp.bottomMargin = dp(2);
		catHeaderRow.setLayoutParams(catHeaderLp);
		catHeaderRow.setPadding(dp(4), 0, dp(4), 0);
		catHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

		mCategoryHeaderLabel = new TextView(mThemedContext);
		mCategoryHeaderLabel.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
		mCategoryHeaderLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		mCategoryHeaderLabel.setTypeface(Typeface.DEFAULT_BOLD);
		mCategoryHeaderLabel.setTextColor(mColorKeyText);
		mCategoryHeaderLabel.setSingleLine(true);
		mCategoryHeaderLabel.setEllipsize(TextUtils.TruncateAt.END);
		catHeaderRow.addView(mCategoryHeaderLabel);

		mCategoryCountLabel = new TextView(mThemedContext);
		mCategoryCountLabel.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
		mCategoryCountLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
		mCategoryCountLabel.setTextColor(mColorSubText);
		catHeaderRow.addView(mCategoryCountLabel);
		addView(catHeaderRow);

		mGridScroll = new ScrollView(mThemedContext);
		mGridScroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
		mGridScroll.setVerticalScrollBarEnabled(true);
		mGridScroll.setBackgroundColor(mColorBarBg);
		mGridScroll.getViewTreeObserver().addOnScrollChangedListener(
				new android.view.ViewTreeObserver.OnScrollChangedListener() {
					@Override
					public void onScrollChanged() {
						syncEmojiSubcategoryFromScroll();
					}
				});

		mGridContainer = new LinearLayout(mThemedContext);
		mGridContainer.setOrientation(VERTICAL);
		mGridContainer.setPadding(dp(2), dp(2), dp(2), dp(2));
		mGridScroll.addView(mGridContainer);
		addView(mGridScroll);

		// 4. Footer Action Bar (連続入力 / 閉じる / →次カテゴリ)
		final LinearLayout footerBar = new LinearLayout(mThemedContext);
		footerBar.setOrientation(HORIZONTAL);
		final LayoutParams footerLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
		footerLp.topMargin = dp(4);
		footerBar.setLayoutParams(footerLp);

		for (int i = 0; i < SymbolPickerNavigation.FOOTER_COUNT; i++) {
			final int footerIdx = i;
			final TextView btn = new TextView(mThemedContext);
			final LayoutParams lp = new LayoutParams(0, dp(32), 1f);
			if (i > 0) {
				lp.leftMargin = dp(4);
			}
			btn.setLayoutParams(lp);
			btn.setGravity(Gravity.CENTER);
			btn.setSingleLine(true);
			btn.setEllipsize(TextUtils.TruncateAt.END);
			btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			btn.setTypeface(Typeface.DEFAULT_BOLD);
			btn.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					executeFooterAction(footerIdx);
				}
			});
			mFooterButtons[i] = btn;
			footerBar.addView(btn);
		}
		addView(footerBar);
	}

	private void selectCategory(final int category, final boolean keepCategoryFocus) {
		mCenterKeyLongPress.cancel();
		final int normalized = SymbolCatalog.normalizeCategory(category);
		loadCategory(normalized, true);
		if (keepCategoryFocus) {
			mNav.zone = SymbolPickerNavigation.ZONE_CATEGORY;
			mNav.index = normalized;
		} else {
			mNav.zone = (mCurrentGridItems.isEmpty())
					? SymbolPickerNavigation.ZONE_CATEGORY
					: SymbolPickerNavigation.ZONE_GRID;
			mNav.index = 0;
		}
		updateFocusVisuals();
		scrollFocusedIntoView();
	}

	private void selectEmojiSubcategory(final int subcategory) {
		mCenterKeyLongPress.cancel();
		mCurrentEmojiSubcategory = SymbolCatalog.normalizeEmojiSubcategory(subcategory);
		if (mCurrentCategory != SymbolCatalog.CATEGORY_EMOJI) {
			mCurrentCategory = SymbolCatalog.CATEGORY_EMOJI;
			loadCategory(SymbolCatalog.CATEGORY_EMOJI, false);
		} else {
			updateEmojiHeaderTexts();
		}
		final int targetIndex = (mCurrentEmojiSubcategory >= 0 && mCurrentEmojiSubcategory < mEmojiSubcatStartIndex.length)
				? mEmojiSubcatStartIndex[mCurrentEmojiSubcategory]
				: 0;
		mNav.zone = mCurrentGridItems.isEmpty()
				? SymbolPickerNavigation.ZONE_CATEGORY
				: SymbolPickerNavigation.ZONE_GRID;
		mNav.index = Math.max(0, Math.min(targetIndex, Math.max(0, mCurrentGridItems.size() - 1)));
		updateFocusVisuals();
		scrollEmojiSectionToTop(mCurrentEmojiSubcategory);
		scrollEmojiSubcatIntoView();
	}

	private void updateEmojiHeaderTexts() {
		if (mCurrentCategory != SymbolCatalog.CATEGORY_EMOJI) {
			return;
		}
		mCategoryHeaderLabel.setText(
				"絵文字 / " + SymbolCatalog.getEmojiSubcategoryTitle(mCurrentEmojiSubcategory));
		mCategoryCountLabel.setText("[逆トグル]分類切替　[メニュー]タブ切替");
	}

	private int findEmojiSubcategoryForIndex(final int gridIndex) {
		int found = 0;
		for (int s = 0; s < SymbolCatalog.EMOJI_SUBCAT_COUNT; s++) {
			if (gridIndex >= mEmojiSubcatStartIndex[s]) {
				found = s;
			} else {
				break;
			}
		}
		return found;
	}

	private void syncEmojiSubcategoryFromGridFocus() {
		if (mCurrentCategory != SymbolCatalog.CATEGORY_EMOJI || mNav.zone != SymbolPickerNavigation.ZONE_GRID) {
			return;
		}
		final int sub = findEmojiSubcategoryForIndex(mNav.index);
		if (sub != mCurrentEmojiSubcategory) {
			mCurrentEmojiSubcategory = sub;
			SymbolHistoryStore.saveLastEmojiSubcategory(mPref, mCurrentEmojiSubcategory);
			updateEmojiHeaderTexts();
			scrollEmojiSubcatIntoView();
		}
	}

	private void syncEmojiSubcategoryFromScroll() {
		if (mCurrentCategory != SymbolCatalog.CATEGORY_EMOJI || mGridScroll == null || getVisibility() != View.VISIBLE) {
			return;
		}
		final int scrollY = mGridScroll.getScrollY();
		final int threshold = scrollY + dp(14);
		int active = 0;
		for (int s = 0; s < SymbolCatalog.EMOJI_SUBCAT_COUNT; s++) {
			final View anchor = (mEmojiSubcatFirstRowViews[s] != null)
					? mEmojiSubcatFirstRowViews[s]
					: mEmojiSubcatHeaderViews[s];
			if (anchor != null && anchor.getTop() <= threshold) {
				active = s;
			}
		}
		if (active != mCurrentEmojiSubcategory) {
			mCurrentEmojiSubcategory = active;
			SymbolHistoryStore.saveLastEmojiSubcategory(mPref, mCurrentEmojiSubcategory);
			updateEmojiHeaderTexts();
			updateEmojiSubcatChipVisuals();
			scrollEmojiSubcatIntoView();
		}
	}

	private void scrollEmojiSectionToTop(final int subcategory) {
		if (mGridScroll == null || subcategory < 0 || subcategory >= mEmojiSubcatFirstRowViews.length) {
			return;
		}
		final View target = (mEmojiSubcatFirstRowViews[subcategory] != null)
				? mEmojiSubcatFirstRowViews[subcategory]
				: mEmojiSubcatHeaderViews[subcategory];
		if (target == null) {
			return;
		}
		mGridScroll.post(new Runnable() {
			@Override
			public void run() {
				if (mGridScroll != null) {
					final int y = (subcategory == 0) ? 0 : Math.max(0, target.getTop() - dp(2));
					mGridScroll.scrollTo(0, y);
				}
			}
		});
	}

	private void loadCategory(final int category, final boolean resetScroll) {
		mCurrentCategory = SymbolCatalog.normalizeCategory(category);
		final boolean isEmoji = (mCurrentCategory == SymbolCatalog.CATEGORY_EMOJI);

		if (isEmoji) {
			final List<String> allEmoji = new ArrayList<String>();
			for (int s = 0; s < SymbolCatalog.EMOJI_SUBCAT_COUNT; s++) {
				mEmojiSubcatStartIndex[s] = allEmoji.size();
				allEmoji.addAll(SymbolCatalog.getEmojiSubcategoryItems(s));
			}
			mCurrentGridItems = allEmoji;
		} else {
			final List<String> extras = (mCurrentCategory == SymbolCatalog.CATEGORY_SYMBOL)
					? mExtraSymbols
					: mExtraKaomoji;
			mCurrentGridItems = SymbolCatalog.getItems(
					mCurrentCategory,
					mHalfWidthSymbols,
					mCurrentEmojiSubcategory,
					extras);
		}

		if (mEmojiSubcatScroll != null) {
			mEmojiSubcatScroll.setVisibility(isEmoji ? View.VISIBLE : View.GONE);
		}
		if (isEmoji) {
			updateEmojiHeaderTexts();
			scrollEmojiSubcatIntoView();
		} else {
			mCategoryHeaderLabel.setText(SymbolCatalog.getCategoryTitle(mCurrentCategory, mHalfWidthSymbols));
			mCategoryCountLabel.setText(mCurrentGridItems.size() + "件  [メニュー]タブ切替");
		}

		rebuildGridViews();
		if (mGridScroll != null) {
			if (isEmoji && !resetScroll && mCurrentEmojiSubcategory > 0) {
				scrollEmojiSectionToTop(mCurrentEmojiSubcategory);
			} else if (resetScroll) {
				mGridScroll.scrollTo(0, 0);
			}
		}
		updateFooterLabels();
	}

	private void scrollEmojiSubcatIntoView() {
		if (mEmojiSubcatScroll == null || mCurrentEmojiSubcategory < 0
				|| mCurrentEmojiSubcategory >= mEmojiSubcatTabs.length) {
			return;
		}
		final TextView target = mEmojiSubcatTabs[mCurrentEmojiSubcategory];
		if (target == null) {
			return;
		}
		mEmojiSubcatScroll.post(new Runnable() {
			@Override
			public void run() {
				final int left = target.getLeft();
				final int right = target.getRight();
				final int scrollX = mEmojiSubcatScroll.getScrollX();
				final int width = mEmojiSubcatScroll.getWidth();
				if (width <= 0) {
					return;
				}
				if (left < scrollX) {
					mEmojiSubcatScroll.smoothScrollTo(Math.max(0, left - dp(8)), 0);
				} else if (right > scrollX + width) {
					mEmojiSubcatScroll.smoothScrollTo(right - width + dp(8), 0);
				}
			}
		});
	}

	private void rebuildHistoryViews() {
		mHistoryContainer.removeAllViews();
		mHistoryCells.clear();
		updateHistoryClearButtonState();

		if (mHistoryItems.isEmpty()) {
			mHistoryContainer.addView(mHistoryEmptyView);
			return;
		}

		final int cellH = dp(26);
		final int minCellW = dp(34);
		final int padH = dp(7);
		final int gap = dp(3);

		for (int i = 0; i < mHistoryItems.size(); i++) {
			final String item = mHistoryItems.get(i);
			final int idx = i;
			final TextView cell = new TextView(mThemedContext);
			final LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, cellH);
			if (i > 0) {
				lp.leftMargin = gap;
			}
			cell.setLayoutParams(lp);
			cell.setMinWidth(minCellW);
			cell.setPadding(padH, 0, padH, 0);
			cell.setGravity(Gravity.CENTER);
			cell.setSingleLine(true);
			cell.setText(item);
			cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, (item.length() > 3) ? 12f : 14.5f);
			cell.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					mNav.zone = SymbolPickerNavigation.ZONE_HISTORY;
					mNav.index = idx;
					commitItem(item);
				}
			});
			cell.setLongClickable(true);
			cell.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(final View v) {
					v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
					removeHistoryItem(item, idx);
					return true;
				}
			});
			mHistoryCells.add(cell);
			mHistoryContainer.addView(cell);
		}
	}

	private void updateHistoryClearButtonState() {
		if (mHistoryClearButton == null) {
			return;
		}
		final boolean hasHistory = !mHistoryItems.isEmpty();
		mHistoryClearButton.setEnabled(hasHistory);
		mHistoryClearButton.setClickable(hasHistory);
		mHistoryClearButton.setAlpha(hasHistory ? 1.0f : 0.42f);
		mHistoryClearButton.setTextColor(hasHistory ? mColorKeyText : mColorSubText);
	}

	private void clearAllHistory() {
		mCenterKeyLongPress.cancel();
		SymbolHistoryStore.clearHistory(mPref);
		mHistoryItems = new ArrayList<String>();
		rebuildHistoryViews();
		if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY) {
			mNav.resetForOpen(0, mCurrentGridItems.size());
		}
		updateFocusVisuals();
		scrollFocusedIntoView();
	}

	private void removeHistoryItem(final String item, final int removedIndex) {
		mHistoryItems = SymbolHistoryStore.removeItem(mPref, item);
		rebuildHistoryViews();
		if (mHistoryItems.isEmpty()) {
			if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY) {
				mNav.resetForOpen(0, mCurrentGridItems.size());
			}
		} else if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY) {
			mNav.index = Math.max(0, Math.min(mNav.index, mHistoryItems.size() - 1));
		}
		updateFocusVisuals();
		scrollFocusedIntoView();
	}

	private void rebuildGridViews() {
		mGridContainer.removeAllViews();
		mGridCells.clear();
		for (int s = 0; s < mEmojiSubcatHeaderViews.length; s++) {
			mEmojiSubcatHeaderViews[s] = null;
			mEmojiSubcatFirstRowViews[s] = null;
		}

		final int cols = SymbolCatalog.getColumnCount(mCurrentCategory);
		final int cellH = (mCurrentCategory == SymbolCatalog.CATEGORY_KAOMOJI) ? dp(36) : dp(38);
		final float textSp = (mCurrentCategory == SymbolCatalog.CATEGORY_KAOMOJI)
				? 12f
				: (mCurrentCategory == SymbolCatalog.CATEGORY_EMOJI ? 18f : 16f);

		if (mCurrentCategory == SymbolCatalog.CATEGORY_EMOJI) {
			int globalIdx = 0;
			for (int s = 0; s < SymbolCatalog.EMOJI_SUBCAT_COUNT; s++) {
				final List<String> subItems = SymbolCatalog.getEmojiSubcategoryItems(s);
				// Omit duplicate section header for the first category (s == 0) because the fixed
				// header ("絵文字 / 表情・人") and selected chip already sit immediately above it.
				if (s > 0) {
					final TextView sectionHeader = new TextView(mThemedContext);
					final LayoutParams hdrLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
					hdrLp.topMargin = dp(6);
					hdrLp.bottomMargin = dp(2);
					sectionHeader.setLayoutParams(hdrLp);
					sectionHeader.setPadding(dp(4), dp(1), dp(4), dp(1));
					sectionHeader.setText(
							SymbolCatalog.getEmojiSubcategoryIcon(s)
									+ " " + SymbolCatalog.getEmojiSubcategoryTitle(s));
					sectionHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
					sectionHeader.setTypeface(Typeface.DEFAULT_BOLD);
					sectionHeader.setTextColor(mColorSubText);
					mEmojiSubcatHeaderViews[s] = sectionHeader;
					mGridContainer.addView(sectionHeader);
				}

				final int rowChildIndex = mGridContainer.getChildCount();
				globalIdx = appendGridSection(subItems, globalIdx, cols, cellH, textSp);
				if (mGridContainer.getChildCount() > rowChildIndex) {
					mEmojiSubcatFirstRowViews[s] = mGridContainer.getChildAt(rowChildIndex);
				}
			}
			return;
		}

		appendGridSection(mCurrentGridItems, 0, cols, cellH, textSp);
	}

	private int appendGridSection(
			final List<String> items,
			final int startGlobalIdx,
			final int cols,
			final int cellH,
			final float textSp) {
		final int total = items.size();
		LinearLayout currentRow = null;
		int globalIdx = startGlobalIdx;
		for (int i = 0; i < total; i++) {
			if (i % cols == 0) {
				currentRow = new LinearLayout(mThemedContext);
				currentRow.setOrientation(HORIZONTAL);
				final LayoutParams rowLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
				if (i > 0) {
					rowLp.topMargin = dp(2);
				}
				currentRow.setLayoutParams(rowLp);
				mGridContainer.addView(currentRow);
			}
			final String item = items.get(i);
			final int idx = globalIdx++;
			final TextView cell = new TextView(mThemedContext);
			final LayoutParams lp = new LayoutParams(0, cellH, 1f);
			if (i % cols > 0) {
				lp.leftMargin = dp(2);
			}
			cell.setLayoutParams(lp);
			cell.setGravity(Gravity.CENTER);
			cell.setSingleLine(true);
			cell.setEllipsize(TextUtils.TruncateAt.END);
			cell.setPadding(dp(2), 0, dp(2), 0);
			cell.setText(item);
			cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
			cell.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					mNav.zone = SymbolPickerNavigation.ZONE_GRID;
					mNav.index = idx;
					commitItem(item);
				}
			});
			mGridCells.add(cell);
			currentRow.addView(cell);
		}

		// Pad trailing cells on the last incomplete row so column widths stay uniform
		final int remainder = total % cols;
		if (remainder != 0 && currentRow != null) {
			for (int pad = remainder; pad < cols; pad++) {
				final View spacer = new View(mThemedContext);
				final LayoutParams lp = new LayoutParams(0, cellH, 1f);
				lp.leftMargin = dp(2);
				spacer.setLayoutParams(lp);
				currentRow.addView(spacer);
			}
		}
		return globalIdx;
	}

	private void commitItem(final String item) {
		if (item == null || item.isEmpty()) {
			return;
		}
		mHistoryItems = SymbolHistoryStore.recordUsage(mPref, item);
		if (mListener != null) {
			mListener.onSymbolSelected(item, mContinuousMode);
		}
		if (mContinuousMode) {
			rebuildHistoryViews();
			mNav.clamp(mHistoryItems.size(), mCurrentGridItems.size());
			updateFocusVisuals();
		}
	}

	private void executeFooterAction(final int footerIdx) {
		switch (footerIdx) {
			case 0:
				mContinuousMode = !mContinuousMode;
				updateFooterLabels();
				updateFocusVisuals();
				break;
			case 1:
				if (mListener != null) {
					mListener.onCloseRequested();
				}
				break;
			case 2:
				selectCategory(SymbolCatalog.getNextCategory(mCurrentCategory), false);
				break;
			default:
				break;
		}
	}

	private void updateFooterLabels() {
		mFooterButtons[0].setText(mContinuousMode ? "連続入力 ON" : "連続入力");
		mFooterButtons[1].setText("閉じる");
		final int nextCat = SymbolCatalog.getNextCategory(mCurrentCategory);
		mFooterButtons[2].setText("→" + SymbolCatalog.getCategoryTitle(nextCat));
	}

	private GradientDrawable makeBoxDrawable(final int fillColor, final int strokeColor, final int strokePx, final int radiusPx) {
		final GradientDrawable gd = new GradientDrawable();
		gd.setShape(GradientDrawable.RECTANGLE);
		gd.setCornerRadius(radiusPx);
		gd.setColor(fillColor);
		if (strokePx > 0) {
			gd.setStroke(strokePx, strokeColor);
		}
		return gd;
	}

	private void updateFocusVisuals() {
		final int radius = dp(6);
		final int strokeNormal = dp(1);
		final int strokeFocus = dp(2);

		// 1. Category tabs
		for (int i = 0; i < SymbolCatalog.CATEGORY_COUNT; i++) {
			final boolean isActiveCat = (i == mCurrentCategory);
			final boolean isFocused = (mNav.zone == SymbolPickerNavigation.ZONE_CATEGORY && mNav.index == i);
			final TextView tab = mCategoryTabs[i];
			if (isFocused) {
				tab.setBackground(makeBoxDrawable(mColorSelectedBg, mColorAccent, strokeFocus, radius));
				tab.setTextColor(mColorSelectedText);
			} else if (isActiveCat) {
				tab.setBackground(makeBoxDrawable(mColorFocusFill, mColorAccent, strokeFocus, radius));
				tab.setTextColor(mColorAccent);
			} else {
				tab.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, strokeNormal, radius));
				tab.setTextColor(mColorSubText);
			}
		}

		// 1b. Emoji subcategory chips
		updateEmojiSubcatChipVisuals();

		// 2. History cells
		for (int i = 0; i < mHistoryCells.size(); i++) {
			final boolean isFocused = (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY && mNav.index == i);
			final TextView cell = mHistoryCells.get(i);
			if (isFocused) {
				cell.setBackground(makeBoxDrawable(mColorSelectedBg, mColorAccent, strokeFocus, radius));
				cell.setTextColor(mColorSelectedText);
			} else {
				cell.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, strokeNormal, radius));
				cell.setTextColor(mColorKeyText);
			}
		}

		// 3. Grid cells
		for (int i = 0; i < mGridCells.size(); i++) {
			final boolean isFocused = (mNav.zone == SymbolPickerNavigation.ZONE_GRID && mNav.index == i);
			final TextView cell = mGridCells.get(i);
			if (isFocused) {
				cell.setBackground(makeBoxDrawable(mColorSelectedBg, mColorAccent, strokeFocus, radius));
				cell.setTextColor(mColorSelectedText);
			} else {
				cell.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, strokeNormal, radius));
				cell.setTextColor(mColorKeyText);
			}
		}

		// 4. Footer buttons
		for (int i = 0; i < SymbolPickerNavigation.FOOTER_COUNT; i++) {
			final boolean isFocused = (mNav.zone == SymbolPickerNavigation.ZONE_FOOTER && mNav.index == i);
			final boolean isActiveToggle = (i == 0 && mContinuousMode);
			final TextView btn = mFooterButtons[i];
			if (isFocused) {
				btn.setBackground(makeBoxDrawable(mColorSelectedBg, mColorAccent, strokeFocus, radius));
				btn.setTextColor(mColorSelectedText);
			} else if (isActiveToggle) {
				btn.setBackground(makeBoxDrawable(mColorFocusFill, mColorAccent, strokeFocus, radius));
				btn.setTextColor(mColorAccent);
			} else {
				btn.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, strokeNormal, radius));
				btn.setTextColor(mColorKeyText);
			}
		}
	}

	private void updateEmojiSubcatChipVisuals() {
		final int radius = dp(6);
		final int strokeNormal = dp(1);
		final int strokeFocus = dp(2);
		for (int i = 0; i < SymbolCatalog.EMOJI_SUBCAT_COUNT; i++) {
			final TextView chip = mEmojiSubcatTabs[i];
			if (chip == null) {
				continue;
			}
			if (i == mCurrentEmojiSubcategory) {
				chip.setBackground(makeBoxDrawable(mColorSelectedBg, mColorAccent, strokeFocus, radius));
				chip.setTextColor(mColorSelectedText);
			} else {
				chip.setBackground(makeBoxDrawable(mColorKeyBg, mColorKeyStroke, strokeNormal, radius));
				chip.setTextColor(mColorSubText);
			}
		}
	}

	private void scrollFocusedIntoView() {
		if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY && mNav.index < mHistoryCells.size()) {
			final TextView target = mHistoryCells.get(mNav.index);
			mHistoryScroll.post(new Runnable() {
				@Override
				public void run() {
					final int left = target.getLeft();
					final int right = target.getRight();
					final int scrollX = mHistoryScroll.getScrollX();
					final int width = mHistoryScroll.getWidth();
					if (left < scrollX) {
						mHistoryScroll.smoothScrollTo(Math.max(0, left - dp(8)), 0);
					} else if (right > scrollX + width) {
						mHistoryScroll.smoothScrollTo(right - width + dp(8), 0);
					}
				}
			});
		} else if (mNav.zone == SymbolPickerNavigation.ZONE_GRID && mNav.index < mGridCells.size()) {
			final TextView target = mGridCells.get(mNav.index);
			mGridScroll.post(new Runnable() {
				@Override
				public void run() {
					final View row = (View) target.getParent();
					if (row == null) {
						return;
					}
					final int top = row.getTop();
					final int bottom = row.getBottom();
					final int scrollY = mGridScroll.getScrollY();
					final int height = mGridScroll.getHeight();
					if (top < scrollY) {
						mGridScroll.smoothScrollTo(0, Math.max(0, top - dp(4)));
					} else if (bottom > scrollY + height) {
						mGridScroll.smoothScrollTo(0, bottom - height + dp(4));
					}
				}
			});
		}
	}

	/**
	 * Handles hardware key events while the symbol picker is shown.
	 *
	 * @return {@code true} if consumed by the symbol picker.
	 */
	public boolean handleKeyDown(final int keyCode) {
		return handleKeyDown(keyCode, 0);
	}

	/**
	 * Handles hardware key events with repeat count while the symbol picker is shown.
	 * On {@link SymbolPickerNavigation#ZONE_HISTORY}, a short center-key press inserts the item
	 * and a long press deletes it from history (matching touch long-press).
	 *
	 * @return {@code true} if consumed by the symbol picker.
	 */
	public boolean handleKeyDown(final int keyCode, final int repeatCount) {
		if (mCenterKeyLongPress.consumeRepeatIfTracking(keyCode, repeatCount)) {
			return true;
		}

		final int histCount = mHistoryItems.size();
		final int gridCount = mCurrentGridItems.size();
		final int cols = SymbolCatalog.getColumnCount(mCurrentCategory);

		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_LEFT:
				mNav.moveLeft(histCount, gridCount, cols);
				if (mNav.zone == SymbolPickerNavigation.ZONE_CATEGORY) {
					selectCategory(mNav.index, true);
				} else {
					syncEmojiSubcategoryFromGridFocus();
					updateFocusVisuals();
					scrollFocusedIntoView();
				}
				return true;

			case KeyEvent.KEYCODE_DPAD_RIGHT:
				mNav.moveRight(histCount, gridCount, cols);
				if (mNav.zone == SymbolPickerNavigation.ZONE_CATEGORY) {
					selectCategory(mNav.index, true);
				} else {
					syncEmojiSubcategoryFromGridFocus();
					updateFocusVisuals();
					scrollFocusedIntoView();
				}
				return true;

			case KeyEvent.KEYCODE_DPAD_UP:
				mNav.moveUp(mCurrentCategory, histCount, gridCount, cols);
				syncEmojiSubcategoryFromGridFocus();
				updateFocusVisuals();
				scrollFocusedIntoView();
				return true;

			case KeyEvent.KEYCODE_DPAD_DOWN:
				mNav.moveDown(mCurrentCategory, histCount, gridCount, cols);
				syncEmojiSubcategoryFromGridFocus();
				updateFocusVisuals();
				scrollFocusedIntoView();
				return true;

			case KeyEvent.KEYCODE_DPAD_CENTER:
			case KeyEvent.KEYCODE_ENTER:
			case KeyEvent.KEYCODE_NUMPAD_ENTER:
				if (repeatCount > 0) {
					return true;
				}
				if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY
						&& mNav.index >= 0 && mNav.index < mHistoryItems.size()) {
					final String targetItem = mHistoryItems.get(mNav.index);
					final int targetIdx = mNav.index;
					mCenterKeyLongPress.beginLongPress(
							keyCode,
							CenterKeyLongPressHelper.resolveTimeoutMs(mPref),
							new Runnable() {
								@Override
								public void run() {
									commitItem(targetItem);
								}
							},
							new Runnable() {
								@Override
								public void run() {
									performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
									removeHistoryItem(targetItem, targetIdx);
								}
							});
					return true;
				}
				activateFocusedItem();
				return true;

			case KeyEvent.KEYCODE_BACK:
			case KeyEvent.KEYCODE_ESCAPE:
				if (mListener != null) {
					mListener.onCloseRequested();
				}
				return true;

			case KeyEvent.KEYCODE_MENU:
			case KeyEvent.KEYCODE_POUND:
				selectCategory(SymbolCatalog.getNextCategory(mCurrentCategory), false);
				return true;

			case KeyEvent.KEYCODE_CALL:
			case DefaultSoftKeyboard.KEYCODE_JP12_REVERSE:
				// Only cycle emoji subcategories while the Emoji tab is active;
				// never jump from Symbol or Kaomoji screens into the Emoji screen.
				if (mCurrentCategory == SymbolCatalog.CATEGORY_EMOJI) {
					selectEmojiSubcategory(SymbolCatalog.getNextEmojiSubcategory(mCurrentEmojiSubcategory));
				}
				return true;

			case KeyEvent.KEYCODE_DEL:
				if (mNav.zone == SymbolPickerNavigation.ZONE_HISTORY
						&& mNav.index >= 0 && mNav.index < mHistoryItems.size()) {
					removeHistoryItem(mHistoryItems.get(mNav.index), mNav.index);
					return true;
				}
				return false;

			case KeyEvent.KEYCODE_STAR:
				// Consume toggle/star key safely without jumping across tabs to Emoji
				return true;

			default:
				// Consume other numeric keys while picker is open so they do not leak into the editor
				if ((keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9)) {
					return true;
				}
				return false;
		}
	}

	/**
	 * Handles hardware key-up events while the symbol picker is shown.
	 *
	 * @return {@code true} if consumed by a pending center-key short/long press.
	 */
	public boolean handleKeyUp(final int keyCode) {
		return mCenterKeyLongPress.onKeyUp(keyCode);
	}

	private void activateFocusedItem() {
		switch (mNav.zone) {
			case SymbolPickerNavigation.ZONE_CATEGORY:
				selectCategory(mNav.index, false);
				break;
			case SymbolPickerNavigation.ZONE_HISTORY:
				if (mNav.index >= 0 && mNav.index < mHistoryItems.size()) {
					commitItem(mHistoryItems.get(mNav.index));
				}
				break;
			case SymbolPickerNavigation.ZONE_GRID:
				if (mNav.index >= 0 && mNav.index < mCurrentGridItems.size()) {
					commitItem(mCurrentGridItems.get(mNav.index));
				}
				break;
			case SymbolPickerNavigation.ZONE_FOOTER:
				executeFooterAction(mNav.index);
				break;
			default:
				break;
		}
	}
}
