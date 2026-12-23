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

import android.content.SharedPreferences;

/**
 * Pure-Java helper for settings dependency rules and unified duplicate-toggle synchronization.
 */
public final class SettingsDependencyHelper {

	public static final String KEY_UNIFIED_SPACE_ZEN = "unified_space_zen";
	public static final String KEY_UNIFIED_ENGLISH_PREDICT = "unified_english_predict";
	public static final String KEY_OPEN_APP_PERMISSIONS = "open_app_permissions";

	private static final String[] ORIENT_SUFFIXES = { "", "_portrait", "_landscape" };

	private SettingsDependencyHelper() {
	}

	/**
	 * Flick sensitivity and flick guide are only active when flick mode is enabled ("1" or "2").
	 */
	public static boolean isFlickDetailEnabled(final String nicoflickMode) {
		return nicoflickMode != null && !"0".equals(nicoflickMode);
	}

	/**
	 * Mini-mode column count is only active when hardware-key mini-mode is enabled.
	 */
	public static boolean isSubtenModeEnabled(final boolean use12KeySubten) {
		return use12KeySubten;
	}

	/**
	 * Returns true for 12-key input modes that use the two-stroke/bell/nico/2-touch options
	 * (no_flip_screen, change_alphamode). Disabled for normal toggle and nico2.
	 */
	public static boolean isTwoTouchOnlyOptionEnabled(final String inputMode) {
		return HyperWnn.INPUTMODE_NICO.equals(inputMode)
				|| HyperWnn.INPUTMODE_BELL.equals(inputMode)
				|| HyperWnn.INPUTMODE_2TOUCH.equals(inputMode);
	}

	public static boolean readUnifiedSpaceZen(final SharedPreferences pref) {
		if (pref == null) {
			return true;
		}
		return pref.getBoolean("kana12_space_zen", pref.getBoolean("qwerty_space_zen", true));
	}

	public static void writeUnifiedSpaceZen(final SharedPreferences pref, final boolean enabled) {
		if (pref == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		for (final String sfx : ORIENT_SUFFIXES) {
			editor.putBoolean("kana12_space_zen" + sfx, enabled);
			editor.putBoolean("qwerty_space_zen" + sfx, enabled);
		}
		editor.apply();
	}

	public static boolean readUnifiedEnglishPredict(final SharedPreferences pref) {
		if (pref == null) {
			return true;
		}
		return pref.getBoolean("english_predict_12key", pref.getBoolean("english_predict_qwerty", true));
	}

	public static void writeUnifiedEnglishPredict(final SharedPreferences pref, final boolean enabled) {
		if (pref == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		for (final String sfx : ORIENT_SUFFIXES) {
			editor.putBoolean("english_predict_12key" + sfx, enabled);
			editor.putBoolean("english_predict_qwerty" + sfx, enabled);
		}
		editor.apply();
	}

	/**
	 * Synchronizes orientation-less and orientation-suffixed values for a boolean preference.
	 */
	public static void writeUnifiedBoolean(final SharedPreferences pref, final String key, final boolean enabled) {
		if (pref == null || key == null) {
			return;
		}
		final SharedPreferences.Editor editor = pref.edit();
		for (final String sfx : ORIENT_SUFFIXES) {
			editor.putBoolean(key + sfx, enabled);
		}
		editor.apply();
	}
}
