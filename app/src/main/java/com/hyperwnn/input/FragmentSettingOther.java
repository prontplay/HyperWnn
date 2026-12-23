package com.hyperwnn.input;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.preference.Preference;

/**
 * Category 5: Other & Backup settings screen.
 */
public class FragmentSettingOther extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_other, rootKey);
		final Preference wizardPref = findPreference("launch_setup_wizard");
		if (wizardPref != null) {
			wizardPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					final Context ctx = getContext();
					if (ctx != null) {
						final Intent intent = new Intent(ctx, SetupWizardActivity.class);
						intent.putExtra(SetupWizardActivity.EXTRA_OPEN_SETTINGS_ON_FINISH, false);
						ctx.startActivity(intent);
					}
					return true;
				}
			});
		}
	}
}
