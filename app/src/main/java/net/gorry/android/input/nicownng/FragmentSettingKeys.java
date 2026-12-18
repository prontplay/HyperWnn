package net.gorry.android.input.nicownng;

import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;

/**
 * Category 2: Key Operations & Hardware Keypad settings screen.
 */
public class FragmentSettingKeys extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_keys, rootKey);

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

		final PreferenceScreen prefScreen = getPreferenceScreen();
		final ActivityNicoWnnGSetting activity = ActivityNicoWnnGSetting.getInstance();
		if (activity != null && activity.getFragment() != null && prefScreen != null) {
			activity.getFragment().onCreatePreferences_Keyboard_12key(prefScreen);
		}
	}
}
