/*
 * Copyright (C) 2008,2009  OMRON SOFTWARE Co., Ltd.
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

import androidx.preference.PreferenceManager;

/**
 * Populates default SharedPreferences values once on first launch so fresh installs
 * start with the complete customized configuration without overwriting user edits
 * on subsequent launches.
 */
public final class DefaultPreferencesInitializer {

	public static final String KEY_DEFAULTS_INITIALIZED = "custom_defaults_initialized_v1";
	public static final String KEY_DEFAULTS_INITIALIZED_V2 = "custom_defaults_initialized_v2";
	public static final String KEY_DEFAULTS_INITIALIZED_V3 = "custom_defaults_initialized_v3";
	public static final String KEY_DEFAULTS_INITIALIZED_V4 = "custom_defaults_initialized_v4";
	public static final String KEY_DEFAULTS_INITIALIZED_V5 = "custom_defaults_initialized_v5";
	public static final String KEY_DEFAULTS_INITIALIZED_V6 = "custom_defaults_initialized_v6";
	public static final String KEY_DEFAULTS_INITIALIZED_V7 = "custom_defaults_initialized_v7";
	public static final String KEY_AUTOFORWARD_TIMEOUT = "autoforward_toggle_12key_timeout";
	public static final String DEFAULT_AUTOFORWARD_TIMEOUT_MS = "1000";
	public static final String DEFAULT_EMOJI_TYPE_UNICODE = "4";

	private DefaultPreferencesInitializer() {
	}

	/**
	 * Initializes default SharedPreferences once per fresh installation.
	 */
	public static void ensureDefaultsInitialized(final Context context) {
		if (context == null) {
			return;
		}
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
		ensureDefaultsInitialized(pref);
	}

	private static void putSoftCandidateBarDefaultsIfMissing(final SharedPreferences pref, final SharedPreferences.Editor editor) {
		final String[] suffixes = { "", "_portrait", "_landscape" };
		for (final String sfx : suffixes) {
			if (!pref.contains("soft_candidateview_height_mode2" + sfx)) {
				editor.putString("soft_candidateview_height_mode2" + sfx, "2");
			}
			if (!pref.contains("soft_candidate_font_size" + sfx)) {
				editor.putString("soft_candidate_font_size" + sfx, "2");
			}
			if (!pref.contains("soft_nico_candidate_lines" + sfx)) {
				editor.putString("soft_nico_candidate_lines" + sfx, "1");
			}
			if (!pref.contains("soft_nico_candidate_vertical" + sfx)) {
				editor.putBoolean("soft_nico_candidate_vertical" + sfx, true);
			}
			if (!pref.contains("soft_shrink_candidate_lines" + sfx)) {
				editor.putBoolean("soft_shrink_candidate_lines" + sfx, false);
			}
			if (!pref.contains("soft_show_candidate_fulllist_button" + sfx)) {
				editor.putBoolean("soft_show_candidate_fulllist_button" + sfx, true);
			}
		}
	}

	/**
	 * Package-visible overload for unit testing.
	 */
	static boolean ensureDefaultsInitialized(final SharedPreferences pref) {
		if (pref == null) {
			return false;
		}
		if (pref.getBoolean(KEY_DEFAULTS_INITIALIZED, false)) {
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V2, false)) {
				final SharedPreferences.Editor mig = pref.edit();
				if (!pref.contains(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU)) {
					mig.putBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, true);
				}
				if (!pref.contains(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE)) {
					mig.putBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, true);
				}
				if (!pref.contains(CustomHardKeyHook.PREF_CALL_LONG_SHIFT)) {
					mig.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true);
				}
				mig.putBoolean(KEY_DEFAULTS_INITIALIZED_V2, true);
				mig.commit();
			}
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V3, false)) {
				final SharedPreferences.Editor mig3 = pref.edit();
				mig3.putString("emoji_type", DEFAULT_EMOJI_TYPE_UNICODE);
				mig3.putString("emoji_type_landscape", DEFAULT_EMOJI_TYPE_UNICODE);
				mig3.putString("emoji_type_portrait", DEFAULT_EMOJI_TYPE_UNICODE);
				mig3.putBoolean(KEY_DEFAULTS_INITIALIZED_V3, true);
				mig3.commit();
			}
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V4, false)) {
				final SharedPreferences.Editor mig4 = pref.edit();
				if (!pref.contains(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH)) {
					mig4.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, true);
				}
				mig4.putBoolean(KEY_DEFAULTS_INITIALIZED_V4, true);
				mig4.commit();
			}
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V5, false)) {
				final SharedPreferences.Editor mig5 = pref.edit();
				putSoftCandidateBarDefaultsIfMissing(pref, mig5);
				mig5.putBoolean(KEY_DEFAULTS_INITIALIZED_V5, true);
				mig5.commit();
			}
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V6, false)) {
				final SharedPreferences.Editor mig6 = pref.edit();
				mig6.putBoolean("different_pl", false);
				mig6.putString("hidden_softkeyboard4", "2");
				mig6.putString("hidden_softkeyboard4_portrait", "2");
				mig6.putString("hidden_softkeyboard4_landscape", "2");
				if (!pref.contains(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY)) {
					mig6.putBoolean(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY, true);
				}
				if (!pref.getBoolean(SetupWizardConfig.PREF_CHANGE_ONHARDKEY_USER_CONFIGURED, false)) {
					mig6.putBoolean("change_onhardkey", false);
				}
				mig6.putBoolean(KEY_DEFAULTS_INITIALIZED_V6, true);
				mig6.commit();
			}
			if (!pref.getBoolean(KEY_DEFAULTS_INITIALIZED_V7, false)) {
				final SharedPreferences.Editor mig7 = pref.edit();
				if (!pref.contains(CustomHardKeyHook.PREF_BACK_LONG_BACK)) {
					mig7.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true);
				}
				mig7.putBoolean(KEY_DEFAULTS_INITIALIZED_V7, true);
				mig7.commit();
			}
			return false;
		}

		final SharedPreferences.Editor editor = pref.edit();

		// --- Complete default preference map (unified portrait & landscape) ---
		editor.putBoolean("auto_caps", false);
		editor.putBoolean("auto_caps_landscape", false);
		editor.putBoolean("auto_caps_portrait", false);
		editor.putBoolean("autoforward_toggle_12key", true);
		editor.putBoolean("autoforward_toggle_12key_landscape", true);
		editor.putBoolean("autoforward_toggle_12key_portrait", true);
		editor.putBoolean("can_flick_arrow_key", true);
		editor.putBoolean("can_flick_arrow_key_landscape", true);
		editor.putBoolean("can_flick_arrow_key_portrait", true);
		editor.putBoolean("can_flick_mode_key", true);
		editor.putBoolean("can_flick_mode_key_landscape", true);
		editor.putBoolean("can_flick_mode_key_portrait", true);
		editor.putString("candidate_font_size", "2");
		editor.putString("candidate_font_size_landscape", "2");
		editor.putString("candidate_font_size_portrait", "2");
		editor.putBoolean("candidate_leftrightkey", true);
		editor.putBoolean("candidate_leftrightkey_landscape", true);
		editor.putBoolean("candidate_leftrightkey_portrait", true);
		editor.putString("candidateview_height_mode2", "2");
		editor.putString("candidateview_height_mode2_landscape", "2");
		editor.putString("candidateview_height_mode2_portrait", "2");
		editor.putBoolean("change_alphamode", false);
		editor.putBoolean("change_alphamode_landscape", false);
		editor.putBoolean("change_alphamode_portrait", false);
		editor.putBoolean("change_alphanum_12key", true);
		editor.putBoolean("change_alphanum_12key_landscape", true);
		editor.putBoolean("change_alphanum_12key_onhardkey", false);
		editor.putBoolean("change_alphanum_12key_onhardkey_landscape", false);
		editor.putBoolean("change_alphanum_12key_onhardkey_portrait", false);
		editor.putBoolean("change_alphanum_12key_portrait", true);
		editor.putBoolean("change_kana_12key", true);
		editor.putBoolean("change_kana_12key_landscape", true);
		editor.putBoolean("change_kana_12key_onhardkey", false);
		editor.putBoolean("change_kana_12key_onhardkey_landscape", false);
		editor.putBoolean("change_kana_12key_onhardkey_portrait", false);
		editor.putBoolean("change_kana_12key_portrait", true);
		editor.putBoolean("change_noalpha_qwerty", false);
		editor.putBoolean("change_noalpha_qwerty_landscape", false);
		editor.putBoolean("change_noalpha_qwerty_onhardkey", false);
		editor.putBoolean("change_noalpha_qwerty_onhardkey_landscape", false);
		editor.putBoolean("change_noalpha_qwerty_onhardkey_portrait", false);
		editor.putBoolean("change_noalpha_qwerty_portrait", false);
		editor.putBoolean("change_nonumber_qwerty", false);
		editor.putBoolean("change_nonumber_qwerty_landscape", false);
		editor.putBoolean("change_nonumber_qwerty_onhardkey", false);
		editor.putBoolean("change_nonumber_qwerty_onhardkey_landscape", false);
		editor.putBoolean("change_nonumber_qwerty_onhardkey_portrait", false);
		editor.putBoolean("change_nonumber_qwerty_portrait", false);
		editor.putBoolean("change_num_12key", true);
		editor.putBoolean("change_num_12key_landscape", true);
		editor.putBoolean("change_num_12key_onhardkey", false);
		editor.putBoolean("change_num_12key_onhardkey_landscape", false);
		editor.putBoolean("change_num_12key_onhardkey_portrait", false);
		editor.putBoolean("change_num_12key_portrait", true);
		editor.putBoolean("change_onhardkey", false);
		editor.putBoolean(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY, true);
		editor.putString("convert_keymap_type", "0");
		editor.putString("convert_keymap_type_landscape", "0");
		editor.putString("convert_keymap_type_portrait", "0");
		editor.putString("cutpasteaction_byime", "1");
		editor.putString("cutpasteaction_byime_landscape", "1");
		editor.putString("cutpasteaction_byime_portrait", "1");
		editor.putBoolean("different_pl", false);
		editor.putString("emoji_type", DEFAULT_EMOJI_TYPE_UNICODE);
		editor.putString("emoji_type_landscape", DEFAULT_EMOJI_TYPE_UNICODE);
		editor.putString("emoji_type_portrait", DEFAULT_EMOJI_TYPE_UNICODE);
		editor.putBoolean("english_predict_12key", true);
		editor.putBoolean("english_predict_12key_landscape", true);
		editor.putBoolean("english_predict_12key_portrait", true);
		editor.putBoolean("english_predict_qwerty", true);
		editor.putBoolean("english_predict_qwerty_landscape", true);
		editor.putBoolean("english_predict_qwerty_portrait", true);
		editor.putBoolean("flick_guide", true);
		editor.putBoolean("flick_guide_landscape", true);
		editor.putBoolean("flick_guide_portrait", true);
		editor.putString("flick_sensitivity_mode", "4");
		editor.putString("flick_sensitivity_mode_landscape", "4");
		editor.putString("flick_sensitivity_mode_portrait", "4");
		editor.putString("hidden_softkeyboard4", "2");
		editor.putString("hidden_softkeyboard4_landscape", "2");
		editor.putString("hidden_softkeyboard4_portrait", "2");
		editor.putString("input_mode", "input_normal");
		editor.putString("input_mode_landscape", "input_normal");
		editor.putString("input_mode_next", "0");
		editor.putString("input_mode_next_landscape", "0");
		editor.putString("input_mode_next_onhardkey", "0");
		editor.putString("input_mode_next_onhardkey_landscape", "0");
		editor.putString("input_mode_next_onhardkey_portrait", "0");
		editor.putString("input_mode_next_portrait", "0");
		editor.putString("input_mode_portrait", "input_normal");
		editor.putString("input_mode_start", "0");
		editor.putString("input_mode_start_landscape", "0");
		editor.putString("input_mode_start_onhardkey", "0");
		editor.putString("input_mode_start_onhardkey_landscape", "0");
		editor.putString("input_mode_start_onhardkey_portrait", "0");
		editor.putString("input_mode_start_portrait", "0");
		editor.putBoolean("is_skip_space", false);
		editor.putBoolean("is_skip_space_landscape", false);
		editor.putBoolean("is_skip_space_portrait", false);
		editor.putBoolean("kana12_space_zen", true);
		editor.putBoolean("kana12_space_zen_landscape", true);
		editor.putBoolean("kana12_space_zen_portrait", true);
		editor.putBoolean("key_sound", false);
		editor.putString("key_sound_vol", "1");
		editor.putBoolean("key_vibration", false);
		editor.putString("keyboard_skin", "keyboard_android_default");
		editor.putString("mainview_height_mode2", "2");
		editor.putString("mainview_height_mode2_landscape", "2");
		editor.putString("mainview_height_mode2_portrait", "2");
		editor.putBoolean("new_preference_20110417a", true);
		editor.putBoolean("new_preference_20120209a", true);
		editor.putBoolean("new_preference_20120813a", true);
		editor.putBoolean("new_preference_20121021a", true);
		editor.putBoolean("new_preference_20121107a", true);
		editor.putString("nico_candidate_lines", "1");
		editor.putString("nico_candidate_lines_landscape", "1");
		editor.putString("nico_candidate_lines_portrait", "1");
		editor.putBoolean("nico_candidate_vertical", true);
		editor.putBoolean("nico_candidate_vertical_landscape", true);
		editor.putBoolean("nico_candidate_vertical_portrait", true);
		editor.putString("nicoflick_mode", "0");
		editor.putString("nicoflick_mode_landscape", "0");
		editor.putString("nicoflick_mode_portrait", "0");
		editor.putBoolean("no_flip_screen", false);
		editor.putBoolean("no_flip_screen_landscape", false);
		editor.putBoolean("no_flip_screen_portrait", false);
		editor.putBoolean("nospace_candidate2", false);
		editor.putBoolean("nospace_candidate2_landscape", false);
		editor.putBoolean("nospace_candidate2_portrait", false);
		editor.putBoolean("opt_enable_learning", true);
		editor.putBoolean("opt_prediction_afterenter", true);
		editor.putString("opt_prediction_mode2", "0");
		editor.putBoolean("opt_spell_correction", true);
		editor.putBoolean("popup_preview", false);
		editor.putString("qwerty_kana_mode3", "0");
		editor.putString("qwerty_kana_mode3_landscape", "0");
		editor.putString("qwerty_kana_mode3_portrait", "0");
		editor.putBoolean("qwerty_matrix_mode", false);
		editor.putBoolean("qwerty_matrix_mode_landscape", false);
		editor.putBoolean("qwerty_matrix_mode_portrait", false);
		editor.putBoolean("qwerty_space_zen", true);
		editor.putBoolean("qwerty_space_zen_landscape", true);
		editor.putBoolean("qwerty_space_zen_portrait", true);
		editor.putBoolean("qwerty_swap_minienter", false);
		editor.putBoolean("qwerty_swap_minienter_landscape", false);
		editor.putBoolean("qwerty_swap_minienter_portrait", false);
		editor.putBoolean("qwerty_swap_shift_alt", true);
		editor.putBoolean("qwerty_swap_shift_alt_landscape", true);
		editor.putBoolean("qwerty_swap_shift_alt_portrait", true);
		editor.putString("shiftkey_style", "0");
		editor.putString("shiftkey_style_landscape", "0");
		editor.putString("shiftkey_style_portrait", "0");
		editor.putBoolean("show_candidate_fulllist_button", true);
		editor.putBoolean("show_candidate_fulllist_button_landscape", true);
		editor.putBoolean("show_candidate_fulllist_button_portrait", true);
		editor.putBoolean("shrink_candidate_lines", false);
		editor.putBoolean("shrink_candidate_lines_landscape", false);
		editor.putBoolean("shrink_candidate_lines_portrait", false);
		editor.putBoolean("space_below_keyboard", false);
		editor.putBoolean("space_below_keyboard_landscape", false);
		editor.putBoolean("space_below_keyboard_portrait", false);
		editor.putString("subten_12key_mode2", "0");
		editor.putString("subten_12key_mode2_landscape", "0");
		editor.putString("subten_12key_mode2_portrait", "0");
		editor.putString("subten_qwerty_mode", "0");
		editor.putString("subten_qwerty_mode_landscape", "0");
		editor.putString("subten_qwerty_mode_portrait", "0");
		editor.putBoolean("symbol_addsymbolemoji_12key", true);
		editor.putBoolean("symbol_addsymbolemoji_12key_landscape", true);
		editor.putBoolean("symbol_addsymbolemoji_12key_portrait", true);
		editor.putBoolean("symbol_addsymbolemoji_qwerty", true);
		editor.putBoolean("symbol_addsymbolemoji_qwerty_landscape", true);
		editor.putBoolean("symbol_addsymbolemoji_qwerty_portrait", true);
		editor.putBoolean("tsu_du_ltu", false);
		editor.putBoolean("tsu_du_ltu_landscape", false);
		editor.putBoolean("tsu_du_ltu_portrait", false);
		editor.putBoolean("use_12key_shift", true);
		editor.putBoolean("use_12key_shift_landscape", true);
		editor.putBoolean("use_12key_shift_portrait", true);
		editor.putBoolean("use_12key_subten", true);
		editor.putBoolean("use_12key_subten_landscape", true);
		editor.putBoolean("use_12key_subten_portrait", true);
		editor.putBoolean("use_email_kana", true);
		editor.putBoolean("use_email_kana_landscape", true);
		editor.putBoolean("use_email_kana_portrait", true);
		editor.putBoolean("use_qwerty_subten", false);
		editor.putBoolean("use_qwerty_subten_landscape", false);
		editor.putBoolean("use_qwerty_subten_portrait", false);
		editor.putBoolean("use_zenkaku_to_moji", true);
		editor.putBoolean("use_zenkaku_to_moji_landscape", true);
		editor.putBoolean("use_zenkaku_to_moji_portrait", true);

		// --- New auto-cursor timeout defaults (1000ms) ---
		editor.putString(KEY_AUTOFORWARD_TIMEOUT, DEFAULT_AUTOFORWARD_TIMEOUT_MS);
		editor.putString(KEY_AUTOFORWARD_TIMEOUT + "_landscape", DEFAULT_AUTOFORWARD_TIMEOUT_MS);
		editor.putString(KEY_AUTOFORWARD_TIMEOUT + "_portrait", DEFAULT_AUTOFORWARD_TIMEOUT_MS);

		// --- New custom hard-key hook defaults (all ON, 500ms long press) ---
		editor.putBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, true);
		editor.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true);
		editor.putBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, true);
		editor.putBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, true);
		editor.putBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, true);
		editor.putBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, true);
		editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true);
		editor.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, true);
		editor.putInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS);

		// --- Software keyboard candidate bar defaults (max 2 lines, default 1 line) ---
		putSoftCandidateBarDefaultsIfMissing(pref, editor);

		// --- Theme mode default (follow system; supports manual light / dark) ---
		editor.putString(ThemeHelper.PREF_THEME_MODE, ThemeHelper.MODE_SYSTEM);

		// Prevent auto-launching the legacy HTML help page on first IME startup
		editor.putBoolean("open_help_first", true);

		// Mark initialization done so user changes are preserved on subsequent launches
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V2, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V3, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V4, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V5, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V6, true);
		editor.putBoolean(KEY_DEFAULTS_INITIALIZED_V7, true);
		editor.commit();
		return true;
	}
}
