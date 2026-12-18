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

package net.gorry.android.input.nicownng;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

/**
 * Helper for managing manual Light / Dark / Follow-System theme mode across both
 * Activities (via AppCompatDelegate) and the InputMethodService (via ConfigurationContext).
 */
public final class ThemeHelper {
	public static final String PREF_THEME_MODE = "app_theme_mode";

	public static final String MODE_SYSTEM = "system";
	public static final String MODE_LIGHT = "light";
	public static final String MODE_DARK = "dark";

	private ThemeHelper() {
	}

	/**
	 * Resolves the stored preference into an AppCompatDelegate night mode constant.
	 */
	public static int resolveAppCompatNightMode(final String mode) {
		if (MODE_LIGHT.equals(mode)) {
			return AppCompatDelegate.MODE_NIGHT_NO;
		}
		if (MODE_DARK.equals(mode)) {
			return AppCompatDelegate.MODE_NIGHT_YES;
		}
		return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
	}

	/**
	 * Applies the configured Light / Dark / System mode to AppCompat Activities.
	 */
	public static void applyActivityThemeMode(final Context context) {
		if (context == null) {
			return;
		}
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
		final String mode = pref.getString(PREF_THEME_MODE, MODE_SYSTEM);
		applyActivityThemeMode(mode);
	}

	/**
	 * Applies an explicit theme mode value to AppCompat Activities.
	 */
	public static void applyActivityThemeMode(final String mode) {
		final int nightMode = resolveAppCompatNightMode(mode);
		if (AppCompatDelegate.getDefaultNightMode() != nightMode) {
			AppCompatDelegate.setDefaultNightMode(nightMode);
		}
	}

	/**
	 * Determines whether Dark Mode should be active given the user's manual override
	 * or the current system uiMode configuration.
	 */
	public static boolean isDarkMode(final String mode, final int currentUiMode) {
		if (MODE_DARK.equals(mode)) {
			return true;
		}
		if (MODE_LIGHT.equals(mode)) {
			return false;
		}
		return (currentUiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
	}

	/**
	 * Determines whether Dark Mode is currently active for the given Context + SharedPreferences.
	 */
	public static boolean isDarkMode(final Context context, final SharedPreferences pref) {
		final String mode = (pref != null) ? pref.getString(PREF_THEME_MODE, MODE_SYSTEM) : MODE_SYSTEM;
		final int uiMode = (context != null && context.getResources() != null)
				? context.getResources().getConfiguration().uiMode
				: 0;
		return isDarkMode(mode, uiMode);
	}

	/**
	 * Creates a themed Context for IME views (InputMethodService) so that manual
	 * Light / Dark overrides resolve values/ vs values-night/ resources accurately.
	 */
	public static Context createImeThemedContext(final Context serviceContext, final SharedPreferences pref) {
		if (serviceContext == null) {
			return null;
		}
		final boolean dark = isDarkMode(serviceContext, pref);
		final Configuration baseConfig = serviceContext.getResources().getConfiguration();
		final Configuration overrideConfig = new Configuration(baseConfig);
		overrideConfig.uiMode = (overrideConfig.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
				| (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
		final Context cfgContext = serviceContext.createConfigurationContext(overrideConfig);
		return new ContextThemeWrapper(cfgContext, R.style.Theme_NicoWnnG_DayNight);
	}
}
