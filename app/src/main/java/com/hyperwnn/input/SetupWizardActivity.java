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

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.PreferenceManager;

/**
 * Modern first-launch Setup Wizard for HyperWnn.
 * Guides the user through:
 * 1. Enabling HyperWnn in OS settings
 * 2. Selecting HyperWnn as the active IME
 * 3. Japanese input keyboard (Software QWERTY / Software 10-Key / Mini-Key) + candidate rows + mini-key input mode + hardkey option
 * 4. Alphabet input keyboard (Software QWERTY / Software 10-Key / Mini-Key) + candidate rows + hardkey option
 * 5. Number input keyboard (Software QWERTY / Software 10-Key / Mini-Key) + hardkey option
 * 6. Custom Hard-Key Assignment (shown once only if mini-key + custom hard-key is enabled in steps 3-5)
 */
public class SetupWizardActivity extends AppCompatActivity {

	public static final String EXTRA_OPEN_SETTINGS_ON_FINISH = "open_settings_on_finish";

	private static final String[] KANA_INPUT_MODE_VALUES = {
		HyperWnn.INPUTMODE_NORMAL,
		HyperWnn.INPUTMODE_NICO,
		HyperWnn.INPUTMODE_NICO2,
		HyperWnn.INPUTMODE_BELL,
		HyperWnn.INPUTMODE_2TOUCH
	};

	private static final int[] KANA_INPUT_MODE_LABEL_RES = {
		R.string.preference_input_mode_normal,
		R.string.preference_input_mode_nico,
		R.string.preference_input_mode_nico2,
		R.string.preference_input_mode_bell,
		R.string.preference_input_mode_2touch
	};

	private static final int STEP_ENABLE_IME = 0;
	private static final int STEP_SELECT_IME = 1;
	private static final int STEP_KANA = 2;
	private static final int STEP_ALPHA = 3;
	private static final int STEP_NUM = 4;
	private static final int STEP_CUSTOM_HARDKEY = 5;

	private static final int REQ_CODE_INITIAL_PERMS = 4201;

	private SetupWizardConfig mConfig;
	private int mCurrentStep = STEP_ENABLE_IME;
	private boolean mOpenSettingsOnFinish = true;

	private float mDensity;
	private int mColorWindowBg;
	private int mColorSurface;
	private int mColorSurfaceVariant;
	private int mColorDivider;
	private int mColorPrimary;
	private int mColorPrimarySoft;
	private int mColorTextPrimary;
	private int mColorTextSecondary;

	private TextView mStepBadgeView;
	private ProgressBar mProgressBar;
	private TextView mTitleView;
	private TextView mSubtitleView;
	private ScrollView mScrollView;
	private LinearLayout mContentContainer;
	private Button mBackButton;
	private Button mNextButton;

	@Override
	protected void onCreate(final Bundle savedInstanceState) {
		DefaultPreferencesInitializer.ensureDefaultsInitialized(this);
		ThemeHelper.applyActivityThemeMode(this);
		super.onCreate(savedInstanceState);

		mOpenSettingsOnFinish = getIntent().getBooleanExtra(EXTRA_OPEN_SETTINGS_ON_FINISH, true);
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
		mConfig = SetupWizardConfig.loadFromPreferences(pref);

		loadColors();
		setContentView(buildRootLayout());
		renderCurrentStep();

		if (savedInstanceState == null && getWindow() != null && getWindow().getDecorView() != null) {
			getWindow().getDecorView().post(new Runnable() {
				@Override
				public void run() {
					if (!isFinishing()) {
						MiniMenuPermissionActivity.requestInitialPermissionsIfNeeded(
								SetupWizardActivity.this, REQ_CODE_INITIAL_PERMS);
					}
				}
			});
		}
	}

	@Override
	public void onRequestPermissionsResult(
			final int requestCode,
			final String[] permissions,
			final int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == REQ_CODE_INITIAL_PERMS && mCurrentStep == STEP_ENABLE_IME) {
			renderCurrentStep();
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		if (mCurrentStep == STEP_ENABLE_IME || mCurrentStep == STEP_SELECT_IME) {
			renderCurrentStep();
		}
	}

	@Override
	public void onWindowFocusChanged(final boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus && (mCurrentStep == STEP_ENABLE_IME || mCurrentStep == STEP_SELECT_IME)) {
			renderCurrentStep();
		}
	}

	@Override
	public void onBackPressed() {
		if (mCurrentStep > STEP_ENABLE_IME) {
			mCurrentStep--;
			renderCurrentStep();
		} else {
			super.onBackPressed();
		}
	}

	private void loadColors() {
		final Resources res = getResources();
		mDensity = res.getDisplayMetrics().density;
		mColorWindowBg = res.getColor(R.color.theme_window_bg);
		mColorSurface = res.getColor(R.color.theme_surface);
		mColorSurfaceVariant = res.getColor(R.color.theme_surface_variant);
		mColorDivider = res.getColor(R.color.theme_divider);
		mColorPrimary = res.getColor(R.color.theme_primary);
		mColorPrimarySoft = res.getColor(R.color.ime_key_bg_checked);
		mColorTextPrimary = res.getColor(R.color.theme_text_primary);
		mColorTextSecondary = res.getColor(R.color.theme_text_secondary);
	}

	private int dp(final float v) {
		return Math.round(v * mDensity);
	}

	private View buildRootLayout() {
		final LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(mColorWindowBg);
		root.setFitsSystemWindows(true);

		// --- Top Header ---
		final LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.VERTICAL);
		header.setBackgroundColor(mColorSurface);
		header.setPadding(dp(16), dp(14), dp(16), dp(12));

		final LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		mStepBadgeView = new TextView(this);
		mStepBadgeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		mStepBadgeView.setTypeface(Typeface.DEFAULT_BOLD);
		mStepBadgeView.setTextColor(mColorPrimary);
		mStepBadgeView.setPadding(dp(10), dp(4), dp(10), dp(4));
		mStepBadgeView.setBackground(makeRoundedBg(mColorPrimarySoft, 0, 0, dp(12)));
		topRow.addView(mStepBadgeView);

		final View spacer = new View(this);
		topRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

		final TextView skipBtn = new TextView(this);
		skipBtn.setText("スキップ");
		skipBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		skipBtn.setTextColor(mColorTextSecondary);
		skipBtn.setPadding(dp(10), dp(6), dp(6), dp(6));
		skipBtn.setFocusable(true);
		skipBtn.setClickable(true);
		skipBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				skipWizard();
			}
		});
		topRow.addView(skipBtn);
		header.addView(topRow, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		mProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
		mProgressBar.setProgressTintList(ColorStateList.valueOf(mColorPrimary));
		mProgressBar.setProgressBackgroundTintList(ColorStateList.valueOf(mColorDivider));
		final LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
		pbLp.topMargin = dp(10);
		header.addView(mProgressBar, pbLp);

		mTitleView = new TextView(this);
		mTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
		mTitleView.setTypeface(Typeface.DEFAULT_BOLD);
		mTitleView.setTextColor(mColorTextPrimary);
		final LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		titleLp.topMargin = dp(10);
		header.addView(mTitleView, titleLp);

		mSubtitleView = new TextView(this);
		mSubtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		mSubtitleView.setTextColor(mColorTextSecondary);
		final LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		subLp.topMargin = dp(4);
		header.addView(mSubtitleView, subLp);

		root.addView(header, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final View topDivider = new View(this);
		topDivider.setBackgroundColor(mColorDivider);
		root.addView(topDivider, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));

		// --- Scrollable Step Content ---
		mScrollView = new ScrollView(this);
		mScrollView.setFillViewport(true);
		mContentContainer = new LinearLayout(this);
		mContentContainer.setOrientation(LinearLayout.VERTICAL);
		mContentContainer.setPadding(dp(16), dp(14), dp(16), dp(18));
		mScrollView.addView(mContentContainer, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		root.addView(mScrollView, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		// --- Fixed Bottom Navigation Bar ---
		final View bottomDivider = new View(this);
		bottomDivider.setBackgroundColor(mColorDivider);
		root.addView(bottomDivider, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));

		final LinearLayout footer = new LinearLayout(this);
		footer.setOrientation(LinearLayout.HORIZONTAL);
		footer.setBackgroundColor(mColorSurface);
		footer.setGravity(Gravity.CENTER_VERTICAL);
		footer.setPadding(dp(14), dp(10), dp(14), dp(12));

		mBackButton = new Button(this);
		mBackButton.setAllCaps(false);
		mBackButton.setText("戻る");
		mBackButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		mBackButton.setTextColor(mColorTextPrimary);
		mBackButton.setBackground(makeButtonBg(mColorSurfaceVariant, mColorDivider, dp(10)));
		mBackButton.setMinimumHeight(dp(42));
		mBackButton.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				if (mCurrentStep > STEP_ENABLE_IME) {
					mCurrentStep--;
					renderCurrentStep();
				}
			}
		});
		final LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
		backLp.rightMargin = dp(10);
		footer.addView(mBackButton, backLp);

		mNextButton = new Button(this);
		mNextButton.setAllCaps(false);
		mNextButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		mNextButton.setTypeface(Typeface.DEFAULT_BOLD);
		mNextButton.setTextColor(0xFFFFFFFF);
		mNextButton.setBackground(makeButtonBg(mColorPrimary, mColorPrimary, dp(10)));
		mNextButton.setMinimumHeight(dp(42));
		mNextButton.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				onNextOrFinishClicked();
			}
		});
		final LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(0, dp(44), 1.6f);
		footer.addView(mNextButton, nextLp);

		root.addView(footer, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		return root;
	}

	private void renderCurrentStep() {
		final int total = mConfig.getTotalSteps();
		final int stepNum = Math.min(mCurrentStep + 1, total);
		mStepBadgeView.setText("ステップ " + stepNum + " / " + total);
		mProgressBar.setMax(total * 100);
		mProgressBar.setProgress(stepNum * 100);

		mBackButton.setVisibility(mCurrentStep == STEP_ENABLE_IME ? View.GONE : View.VISIBLE);
		final boolean isFinalStep = (mCurrentStep == STEP_CUSTOM_HARDKEY)
				|| (mCurrentStep == STEP_NUM && !mConfig.shouldShowCustomHardKeyStep());
		mNextButton.setText(isFinalStep ? "設定を完了する" : "次へ");

		mContentContainer.removeAllViews();
		switch (mCurrentStep) {
			case STEP_ENABLE_IME:
				renderStepEnableIme();
				break;
			case STEP_SELECT_IME:
				renderStepSelectIme();
				break;
			case STEP_KANA:
				renderStepKeyboardChoice(
						KeyboardSampleView.MODE_KANA,
						"日本語入力時のキーボード",
						"かな入力で使うキーボードと変換候補の行数を設定します。",
						mConfig.kanaStyle,
						true,
						mConfig.kanaCandLines,
						mConfig.kanaCustomHardKey);
				break;
			case STEP_ALPHA:
				renderStepKeyboardChoice(
						KeyboardSampleView.MODE_ALPHA,
						"英字入力時のキーボード",
						"アルファベット入力で使うキーボードと変換候補の行数を設定します。",
						mConfig.alphaStyle,
						true,
						mConfig.alphaCandLines,
						mConfig.alphaCustomHardKey);
				break;
			case STEP_NUM:
				renderStepKeyboardChoice(
						KeyboardSampleView.MODE_NUM,
						"数字入力時のキーボード",
						"数字入力で使うキーボードを選びます。",
						mConfig.numStyle,
						false,
						1,
						mConfig.numCustomHardKey);
				break;
			case STEP_CUSTOM_HARDKEY:
				renderStepCustomHardKey();
				break;
			default:
				break;
		}
		mScrollView.scrollTo(0, 0);
	}

	private void renderStepEnableIme() {
		final boolean enabled = FragmentHyperWnnSetting.isThisImeEnabled(this);
		mTitleView.setText("キーボードを有効化");
		mSubtitleView.setText("まずOSの「画面キーボード」一覧で HyperWnn をONにしてください。");

		final LinearLayout card = makeCardContainer(false);

		final TextView badge = new TextView(this);
		badge.setText(enabled ? "✓ 有効化済みです" : "未有効（設定が必要です）");
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		badge.setTypeface(Typeface.DEFAULT_BOLD);
		badge.setTextColor(enabled ? 0xFF1E8E3E : mColorPrimary);
		badge.setPadding(dp(10), dp(5), dp(10), dp(5));
		badge.setBackground(makeRoundedBg(enabled ? 0x221E8E3E : mColorPrimarySoft, 0, 0, dp(8)));
		card.addView(badge, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final TextView desc = new TextView(this);
		desc.setText(enabled
				? "HyperWnn はすでに有効になっています。「次へ」を押してキーボードの選択に進んでください。"
				: "下のボタンをタップしてシステム設定を開き、「HyperWnn」のスイッチをONにしてからこの画面に戻ってください。");
		desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		desc.setTextColor(mColorTextPrimary);
		desc.setLineSpacing(dp(3), 1.0f);
		final LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		descLp.topMargin = dp(12);
		card.addView(desc, descLp);

		final Button actionBtn = new Button(this);
		actionBtn.setAllCaps(false);
		actionBtn.setText(enabled ? "OSのキーボード設定を確認する" : "OS設定で HyperWnn を有効にする");
		actionBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		actionBtn.setTypeface(Typeface.DEFAULT_BOLD);
		actionBtn.setTextColor(enabled ? mColorPrimary : 0xFFFFFFFF);
		actionBtn.setBackground(makeButtonBg(enabled ? mColorPrimarySoft : mColorPrimary, mColorPrimary, dp(10)));
		actionBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				try {
					final Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
					startActivity(intent);
					Toast.makeText(SetupWizardActivity.this,
							R.string.toast_enable_input_method_guide, Toast.LENGTH_LONG).show();
				} catch (final Exception ignored) {
				}
			}
		});
		final LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
		btnLp.topMargin = dp(16);
		card.addView(actionBtn, btnLp);

		mContentContainer.addView(card);

		// Batch permissions card for mini-bar menu call-up (Contacts + Call Log)
		final boolean permsGranted = MiniMenuPermissionActivity.areAllGranted(this);
		final LinearLayout permCard = makeCardContainer(false);
		final LinearLayout.LayoutParams permCardLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		permCardLp.topMargin = dp(12);
		permCard.setLayoutParams(permCardLp);

		final TextView permBadge = new TextView(this);
		permBadge.setText(permsGranted ? "✓ 呼出権限（連絡先・通話履歴）許可済み" : "呼出権限（連絡先・通話履歴）未許可");
		permBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		permBadge.setTypeface(Typeface.DEFAULT_BOLD);
		permBadge.setTextColor(permsGranted ? 0xFF1E8E3E : mColorPrimary);
		permBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
		permBadge.setBackground(makeRoundedBg(permsGranted ? 0x221E8E3E : mColorPrimarySoft, 0, 0, dp(8)));
		permCard.addView(permBadge, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final TextView permDesc = new TextView(this);
		permDesc.setText(permsGranted
				? "メニューの「呼出（連絡先・通話履歴）」がすぐ使える状態です。"
				: "メニューから連絡先や通話履歴を素早く呼び出して入力するために、権限をまとめて許可できます。");
		permDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		permDesc.setTextColor(mColorTextSecondary);
		permDesc.setLineSpacing(dp(2), 1.0f);
		final LinearLayout.LayoutParams permDescLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		permDescLp.topMargin = dp(8);
		permCard.addView(permDesc, permDescLp);

		if (!permsGranted) {
			final Button permBtn = new Button(this);
			permBtn.setAllCaps(false);
			permBtn.setText("連絡先・通話履歴の権限をまとめて許可する");
			permBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			permBtn.setTypeface(Typeface.DEFAULT_BOLD);
			permBtn.setTextColor(mColorPrimary);
			permBtn.setBackground(makeButtonBg(mColorPrimarySoft, mColorPrimary, dp(10)));
			permBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(final View v) {
					MiniMenuPermissionActivity.requestAllMissingPermissions(
							SetupWizardActivity.this, REQ_CODE_INITIAL_PERMS);
				}
			});
			final LinearLayout.LayoutParams permBtnLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
			permBtnLp.topMargin = dp(10);
			permCard.addView(permBtn, permBtnLp);
		}
		mContentContainer.addView(permCard);
	}

	private void renderStepSelectIme() {
		final boolean enabled = FragmentHyperWnnSetting.isThisImeEnabled(this);
		final boolean selected = FragmentHyperWnnSetting.isThisImeSelected(this);
		mTitleView.setText("使用するキーボードを選択");
		mSubtitleView.setText("現在使う文字入力（IME）を HyperWnn に切り替えます。");

		final LinearLayout card = makeCardContainer(false);

		final TextView badge = new TextView(this);
		badge.setText(selected ? "✓ HyperWnn を選択中" : (enabled ? "未選択（切替してください）" : "先にステップ1で有効化してください"));
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		badge.setTypeface(Typeface.DEFAULT_BOLD);
		badge.setTextColor(selected ? 0xFF1E8E3E : mColorPrimary);
		badge.setPadding(dp(10), dp(5), dp(10), dp(5));
		badge.setBackground(makeRoundedBg(selected ? 0x221E8E3E : mColorPrimarySoft, 0, 0, dp(8)));
		card.addView(badge, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final TextView desc = new TextView(this);
		desc.setText(selected
				? "HyperWnn が標準のキーボードとして選択されました。「次へ」を押してキーボードの種類を選びましょう。"
				: "下のボタンから入力方法の選択ダイアログを開き、「HyperWnn」を選んでください。");
		desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		desc.setTextColor(mColorTextPrimary);
		desc.setLineSpacing(dp(3), 1.0f);
		final LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		descLp.topMargin = dp(12);
		card.addView(desc, descLp);

		final Button actionBtn = new Button(this);
		actionBtn.setAllCaps(false);
		actionBtn.setText(selected ? "入力方法の選択をもう一度開く" : "使用するキーボードを選択");
		actionBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		actionBtn.setTypeface(Typeface.DEFAULT_BOLD);
		actionBtn.setTextColor(selected ? mColorPrimary : 0xFFFFFFFF);
		actionBtn.setBackground(makeButtonBg(selected ? mColorPrimarySoft : mColorPrimary, mColorPrimary, dp(10)));
		actionBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				if (!FragmentHyperWnnSetting.isThisImeEnabled(SetupWizardActivity.this)) {
					try {
						startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
						Toast.makeText(SetupWizardActivity.this,
								R.string.toast_enable_input_method_guide, Toast.LENGTH_LONG).show();
					} catch (final Exception ignored) {
					}
					return;
				}
				final InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (imm != null) {
					imm.showInputMethodPicker();
				}
			}
		});
		final LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
		btnLp.topMargin = dp(16);
		card.addView(actionBtn, btnLp);

		mContentContainer.addView(card);
	}

	private void renderStepKeyboardChoice(
			final int sampleMode,
			final String title,
			final String subtitle,
			final String currentStyle,
			final boolean showCandLines,
			final int currentCandLines,
			final boolean customHardKeyChecked) {
		mTitleView.setText(title);
		mSubtitleView.setText(subtitle);

		// Compact quick-switch tabs + horizontal scroll hint so users immediately see all 3 styles
		final LinearLayout quickRow = new LinearLayout(this);
		quickRow.setOrientation(LinearLayout.HORIZONTAL);
		final LinearLayout.LayoutParams quickRowLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		quickRowLp.bottomMargin = dp(8);
		final String[] styleIds = {
			SetupWizardConfig.STYLE_QWERTY,
			SetupWizardConfig.STYLE_12KEY,
			SetupWizardConfig.STYLE_MINIKEY
		};
		final String[] shortLabels = { "QWERTY", "10キー", "ミニキー" };
		for (int i = 0; i < styleIds.length; i++) {
			final String sId = styleIds[i];
			final boolean active = sId.equals(currentStyle);
			final TextView tab = new TextView(this);
			tab.setText(shortLabels[i]);
			tab.setGravity(Gravity.CENTER);
			tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tab.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
			tab.setTextColor(active ? 0xFFFFFFFF : mColorTextPrimary);
			tab.setBackground(makeRoundedBg(
					active ? mColorPrimary : mColorSurface,
					active ? mColorPrimary : mColorDivider,
					dp(1), dp(8)));
			tab.setFocusable(true);
			tab.setClickable(true);
			tab.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(final View v) {
					applyStyleChoice(sampleMode, sId);
				}
			});
			final LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(0, dp(32), 1f);
			if (i > 0) {
				tabLp.leftMargin = dp(6);
			}
			quickRow.addView(tab, tabLp);
		}
		mContentContainer.addView(quickRow, quickRowLp);

		// Horizontal Scroll Carousel for the 3 Graphical Keyboard Sample Cards
		final HorizontalScrollView carouselScroll = new HorizontalScrollView(this);
		carouselScroll.setHorizontalScrollBarEnabled(false);
		carouselScroll.setClipToPadding(false);
		final LinearLayout.LayoutParams carouselLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		carouselLp.bottomMargin = dp(10);

		final LinearLayout carouselRow = new LinearLayout(this);
		carouselRow.setOrientation(LinearLayout.HORIZONTAL);
		carouselRow.setPadding(dp(2), dp(2), dp(2), dp(2));

		final int screenW = getResources().getDisplayMetrics().widthPixels;
		final int cardWidth = Math.max(dp(216), Math.min(dp(286), (int) (screenW * 0.78f)));

		final View cardQwerty = buildStyleCard(sampleMode, SetupWizardConfig.STYLE_QWERTY,
				"ソフトウェアQWERTY",
				"パソコン配列のモダンな10列キーボード",
				SetupWizardConfig.STYLE_QWERTY.equals(currentStyle), cardWidth, false);
		final View card12Key = buildStyleCard(sampleMode, SetupWizardConfig.STYLE_12KEY,
				"ソフトウェア10キー",
				"フリック・トグル対応のスマホ標準10キー",
				SetupWizardConfig.STYLE_12KEY.equals(currentStyle), cardWidth, true);
		final View cardMiniKey = buildStyleCard(sampleMode, SetupWizardConfig.STYLE_MINIKEY,
				"ミニキー（物理テンキー向け）",
				"1行ミニバー＋物理テンキー操作に最適化",
				SetupWizardConfig.STYLE_MINIKEY.equals(currentStyle), cardWidth, true);

		carouselRow.addView(cardQwerty);
		carouselRow.addView(card12Key);
		carouselRow.addView(cardMiniKey);
		carouselScroll.addView(carouselRow);
		mContentContainer.addView(carouselScroll, carouselLp);

		// Auto-center the currently selected card in the horizontal carousel
		final View selectedCard = SetupWizardConfig.STYLE_QWERTY.equals(currentStyle)
				? cardQwerty
				: (SetupWizardConfig.STYLE_12KEY.equals(currentStyle) ? card12Key : cardMiniKey);
		carouselScroll.post(new Runnable() {
			@Override
			public void run() {
				final int scrollW = carouselScroll.getWidth();
				if (scrollW > 0) {
					final int targetX = Math.max(0, selectedCard.getLeft() - (scrollW - selectedCard.getWidth()) / 2);
					carouselScroll.scrollTo(targetX, 0);
				}
			}
		});

		// Candidate Rows Selector (Steps 3 & 4)
		if (showCandLines) {
			final int maxLines = SetupWizardConfig.maxCandLinesForStyle(currentStyle);
			final boolean isMini = SetupWizardConfig.isMiniKeyStyle(currentStyle);
			final LinearLayout candCard = makeCardContainer(false);

			final TextView candTitle = new TextView(this);
			candTitle.setText("変換候補の表示行数（" + (isMini ? "デフォルト 5行" : "デフォルト 1行 / 最大 2行") + "）");
			candTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			candTitle.setTypeface(Typeface.DEFAULT_BOLD);
			candTitle.setTextColor(mColorTextPrimary);
			candCard.addView(candTitle);

			final TextView candHint = new TextView(this);
			candHint.setText(isMini
					? "1〜2行は横スクロール、3〜5行は上下スクロール表示になります。"
					: "ソフトウェアキーボード表示時は画面を広く保つため1〜2行から選べます。");
			candHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			candHint.setTextColor(mColorTextSecondary);
			final LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			hintLp.topMargin = dp(3);
			candCard.addView(candHint, hintLp);

			final LinearLayout chipRow = new LinearLayout(this);
			chipRow.setOrientation(LinearLayout.HORIZONTAL);
			final LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rowLp.topMargin = dp(10);

			for (int n = 1; n <= maxLines; n++) {
				final int lineChoice = n;
				final boolean active = (lineChoice == currentCandLines);
				final TextView pill = new TextView(this);
				pill.setText(n + "行");
				pill.setGravity(Gravity.CENTER);
				pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
				pill.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
				pill.setTextColor(active ? 0xFFFFFFFF : mColorTextPrimary);
				pill.setBackground(makeRoundedBg(
						active ? mColorPrimary : mColorSurfaceVariant,
						active ? mColorPrimary : mColorDivider,
						dp(1), dp(8)));
				pill.setFocusable(true);
				pill.setClickable(true);
				pill.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(final View v) {
						if (sampleMode == KeyboardSampleView.MODE_KANA) {
							mConfig.kanaCandLines = lineChoice;
						} else if (sampleMode == KeyboardSampleView.MODE_ALPHA) {
							mConfig.alphaCandLines = lineChoice;
						}
						renderCurrentStep();
					}
				});
				final LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(0, dp(38), 1f);
				if (n < maxLines) {
					pillLp.rightMargin = dp(6);
				}
				chipRow.addView(pill, pillLp);
			}
			candCard.addView(chipRow, rowLp);
			mContentContainer.addView(candCard);
		}

		// Mini-Key Japanese Input Mode Selector (shown only in Step 3 when Mini-Key is selected)
		if (sampleMode == KeyboardSampleView.MODE_KANA && SetupWizardConfig.isMiniKeyStyle(currentStyle)) {
			final LinearLayout modeCard = makeCardContainer(false);

			final TextView modeTitle = new TextView(this);
			modeTitle.setText("入力方式（ミニキー／物理10キー）");
			modeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			modeTitle.setTypeface(Typeface.DEFAULT_BOLD);
			modeTitle.setTextColor(mColorTextPrimary);
			modeCard.addView(modeTitle);

			final TextView modeHint = new TextView(this);
			modeHint.setText("通常のガラケー入力（トグル入力）のほか、ニコタッチ・ベル・2タッチ入力も選べます。");
			modeHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			modeHint.setTextColor(mColorTextSecondary);
			final LinearLayout.LayoutParams modeHintLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			modeHintLp.topMargin = dp(3);
			modeCard.addView(modeHint, modeHintLp);

			final String[] labels = new String[KANA_INPUT_MODE_LABEL_RES.length];
			int selectedIndex = 0;
			final String currentInputMode = SetupWizardConfig.normalizeInputMode(mConfig.kanaInputMode);
			for (int i = 0; i < KANA_INPUT_MODE_LABEL_RES.length; i++) {
				labels[i] = getString(KANA_INPUT_MODE_LABEL_RES[i]);
				if (KANA_INPUT_MODE_VALUES[i].equals(currentInputMode)) {
					selectedIndex = i;
				}
			}

			final LinearLayout spinnerWrap = new LinearLayout(this);
			spinnerWrap.setOrientation(LinearLayout.HORIZONTAL);
			spinnerWrap.setGravity(Gravity.CENTER_VERTICAL);
			spinnerWrap.setBackground(makeRoundedBg(mColorSurfaceVariant, mColorDivider, dp(1), dp(8)));
			spinnerWrap.setPadding(dp(8), dp(2), dp(8), dp(2));

			final Spinner spinner = new Spinner(this, Spinner.MODE_DROPDOWN);
			final ArrayAdapter<String> adapter = new ArrayAdapter<String>(
					this, android.R.layout.simple_spinner_item, labels) {
				@Override
				public View getView(final int position, final View convertView, final ViewGroup parent) {
					final View v = super.getView(position, convertView, parent);
					if (v instanceof TextView) {
						final TextView tv = (TextView) v;
						tv.setTextColor(mColorTextPrimary);
						tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
						tv.setPadding(dp(4), dp(8), dp(4), dp(8));
					}
					return v;
				}

				@Override
				public View getDropDownView(final int position, final View convertView, final ViewGroup parent) {
					final View v = super.getDropDownView(position, convertView, parent);
					v.setBackgroundColor(mColorSurface);
					if (v instanceof TextView) {
						final TextView tv = (TextView) v;
						tv.setTextColor(mColorTextPrimary);
						tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
						tv.setPadding(dp(14), dp(12), dp(14), dp(12));
					}
					return v;
				}
			};
			adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
			spinner.setAdapter(adapter);
			spinner.setSelection(selectedIndex, false);
			spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
				@Override
				public void onItemSelected(final AdapterView<?> parent, final View view, final int position, final long id) {
					if (position >= 0 && position < KANA_INPUT_MODE_VALUES.length) {
						mConfig.setKanaInputMode(KANA_INPUT_MODE_VALUES[position]);
					}
				}

				@Override
				public void onNothingSelected(final AdapterView<?> parent) {
				}
			});
			spinnerWrap.addView(spinner, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));

			final LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			wrapLp.topMargin = dp(10);
			modeCard.addView(spinnerWrap, wrapLp);

			mContentContainer.addView(modeCard);
		}

		// Mini-Key Custom Hard-Key Checkbox (shown only when Mini-Key is selected)
		if (SetupWizardConfig.isMiniKeyStyle(currentStyle)) {
			final LinearLayout hkCard = makeCardContainer(true);
			final CheckBox cb = new CheckBox(this);
			cb.setChecked(customHardKeyChecked);
			cb.setText("カスタムハードキー割り当てを有効にする");
			cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			cb.setTypeface(Typeface.DEFAULT_BOLD);
			cb.setTextColor(mColorTextPrimary);
			cb.setButtonTintList(ColorStateList.valueOf(mColorPrimary));
			cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(final CompoundButton buttonView, final boolean isChecked) {
					if (sampleMode == KeyboardSampleView.MODE_KANA) {
						mConfig.kanaCustomHardKey = isChecked;
					} else if (sampleMode == KeyboardSampleView.MODE_ALPHA) {
						mConfig.alphaCustomHardKey = isChecked;
					} else {
						mConfig.numCustomHardKey = isChecked;
					}
					renderCurrentStep();
				}
			});
			hkCard.addView(cb, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

			final TextView hkSub = new TextView(this);
			hkSub.setText("チェックを入れると、数字キーボード設定のあとに各物理キー（戻る／メニュー／0／発話）の割り当てを個別に設定できます。");
			hkSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			hkSub.setTextColor(mColorTextSecondary);
			hkSub.setPadding(dp(30), dp(4), 0, 0);
			hkCard.addView(hkSub);

			mContentContainer.addView(hkCard);
		}
	}

	private void applyStyleChoice(final int sampleMode, final String styleValue) {
		if (sampleMode == KeyboardSampleView.MODE_KANA) {
			mConfig.setKanaStyle(styleValue);
		} else if (sampleMode == KeyboardSampleView.MODE_ALPHA) {
			mConfig.setAlphaStyle(styleValue);
		} else {
			mConfig.setNumStyle(styleValue);
		}
		renderCurrentStep();
	}

	private View buildStyleCard(
			final int sampleMode,
			final String styleValue,
			final String label,
			final String desc,
			final boolean selected,
			final int cardWidthPx,
			final boolean addStartMargin) {
		final LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding(dp(12), dp(10), dp(12), dp(10));
		card.setBackground(makeRoundedBg(
				selected ? mColorPrimarySoft : mColorSurface,
				selected ? mColorPrimary : mColorDivider,
				selected ? dp(2) : dp(1),
				dp(14)));
		final LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
				cardWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT);
		if (addStartMargin) {
			cardLp.leftMargin = dp(10);
		}
		card.setLayoutParams(cardLp);
		card.setFocusable(true);
		card.setClickable(true);
		card.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				applyStyleChoice(sampleMode, styleValue);
			}
		});

		// Title + Checkmark header row
		final LinearLayout headerRow = new LinearLayout(this);
		headerRow.setOrientation(LinearLayout.HORIZONTAL);
		headerRow.setGravity(Gravity.CENTER_VERTICAL);

		final TextView titleTv = new TextView(this);
		titleTv.setText(label);
		titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		titleTv.setTypeface(Typeface.DEFAULT_BOLD);
		titleTv.setTextColor(selected ? mColorPrimary : mColorTextPrimary);
		titleTv.setSingleLine(true);
		headerRow.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final TextView checkTv = new TextView(this);
		checkTv.setText(selected ? "✓ 選択中" : "選択");
		checkTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		checkTv.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
		checkTv.setTextColor(selected ? 0xFFFFFFFF : mColorTextSecondary);
		checkTv.setPadding(dp(7), dp(2), dp(7), dp(2));
		checkTv.setBackground(makeRoundedBg(
				selected ? mColorPrimary : mColorSurfaceVariant, 0, 0, dp(10)));
		headerRow.addView(checkTv);
		card.addView(headerRow, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final TextView descTv = new TextView(this);
		descTv.setText(desc);
		descTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		descTv.setTextColor(mColorTextSecondary);
		descTv.setSingleLine(true);
		final LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		descLp.topMargin = dp(2);
		card.addView(descTv, descLp);

		// Graphical keyboard sample preview
		final KeyboardSampleView sample = new KeyboardSampleView(this);
		sample.setSample(styleValue, sampleMode);
		final LinearLayout.LayoutParams sampleLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, dp(102));
		sampleLp.topMargin = dp(8);
		card.addView(sample, sampleLp);

		return card;
	}

	private void renderStepCustomHardKey() {
		mTitleView.setText("カスタムハードキー割り当て");
		mSubtitleView.setText("物理テンキー端末で使うショートカットをキーごとに個別にON/OFFできます。あとから設定画面でも変更できます。");

		// 戻るキー
		final LinearLayout backCard = makeCardContainer(false);
		addGroupHeader(backCard, getString(R.string.pref_section_hk_back));
		final SwitchCompat[] backLongRef = new SwitchCompat[1];
		addSwitchRow(backCard,
				getString(R.string.preference_custom_hardkey_back_short_del_title),
				getString(R.string.preference_custom_hardkey_back_short_del_summary),
				mConfig.backShortDel, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.backShortDel = isChecked;
						if (backLongRef[0] != null) {
							backLongRef[0].setEnabled(isChecked);
						}
					}
				});
		backLongRef[0] = addSwitchRow(backCard,
				getString(R.string.preference_custom_hardkey_back_long_back_title),
				getString(R.string.preference_custom_hardkey_back_long_back_summary),
				mConfig.backLongBack, mConfig.backShortDel,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.backLongBack = isChecked;
					}
				});
		mContentContainer.addView(backCard);

		// メニューキー
		final LinearLayout menuCard = makeCardContainer(false);
		addGroupHeader(menuCard, getString(R.string.pref_section_hk_menu));
		addSwitchRow(menuCard,
				getString(R.string.preference_custom_hardkey_menu_short_mode_title),
				getString(R.string.preference_custom_hardkey_menu_short_mode_summary),
				mConfig.menuShortMode, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.menuShortMode = isChecked;
					}
				});
		addSwitchRow(menuCard,
				getString(R.string.preference_custom_hardkey_menu_long_mode_menu_title),
				getString(R.string.preference_custom_hardkey_menu_long_mode_menu_summary),
				mConfig.menuLongModeMenu, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.menuLongModeMenu = isChecked;
					}
				});
		mContentContainer.addView(menuCard);

		// 発話キー
		final LinearLayout callCard = makeCardContainer(false);
		addGroupHeader(callCard, getString(R.string.pref_section_hk_call));
		addSwitchRow(callCard,
				getString(R.string.preference_custom_hardkey_call_short_reverse_title),
				getString(R.string.preference_custom_hardkey_call_short_reverse_summary),
				mConfig.callShortReverse, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.callShortReverse = isChecked;
					}
				});
		final SwitchCompat[] latchSwitchRef = new SwitchCompat[1];
		addSwitchRow(callCard,
				getString(R.string.preference_custom_hardkey_call_long_shift_title),
				getString(R.string.preference_custom_hardkey_call_long_shift_summary),
				mConfig.callLongShift, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.callLongShift = isChecked;
						if (latchSwitchRef[0] != null) {
							latchSwitchRef[0].setEnabled(isChecked);
						}
					}
				});
		latchSwitchRef[0] = addSwitchRow(callCard,
				getString(R.string.preference_custom_hardkey_call_long_shift_latch_title),
				getString(R.string.preference_custom_hardkey_call_long_shift_latch_summary),
				mConfig.callLongShiftLatch, mConfig.callLongShift,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.callLongShiftLatch = isChecked;
					}
				});
		mContentContainer.addView(callCard);

		// 0キー
		final LinearLayout zeroCard = makeCardContainer(false);
		addGroupHeader(zeroCard, getString(R.string.pref_section_hk_zero));
		addSwitchRow(zeroCard,
				getString(R.string.preference_custom_hardkey_zero_long_space_title),
				getString(R.string.preference_custom_hardkey_zero_long_space_summary),
				mConfig.zeroLongSpace, true,
				new CompoundButton.OnCheckedChangeListener() {
					@Override
					public void onCheckedChanged(final CompoundButton b, final boolean isChecked) {
						mConfig.zeroLongSpace = isChecked;
					}
				});
		mContentContainer.addView(zeroCard);

		// Long-press timeout card (150..1000ms, step 50ms)
		final LinearLayout timeoutCard = makeCardContainer(false);
		final TextView timeoutTitle = new TextView(this);
		timeoutTitle.setText(R.string.preference_custom_hardkey_longpress_timeout_title);
		timeoutTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		timeoutTitle.setTypeface(Typeface.DEFAULT_BOLD);
		timeoutTitle.setTextColor(mColorTextPrimary);
		timeoutCard.addView(timeoutTitle);

		final TextView timeoutValueTv = new TextView(this);
		timeoutValueTv.setText(getString(
				R.string.preference_custom_hardkey_longpress_timeout_summary, mConfig.longPressTimeoutMs));
		timeoutValueTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		timeoutValueTv.setTextColor(mColorTextSecondary);
		final LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tvLp.topMargin = dp(3);
		timeoutCard.addView(timeoutValueTv, tvLp);

		final SeekBar seekBar = new SeekBar(this);
		// 150..1000ms in 50ms increments -> 0..17
		seekBar.setMax((CustomHardKeyHook.MAX_LONGPRESS_TIMEOUT_MS - CustomHardKeyHook.MIN_LONGPRESS_TIMEOUT_MS) / 50);
		seekBar.setProgress((CustomHardKeyHook.clampTimeout(mConfig.longPressTimeoutMs)
				- CustomHardKeyHook.MIN_LONGPRESS_TIMEOUT_MS) / 50);
		seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(final SeekBar sb, final int progress, final boolean fromUser) {
				final int ms = CustomHardKeyHook.clampTimeout(
						CustomHardKeyHook.MIN_LONGPRESS_TIMEOUT_MS + progress * 50);
				mConfig.longPressTimeoutMs = ms;
				timeoutValueTv.setText(getString(
						R.string.preference_custom_hardkey_longpress_timeout_summary, ms));
			}

			@Override
			public void onStartTrackingTouch(final SeekBar sb) {
			}

			@Override
			public void onStopTrackingTouch(final SeekBar sb) {
			}
		});
		final LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sbLp.topMargin = dp(8);
		timeoutCard.addView(seekBar, sbLp);

		mContentContainer.addView(timeoutCard);
	}

	private void addGroupHeader(final LinearLayout parent, final String title) {
		final TextView tv = new TextView(this);
		tv.setText(title);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(Typeface.DEFAULT_BOLD);
		tv.setTextColor(mColorPrimary);
		final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.bottomMargin = dp(6);
		parent.addView(tv, lp);
	}

	private SwitchCompat addSwitchRow(
			final LinearLayout parent,
			final String title,
			final String summary,
			final boolean checked,
			final boolean enabled,
			final CompoundButton.OnCheckedChangeListener listener) {
		if (parent.getChildCount() > 0) {
			final View sep = new View(this);
			sep.setBackgroundColor(mColorDivider);
			final LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)));
			sepLp.topMargin = dp(8);
			sepLp.bottomMargin = dp(8);
			parent.addView(sep, sepLp);
		}

		final LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);

		final LinearLayout textCol = new LinearLayout(this);
		textCol.setOrientation(LinearLayout.VERTICAL);

		final TextView titleTv = new TextView(this);
		titleTv.setText(title);
		titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		titleTv.setTypeface(Typeface.DEFAULT_BOLD);
		titleTv.setTextColor(mColorTextPrimary);
		textCol.addView(titleTv);

		final TextView sumTv = new TextView(this);
		sumTv.setText(summary);
		sumTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		sumTv.setTextColor(mColorTextSecondary);
		final LinearLayout.LayoutParams sumLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sumLp.topMargin = dp(2);
		textCol.addView(sumTv, sumLp);

		final LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		colLp.rightMargin = dp(10);
		row.addView(textCol, colLp);

		final SwitchCompat sw = new SwitchCompat(this);
		sw.setChecked(checked);
		sw.setEnabled(enabled);
		sw.setOnCheckedChangeListener(listener);
		row.addView(sw);

		row.setFocusable(true);
		row.setClickable(true);
		row.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				if (sw.isEnabled()) {
					sw.toggle();
				}
			}
		});

		parent.addView(row, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		return sw;
	}

	private LinearLayout makeCardContainer(final boolean highlighted) {
		final LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding(dp(14), dp(12), dp(14), dp(12));
		card.setBackground(makeRoundedBg(
				mColorSurface,
				highlighted ? mColorPrimary : mColorDivider,
				dp(highlighted ? 2f : 1f),
				dp(12)));
		final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.bottomMargin = dp(10);
		card.setLayoutParams(lp);
		return card;
	}

	private GradientDrawable makeRoundedBg(final int fillColor, final int strokeColor, final int strokePx, final int radiusPx) {
		final GradientDrawable gd = new GradientDrawable();
		gd.setShape(GradientDrawable.RECTANGLE);
		gd.setColor(fillColor);
		gd.setCornerRadius(radiusPx);
		if (strokePx > 0) {
			gd.setStroke(strokePx, strokeColor);
		}
		return gd;
	}

	private StateListDrawable makeButtonBg(final int fillColor, final int strokeColor, final int radiusPx) {
		final StateListDrawable sld = new StateListDrawable();
		final GradientDrawable focused = makeRoundedBg(fillColor, strokeColor, dp(2), radiusPx);
		focused.setAlpha(220);
		final GradientDrawable normal = makeRoundedBg(fillColor, strokeColor, dp(1), radiusPx);
		sld.addState(new int[]{android.R.attr.state_pressed}, focused);
		sld.addState(new int[]{android.R.attr.state_focused}, focused);
		sld.addState(new int[]{}, normal);
		return sld;
	}

	private void onNextOrFinishClicked() {
		if (mCurrentStep < STEP_NUM) {
			mCurrentStep++;
			renderCurrentStep();
			return;
		}
		if (mCurrentStep == STEP_NUM) {
			if (mConfig.shouldShowCustomHardKeyStep()) {
				mCurrentStep = STEP_CUSTOM_HARDKEY;
				renderCurrentStep();
			} else {
				completeWizard();
			}
			return;
		}
		completeWizard();
	}

	private void completeWizard() {
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
		mConfig.applyToPreferences(pref);
		SetupWizardConfig.markSetupCompleted(pref, SetupWizardConfig.getCurrentFirstInstallTime(this));
		final HyperWnnJAJP ime = HyperWnnJAJP.getInstance();
		if (ime != null) {
			ime.reloadFlags();
		}
		Toast.makeText(this, "初期設定を保存しました", Toast.LENGTH_SHORT).show();
		openSettingsAndFinish();
	}

	private void skipWizard() {
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
		SetupWizardConfig.markSetupCompleted(pref, SetupWizardConfig.getCurrentFirstInstallTime(this));
		openSettingsAndFinish();
	}

	private void openSettingsAndFinish() {
		if (mOpenSettingsOnFinish) {
			final Intent intent = new Intent(this, ActivityHyperWnnSetting.class);
			intent.putExtra(ActivityHyperWnnSetting.EXTRA_SKIP_SETUP_WIZARD, true);
			startActivity(intent);
		}
		finish();
	}
}
