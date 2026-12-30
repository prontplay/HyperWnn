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
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;

/**
 * Pure-Java configuration model and optimal preference synthesizer for the first-launch
 * Setup Wizard ({@link SetupWizardActivity}).
 */
public final class SetupWizardConfig {

	public static final String STYLE_QWERTY = "qwerty";
	public static final String STYLE_12KEY = "12key";
	public static final String STYLE_MINIKEY = "minikey";

	public static final String PREF_SETUP_COMPLETED = "setup_wizard_completed";
	public static final String PREF_SETUP_COMPLETED_INSTALL_TIME = "setup_wizard_completed_install_time";
	public static final String PREF_KBD_KANA = "setup_kbd_kana";
	public static final String PREF_KBD_ALPHA = "setup_kbd_alpha";
	public static final String PREF_KBD_NUM = "setup_kbd_num";
	public static final String PREF_CAND_LINES_ALPHA = "setup_cand_lines_alpha";
	public static final String PREF_MINIMIZE_ONHARDKEY = "minimize_onhardkey";
	public static final String PREF_CHANGE_ONHARDKEY_USER_CONFIGURED = "change_onhardkey_user_configured";

	public String kanaStyle = STYLE_MINIKEY;
	public int kanaCandLines = 5;
	public boolean kanaCustomHardKey = true;
	public String kanaInputMode = HyperWnn.INPUTMODE_NORMAL;

	public String alphaStyle = STYLE_MINIKEY;
	public int alphaCandLines = 5;
	public boolean alphaCustomHardKey = true;

	public String numStyle = STYLE_MINIKEY;
	public boolean numCustomHardKey = true;

	// Step 6 individual custom hard-key settings (all ON by default, 500ms threshold)
	public boolean backShortDel = true;
	public boolean backLongBack = true;
	public boolean menuShortMode = true;
	public boolean menuLongModeMenu = true;
	public boolean zeroLongSpace = true;
	public boolean callShortReverse = true;
	public boolean callLongShift = true;
	public boolean callLongShiftLatch = true;
	public int longPressTimeoutMs = CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS;

	public static int defaultCandLinesForStyle(final String style) {
		return STYLE_MINIKEY.equals(style) ? 5 : 1;
	}

	public static int maxCandLinesForStyle(final String style) {
		return STYLE_MINIKEY.equals(style) ? 5 : TextCandidatesViewManager.SOFT_CANDIDATE_MAX_LINES;
	}

	public static boolean isMiniKeyStyle(final String style) {
		return STYLE_MINIKEY.equals(style);
	}

	public static boolean isSoftwareKeyboardStyle(final String style) {
		return STYLE_QWERTY.equals(style) || STYLE_12KEY.equals(style);
	}

	public static String normalizeStyle(final String style, final String fallback) {
		if (STYLE_QWERTY.equals(style) || STYLE_12KEY.equals(style) || STYLE_MINIKEY.equals(style)) {
			return style;
		}
		return fallback;
	}

	public static String normalizeInputMode(final String mode) {
		if (HyperWnn.INPUTMODE_NORMAL.equals(mode)
				|| HyperWnn.INPUTMODE_NICO.equals(mode)
				|| HyperWnn.INPUTMODE_NICO2.equals(mode)
				|| HyperWnn.INPUTMODE_BELL.equals(mode)
				|| HyperWnn.INPUTMODE_2TOUCH.equals(mode)) {
			return mode;
		}
		return HyperWnn.INPUTMODE_NORMAL;
	}

	/**
	 * Returns {@code true} if Step 6 (Custom Hard-Key Assignment) should be displayed.
	 * Shown at most once even when 2 or 3 character modes have mini-key + custom hard-key enabled.
	 */
	public boolean shouldShowCustomHardKeyStep() {
		return (STYLE_MINIKEY.equals(kanaStyle) && kanaCustomHardKey)
				|| (STYLE_MINIKEY.equals(alphaStyle) && alphaCustomHardKey)
				|| (STYLE_MINIKEY.equals(numStyle) && numCustomHardKey);
	}

	public boolean hasAnyMiniKey() {
		return STYLE_MINIKEY.equals(kanaStyle)
				|| STYLE_MINIKEY.equals(alphaStyle)
				|| STYLE_MINIKEY.equals(numStyle);
	}

	public boolean hasAnySoft12Key() {
		return STYLE_12KEY.equals(kanaStyle)
				|| STYLE_12KEY.equals(alphaStyle)
				|| STYLE_12KEY.equals(numStyle);
	}

	public boolean hasAnySoftKeyboard() {
		return isSoftwareKeyboardStyle(kanaStyle)
				|| isSoftwareKeyboardStyle(alphaStyle)
				|| isSoftwareKeyboardStyle(numStyle);
	}

	public int getTotalSteps() {
		return shouldShowCustomHardKeyStep() ? 6 : 5;
	}

	public void setKanaStyle(final String style) {
		final String normalized = normalizeStyle(style, STYLE_MINIKEY);
		final boolean classChanged = isMiniKeyStyle(kanaStyle) != isMiniKeyStyle(normalized);
		kanaStyle = normalized;
		if (classChanged) {
			kanaCandLines = defaultCandLinesForStyle(normalized);
		} else {
			kanaCandLines = clampLines(kanaCandLines, normalized);
		}
	}

	public void setAlphaStyle(final String style) {
		final String normalized = normalizeStyle(style, STYLE_MINIKEY);
		final boolean classChanged = isMiniKeyStyle(alphaStyle) != isMiniKeyStyle(normalized);
		alphaStyle = normalized;
		if (classChanged) {
			alphaCandLines = defaultCandLinesForStyle(normalized);
		} else {
			alphaCandLines = clampLines(alphaCandLines, normalized);
		}
	}

	public void setNumStyle(final String style) {
		numStyle = normalizeStyle(style, STYLE_MINIKEY);
	}

	public void setKanaInputMode(final String inputMode) {
		kanaInputMode = normalizeInputMode(inputMode);
	}

	private static int clampLines(final int lines, final String style) {
		final int max = maxCandLinesForStyle(style);
		if (lines < 1) {
			return 1;
		}
		return Math.min(lines, max);
	}

	/**
	 * Loads existing configuration when the user re-opens the Setup Wizard from Settings.
	 */
	public static SetupWizardConfig loadFromPreferences(final SharedPreferences pref) {
		final SetupWizardConfig cfg = new SetupWizardConfig();
		if (pref == null) {
			return cfg;
		}
		final boolean completed = pref.getBoolean(PREF_SETUP_COMPLETED, false);
		if (completed) {
			cfg.kanaStyle = normalizeStyle(pref.getString(PREF_KBD_KANA, STYLE_MINIKEY), STYLE_MINIKEY);
			cfg.alphaStyle = normalizeStyle(pref.getString(PREF_KBD_ALPHA, STYLE_MINIKEY), STYLE_MINIKEY);
			cfg.numStyle = normalizeStyle(pref.getString(PREF_KBD_NUM, STYLE_MINIKEY), STYLE_MINIKEY);
			cfg.kanaInputMode = normalizeInputMode(pref.getString("input_mode", HyperWnn.INPUTMODE_NORMAL));

			final int hardLines = parseIntSafe(pref.getString("nico_candidate_lines", "5"), 5);
			final int softLines = parseIntSafe(pref.getString("soft_nico_candidate_lines", "1"), 1);
			cfg.kanaCandLines = clampLines(isMiniKeyStyle(cfg.kanaStyle) ? hardLines : softLines, cfg.kanaStyle);

			final String alphaOverride = pref.getString(PREF_CAND_LINES_ALPHA, "");
			if (alphaOverride != null && !alphaOverride.isEmpty()) {
				cfg.alphaCandLines = clampLines(parseIntSafe(alphaOverride, defaultCandLinesForStyle(cfg.alphaStyle)), cfg.alphaStyle);
			} else {
				cfg.alphaCandLines = clampLines(isMiniKeyStyle(cfg.alphaStyle) ? hardLines : softLines, cfg.alphaStyle);
			}

			final boolean anyHookOn = pref.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, true)
					|| pref.getBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, true)
					|| pref.getBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, true)
					|| pref.getBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, true)
					|| pref.getBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, true)
					|| pref.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true);
			cfg.kanaCustomHardKey = anyHookOn;
			cfg.alphaCustomHardKey = anyHookOn;
			cfg.numCustomHardKey = anyHookOn;
		} else {
			cfg.kanaStyle = STYLE_MINIKEY;
			cfg.kanaCandLines = 5;
			cfg.kanaCustomHardKey = true;
			cfg.kanaInputMode = HyperWnn.INPUTMODE_NORMAL;
			cfg.alphaStyle = STYLE_MINIKEY;
			cfg.alphaCandLines = 5;
			cfg.alphaCustomHardKey = true;
			cfg.numStyle = STYLE_MINIKEY;
			cfg.numCustomHardKey = true;
		}

		cfg.backShortDel = pref.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, true);
		cfg.backLongBack = pref.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true);
		cfg.menuShortMode = pref.getBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, true);
		cfg.menuLongModeMenu = pref.getBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, true);
		cfg.zeroLongSpace = pref.getBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, true);
		cfg.callShortReverse = pref.getBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, true);
		cfg.callLongShift = pref.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true);
		cfg.callLongShiftLatch = pref.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, true);
		cfg.longPressTimeoutMs = CustomHardKeyHook.clampTimeout(
				pref.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS));
		return cfg;
	}

	/**
	 * Writes the wizard choices and all derived optimal IME settings to SharedPreferences.
	 * Preserves user-configured slide-out / external hardware-keyboard override settings
	 * ({@code change_onhardkey} and {@code *_onhardkey}) so both setups coexist cleanly.
	 */
	public void applyToPreferences(final SharedPreferences pref) {
		if (pref == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		final String[] suffixes = { "", "_portrait", "_landscape" };

		// 1. Per-mode keyboard style selections (used directly by DefaultSoftKeyboardToggle / DefaultSoftKeyboardNico)
		editor.putString(PREF_KBD_KANA, kanaStyle);
		editor.putString(PREF_KBD_ALPHA, alphaStyle);
		editor.putString(PREF_KBD_NUM, numStyle);

		final boolean kana12Key = !STYLE_QWERTY.equals(kanaStyle);
		final boolean alpha12Key = !STYLE_QWERTY.equals(alphaStyle);
		final boolean num12Key = !STYLE_QWERTY.equals(numStyle);
		final boolean anyMiniKey = hasAnyMiniKey();
		final boolean anySoft12Key = hasAnySoft12Key();

		// 2. Determine hardware vs software candidate bar line counts
		final int clampedKanaLines = clampLines(kanaCandLines, kanaStyle);
		final int clampedAlphaLines = clampLines(alphaCandLines, alphaStyle);

		final int hardLines;
		if (isMiniKeyStyle(kanaStyle)) {
			hardLines = clampedKanaLines;
		} else if (isMiniKeyStyle(alphaStyle)) {
			hardLines = clampedAlphaLines;
		} else {
			hardLines = 5;
		}

		final int softLines;
		if (!isMiniKeyStyle(kanaStyle)) {
			softLines = clampedKanaLines;
		} else if (!isMiniKeyStyle(alphaStyle)) {
			softLines = clampedAlphaLines;
		} else {
			softLines = 1;
		}

		// If Kana and Alpha share the same class (both mini-key or both soft) with different line counts,
		// persist the Alpha override so both Step 3 and Step 4 choices take effect accurately.
		if ((isMiniKeyStyle(kanaStyle) == isMiniKeyStyle(alphaStyle)) && (clampedKanaLines != clampedAlphaLines)) {
			editor.putString(PREF_CAND_LINES_ALPHA, String.valueOf(clampedAlphaLines));
		} else {
			editor.putString(PREF_CAND_LINES_ALPHA, "");
		}

		// 3. Optimal mode & layout settings (unified across portrait/landscape)
		// Keep hidden_softkeyboard4="2" (always display configured layout) so mixed setups
		// (e.g., Mini-key for Japanese + Software QWERTY for English) work reliably even on physical keypad devices.
		final String effectiveInputMode = isMiniKeyStyle(kanaStyle)
				? normalizeInputMode(kanaInputMode)
				: HyperWnn.INPUTMODE_NORMAL;
		final String flickMode = HyperWnn.INPUTMODE_2TOUCH.equals(effectiveInputMode)
				? "0"
				: (anySoft12Key ? "2" : "0");
		final boolean userConfiguredHardKey = pref.getBoolean(PREF_CHANGE_ONHARDKEY_USER_CONFIGURED, false);

		for (final String sfx : suffixes) {
			editor.putBoolean("change_kana_12key" + sfx, kana12Key);
			editor.putBoolean("change_alphanum_12key" + sfx, alpha12Key);
			editor.putBoolean("change_num_12key" + sfx, num12Key);

			editor.putBoolean("use_12key_subten" + sfx, anyMiniKey);
			editor.putBoolean("use_qwerty_subten" + sfx, false);
			editor.putString("hidden_softkeyboard4" + sfx, "2");
			editor.putString("subten_12key_mode2" + sfx, "0");

			editor.putString("input_mode" + sfx, effectiveInputMode);
			editor.putString("nicoflick_mode" + sfx, flickMode);
			editor.putBoolean("flick_guide" + sfx, true);
			editor.putBoolean("autoforward_toggle_12key" + sfx, true);

			editor.putBoolean("english_predict_12key" + sfx, true);
			editor.putBoolean("english_predict_qwerty" + sfx, true);
			editor.putBoolean("candidate_leftrightkey" + sfx, true);

			editor.putString("nico_candidate_lines" + sfx, String.valueOf(hardLines));
			editor.putString("soft_nico_candidate_lines" + sfx, String.valueOf(softLines));
		}

		// QWERTY row count: unified standard 5 rows (user can change to 4-row mini in QWERTY settings)
		editor.putString("qwerty_kana_mode3", "0");
		editor.putString("qwerty_kana_mode3_portrait", "0");
		editor.putString("qwerty_kana_mode3_landscape", "0");

		// Unify portrait & landscape settings so edits never silently diverge by orientation
		editor.putBoolean("different_pl", false);

		// Preserve explicit slide-out / external hardware-keyboard override configuration.
		// When the user has not explicitly enabled it, default to false so wizard choices apply directly.
		if (!userConfiguredHardKey) {
			editor.putBoolean("change_onhardkey", false);
		}
		if (!pref.contains(PREF_MINIMIZE_ONHARDKEY)) {
			editor.putBoolean(PREF_MINIMIZE_ONHARDKEY, true);
		}

		editor.putBoolean("opt_enable_learning", true);
		editor.putBoolean("opt_prediction_afterenter", true);
		editor.putBoolean("opt_spell_correction", true);
		editor.putString("opt_prediction_mode2", "0");
		editor.putBoolean("popup_preview", false);

		// 4. Custom hard-key assignments
		if (shouldShowCustomHardKeyStep()) {
			editor.putBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, backShortDel);
			editor.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, backShortDel && backLongBack);
			editor.putBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, menuShortMode);
			editor.putBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, menuLongModeMenu);
			editor.putBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, zeroLongSpace);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, callShortReverse);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, callLongShift);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, callLongShift && callLongShiftLatch);
			editor.putInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, CustomHardKeyHook.clampTimeout(longPressTimeoutMs));
		} else {
			editor.putBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, false);
			editor.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false);
			editor.putBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, false);
			editor.putBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, false);
			editor.putBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, false);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, false);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, false);
			editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, false);
		}

		editor.putBoolean(PREF_SETUP_COMPLETED, true);
		editor.commit();
	}

	public static long getCurrentFirstInstallTime(final Context context) {
		if (context == null) {
			return 0L;
		}
		try {
			final PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
			return (info != null) ? info.firstInstallTime : 0L;
		} catch (final Exception ignored) {
			return 0L;
		}
	}

	/**
	 * Decides whether the first-launch Setup Wizard should run.
	 * Protects against stale restored preferences after uninstall/reinstall by verifying
	 * the recorded install timestamp and IME enabled state.
	 */
	public static boolean shouldLaunchSetupWizard(
			final SharedPreferences pref,
			final long currentFirstInstallTime,
			final boolean isImeEnabled) {
		if (pref == null) {
			return true;
		}
		if (!pref.getBoolean(PREF_SETUP_COMPLETED, false)) {
			return true;
		}
		final long recordedInstallTime = pref.getLong(PREF_SETUP_COMPLETED_INSTALL_TIME, 0L);
		if (recordedInstallTime > 0L) {
			if (currentFirstInstallTime > 0L && recordedInstallTime != currentFirstInstallTime) {
				return true;
			}
			return false;
		}
		// Legacy preference without install timestamp: if IME is not enabled in OS settings,
		// this is a fresh reinstall whose prefs were restored by backup, so run the wizard.
		return !isImeEnabled;
	}

	public static void markSetupCompleted(final SharedPreferences pref, final long currentFirstInstallTime) {
		if (pref == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		editor.putBoolean(PREF_SETUP_COMPLETED, true);
		if (currentFirstInstallTime > 0L) {
			editor.putLong(PREF_SETUP_COMPLETED_INSTALL_TIME, currentFirstInstallTime);
		}
		editor.commit();
	}

	public static void backfillCompletedInstallTimeIfNeeded(
			final SharedPreferences pref,
			final long currentFirstInstallTime) {
		if (pref == null || currentFirstInstallTime <= 0L) {
			return;
		}
		if (pref.getBoolean(PREF_SETUP_COMPLETED, false)
				&& pref.getLong(PREF_SETUP_COMPLETED_INSTALL_TIME, 0L) <= 0L) {
			pref.edit().putLong(PREF_SETUP_COMPLETED_INSTALL_TIME, currentFirstInstallTime).apply();
		}
	}

	private static int parseIntSafe(final String s, final int fallback) {
		if (s == null || s.isEmpty()) {
			return fallback;
		}
		try {
			return Integer.parseInt(s);
		} catch (final NumberFormatException ignored) {
			return fallback;
		}
	}
}
