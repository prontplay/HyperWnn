package net.gorry.android.input.nicownng;

import android.os.Bundle;

import androidx.preference.Preference;

/**
 * Advanced & Compatibility settings sub-screen for legacy/low-frequency options.
 */
public class FragmentSettingAdvanced extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_advanced, rootKey);

		final Preference keycodeTest = findPreference("keycode_test");
		if (keycodeTest != null) {
			keycodeTest.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					if (NicoWnnGJAJP.getInstance() != null) {
						NicoWnnGJAJP.getInstance().openKeycodeTest();
					}
					return true;
				}
			});
		}
	}
}
