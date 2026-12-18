package net.gorry.android.input.nicownng;

import android.os.Bundle;

import androidx.preference.Preference;

/**
 * Category 5: Other & Backup settings screen.
 */
public class FragmentSettingOther extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_other, rootKey);

		final Preference helpPref = findPreference("nicownng_help");
		if (helpPref != null) {
			helpPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					if (NicoWnnGJAJP.getInstance() != null) {
						NicoWnnGJAJP.getInstance().openHelp();
					}
					return true;
				}
			});
		}
	}
}
