package net.gorry.android.input.nicownng;

import android.os.Bundle;

/**
 * Category 1: Input & Conversion settings screen.
 */
public class FragmentSettingInput extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_input, rootKey);
	}
}
