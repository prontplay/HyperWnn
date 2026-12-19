package com.hyperwnn.input;

import android.os.Bundle;

/**
 * Category 5: Other & Backup settings screen.
 */
public class FragmentSettingOther extends BaseSettingSubFragment {
	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.pref_ja_other, rootKey);
	}
}
