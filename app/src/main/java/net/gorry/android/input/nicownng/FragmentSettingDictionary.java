package net.gorry.android.input.nicownng;

import android.os.Bundle;

/**
 * Category 4: Dictionary & Learning settings screen.
 */
public class FragmentSettingDictionary extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_dictionary, rootKey);
	}
}
