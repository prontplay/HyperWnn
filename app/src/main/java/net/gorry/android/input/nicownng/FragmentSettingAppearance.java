package net.gorry.android.input.nicownng;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;

/**
 * Category 3: Appearance & Theme settings screen (includes manual Light / Dark / System switch).
 */
public class FragmentSettingAppearance extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_appearance, rootKey);

		final ListPreference themePref = findPreference(ThemeHelper.PREF_THEME_MODE);
		if (themePref != null) {
			themePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					if (newValue instanceof String) {
						final String mode = (String) newValue;
						if (getContext() != null) {
							final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(getContext());
							pref.edit().putString(ThemeHelper.PREF_THEME_MODE, mode).commit();
						}
						ThemeHelper.applyActivityThemeMode(mode);
						notifySaveAndReload();
					}
					return true;
				}
			});
		}
	}
}
