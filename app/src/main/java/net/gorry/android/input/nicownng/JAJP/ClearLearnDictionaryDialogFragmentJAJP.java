package net.gorry.android.input.nicownng.JAJP;

import android.os.Bundle;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

/**
 * DialogFragment companion for {@link ClearLearnDictionaryDialogPreferenceJAJP}.
 */
public class ClearLearnDictionaryDialogFragmentJAJP extends PreferenceDialogFragmentCompat {

	public static ClearLearnDictionaryDialogFragmentJAJP newInstance(final String key) {
		final ClearLearnDictionaryDialogFragmentJAJP fragment = new ClearLearnDictionaryDialogFragmentJAJP();
		final Bundle b = new Bundle(1);
		b.putString(ARG_KEY, key);
		fragment.setArguments(b);
		return fragment;
	}

	@Override
	public void onDialogClosed(final boolean positiveResult) {
		final DialogPreference preference = getPreference();
		if (preference instanceof ClearLearnDictionaryDialogPreferenceJAJP) {
			((ClearLearnDictionaryDialogPreferenceJAJP) preference).onDialogClosed(positiveResult);
		}
	}
}
