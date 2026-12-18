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

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SeekBarPreference;

import net.gorry.mydocument.MyDocumentFileSelector;
import net.gorry.mydocument.MyDocumentTreeSelector;

public class ActivityNicoWnnGSettingPreferenceKeyboard extends PreferenceFragmentCompat {
	public ActivityNicoWnnGSettingPreferenceKeyboard() {
	}

	@Override
	public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
		setPreferencesFromResource(R.xml.nicownng_pref_ja_keyboard, rootKey);

		final SeekBarPreference longPressPref = findPreference(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT);
		if (longPressPref != null) {
			final int initialValue = CustomHardKeyHook.clampTimeout(longPressPref.getValue());
			if (initialValue != longPressPref.getValue()) {
				longPressPref.setValue(initialValue);
			}
			longPressPref.setSummary(getString(R.string.preference_custom_hardkey_longpress_timeout_summary, initialValue));
			longPressPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					if (newValue instanceof Integer) {
						final int clamped = CustomHardKeyHook.clampTimeout((Integer) newValue);
						preference.setSummary(getString(R.string.preference_custom_hardkey_longpress_timeout_summary, clamped));
						if (clamped != (Integer) newValue) {
							longPressPref.setValue(clamped);
							return false;
						}
					}
					return true;
				}
			});
		}
	}

	@Override
	public void onPause() {
		super.onPause();
		final ActivityNicoWnnGSetting activity = ActivityNicoWnnGSetting.getInstance();
		if (activity != null && activity.getFragment() != null) {
			activity.getFragment().saveAndReloadPreferences();
		}
	}
}
