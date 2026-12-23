package com.hyperwnn.input;

import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;

import com.hyperwnn.input.JAJP.ClearLearnDictionaryDialogFragmentJAJP;
import com.hyperwnn.input.JAJP.ClearLearnDictionaryDialogPreferenceJAJP;

/**
 * Base modern Material 3 preference fragment for all settings sub-screens.
 * Handles custom DialogPreferences and persists/reloads IME preferences onPause.
 */
public abstract class BaseSettingSubFragment extends BaseModernPreferenceFragment {

	private static final String DIALOG_FRAGMENT_TAG = "com.hyperwnn.input.SettingSubDialog";

	@Override
	public void onDisplayPreferenceDialog(final Preference preference) {
		if (getParentFragmentManager().findFragmentByTag(DIALOG_FRAGMENT_TAG) != null) {
			return;
		}

		DialogFragment f = null;
		if (preference instanceof ConfigBackupDialog) {
			f = ConfigBackupDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof ConfigRestoreDialog) {
			f = ConfigRestoreDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof ClearLearnDictionaryDialogPreferenceJAJP) {
			f = ClearLearnDictionaryDialogFragmentJAJP.newInstance(preference.getKey());
		} else {
			super.onDisplayPreferenceDialog(preference);
			return;
		}

		if (f != null) {
			f.setTargetFragment(this, 0);
			f.show(getParentFragmentManager(), DIALOG_FRAGMENT_TAG);
		}
	}

	@Override
	public void onPause() {
		super.onPause();
		notifySaveAndReload();
	}

	protected void notifySaveAndReload() {
		final ActivityHyperWnnSetting activity = ActivityHyperWnnSetting.getInstance();
		if (activity != null && activity.getFragment() != null) {
			activity.getFragment().saveAndReloadPreferences();
		}
	}
}
