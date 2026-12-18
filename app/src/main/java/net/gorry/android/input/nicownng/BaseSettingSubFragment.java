package net.gorry.android.input.nicownng;

import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import net.gorry.android.input.nicownng.JAJP.ClearLearnDictionaryDialogFragmentJAJP;
import net.gorry.android.input.nicownng.JAJP.ClearLearnDictionaryDialogPreferenceJAJP;

/**
 * Base PreferenceFragmentCompat for modernized settings sub-screens.
 * Handles custom DialogPreferences and persists/reloads IME preferences onPause.
 */
public abstract class BaseSettingSubFragment extends PreferenceFragmentCompat {

	private static final String DIALOG_FRAGMENT_TAG = "net.gorry.android.input.nicownng.SettingSubDialog";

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
		} else if (preference instanceof UserSymbolImportDialog) {
			f = UserSymbolImportDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserSymbolExportDialog) {
			f = UserSymbolExportDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserSymbolInitializeDialog) {
			f = UserSymbolInitializeDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserKeySoundImportDialog) {
			f = UserKeySoundImportDialogFragment.newInstance(preference.getKey());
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
		final ActivityNicoWnnGSetting activity = ActivityNicoWnnGSetting.getInstance();
		if (activity != null && activity.getFragment() != null) {
			activity.getFragment().saveAndReloadPreferences();
		}
	}
}
