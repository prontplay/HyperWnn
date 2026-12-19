package com.hyperwnn.input;

import android.content.Context;
import android.content.Intent;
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
					final Context ctx = getContext();
					if (ctx != null) {
						ctx.startActivity(new Intent(ctx, KeyCodeTest.class));
					}
					return true;
				}
			});
		}
	}
}
