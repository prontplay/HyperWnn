package com.hyperwnn.input;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.BackgroundColorSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hierarchical inline utility menu rendered inside the IME input container when tapping
 * the "メニュー" button on the 1-row mini-key bar.
 *
 * Menu structure:
 * - コピー
 * - クリップボード (persistent MRU clipboard history; selecting an item pastes it)
 * - 呼出
 *   - 連絡先 (Contacts with Gojuon tabs + 10-key T9 kana/phone/alpha search -> Name / Phone / Email insertion)
 *   - 通話履歴 (Recent Call Log -> Number / Name insertion)
 *   - 定型文 (Preset & customizable template phrases)
 * - ユーザー辞書登録
 *   - ユーザー辞書登録（日）
 *   - ユーザー辞書登録（英）
 *
 * Maximizes list viewport height by omitting the close button (dismissed via Back key,
 * or tapping the header back indicator on subpages). Supports both touch and hardware D-pad.
 */
public class MiniBarMenuView extends LinearLayout {

	public interface Listener {
		void onCopyRequested();
		void onInsertTextRequested(String text);
		void onOpenUserDictionaryJaRequested();
		void onOpenUserDictionaryEnRequested();
		void onRequestPermission(String permission);
		void onOpenTemplateEditorRequested();
		void onCloseRequested();
	}

	private static final int PAGE_MAIN = 0;
	private static final int PAGE_CLIPBOARD = 1;
	private static final int PAGE_CALLUP = 2;
	private static final int PAGE_CONTACTS = 3;
	private static final int PAGE_CALL_LOG = 4;
	private static final int PAGE_TEMPLATES = 5;
	private static final int PAGE_USER_DICT = 6;
	private static final int PAGE_DETAIL = 7;

	private static final int ZONE_LIST = 0;
	private static final int ZONE_FOOTER = 1;

	private static final int MAX_CONTACTS_LOAD = 2000;
	private static final int MAX_CONTACTS_DISPLAY = 120;
	private static final int MAX_CONTACT_QUERY_LEN = 16;
	private static final int MAX_CALL_LOGS = 40;

	private static final class MenuEntry {
		final String title;
		final String subtitle;
		final String trailing;
		final Runnable action;
		final Runnable longPressAction;

		MenuEntry(final String title, final String subtitle, final String trailing, final Runnable action) {
			this(title, subtitle, trailing, action, null);
		}

		MenuEntry(
				final String title,
				final String subtitle,
				final String trailing,
				final Runnable action,
				final Runnable longPressAction) {
			this.title = title;
			this.subtitle = subtitle;
			this.trailing = trailing;
			this.action = action;
			this.longPressAction = longPressAction;
		}
	}

	private static final class FooterAction {
		final String label;
		final Runnable action;

		FooterAction(final String label, final Runnable action) {
			this.label = label;
			this.action = action;
		}
	}

	private static final class MutableContactBuilder {
		String name = "";
		String phoneticFamily = "";
		String phoneticMiddle = "";
		String phoneticGiven = "";
		String sortKey = "";
		String company = "";
		final List<String> phones = new ArrayList<String>();
		final List<String> emails = new ArrayList<String>();

		ContactSearchHelper.ContactEntry build() {
			final StringBuilder phoneticSb = new StringBuilder();
			appendToken(phoneticSb, phoneticFamily);
			appendToken(phoneticSb, phoneticMiddle);
			appendToken(phoneticSb, phoneticGiven);
			String phonetic = phoneticSb.toString().trim();
			if (phonetic.isEmpty() && sortKey != null) {
				phonetic = sortKey.trim();
			}
			String displayName = (name != null) ? name.trim() : "";
			if (displayName.isEmpty()) {
				if (!emails.isEmpty()) {
					displayName = emails.get(0);
				} else if (!phones.isEmpty()) {
					displayName = phones.get(0);
				} else {
					displayName = "(名前なし)";
				}
			}
			return new ContactSearchHelper.ContactEntry(displayName, phonetic, company, phones, emails);
		}

		private static void appendToken(final StringBuilder sb, final String token) {
			if (token != null) {
				final String t = token.trim();
				if (!t.isEmpty()) {
					if (sb.length() > 0) {
						sb.append(' ');
					}
					sb.append(t);
				}
			}
		}
	}

	private final Context mThemedContext;
	private final SharedPreferences mPref;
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

	private int mCurrentPage = PAGE_MAIN;
	private int mDetailParentPage = PAGE_CONTACTS;
	private String mDetailTitle = "";
	private final List<MenuEntry> mDetailEntries = new ArrayList<MenuEntry>();

	// Contact search state & in-session cache
	private List<ContactSearchHelper.ContactEntry> mCachedContacts = null;
	private final ContactSearchHelper.SearchInputBuffer mContactSearchInput = new ContactSearchHelper.SearchInputBuffer();
	private int mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
	private boolean mContactTouchPadOpen = false;
	private int mLastContactFocusIndex = 0;
	private int mMenuHeightPx = 0;

	private final Runnable mAutoforwardRunnable = new Runnable() {
		@Override
		public void run() {
			if (mCurrentPage == PAGE_CONTACTS && mContactSearchInput.commitToggle()) {
				updateContactSearchBarVisuals(
						mEntries.size(),
						(mCachedContacts != null) ? mCachedContacts.size() : 0);
			}
		}
	};

	private final List<MenuEntry> mEntries = new ArrayList<MenuEntry>();
	private final List<View> mEntryViews = new ArrayList<View>();
	private final List<TextView> mEntryTitleViews = new ArrayList<TextView>();
	private final List<TextView> mEntrySubViews = new ArrayList<TextView>();
	private final List<TextView> mEntryTrailViews = new ArrayList<TextView>();

	private final List<FooterAction> mFooterActions = new ArrayList<FooterAction>();
	private final List<TextView> mFooterViews = new ArrayList<TextView>();

	private int mFocusZone = ZONE_LIST;
	private int mFocusListIndex = 0;
	private int mFocusFooterIndex = 0;

	private LinearLayout mHeaderBar;
	private TextView mHeaderTitle;
	private TextView mHeaderHint;
	private LinearLayout mContactSearchPanel;
	private TextView mContactSearchModeBtn;
	private TextView mContactSearchDisplay;
	private TextView mContactSearchBackBtn;
	private TextView mContactSearchClearBtn;
	private TextView mContactSearchPadBtn;
	private HorizontalScrollView mGojuonChipScroll;
	private final List<TextView> mGojuonChipViews = new ArrayList<TextView>();
	private LinearLayout mContactTouchPad;
	private int mLastTouchPadMode = -1;
	private ScrollView mListScroll;
	private LinearLayout mListContainer;
	private LinearLayout mFooterContainer;

	private FrameLayout mClipActionOverlay;
	private TextView mClipActionTitle;
	private TextView mClipActionPinBtn;
	private TextView mClipActionDeleteBtn;
	private String mClipActionTargetText = null;
	private int mClipActionTargetIndex = 0;
	private int mClipActionFocusIndex = 0;

	private int mColorSurfaceBg;
	private int mColorBarBg;
	private int mColorKeyBg;
	private int mColorKeyStroke;
	private int mColorKeyText;
	private int mColorSubText;
	private int mColorAccent;
	private int mColorSelectedBg;
	private int mColorSelectedText;
	private int mColorToggleHighlight;

	public MiniBarMenuView(final Context themedContext) {
		super(themedContext);
		mThemedContext = themedContext;
		mPref = PreferenceManager.getDefaultSharedPreferences(themedContext.getApplicationContext());
		resolveThemeColors();
		buildLayout();
	}

	@Override
	protected void onDetachedFromWindow() {
		cancelSearchAutoforward();
		mCenterKeyLongPress.cancel();
		super.onDetachedFromWindow();
	}

	public void cancelPendingLongPress() {
		mCenterKeyLongPress.cancel();
	}

	public void setListener(final Listener listener) {
		mListener = listener;
	}

	public void openMenu() {
		mCenterKeyLongPress.cancel();
		hideClipActionMenu();
		ClipboardHistoryStore.captureCurrentClipboard(mThemedContext.getApplicationContext(), mPref);
		mCachedContacts = null;
		resetContactSearchState();
		showPage(PAGE_MAIN, 0);
	}

	private void resetContactSearchState() {
		cancelSearchAutoforward();
		mContactSearchInput.resetAll();
		mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
		mContactTouchPadOpen = false;
		mLastContactFocusIndex = 0;
	}

	private void cancelSearchAutoforward() {
		removeCallbacks(mAutoforwardRunnable);
	}

	private void scheduleSearchAutoforward() {
		cancelSearchAutoforward();
		if (!mContactSearchInput.isToggleActive()) {
			return;
		}
		if (!mPref.getBoolean("autoforward_toggle_12key", true)) {
			return;
		}
		int timeoutMs = 1000;
		try {
			final String s = mPref.getString(
					DefaultPreferencesInitializer.KEY_AUTOFORWARD_TIMEOUT,
					DefaultPreferencesInitializer.DEFAULT_AUTOFORWARD_TIMEOUT_MS);
			if (s != null && !s.isEmpty()) {
				timeoutMs = Math.max(300, Math.min(2000, Integer.parseInt(s)));
			}
		} catch (final Exception ignored) {
			timeoutMs = 1000;
		}
		postDelayed(mAutoforwardRunnable, timeoutMs);
	}

	private int dp(final float v) {
		return Math.round(v * mThemedContext.getResources().getDisplayMetrics().density);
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
		mColorToggleHighlight = res.getColor(R.color.ime_key_bg_checked);
	}

	private void buildLayout() {
		final int screenH = mThemedContext.getResources().getDisplayMetrics().heightPixels;
		final int screenW = mThemedContext.getResources().getDisplayMetrics().widthPixels;
		final boolean isLandscape = (screenW > screenH);
		mMenuHeightPx = isLandscape
				? Math.max(dp(188), Math.min(dp(248), (int) (screenH * 0.54f)))
				: Math.max(dp(236), Math.min(dp(336), (int) (screenH * 0.49f)));

		setOrientation(VERTICAL);
		setLayoutParams(new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				mMenuHeightPx));
		setBackgroundColor(mColorSurfaceBg);
		setPadding(dp(4), dp(3), dp(4), dp(3));

		// 1. Header Row (tapping on subpages navigates up one level)
		mHeaderBar = new LinearLayout(mThemedContext);
		mHeaderBar.setOrientation(HORIZONTAL);
		mHeaderBar.setGravity(Gravity.CENTER_VERTICAL);
		mHeaderBar.setPadding(dp(8), dp(4), dp(8), dp(4));
		mHeaderBar.setBackground(makeRoundedRect(mColorBarBg, mColorKeyStroke, dp(6), 1));
		final LayoutParams headLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		headLp.bottomMargin = dp(3);
		mHeaderBar.setLayoutParams(headLp);
		mHeaderBar.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				if (mCurrentPage != PAGE_MAIN) {
					navigateBackOrClose();
				}
			}
		});

		mHeaderTitle = new TextView(mThemedContext);
		mHeaderTitle.setTextColor(mColorKeyText);
		mHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		mHeaderTitle.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		mHeaderTitle.setSingleLine(true);
		mHeaderTitle.setEllipsize(TextUtils.TruncateAt.END);
		mHeaderTitle.setLayoutParams(new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		mHeaderBar.addView(mHeaderTitle);

		mHeaderHint = new TextView(mThemedContext);
		mHeaderHint.setTextColor(mColorSubText);
		mHeaderHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		mHeaderHint.setSingleLine(true);
		mHeaderHint.setPadding(dp(6), 0, 0, 0);
		mHeaderBar.addView(mHeaderHint);
		addView(mHeaderBar);

		// 1.5. Contact Search Panel (shown only on PAGE_CONTACTS when READ_CONTACTS is granted)
		mContactSearchPanel = buildContactSearchPanel();
		mContactSearchPanel.setVisibility(View.GONE);
		addView(mContactSearchPanel);

		// 2. Content host (List + Footer) layered beneath optional clipboard action overlay
		final FrameLayout bodyHost = new FrameLayout(mThemedContext);
		bodyHost.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		final LinearLayout contentColumn = new LinearLayout(mThemedContext);
		contentColumn.setOrientation(VERTICAL);
		contentColumn.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		mListScroll = new ScrollView(mThemedContext);
		mListScroll.setVerticalScrollBarEnabled(true);
		mListScroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
		mListScroll.setFillViewport(false);
		mListScroll.setFocusable(false);
		mListScroll.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		mListContainer = new LinearLayout(mThemedContext);
		mListContainer.setOrientation(VERTICAL);
		mListContainer.setLayoutParams(new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		mListScroll.addView(mListContainer);
		contentColumn.addView(mListScroll);

		// 3. Optional Context Footer (only shown when a page has utility actions like Clear / Edit)
		mFooterContainer = new LinearLayout(mThemedContext);
		mFooterContainer.setOrientation(HORIZONTAL);
		mFooterContainer.setGravity(Gravity.CENTER_VERTICAL);
		final LayoutParams footLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		footLp.topMargin = dp(4);
		mFooterContainer.setLayoutParams(footLp);
		mFooterContainer.setVisibility(View.GONE);
		contentColumn.addView(mFooterContainer);

		bodyHost.addView(contentColumn);
		mClipActionOverlay = buildClipActionOverlay();
		bodyHost.addView(mClipActionOverlay);
		addView(bodyHost);
	}

	private FrameLayout buildClipActionOverlay() {
		final FrameLayout overlay = new FrameLayout(mThemedContext);
		overlay.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		overlay.setBackgroundColor(0x66000000);
		overlay.setClickable(true);
		overlay.setFocusable(false);
		overlay.setVisibility(View.GONE);
		overlay.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				hideClipActionMenu();
			}
		});

		final LinearLayout card = new LinearLayout(mThemedContext);
		card.setOrientation(VERTICAL);
		card.setPadding(dp(10), dp(10), dp(10), dp(10));
		card.setBackground(makeRoundedRect(mColorSurfaceBg, mColorAccent, dp(12), Math.max(2, dp(1.5f))));
		card.setClickable(true);
		card.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				// Consume taps inside card so scrim does not dismiss
			}
		});
		final FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
				dp(224), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
		card.setLayoutParams(cardLp);

		mClipActionTitle = new TextView(mThemedContext);
		mClipActionTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		mClipActionTitle.setTextColor(mColorSubText);
		mClipActionTitle.setSingleLine(true);
		mClipActionTitle.setEllipsize(TextUtils.TruncateAt.END);
		mClipActionTitle.setGravity(Gravity.CENTER_HORIZONTAL);
		final LayoutParams titleLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		titleLp.bottomMargin = dp(8);
		mClipActionTitle.setLayoutParams(titleLp);
		card.addView(mClipActionTitle);

		mClipActionPinBtn = createClipActionButton(0);
		final LayoutParams pinLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		pinLp.bottomMargin = dp(6);
		mClipActionPinBtn.setLayoutParams(pinLp);
		card.addView(mClipActionPinBtn);

		mClipActionDeleteBtn = createClipActionButton(1);
		mClipActionDeleteBtn.setText("🗑 消去");
		mClipActionDeleteBtn.setLayoutParams(new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		card.addView(mClipActionDeleteBtn);

		overlay.addView(card);
		return overlay;
	}

	private TextView createClipActionButton(final int actionIndex) {
		final TextView btn = new TextView(mThemedContext);
		btn.setGravity(Gravity.CENTER);
		btn.setSingleLine(true);
		btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btn.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		btn.setPadding(dp(10), dp(9), dp(10), dp(9));
		btn.setFocusable(false);
		btn.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				executeClipAction(actionIndex);
			}
		});
		return btn;
	}

	private LinearLayout buildContactSearchPanel() {
		final LinearLayout panel = new LinearLayout(mThemedContext);
		panel.setOrientation(VERTICAL);
		final LayoutParams panelLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		panelLp.bottomMargin = dp(3);
		panel.setLayoutParams(panelLp);

		// Row A: Mode badge ([あ]/[A]/[1]) + Search input display + Backspace / Clear / Touch Pad toggle
		final LinearLayout searchBar = new LinearLayout(mThemedContext);
		searchBar.setOrientation(HORIZONTAL);
		searchBar.setGravity(Gravity.CENTER_VERTICAL);
		searchBar.setPadding(dp(5), dp(3), dp(5), dp(3));
		searchBar.setBackground(makeRoundedRect(mColorKeyBg, mColorKeyStroke, dp(6), Math.max(1, dp(1))));
		final LayoutParams barLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		barLp.bottomMargin = dp(3);
		searchBar.setLayoutParams(barLp);

		mContactSearchModeBtn = new TextView(mThemedContext);
		mContactSearchModeBtn.setText("あ");
		mContactSearchModeBtn.setGravity(Gravity.CENTER);
		mContactSearchModeBtn.setSingleLine(true);
		mContactSearchModeBtn.setIncludeFontPadding(false);
		mContactSearchModeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		mContactSearchModeBtn.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		mContactSearchModeBtn.setTextColor(mColorSelectedText);
		mContactSearchModeBtn.setPadding(dp(7), dp(3), dp(7), dp(3));
		mContactSearchModeBtn.setBackground(makeRoundedRect(mColorSelectedBg, mColorAccent, dp(4), Math.max(1, dp(1))));
		mContactSearchModeBtn.setFocusable(false);
		final LayoutParams modeLp = new LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		modeLp.rightMargin = dp(6);
		mContactSearchModeBtn.setLayoutParams(modeLp);
		mContactSearchModeBtn.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				cycleContactSearchMode();
			}
		});
		searchBar.addView(mContactSearchModeBtn);

		mContactSearchDisplay = new TextView(mThemedContext);
		mContactSearchDisplay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		mContactSearchDisplay.setSingleLine(true);
		mContactSearchDisplay.setEllipsize(TextUtils.TruncateAt.END);
		mContactSearchDisplay.setIncludeFontPadding(false);
		mContactSearchDisplay.setLayoutParams(new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		mContactSearchDisplay.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(final View v) {
				mContactTouchPadOpen = !mContactTouchPadOpen;
				updateContactSearchBarVisuals(mEntries.size(), (mCachedContacts != null) ? mCachedContacts.size() : 0);
			}
		});
		searchBar.addView(mContactSearchDisplay);

		mContactSearchBackBtn = createCompactSearchBtn("⌫", new OnClickListener() {
			@Override
			public void onClick(final View v) {
				deleteLastContactQueryChar();
			}
		});
		searchBar.addView(mContactSearchBackBtn);

		mContactSearchClearBtn = createCompactSearchBtn("×", new OnClickListener() {
			@Override
			public void onClick(final View v) {
				clearContactSearch();
			}
		});
		searchBar.addView(mContactSearchClearBtn);

		mContactSearchPadBtn = createCompactSearchBtn("入力", new OnClickListener() {
			@Override
			public void onClick(final View v) {
				mContactTouchPadOpen = !mContactTouchPadOpen;
				updateContactSearchBarVisuals(mEntries.size(), (mCachedContacts != null) ? mCachedContacts.size() : 0);
			}
		});
		searchBar.addView(mContactSearchPadBtn);
		panel.addView(searchBar);

		// Row B: Horizontal Gojuon quick-filter strip (全 あ か さ た な は ま や ら わ 英)
		mGojuonChipScroll = new HorizontalScrollView(mThemedContext);
		mGojuonChipScroll.setHorizontalScrollBarEnabled(false);
		mGojuonChipScroll.setOverScrollMode(OVER_SCROLL_NEVER);
		mGojuonChipScroll.setFocusable(false);
		final LayoutParams chipScrollLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		chipScrollLp.bottomMargin = dp(2);
		mGojuonChipScroll.setLayoutParams(chipScrollLp);

		final LinearLayout chipRow = new LinearLayout(mThemedContext);
		chipRow.setOrientation(HORIZONTAL);
		mGojuonChipViews.clear();
		for (int i = 0; i < ContactSearchHelper.GOJUON_LABELS.length; i++) {
			final int groupIdx = i;
			final TextView chip = new TextView(mThemedContext);
			chip.setText(ContactSearchHelper.GOJUON_LABELS[i]);
			chip.setGravity(Gravity.CENTER);
			chip.setSingleLine(true);
			chip.setIncludeFontPadding(false);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			chip.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
			chip.setPadding(dp(8), dp(4), dp(8), dp(4));
			chip.setFocusable(false);
			final LayoutParams cLp = new LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i > 0) {
				cLp.leftMargin = dp(3);
			}
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					selectGojuonGroup(groupIdx);
				}
			});
			chipRow.addView(chip);
			mGojuonChipViews.add(chip);
		}
		mGojuonChipScroll.addView(chipRow);
		panel.addView(mGojuonChipScroll);

		// Row C: Collapsible inline touch 10-key search pad (adapts to あ / A / 1 mode)
		mContactTouchPad = new LinearLayout(mThemedContext);
		mContactTouchPad.setOrientation(VERTICAL);
		final LayoutParams padLp = new LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		padLp.topMargin = dp(2);
		mContactTouchPad.setLayoutParams(padLp);
		mContactTouchPad.setVisibility(View.GONE);
		panel.addView(mContactTouchPad);

		return panel;
	}

	private void rebuildContactTouchPadIfNeeded() {
		final int mode = mContactSearchInput.getMode();
		if (mContactTouchPad == null || mLastTouchPadMode == mode) {
			return;
		}
		mLastTouchPadMode = mode;
		mContactTouchPad.removeAllViews();

		final String[][] padLabels;
		final String[][] padActions;
		if (mode == ContactSearchHelper.INPUT_MODE_ALPHA) {
			padLabels = new String[][] {
				{ "1.@", "2abc", "3def", "4ghi", "5jkl", "→" },
				{ "6mno", "7pqrs", "8tuv", "9wxyz", "0", "⌫" }
			};
			padActions = new String[][] {
				{ "1", "2", "3", "4", "5", "COMMIT" },
				{ "6", "7", "8", "9", "0", "DEL" }
			};
		} else if (mode == ContactSearchHelper.INPUT_MODE_NUM) {
			padLabels = new String[][] {
				{ "1", "2", "3", "4", "5", "⌫" },
				{ "6", "7", "8", "9", "0", "クリア" }
			};
			padActions = new String[][] {
				{ "1", "2", "3", "4", "5", "DEL" },
				{ "6", "7", "8", "9", "0", "CLR" }
			};
		} else {
			padLabels = new String[][] {
				{ "1あ", "2か", "3さ", "4た", "5な", "゛゜小" },
				{ "6は", "7ま", "8や", "9ら", "0わ", "→" }
			};
			padActions = new String[][] {
				{ "1", "2", "3", "4", "5", "DAKU" },
				{ "6", "7", "8", "9", "0", "COMMIT" }
			};
		}

		for (int r = 0; r < padLabels.length; r++) {
			final LinearLayout row = new LinearLayout(mThemedContext);
			row.setOrientation(HORIZONTAL);
			final LayoutParams rLp = new LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (r > 0) {
				rLp.topMargin = dp(2);
			}
			row.setLayoutParams(rLp);
			for (int c = 0; c < padLabels[r].length; c++) {
				final String act = padActions[r][c];
				final boolean isFunc = (act.length() > 1);
				final TextView key = new TextView(mThemedContext);
				key.setText(padLabels[r][c]);
				key.setGravity(Gravity.CENTER);
				key.setSingleLine(true);
				key.setIncludeFontPadding(false);
				key.setTextSize(TypedValue.COMPLEX_UNIT_SP, isFunc ? 10f : 10.5f);
				key.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
				key.setTextColor(mColorKeyText);
				key.setPadding(dp(2), dp(5), dp(2), dp(5));
				key.setBackground(makeRoundedRect(
						isFunc ? mColorBarBg : mColorKeyBg,
						mColorKeyStroke,
						dp(5),
						Math.max(1, dp(1))));
				key.setFocusable(false);
				final LayoutParams kLp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				if (c > 0) {
					kLp.leftMargin = dp(2);
				}
				key.setLayoutParams(kLp);
				key.setOnClickListener(new OnClickListener() {
					@Override
					public void onClick(final View v) {
						if ("DEL".equals(act)) {
							deleteLastContactQueryChar();
						} else if ("CLR".equals(act)) {
							clearContactSearch();
						} else if ("DAKU".equals(act)) {
							pressContactDakutenOrSmall();
						} else if ("COMMIT".equals(act)) {
							commitContactToggle();
						} else if (act.length() == 1) {
							pressContactDigit(act.charAt(0) - '0');
						}
					}
				});
				row.addView(key);
			}
			mContactTouchPad.addView(row);
		}
	}

	private TextView createCompactSearchBtn(final String label, final OnClickListener listener) {
		final TextView btn = new TextView(mThemedContext);
		btn.setText(label);
		btn.setGravity(Gravity.CENTER);
		btn.setSingleLine(true);
		btn.setIncludeFontPadding(false);
		btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		btn.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		btn.setTextColor(mColorKeyText);
		btn.setPadding(dp(6), dp(3), dp(6), dp(3));
		btn.setBackground(makeRoundedRect(mColorBarBg, mColorKeyStroke, dp(4), Math.max(1, dp(1))));
		btn.setFocusable(false);
		final LayoutParams lp = new LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.leftMargin = dp(4);
		btn.setLayoutParams(lp);
		btn.setOnClickListener(listener);
		return btn;
	}

	private void selectGojuonGroup(final int groupIdx) {
		cancelSearchAutoforward();
		mContactSearchInput.clear();
		final int count = ContactSearchHelper.GOJUON_LABELS.length;
		mContactGojuonGroup = ((groupIdx % count) + count) % count;
		showPage(PAGE_CONTACTS, 0);
	}

	private void stepGojuonGroup(final int delta) {
		selectGojuonGroup(mContactGojuonGroup + delta);
	}

	private void scrollActiveGojuonChipIntoView() {
		if (mGojuonChipScroll == null || mContactGojuonGroup < 0 || mContactGojuonGroup >= mGojuonChipViews.size()) {
			return;
		}
		final TextView target = mGojuonChipViews.get(mContactGojuonGroup);
		if (target == null) {
			return;
		}
		mGojuonChipScroll.post(new Runnable() {
			@Override
			public void run() {
				final int scrollW = mGojuonChipScroll.getWidth();
				if (scrollW > 0) {
					final int targetX = Math.max(0, target.getLeft() - (scrollW - target.getWidth()) / 2);
					mGojuonChipScroll.smoothScrollTo(targetX, 0);
				}
			}
		});
	}

	private void cycleContactSearchMode() {
		cancelSearchAutoforward();
		mContactSearchInput.cycleMode();
		updateContactSearchBarVisuals(
				mEntries.size(),
				(mCachedContacts != null) ? mCachedContacts.size() : 0);
	}

	private void pressContactDigit(final int digit) {
		mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
		final boolean toggleActive = mContactSearchInput.pressDigit(digit);
		if (toggleActive) {
			scheduleSearchAutoforward();
		} else {
			cancelSearchAutoforward();
		}
		showPage(PAGE_CONTACTS, 0);
	}

	private void pressContactDirectChar(final char ch) {
		cancelSearchAutoforward();
		mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
		mContactSearchInput.pressDirectChar(ch);
		showPage(PAGE_CONTACTS, 0);
	}

	private void pressContactDakutenOrSmall() {
		if (mContactSearchInput.pressDakutenOrSmall()) {
			if (mContactSearchInput.isToggleActive()) {
				scheduleSearchAutoforward();
			}
			showPage(PAGE_CONTACTS, 0);
		}
	}

	private void pressContactReverseToggle() {
		if (mContactSearchInput.pressReverseToggle()) {
			scheduleSearchAutoforward();
			showPage(PAGE_CONTACTS, 0);
		}
	}

	private boolean commitContactToggle() {
		cancelSearchAutoforward();
		if (mContactSearchInput.commitToggle()) {
			updateContactSearchBarVisuals(
					mEntries.size(),
					(mCachedContacts != null) ? mCachedContacts.size() : 0);
			return true;
		}
		return false;
	}

	private void deleteLastContactQueryChar() {
		cancelSearchAutoforward();
		if (mContactSearchInput.backspace()) {
			showPage(PAGE_CONTACTS, 0);
		} else if (mContactGojuonGroup != ContactSearchHelper.GROUP_ALL) {
			mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
			showPage(PAGE_CONTACTS, 0);
		}
	}

	private void clearContactSearch() {
		cancelSearchAutoforward();
		if (!mContactSearchInput.isEmpty() || mContactGojuonGroup != ContactSearchHelper.GROUP_ALL) {
			mContactSearchInput.clear();
			mContactGojuonGroup = ContactSearchHelper.GROUP_ALL;
			showPage(PAGE_CONTACTS, 0);
		}
	}

	private void updateContactSearchBarVisuals(final int matchedCount, final int totalCount) {
		if (mContactSearchPanel == null) {
			return;
		}
		final boolean showSearch = (mCurrentPage == PAGE_CONTACTS && hasPermission(Manifest.permission.READ_CONTACTS));
		mContactSearchPanel.setVisibility(showSearch ? View.VISIBLE : View.GONE);
		if (!showSearch) {
			return;
		}

		mContactSearchModeBtn.setText(mContactSearchInput.getModeBadgeLabel());
		rebuildContactTouchPadIfNeeded();

		final String queryText = mContactSearchInput.getText();
		final boolean hasQuery = !queryText.isEmpty();
		final boolean hasGroup = (mContactGojuonGroup != ContactSearchHelper.GROUP_ALL);
		if (hasQuery) {
			final SpannableStringBuilder ssb = new SpannableStringBuilder();
			ssb.append(queryText);
			if (mContactSearchInput.isToggleActive()) {
				final int end = queryText.length();
				final int start = Math.max(0, end - 1);
				ssb.setSpan(new BackgroundColorSpan(mColorToggleHighlight), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
				ssb.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
			ssb.append("  (").append(String.valueOf(matchedCount)).append("件)");
			mContactSearchDisplay.setText(ssb);
			mContactSearchDisplay.setTextColor(mColorKeyText);
			mContactSearchDisplay.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		} else if (hasGroup) {
			final String gLabel = ContactSearchHelper.GOJUON_LABELS[mContactGojuonGroup];
			final String suffix = (mContactGojuonGroup == ContactSearchHelper.GROUP_ALPHA) ? "字" : "行";
			mContactSearchDisplay.setText(gLabel + suffix + "（" + matchedCount + "件） [メニュー]で" + mContactSearchInput.getModeFullLabel() + "切替");
			mContactSearchDisplay.setTextColor(mColorAccent);
			mContactSearchDisplay.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		} else {
			mContactSearchDisplay.setText("🔍 " + mContactSearchInput.getModeFullLabel() + "検索（全" + totalCount + "件・[メニュー]切替）");
			mContactSearchDisplay.setTextColor(mColorSubText);
			mContactSearchDisplay.setTypeface(Typeface.DEFAULT);
		}

		mContactSearchBackBtn.setVisibility(hasQuery ? View.VISIBLE : View.GONE);
		mContactSearchClearBtn.setVisibility((hasQuery || hasGroup) ? View.VISIBLE : View.GONE);

		mContactSearchPadBtn.setText(mContactTouchPadOpen ? "閉じる" : "入力");
		mContactSearchPadBtn.setBackground(makeRoundedRect(
				mContactTouchPadOpen ? mColorSelectedBg : mColorBarBg,
				mContactTouchPadOpen ? mColorAccent : mColorKeyStroke,
				dp(4),
				Math.max(1, dp(1))));
		mContactSearchPadBtn.setTextColor(mContactTouchPadOpen ? mColorSelectedText : mColorKeyText);
		mContactTouchPad.setVisibility(mContactTouchPadOpen ? View.VISIBLE : View.GONE);

		final int strokePx = Math.max(1, dp(1));
		for (int i = 0; i < mGojuonChipViews.size(); i++) {
			final TextView chip = mGojuonChipViews.get(i);
			final boolean active = !hasQuery && (i == mContactGojuonGroup);
			chip.setBackground(makeRoundedRect(
					active ? mColorSelectedBg : mColorKeyBg,
					active ? mColorAccent : mColorKeyStroke,
					dp(5),
					strokePx));
			chip.setTextColor(active ? mColorSelectedText : mColorKeyText);
		}
		if (!hasQuery) {
			scrollActiveGojuonChipIntoView();
		}
	}

	private void showPage(final int page, final int initialFocusIndex) {
		mCenterKeyLongPress.cancel();
		hideClipActionMenu();
		mCurrentPage = page;
		mEntries.clear();
		mFooterActions.clear();

		switch (page) {
			case PAGE_MAIN:
				populateMainPage();
				break;
			case PAGE_CLIPBOARD:
				populateClipboardPage();
				break;
			case PAGE_CALLUP:
				populateCallUpPage();
				break;
			case PAGE_CONTACTS:
				populateContactsPage();
				break;
			case PAGE_CALL_LOG:
				populateCallLogPage();
				break;
			case PAGE_TEMPLATES:
				populateTemplatesPage();
				break;
			case PAGE_USER_DICT:
				populateUserDictPage();
				break;
			case PAGE_DETAIL:
				populateDetailPage();
				break;
			default:
				populateMainPage();
				break;
		}

		if (page != PAGE_CONTACTS && mContactSearchPanel != null) {
			mContactSearchPanel.setVisibility(View.GONE);
		}

		rebuildEntryViews();
		rebuildFooterViews();

		if (mEntries.isEmpty() && !mFooterActions.isEmpty()) {
			mFocusZone = ZONE_FOOTER;
			mFocusListIndex = 0;
			mFocusFooterIndex = 0;
		} else {
			mFocusZone = ZONE_LIST;
			mFocusListIndex = mEntries.isEmpty() ? 0 : Math.max(0, Math.min(initialFocusIndex, mEntries.size() - 1));
			mFocusFooterIndex = 0;
		}
		updateFocusVisuals();
		mListScroll.post(new Runnable() {
			@Override
			public void run() {
				scrollFocusedIntoView();
			}
		});
	}

	private void populateMainPage() {
		mHeaderTitle.setText("メニュー");
		mHeaderHint.setText("[十字キー]選択　[戻る]閉じる");

		final List<String> clips = ClipboardHistoryStore.loadHistory(mPref);
		final String clipSub = clips.isEmpty()
				? "履歴なし"
				: "履歴 " + clips.size() + "件（最新: " + singleLinePreview(clips.get(0), 20) + "）";

		mEntries.add(new MenuEntry("コピー", "選択中のテキストをコピー", null, new Runnable() {
			@Override
			public void run() {
				if (mListener != null) {
					mListener.onCopyRequested();
				}
			}
		}));
		mEntries.add(new MenuEntry("クリップボード", clipSub, "›", new Runnable() {
			@Override
			public void run() {
				ClipboardHistoryStore.captureCurrentClipboard(mThemedContext.getApplicationContext(), mPref);
				showPage(PAGE_CLIPBOARD, 0);
			}
		}));
		mEntries.add(new MenuEntry("呼出", "連絡先・通話履歴・定型文から入力", "›", new Runnable() {
			@Override
			public void run() {
				showPage(PAGE_CALLUP, 0);
			}
		}));
		mEntries.add(new MenuEntry("ユーザー辞書登録", "日本語・英語のユーザー辞書へ単語登録", "›", new Runnable() {
			@Override
			public void run() {
				showPage(PAGE_USER_DICT, 0);
			}
		}));
	}

	private void populateClipboardPage() {
		mHeaderTitle.setText("← クリップボード");
		mHeaderHint.setText("[決定]貼付　[長押し/右]操作　[戻る]戻る");

		final List<String> clips = ClipboardHistoryStore.loadHistory(mPref);
		final List<String> pinned = ClipboardHistoryStore.loadPinned(mPref);
		for (int i = 0; i < clips.size(); i++) {
			final int idx = i;
			final String text = clips.get(i);
			final boolean isPinned = pinned.contains(text);
			final String preview = singleLinePreview(text, 44);
			final String sub = (text.length() > 44 || text.indexOf('\n') >= 0)
					? text.length() + "文字"
					: null;
			final String trail = isPinned ? "📌 固定" : null;
			mEntries.add(new MenuEntry(
					preview,
					sub,
					trail,
					new Runnable() {
						@Override
						public void run() {
							if (mListener != null) {
								mListener.onInsertTextRequested(text);
							}
						}
					},
					new Runnable() {
						@Override
						public void run() {
							showClipActionMenu(text, idx);
						}
					}));
		}

		if (!clips.isEmpty()) {
			mFooterActions.add(new FooterAction("履歴をすべてクリア", new Runnable() {
				@Override
				public void run() {
					ClipboardHistoryStore.clearHistory(mPref);
					showPage(PAGE_CLIPBOARD, 0);
				}
			}));
		}
	}

	private boolean isClipActionMenuShowing() {
		return mClipActionOverlay != null && mClipActionOverlay.getVisibility() == View.VISIBLE;
	}

	private void showClipActionMenu(final String text, final int listIndex) {
		if (mClipActionOverlay == null || text == null) {
			return;
		}
		mClipActionTargetText = text;
		mClipActionTargetIndex = listIndex;
		mClipActionFocusIndex = 0;
		final boolean pinned = ClipboardHistoryStore.isPinned(mPref, text);
		mClipActionTitle.setText("「" + singleLinePreview(text, 22) + "」");
		mClipActionPinBtn.setText(pinned ? "📌 固定を解除" : "📌 固定");
		updateClipActionFocusVisuals();
		mClipActionOverlay.setVisibility(View.VISIBLE);
	}

	private void hideClipActionMenu() {
		mClipActionTargetText = null;
		if (mClipActionOverlay != null) {
			mClipActionOverlay.setVisibility(View.GONE);
		}
	}

	private void updateClipActionFocusVisuals() {
		if (mClipActionPinBtn == null || mClipActionDeleteBtn == null) {
			return;
		}
		final int radius = dp(8);
		final int strokeNormal = Math.max(1, dp(1));
		final int strokeFocus = Math.max(2, dp(1.5f));

		final boolean pinFocused = (mClipActionFocusIndex == 0);
		mClipActionPinBtn.setBackground(makeRoundedRect(
				pinFocused ? mColorSelectedBg : mColorKeyBg,
				pinFocused ? mColorAccent : mColorKeyStroke,
				radius,
				pinFocused ? strokeFocus : strokeNormal));
		mClipActionPinBtn.setTextColor(pinFocused ? mColorSelectedText : mColorKeyText);

		final boolean delFocused = (mClipActionFocusIndex == 1);
		mClipActionDeleteBtn.setBackground(makeRoundedRect(
				delFocused ? mColorSelectedBg : mColorKeyBg,
				delFocused ? mColorAccent : mColorKeyStroke,
				radius,
				delFocused ? strokeFocus : strokeNormal));
		mClipActionDeleteBtn.setTextColor(delFocused ? mColorSelectedText : mColorKeyText);
	}

	private void executeClipAction(final int actionIndex) {
		final String target = mClipActionTargetText;
		final int targetIdx = mClipActionTargetIndex;
		hideClipActionMenu();
		if (target == null) {
			return;
		}
		if (actionIndex == 0) {
			ClipboardHistoryStore.togglePin(mPref, target);
			final List<String> updated = ClipboardHistoryStore.loadHistory(mPref);
			final int nextFocus = Math.max(0, updated.indexOf(target));
			showPage(PAGE_CLIPBOARD, nextFocus);
		} else {
			final List<String> updated = ClipboardHistoryStore.removeItem(mPref, target);
			final int nextFocus = updated.isEmpty() ? 0 : Math.max(0, Math.min(targetIdx, updated.size() - 1));
			showPage(PAGE_CLIPBOARD, nextFocus);
		}
	}

	private void populateCallUpPage() {
		mHeaderTitle.setText("← 呼出");
		mHeaderHint.setText("[決定]開く　[戻る]戻る");

		mEntries.add(new MenuEntry("連絡先", "名前・フリガナ・番号で検索して入力", "›", new Runnable() {
			@Override
			public void run() {
				resetContactSearchState();
				showPage(PAGE_CONTACTS, 0);
			}
		}));
		mEntries.add(new MenuEntry("通話履歴", "直近の発着信履歴から番号・名前を入力", "›", new Runnable() {
			@Override
			public void run() {
				showPage(PAGE_CALL_LOG, 0);
			}
		}));
		mEntries.add(new MenuEntry("定型文", "よく使うフレーズを一覧から入力", "›", new Runnable() {
			@Override
			public void run() {
				showPage(PAGE_TEMPLATES, 0);
			}
		}));
	}

	private void populateUserDictPage() {
		mHeaderTitle.setText("← ユーザー辞書登録");
		mHeaderHint.setText("[決定]開く　[戻る]戻る");

		mEntries.add(new MenuEntry("ユーザー辞書登録（日）", "日本語の単語と読みを登録", null, new Runnable() {
			@Override
			public void run() {
				if (mListener != null) {
					mListener.onOpenUserDictionaryJaRequested();
				}
			}
		}));
		mEntries.add(new MenuEntry("ユーザー辞書登録（英）", "英語の単語をユーザー辞書へ登録", null, new Runnable() {
			@Override
			public void run() {
				if (mListener != null) {
					mListener.onOpenUserDictionaryEnRequested();
				}
			}
		}));
	}

	private void populateContactsPage() {
		mHeaderTitle.setText("← 連絡先");
		mHeaderHint.setText("[←→]行　[メニュー]あA1　[決定]選択");

		if (!hasPermission(Manifest.permission.READ_CONTACTS)) {
			updateContactSearchBarVisuals(0, 0);
			mEntries.add(new MenuEntry(
					"連絡先の読み取り権限を許可する",
					"連絡先を呼び出すには権限の許可が必要です",
					"許可",
					new Runnable() {
						@Override
						public void run() {
							if (mListener != null) {
								mListener.onRequestPermission(MiniMenuPermissionActivity.EXTRA_PERMISSION_ALL);
							}
						}
					}));
		} else {
			final List<ContactSearchHelper.ContactEntry> allContacts = loadContactsCached();
			final List<ContactSearchHelper.ContactEntry> filtered = ContactSearchHelper.filterContacts(
					allContacts, mContactGojuonGroup, mContactSearchInput.getText());
			updateContactSearchBarVisuals(filtered.size(), allContacts.size());

			final int limit = Math.min(filtered.size(), MAX_CONTACTS_DISPLAY);
			for (int i = 0; i < limit; i++) {
				final int entryIndex = i;
				final ContactSearchHelper.ContactEntry rec = filtered.get(i);
				final List<MenuEntry> fields = buildContactFieldEntries(rec);
				if (fields.isEmpty()) {
					continue;
				}
				final String sub = buildContactSummary(rec);
				final String trail = (fields.size() > 1) ? "›" : null;
				mEntries.add(new MenuEntry(rec.name, sub, trail, new Runnable() {
					@Override
					public void run() {
						cancelSearchAutoforward();
						mContactSearchInput.commitToggle();
						mLastContactFocusIndex = entryIndex;
						if (fields.size() == 1) {
							fields.get(0).action.run();
						} else {
							openDetailPage(PAGE_CONTACTS, rec.name, fields);
						}
					}
				}));
			}
			if (filtered.size() > MAX_CONTACTS_DISPLAY) {
				mFooterActions.add(new FooterAction(
						"上位" + MAX_CONTACTS_DISPLAY + "件を表示中（全" + filtered.size() + "件・文字入力や[←→]で絞込）",
						new Runnable() {
							@Override
							public void run() {
								mContactTouchPadOpen = true;
								updateContactSearchBarVisuals(filtered.size(), allContacts.size());
							}
						}));
			}
		}
	}

	private void populateCallLogPage() {
		mHeaderTitle.setText("← 呼出 › 通話履歴");
		mHeaderHint.setText("[決定]選択　[戻る]戻る");

		if (!hasPermission(Manifest.permission.READ_CALL_LOG)) {
			mEntries.add(new MenuEntry(
					"通話履歴の読み取り権限を許可する",
					"通話履歴を呼び出すには権限の許可が必要です",
					"許可",
					new Runnable() {
						@Override
						public void run() {
							if (mListener != null) {
								mListener.onRequestPermission(MiniMenuPermissionActivity.EXTRA_PERMISSION_ALL);
							}
						}
					}));
		} else {
			loadCallLogsIntoEntries();
		}
	}

	private void populateTemplatesPage() {
		mHeaderTitle.setText("← 呼出 › 定型文");
		mHeaderHint.setText("[決定]入力　[戻る]戻る");

		final List<String> phrases = TemplatePhraseStore.loadPhrases(mPref);
		for (int i = 0; i < phrases.size(); i++) {
			final String phrase = phrases.get(i);
			mEntries.add(new MenuEntry(singleLinePreview(phrase, 46), null, null, new Runnable() {
				@Override
				public void run() {
					if (mListener != null) {
						mListener.onInsertTextRequested(phrase);
					}
				}
			}));
		}

		mFooterActions.add(new FooterAction("定型文を編集", new Runnable() {
			@Override
			public void run() {
				if (mListener != null) {
					mListener.onOpenTemplateEditorRequested();
				}
			}
		}));
	}

	private void openDetailPage(final int parentPage, final String title, final List<MenuEntry> detailEntries) {
		mDetailParentPage = parentPage;
		mDetailTitle = title;
		mDetailEntries.clear();
		mDetailEntries.addAll(detailEntries);
		showPage(PAGE_DETAIL, 0);
	}

	private void populateDetailPage() {
		mHeaderTitle.setText("← " + mDetailTitle);
		mHeaderHint.setText("[決定]入力　[戻る]戻る");
		mEntries.addAll(mDetailEntries);
	}

	private boolean hasPermission(final String permission) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			return true;
		}
		return mThemedContext.getApplicationContext().checkSelfPermission(permission)
				== PackageManager.PERMISSION_GRANTED;
	}

	private List<ContactSearchHelper.ContactEntry> loadContactsCached() {
		if (mCachedContacts != null) {
			return mCachedContacts;
		}
		mCachedContacts = loadContacts();
		return mCachedContacts;
	}

	private List<ContactSearchHelper.ContactEntry> loadContacts() {
		final Map<String, MutableContactBuilder> map = new LinkedHashMap<String, MutableContactBuilder>();
		final ContentResolver resolver = mThemedContext.getApplicationContext().getContentResolver();

		final String selection = ContactsContract.Data.MIMETYPE + " IN (?,?,?,?)";
		final String[] selectionArgs = new String[] {
			ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
			ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
			ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
			ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE
		};

		Cursor dataCursor = null;
		try {
			try {
				dataCursor = resolver.query(
						ContactsContract.Data.CONTENT_URI,
						new String[] {
							ContactsContract.Data.CONTACT_ID,
							ContactsContract.Data.DISPLAY_NAME,
							ContactsContract.Data.MIMETYPE,
							ContactsContract.Data.DATA1,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_GIVEN_NAME,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_MIDDLE_NAME,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_FAMILY_NAME,
							ContactsContract.Contacts.SORT_KEY_PRIMARY
						},
						selection,
						selectionArgs,
						ContactsContract.Contacts.SORT_KEY_PRIMARY + " ASC");
			} catch (final Exception fallbackEx) {
				dataCursor = resolver.query(
						ContactsContract.Data.CONTENT_URI,
						new String[] {
							ContactsContract.Data.CONTACT_ID,
							ContactsContract.Data.DISPLAY_NAME,
							ContactsContract.Data.MIMETYPE,
							ContactsContract.Data.DATA1,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_GIVEN_NAME,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_MIDDLE_NAME,
							ContactsContract.CommonDataKinds.StructuredName.PHONETIC_FAMILY_NAME
						},
						selection,
						selectionArgs,
						ContactsContract.Data.DISPLAY_NAME + " ASC");
			}

			if (dataCursor != null) {
				final int colId = dataCursor.getColumnIndex(ContactsContract.Data.CONTACT_ID);
				final int colName = dataCursor.getColumnIndex(ContactsContract.Data.DISPLAY_NAME);
				final int colMime = dataCursor.getColumnIndex(ContactsContract.Data.MIMETYPE);
				final int colData1 = dataCursor.getColumnIndex(ContactsContract.Data.DATA1);
				final int colPhGiven = dataCursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredName.PHONETIC_GIVEN_NAME);
				final int colPhMid = dataCursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredName.PHONETIC_MIDDLE_NAME);
				final int colPhFam = dataCursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredName.PHONETIC_FAMILY_NAME);
				final int colSortKey = dataCursor.getColumnIndex(ContactsContract.Contacts.SORT_KEY_PRIMARY);

				while (dataCursor.moveToNext()) {
					final String id = (colId >= 0) ? dataCursor.getString(colId) : null;
					final String mime = (colMime >= 0) ? dataCursor.getString(colMime) : null;
					if (id == null || mime == null) {
						continue;
					}
					MutableContactBuilder b = map.get(id);
					if (b == null) {
						if (map.size() >= MAX_CONTACTS_LOAD) {
							continue;
						}
						b = new MutableContactBuilder();
						map.put(id, b);
					}
					if (b.name.isEmpty() && colName >= 0) {
						final String n = dataCursor.getString(colName);
						if (n != null && !n.trim().isEmpty()) {
							b.name = n.trim();
						}
					}
					if (b.sortKey.isEmpty() && colSortKey >= 0) {
						final String sk = dataCursor.getString(colSortKey);
						if (sk != null && !sk.trim().isEmpty()) {
							b.sortKey = sk.trim();
						}
					}

					if (ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE.equals(mime)) {
						final String num = (colData1 >= 0) ? dataCursor.getString(colData1) : null;
						if (num != null && !num.trim().isEmpty() && !b.phones.contains(num.trim())) {
							b.phones.add(num.trim());
						}
					} else if (ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE.equals(mime)) {
						final String addr = (colData1 >= 0) ? dataCursor.getString(colData1) : null;
						if (addr != null && !addr.trim().isEmpty() && !b.emails.contains(addr.trim())) {
							b.emails.add(addr.trim());
						}
					} else if (ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE.equals(mime)) {
						if (colPhFam >= 0) {
							final String fam = dataCursor.getString(colPhFam);
							if (fam != null && !fam.trim().isEmpty() && b.phoneticFamily.isEmpty()) {
								b.phoneticFamily = fam.trim();
							}
						}
						if (colPhMid >= 0) {
							final String mid = dataCursor.getString(colPhMid);
							if (mid != null && !mid.trim().isEmpty() && b.phoneticMiddle.isEmpty()) {
								b.phoneticMiddle = mid.trim();
							}
						}
						if (colPhGiven >= 0) {
							final String giv = dataCursor.getString(colPhGiven);
							if (giv != null && !giv.trim().isEmpty() && b.phoneticGiven.isEmpty()) {
								b.phoneticGiven = giv.trim();
							}
						}
					} else if (ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE.equals(mime)) {
						final String comp = (colData1 >= 0) ? dataCursor.getString(colData1) : null;
						if (comp != null && !comp.trim().isEmpty() && b.company.isEmpty()) {
							b.company = comp.trim();
						}
					}
				}
			}
		} catch (final Exception ignored) {
			// Ignore permission or provider exceptions
		} finally {
			if (dataCursor != null) {
				try { dataCursor.close(); } catch (final Exception ignored) {}
			}
		}

		final List<ContactSearchHelper.ContactEntry> results = new ArrayList<ContactSearchHelper.ContactEntry>(map.size());
		for (final MutableContactBuilder b : map.values()) {
			if (b.phones.isEmpty() && b.emails.isEmpty() && b.name.isEmpty()) {
				continue;
			}
			results.add(b.build());
		}
		return results;
	}

	private List<MenuEntry> buildContactFieldEntries(final ContactSearchHelper.ContactEntry rec) {
		final List<MenuEntry> fields = new ArrayList<MenuEntry>();
		if (rec.name != null && !rec.name.trim().isEmpty() && !"(名前なし)".equals(rec.name)) {
			final String val = rec.name;
			fields.add(new MenuEntry(val, "名前を入力", null, new Runnable() {
				@Override
				public void run() {
					if (mListener != null) {
						mListener.onInsertTextRequested(val);
					}
				}
			}));
		}
		for (int i = 0; i < rec.phones.size(); i++) {
			final String val = rec.phones.get(i);
			fields.add(new MenuEntry(val, "電話番号を入力", null, new Runnable() {
				@Override
				public void run() {
					if (mListener != null) {
						mListener.onInsertTextRequested(val);
					}
				}
			}));
		}
		for (int i = 0; i < rec.emails.size(); i++) {
			final String val = rec.emails.get(i);
			fields.add(new MenuEntry(val, "メールアドレスを入力", null, new Runnable() {
				@Override
				public void run() {
					if (mListener != null) {
						mListener.onInsertTextRequested(val);
					}
				}
			}));
		}
		return fields;
	}

	private static String buildContactSummary(final ContactSearchHelper.ContactEntry rec) {
		final StringBuilder sb = new StringBuilder();
		if (!rec.phones.isEmpty()) {
			sb.append(rec.phones.get(0));
		}
		if (!rec.emails.isEmpty()) {
			if (sb.length() > 0) {
				sb.append(" / ");
			}
			sb.append(rec.emails.get(0));
		}
		if (!rec.company.isEmpty()) {
			if (sb.length() > 0) {
				sb.append("  (").append(rec.company).append(')');
			} else {
				sb.append(rec.company);
			}
		}
		return (sb.length() > 0) ? sb.toString() : (!rec.phonetic.isEmpty() ? rec.phonetic : null);
	}

	private void loadCallLogsIntoEntries() {
		final ContentResolver resolver = mThemedContext.getApplicationContext().getContentResolver();
		final SimpleDateFormat sdf = new SimpleDateFormat("MM/dd HH:mm", Locale.JAPAN);
		Cursor cursor = null;
		try {
			cursor = resolver.query(
					CallLog.Calls.CONTENT_URI,
					new String[] {
						CallLog.Calls.CACHED_NAME,
						CallLog.Calls.NUMBER,
						CallLog.Calls.TYPE,
						CallLog.Calls.DATE
					},
					null,
					null,
					CallLog.Calls.DATE + " DESC");
			if (cursor != null) {
				final int colName = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME);
				final int colNum = cursor.getColumnIndex(CallLog.Calls.NUMBER);
				final int colType = cursor.getColumnIndex(CallLog.Calls.TYPE);
				final int colDate = cursor.getColumnIndex(CallLog.Calls.DATE);
				int count = 0;
				while (cursor.moveToNext() && count < MAX_CALL_LOGS) {
					final String name = (colName >= 0) ? cursor.getString(colName) : null;
					final String number = (colNum >= 0) ? cursor.getString(colNum) : null;
					final int type = (colType >= 0) ? cursor.getInt(colType) : 0;
					final long dateMs = (colDate >= 0) ? cursor.getLong(colDate) : 0L;

					final String cleanNum = (number != null) ? number.trim() : "";
					final String cleanName = (name != null) ? name.trim() : "";
					if (cleanNum.isEmpty() && cleanName.isEmpty()) {
						continue;
					}
					count++;

					final String typeMark;
					if (type == CallLog.Calls.OUTGOING_TYPE) {
						typeMark = "↗発信";
					} else if (type == CallLog.Calls.INCOMING_TYPE) {
						typeMark = "↙着信";
					} else if (type == CallLog.Calls.MISSED_TYPE) {
						typeMark = "✕不在";
					} else {
						typeMark = "通話";
					}
					final String dateStr = (dateMs > 0L) ? sdf.format(new Date(dateMs)) : "";
					final String title = !cleanName.isEmpty() ? cleanName : cleanNum;
					final String sub = (!cleanName.isEmpty() && !cleanNum.isEmpty())
							? typeMark + " " + cleanNum + "  " + dateStr
							: typeMark + "  " + dateStr;

					if (!cleanName.isEmpty() && !cleanNum.isEmpty()) {
						final List<MenuEntry> fields = new ArrayList<MenuEntry>();
						fields.add(new MenuEntry(cleanNum, "電話番号を入力", null, new Runnable() {
							@Override
							public void run() {
								if (mListener != null) {
									mListener.onInsertTextRequested(cleanNum);
								}
							}
						}));
						fields.add(new MenuEntry(cleanName, "相手名を入力", null, new Runnable() {
							@Override
							public void run() {
								if (mListener != null) {
									mListener.onInsertTextRequested(cleanName);
								}
							}
						}));
						mEntries.add(new MenuEntry(title, sub, "›", new Runnable() {
							@Override
							public void run() {
								openDetailPage(PAGE_CALL_LOG, title, fields);
							}
						}));
					} else {
						final String insertVal = !cleanNum.isEmpty() ? cleanNum : cleanName;
						mEntries.add(new MenuEntry(title, sub, null, new Runnable() {
							@Override
							public void run() {
								if (mListener != null) {
									mListener.onInsertTextRequested(insertVal);
								}
							}
						}));
					}
				}
			}
		} catch (final Exception ignored) {
			// Ignore permission or provider errors
		} finally {
			if (cursor != null) {
				try { cursor.close(); } catch (final Exception ignored) {}
			}
		}
	}

	private void rebuildEntryViews() {
		mListContainer.removeAllViews();
		mEntryViews.clear();
		mEntryTitleViews.clear();
		mEntrySubViews.clear();
		mEntryTrailViews.clear();

		if (mEntries.isEmpty()) {
			final TextView empty = new TextView(mThemedContext);
			empty.setText(getEmptyMessageForPage(mCurrentPage));
			empty.setTextColor(mColorSubText);
			empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			empty.setGravity(Gravity.CENTER);
			empty.setPadding(dp(12), dp(24), dp(12), dp(24));
			mListContainer.addView(empty);
			return;
		}

		final boolean isMainPage = (mCurrentPage == PAGE_MAIN && mEntries.size() == 4);
		final int rowGapPx = dp(4);
		int mainRowHeightPx = ViewGroup.LayoutParams.WRAP_CONTENT;
		if (isMainPage && mMenuHeightPx > 0) {
			// Fit all 4 main cards comfortably into the panel height with zero vertical scroll
			final int availListPx = Math.max(dp(176), mMenuHeightPx - dp(36));
			mainRowHeightPx = Math.min(dp(58), Math.max(dp(44), (availListPx - rowGapPx * 3) / 4));
		}

		for (int i = 0; i < mEntries.size(); i++) {
			final int idx = i;
			final MenuEntry entry = mEntries.get(i);

			final LinearLayout row = new LinearLayout(mThemedContext);
			row.setOrientation(HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			if (isMainPage) {
				row.setPadding(dp(12), dp(6), dp(12), dp(6));
			} else {
				row.setPadding(dp(11), dp(7), dp(11), dp(7));
			}
			row.setFocusable(false);
			final LayoutParams rowLp = new LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, mainRowHeightPx);
			rowLp.bottomMargin = (i < mEntries.size() - 1) ? rowGapPx : 0;
			row.setLayoutParams(rowLp);

			final LinearLayout textCol = new LinearLayout(mThemedContext);
			textCol.setOrientation(VERTICAL);
			textCol.setLayoutParams(new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			final TextView titleView = new TextView(mThemedContext);
			titleView.setText(entry.title);
			titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, isMainPage ? 15f : 14f);
			titleView.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
			titleView.setSingleLine(true);
			titleView.setEllipsize(TextUtils.TruncateAt.END);
			titleView.setIncludeFontPadding(false);
			textCol.addView(titleView);

			TextView subView = null;
			if (entry.subtitle != null && !entry.subtitle.isEmpty()) {
				subView = new TextView(mThemedContext);
				subView.setText(entry.subtitle);
				subView.setTextSize(TypedValue.COMPLEX_UNIT_SP, isMainPage ? 11.5f : 11f);
				subView.setSingleLine(true);
				subView.setEllipsize(TextUtils.TruncateAt.END);
				subView.setIncludeFontPadding(false);
				subView.setPadding(0, dp(3), 0, 0);
				textCol.addView(subView);
			}
			row.addView(textCol);

			TextView trailView = null;
			if (entry.trailing != null && !entry.trailing.isEmpty()) {
				trailView = new TextView(mThemedContext);
				trailView.setText(entry.trailing);
				trailView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				trailView.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
				trailView.setPadding(dp(8), 0, dp(2), 0);
				row.addView(trailView);
			}

			row.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					mFocusZone = ZONE_LIST;
					mFocusListIndex = idx;
					updateFocusVisuals();
					if (entry.action != null) {
						entry.action.run();
					}
				}
			});
			if (entry.longPressAction != null) {
				row.setLongClickable(true);
				row.setOnLongClickListener(new OnLongClickListener() {
					@Override
					public boolean onLongClick(final View v) {
						mFocusZone = ZONE_LIST;
						mFocusListIndex = idx;
						updateFocusVisuals();
						v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
						entry.longPressAction.run();
						return true;
					}
				});
			}

			mListContainer.addView(row);
			mEntryViews.add(row);
			mEntryTitleViews.add(titleView);
			mEntrySubViews.add(subView);
			mEntryTrailViews.add(trailView);
		}
	}

	private void rebuildFooterViews() {
		mFooterContainer.removeAllViews();
		mFooterViews.clear();

		if (mFooterActions.isEmpty()) {
			mFooterContainer.setVisibility(View.GONE);
			return;
		}
		mFooterContainer.setVisibility(View.VISIBLE);

		for (int i = 0; i < mFooterActions.size(); i++) {
			final int idx = i;
			final FooterAction act = mFooterActions.get(i);

			final TextView btn = new TextView(mThemedContext);
			btn.setText(act.label);
			btn.setGravity(Gravity.CENTER);
			btn.setSingleLine(true);
			btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			btn.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
			btn.setPadding(dp(8), dp(7), dp(8), dp(7));
			btn.setFocusable(false);

			final LayoutParams lp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
			if (i > 0) {
				lp.leftMargin = dp(4);
			}
			btn.setLayoutParams(lp);
			btn.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(final View v) {
					mFocusZone = ZONE_FOOTER;
					mFocusFooterIndex = idx;
					updateFocusVisuals();
					if (act.action != null) {
						act.action.run();
					}
				}
			});

			mFooterContainer.addView(btn);
			mFooterViews.add(btn);
		}
	}

	private String getEmptyMessageForPage(final int page) {
		switch (page) {
			case PAGE_CLIPBOARD:
				return "クリップボード履歴がありません。\n文字をコピーするとここに記録されます。";
			case PAGE_CONTACTS:
				if (!mContactSearchInput.isEmpty() || mContactGojuonGroup != ContactSearchHelper.GROUP_ALL) {
					return "一致する連絡先がありません。\n[戻る]または「×」で検索条件を解除できます。";
				}
				return "連絡先が見つかりませんでした。";
			case PAGE_CALL_LOG:
				return "通話履歴が見つかりませんでした。";
			case PAGE_TEMPLATES:
				return "定型文が登録されていません。\n下の「定型文を編集」から追加できます。";
			default:
				return "項目がありません。";
		}
	}

	private void updateFocusVisuals() {
		final int strokeNormal = Math.max(1, dp(1));
		final int strokeFocus = Math.max(2, dp(1.5f));
		final int radius = dp(6);

		for (int i = 0; i < mEntryViews.size(); i++) {
			final boolean focused = (mFocusZone == ZONE_LIST && mFocusListIndex == i);
			final View row = mEntryViews.get(i);
			row.setBackground(makeRoundedRect(
					focused ? mColorSelectedBg : mColorKeyBg,
					focused ? mColorAccent : mColorKeyStroke,
					radius,
					focused ? strokeFocus : strokeNormal));
			final TextView title = mEntryTitleViews.get(i);
			if (title != null) {
				title.setTextColor(focused ? mColorSelectedText : mColorKeyText);
			}
			final TextView sub = mEntrySubViews.get(i);
			if (sub != null) {
				sub.setTextColor(focused ? mColorSelectedText : mColorSubText);
			}
			final TextView trail = mEntryTrailViews.get(i);
			if (trail != null) {
				trail.setTextColor(focused ? mColorSelectedText : mColorAccent);
			}
		}

		for (int i = 0; i < mFooterViews.size(); i++) {
			final boolean focused = (mFocusZone == ZONE_FOOTER && mFocusFooterIndex == i);
			final TextView btn = mFooterViews.get(i);
			btn.setBackground(makeRoundedRect(
					focused ? mColorSelectedBg : mColorBarBg,
					focused ? mColorAccent : mColorKeyStroke,
					radius,
					focused ? strokeFocus : strokeNormal));
			btn.setTextColor(focused ? mColorSelectedText : mColorKeyText);
		}
	}

	private void scrollFocusedIntoView() {
		if (mFocusZone != ZONE_LIST || mFocusListIndex < 0 || mFocusListIndex >= mEntryViews.size()) {
			return;
		}
		final View target = mEntryViews.get(mFocusListIndex);
		if (target == null || mListScroll == null) {
			return;
		}
		final int scrollY = mListScroll.getScrollY();
		final int viewH = mListScroll.getHeight();
		final int top = target.getTop();
		final int bottom = target.getBottom();
		if (viewH <= 0) {
			mListScroll.scrollTo(0, Math.max(0, top - dp(4)));
		} else if (top < scrollY) {
			mListScroll.scrollTo(0, Math.max(0, top - dp(4)));
		} else if (bottom > scrollY + viewH) {
			mListScroll.scrollTo(0, Math.max(0, bottom - viewH + dp(4)));
		}
	}

	private boolean navigateBackOrClose() {
		switch (mCurrentPage) {
			case PAGE_DETAIL:
				showPage(mDetailParentPage, (mDetailParentPage == PAGE_CONTACTS) ? mLastContactFocusIndex : 0);
				return true;
			case PAGE_CONTACTS:
				resetContactSearchState();
				showPage(PAGE_CALLUP, 0);
				return true;
			case PAGE_CALL_LOG:
				showPage(PAGE_CALLUP, 1);
				return true;
			case PAGE_TEMPLATES:
				showPage(PAGE_CALLUP, 2);
				return true;
			case PAGE_CLIPBOARD:
				showPage(PAGE_MAIN, 1);
				return true;
			case PAGE_CALLUP:
				showPage(PAGE_MAIN, 2);
				return true;
			case PAGE_USER_DICT:
				showPage(PAGE_MAIN, 3);
				return true;
			case PAGE_MAIN:
			default:
				if (mListener != null) {
					mListener.onCloseRequested();
				}
				return true;
		}
	}

	private boolean handleContactSearchKeyDown(final int keyCode) {
		if (mCurrentPage != PAGE_CONTACTS || !hasPermission(Manifest.permission.READ_CONTACTS)) {
			return false;
		}
		if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
			pressContactDigit(keyCode - KeyEvent.KEYCODE_0);
			return true;
		}
		if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
			pressContactDigit(keyCode - KeyEvent.KEYCODE_NUMPAD_0);
			return true;
		}
		if (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z) {
			pressContactDirectChar((char) ('a' + (keyCode - KeyEvent.KEYCODE_A)));
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_STAR) {
			pressContactDakutenOrSmall();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_POUND) {
			commitContactToggle();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_CALL) {
			pressContactReverseToggle();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_MENU) {
			cycleContactSearchMode();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_DEL) {
			deleteLastContactQueryChar();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
			stepGojuonGroup(-1);
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
			if (mContactSearchInput.isToggleActive()) {
				commitContactToggle();
			} else {
				stepGojuonGroup(1);
			}
			return true;
		}
		return false;
	}

	public boolean handleKeyDown(final int keyCode) {
		return handleKeyDown(keyCode, 0);
	}

	public boolean handleKeyDown(final int keyCode, final int repeatCount) {
		// Absorb key repeats for an active center-key press BEFORE checking the clip overlay,
		// so trailing repeats emitted right after long-press opens the overlay do not auto-activate Pin.
		if (mCenterKeyLongPress.consumeRepeatIfTracking(keyCode, repeatCount)) {
			return true;
		}

		if (isClipActionMenuShowing()) {
			switch (keyCode) {
				case KeyEvent.KEYCODE_DPAD_UP:
				case KeyEvent.KEYCODE_DPAD_DOWN:
					mClipActionFocusIndex = (mClipActionFocusIndex == 0) ? 1 : 0;
					updateClipActionFocusVisuals();
					return true;
				case KeyEvent.KEYCODE_DPAD_CENTER:
				case KeyEvent.KEYCODE_ENTER:
				case KeyEvent.KEYCODE_NUMPAD_ENTER:
					if (repeatCount == 0) {
						executeClipAction(mClipActionFocusIndex);
					}
					return true;
				case KeyEvent.KEYCODE_BACK:
				case KeyEvent.KEYCODE_DPAD_LEFT:
				case KeyEvent.KEYCODE_MENU:
				case KeyEvent.KEYCODE_ESCAPE:
					hideClipActionMenu();
					return true;
				default:
					return true;
			}
		}

		if (handleContactSearchKeyDown(keyCode)) {
			return true;
		}

		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP:
				if (mFocusZone == ZONE_FOOTER) {
					if (!mEntries.isEmpty()) {
						mFocusZone = ZONE_LIST;
						mFocusListIndex = mEntries.size() - 1;
					}
				} else if (!mEntries.isEmpty()) {
					if (mFocusListIndex > 0) {
						mFocusListIndex--;
					} else if (!mFooterActions.isEmpty()) {
						mFocusZone = ZONE_FOOTER;
						mFocusFooterIndex = 0;
					} else {
						mFocusListIndex = mEntries.size() - 1;
					}
				}
				updateFocusVisuals();
				scrollFocusedIntoView();
				return true;

			case KeyEvent.KEYCODE_DPAD_DOWN:
				if (mFocusZone == ZONE_LIST && !mEntries.isEmpty()) {
					if (mFocusListIndex < mEntries.size() - 1) {
						mFocusListIndex++;
					} else if (!mFooterActions.isEmpty()) {
						mFocusZone = ZONE_FOOTER;
						mFocusFooterIndex = 0;
					} else {
						mFocusListIndex = 0;
					}
				} else if (!mEntries.isEmpty()) {
					mFocusZone = ZONE_LIST;
					mFocusListIndex = 0;
				}
				updateFocusVisuals();
				scrollFocusedIntoView();
				return true;

			case KeyEvent.KEYCODE_DPAD_LEFT:
				if (mFocusZone == ZONE_FOOTER && mFooterActions.size() > 1) {
					mFocusFooterIndex = (mFocusFooterIndex - 1 + mFooterActions.size()) % mFooterActions.size();
					updateFocusVisuals();
					return true;
				}
				if (mCurrentPage != PAGE_MAIN) {
					return navigateBackOrClose();
				}
				return true;

			case KeyEvent.KEYCODE_DPAD_RIGHT:
				if (mFocusZone == ZONE_FOOTER && mFooterActions.size() > 1) {
					mFocusFooterIndex = (mFocusFooterIndex + 1) % mFooterActions.size();
					updateFocusVisuals();
					return true;
				}
				if (mFocusZone == ZONE_LIST && mFocusListIndex >= 0 && mFocusListIndex < mEntries.size()) {
					final MenuEntry cur = mEntries.get(mFocusListIndex);
					if ("›".equals(cur.trailing) && cur.action != null) {
						cur.action.run();
					} else if (cur.longPressAction != null) {
						cur.longPressAction.run();
					}
				}
				return true;

			case KeyEvent.KEYCODE_DPAD_CENTER:
			case KeyEvent.KEYCODE_ENTER:
			case KeyEvent.KEYCODE_NUMPAD_ENTER:
				if (repeatCount > 0) {
					return true;
				}
				if (mFocusZone == ZONE_LIST && mFocusListIndex >= 0 && mFocusListIndex < mEntries.size()) {
					final MenuEntry cur = mEntries.get(mFocusListIndex);
					if (cur.longPressAction != null) {
						mCenterKeyLongPress.beginLongPress(
								keyCode,
								CenterKeyLongPressHelper.resolveTimeoutMs(mPref),
								new Runnable() {
									@Override
									public void run() {
										if (cur.action != null) {
											cur.action.run();
										}
									}
								},
								new Runnable() {
									@Override
									public void run() {
										performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
										cur.longPressAction.run();
									}
								});
					} else if (cur.action != null) {
						cur.action.run();
					}
				} else if (mFocusZone == ZONE_FOOTER && mFocusFooterIndex >= 0 && mFocusFooterIndex < mFooterActions.size()) {
					final FooterAction act = mFooterActions.get(mFocusFooterIndex);
					if (act.action != null) {
						act.action.run();
					}
				}
				return true;

			case KeyEvent.KEYCODE_BACK:
				if (mCurrentPage == PAGE_CONTACTS) {
					if (!mContactSearchInput.isEmpty()) {
						deleteLastContactQueryChar();
						return true;
					}
					if (mContactGojuonGroup != ContactSearchHelper.GROUP_ALL) {
						clearContactSearch();
						return true;
					}
					if (mContactTouchPadOpen) {
						mContactTouchPadOpen = false;
						updateContactSearchBarVisuals(mEntries.size(), (mCachedContacts != null) ? mCachedContacts.size() : 0);
						return true;
					}
				}
				return navigateBackOrClose();

			case KeyEvent.KEYCODE_MENU:
				if (mListener != null) {
					mListener.onCloseRequested();
				}
				return true;

			default:
				return false;
		}
	}

	public boolean handleKeyUp(final int keyCode) {
		return mCenterKeyLongPress.onKeyUp(keyCode);
	}

	private static String singleLinePreview(final String raw, final int maxChars) {
		if (raw == null) {
			return "";
		}
		final String flat = raw.replace("\r\n", "↵").replace("\n", "↵").replace("\r", "↵").trim();
		if (flat.length() <= maxChars) {
			return flat;
		}
		return flat.substring(0, Math.max(1, maxChars - 1)) + "…";
	}

	private static GradientDrawable makeRoundedRect(
			final int fillColor,
			final int strokeColor,
			final int cornerRadiusPx,
			final int strokeWidthPx) {
		final GradientDrawable gd = new GradientDrawable();
		gd.setShape(GradientDrawable.RECTANGLE);
		gd.setCornerRadius(cornerRadiusPx);
		gd.setColor(fillColor);
		if (strokeWidthPx > 0) {
			gd.setStroke(strokeWidthPx, strokeColor);
		}
		return gd;
	}
}
