/*
 * Copyright (C) 2008,2009  OMRON SOFTWARE Co., Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.hyperwnn.input;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;

import java.util.List;

/**
 * Root (Layer 1) modernized Material 3 settings screen for HyperWnn.
 */
public class FragmentHyperWnnSetting extends BaseModernPreferenceFragment {

	private static final String DIALOG_FRAGMENT_TAG = "com.hyperwnn.input.FragmentHyperWnnSetting";

	private Context me;
	SharedPreferences mPref;

	private StatusCardPreference mSelectInputMethodCard = null;
	private Preference mLaunchSetupWizard = null;
	private ListPreference mThemeModePref = null;
	private boolean mIsLandscape;

	public static FragmentHyperWnnSetting newInstance(final String key) {
		final FragmentHyperWnnSetting fragment = new FragmentHyperWnnSetting();
		final Bundle b = new Bundle(1);
		b.putString(ARG_PREFERENCE_ROOT, key);
		fragment.setArguments(b);
		return fragment;
	}

	public FragmentHyperWnnSetting() {
	}

	@Override
	public void onAttach(final Context context) {
		super.onAttach(context);
		me = context;
	}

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
	public void onCreatePreferences(@Nullable final Bundle savedInstanceState, @Nullable final String rootKey) {
		DefaultPreferencesInitializer.ensureDefaultsInitialized(me);

		if (HyperWnnEN.getInstance() == null) {
			new HyperWnnEN(me);
		}
		if (HyperWnnJAJP.getInstance() == null) {
			new HyperWnnJAJP(me);
		}
		HyperWnnJAJP.getInstance().initializeEasySetting();
		HyperWnnJAJP.getInstance().convertOldPreferces();

		final int orientation = getResources().getConfiguration().orientation;
		mIsLandscape = (orientation == Configuration.ORIENTATION_LANDSCAPE);

		mPref = PreferenceManager.getDefaultSharedPreferences(me);
		copyInPreferences(mIsLandscape, mPref);

		setPreferencesFromResource(R.xml.hyperwnn_pref_ja, rootKey);

		// 1. Emphasized status card for IME enable / select
		mSelectInputMethodCard = findPreference("select_input_method");
		if (mSelectInputMethodCard != null) {
			mSelectInputMethodCard.setEnabled(true);
			mSelectInputMethodCard.setOnPreferenceClickListener(onPreferenceClickListener);
			updateSelectInputMethodPreference();
		}

		// 2. Setup Wizard launcher
		mLaunchSetupWizard = findPreference("launch_setup_wizard");
		if (mLaunchSetupWizard != null) {
			mLaunchSetupWizard.setOnPreferenceClickListener(onPreferenceClickListener);
		}

		// 3. Manual Light / Dark / System theme mode switch (immediate effect)
		mThemeModePref = findPreference(ThemeHelper.PREF_THEME_MODE);
		if (mThemeModePref != null) {
			mThemeModePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					if (newValue instanceof String) {
						final String mode = (String) newValue;
						if (me != null) {
							PreferenceManager.getDefaultSharedPreferences(me)
									.edit().putString(ThemeHelper.PREF_THEME_MODE, mode).commit();
						}
						ThemeHelper.applyActivityThemeMode(mode);
						saveAndReloadPreferences();
					}
					return true;
				}
			});
		}
	}

	@Override
	public void onResume() {
		super.onResume();
		updateSelectInputMethodPreference();
	}

	public static boolean isThisImeEnabled(final Context context) {
		if (context == null) {
			return false;
		}
		final InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
		if (imm == null) {
			return false;
		}
		final String pkg = context.getPackageName();
		final List<InputMethodInfo> list = imm.getEnabledInputMethodList();
		if (list != null) {
			for (int i = 0; i < list.size(); i++) {
				if (pkg.equals(list.get(i).getPackageName())) {
					return true;
				}
			}
		}
		return false;
	}

	public static boolean isThisImeSelected(final Context context) {
		if (context == null) {
			return false;
		}
		try {
			final String current = Settings.Secure.getString(
					context.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
			return current != null && current.startsWith(context.getPackageName() + "/");
		} catch (final Exception ignored) {
			return false;
		}
	}

	public void updateSelectInputMethodPreference() {
		if (mSelectInputMethodCard == null || me == null || !isAdded()) {
			return;
		}
		if (!isThisImeEnabled(me)) {
			mSelectInputMethodCard.setTitle(R.string.preference_enable_input_method_title);
			mSelectInputMethodCard.setSummary(R.string.preference_enable_input_method_summary);
			mSelectInputMethodCard.setStatusState(
					StatusCardPreference.STATE_DISABLED,
					getString(R.string.status_badge_disabled));
		} else if (isThisImeSelected(me)) {
			mSelectInputMethodCard.setTitle(R.string.preference_select_input_method_title);
			mSelectInputMethodCard.setSummary(R.string.preference_select_input_method_summary_selected);
			mSelectInputMethodCard.setStatusState(
					StatusCardPreference.STATE_SELECTED,
					getString(R.string.status_badge_selected));
		} else {
			mSelectInputMethodCard.setTitle(R.string.preference_select_input_method_title);
			mSelectInputMethodCard.setSummary(R.string.preference_select_input_method_summary_enabled);
			mSelectInputMethodCard.setStatusState(
					StatusCardPreference.STATE_ENABLED_UNSELECTED,
					getString(R.string.status_badge_enabled));
		}
	}

	public Preference.OnPreferenceClickListener onPreferenceClickListener = new Preference.OnPreferenceClickListener() {
		@Override
		public boolean onPreferenceClick(final Preference p) {
			if (p == mSelectInputMethodCard) {
				if (me != null) {
					if (!isThisImeEnabled(me)) {
						try {
							final Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
							startActivity(intent);
							Toast.makeText(me, R.string.toast_enable_input_method_guide, Toast.LENGTH_LONG).show();
						} catch (final Exception e) {
							try {
								startActivity(new Intent(Settings.ACTION_SETTINGS));
							} catch (final Exception ignored) {
								// Ignore
							}
						}
					} else {
						final InputMethodManager imm = (InputMethodManager) me.getSystemService(Context.INPUT_METHOD_SERVICE);
						if (imm != null) {
							imm.showInputMethodPicker();
						}
					}
				}
			} else if (p == mLaunchSetupWizard) {
				if (me != null) {
					final Intent intent = new Intent(me, SetupWizardActivity.class);
					intent.putExtra(SetupWizardActivity.EXTRA_OPEN_SETTINGS_ON_FINISH, false);
					startActivity(intent);
				}
			}
			return true;
		}
	};

	@Override
	public void onPause() {
		super.onPause();
		saveAndReloadPreferences();
	}

	public void saveAndReloadPreferences() {
		if (mPref == null) {
			if (me == null) {
				return;
			}
			mPref = PreferenceManager.getDefaultSharedPreferences(me);
		}
		copyOutPreferences(true, mPref);
		copyOutPreferences(false, mPref);

		final SharedPreferences.Editor editor = mPref.edit();
		editor.putBoolean("different_pl", false);
		editor.putBoolean("request_reboot", false);
		editor.commit();

		if (HyperWnnJAJP.getInstance() == null && me != null) {
			new HyperWnnJAJP(me);
		}
		if (HyperWnnJAJP.getInstance() != null) {
			HyperWnnJAJP.getInstance().reloadFlags();
		}
	}

	public void copyInPreferences(final boolean sw, final SharedPreferences pref) {
		final SharedPreferences.Editor editor = pref.edit();

		copyInPreferenceBoolean(sw, pref, editor, "auto_caps");
		copyInPreferenceBoolean(sw, pref, editor, "autoforward_toggle_12key");
		copyInPreferenceString(sw, pref, editor, DefaultPreferencesInitializer.KEY_AUTOFORWARD_TIMEOUT);
		copyInPreferenceBoolean(sw, pref, editor, "can_flick_arrow_key");
		copyInPreferenceBoolean(sw, pref, editor, "can_flick_mode_key");
		copyInPreferenceString(sw, pref, editor, "candidate_font_size");
		copyInPreferenceBoolean(sw, pref, editor, "candidate_leftrightkey");
		copyInPreferenceString(sw, pref, editor, "candidateview_height_mode2");
		copyInPreferenceBoolean(sw, pref, editor, "change_alphamode");
		copyInPreferenceBoolean(sw, pref, editor, "change_alphanum_12key");
		copyInPreferenceBoolean(sw, pref, editor, "change_alphanum_12key_onhardkey");
		copyInPreferenceBoolean(sw, pref, editor, "change_kana_12key");
		copyInPreferenceBoolean(sw, pref, editor, "change_kana_12key_onhardkey");
		copyInPreferenceBoolean(sw, pref, editor, "change_noalpha_qwerty");
		copyInPreferenceBoolean(sw, pref, editor, "change_noalpha_qwerty_onhardkey");
		copyInPreferenceBoolean(sw, pref, editor, "change_nonumber_qwerty");
		copyInPreferenceBoolean(sw, pref, editor, "change_nonumber_qwerty_onhardkey");
		copyInPreferenceBoolean(sw, pref, editor, "change_num_12key");
		copyInPreferenceBoolean(sw, pref, editor, "change_num_12key_onhardkey");
		copyInPreferenceString(sw, pref, editor, "convert_keymap_type");
		copyInPreferenceString(sw, pref, editor, "cutpasteaction_byime");
		copyInPreferenceBoolean(sw, pref, editor, "english_predict_12key");
		copyInPreferenceBoolean(sw, pref, editor, "english_predict_qwerty");
		copyInPreferenceBoolean(sw, pref, editor, "flick_guide");
		copyInPreferenceString(sw, pref, editor, "flick_sensitivity_mode");
		copyInPreferenceString(sw, pref, editor, "hidden_softkeyboard4");
		copyInPreferenceString(sw, pref, editor, "input_mode");
		copyInPreferenceString(sw, pref, editor, "input_mode_next");
		copyInPreferenceString(sw, pref, editor, "input_mode_next_onhardkey");
		copyInPreferenceString(sw, pref, editor, "input_mode_start");
		copyInPreferenceString(sw, pref, editor, "input_mode_start_onhardkey");
		copyInPreferenceBoolean(sw, pref, editor, "is_skip_space");
		copyInPreferenceBoolean(sw, pref, editor, "kana12_space_zen");
		copyInPreferenceString(sw, pref, editor, "mainview_height_mode2");
		copyInPreferenceString(sw, pref, editor, "nico_candidate_lines");
		copyInPreferenceBoolean(sw, pref, editor, "nico_candidate_vertical");
		copyInPreferenceString(sw, pref, editor, "nicoflick_mode");
		copyInPreferenceBoolean(sw, pref, editor, "nospace_candidate2");
		copyInPreferenceBoolean(sw, pref, editor, "no_flip_screen");
		copyInPreferenceString(sw, pref, editor, "qwerty_kana_mode3");
		copyInPreferenceBoolean(sw, pref, editor, "qwerty_matrix_mode");
		copyInPreferenceBoolean(sw, pref, editor, "qwerty_space_zen");
		copyInPreferenceBoolean(sw, pref, editor, "qwerty_swap_minienter");
		copyInPreferenceBoolean(sw, pref, editor, "qwerty_swap_shift_alt");
		copyInPreferenceString(sw, pref, editor, "shiftkey_style");
		copyInPreferenceBoolean(sw, pref, editor, "show_candidate_fulllist_button");
		copyInPreferenceBoolean(sw, pref, editor, "shrink_candidate_lines");
		copyInPreferenceString(sw, pref, editor, "soft_candidate_font_size");
		copyInPreferenceString(sw, pref, editor, "soft_candidateview_height_mode2");
		copyInPreferenceString(sw, pref, editor, "soft_nico_candidate_lines");
		copyInPreferenceBoolean(sw, pref, editor, "soft_nico_candidate_vertical");
		copyInPreferenceBoolean(sw, pref, editor, "soft_show_candidate_fulllist_button");
		copyInPreferenceBoolean(sw, pref, editor, "soft_shrink_candidate_lines");
		copyInPreferenceBoolean(sw, pref, editor, "space_below_keyboard");
		copyInPreferenceString(sw, pref, editor, "subten_12key_mode2");
		copyInPreferenceString(sw, pref, editor, "subten_qwerty_mode");
		copyInPreferenceBoolean(sw, pref, editor, "symbol_addsymbolemoji_12key");
		copyInPreferenceBoolean(sw, pref, editor, "symbol_addsymbolemoji_qwerty");
		copyInPreferenceBoolean(sw, pref, editor, "tsu_du_ltu");
		copyInPreferenceBoolean(sw, pref, editor, "use_12key_shift");
		copyInPreferenceBoolean(sw, pref, editor, "use_12key_subten");
		copyInPreferenceBoolean(sw, pref, editor, "use_email_kana");
		copyInPreferenceBoolean(sw, pref, editor, "use_qwerty_subten");
		copyInPreferenceBoolean(sw, pref, editor, "use_zenkaku_to_moji");

		editor.commit();
	}

	public void copyOutPreferences(final boolean sw, final SharedPreferences pref) {
		final SharedPreferences.Editor editor = pref.edit();

		copyOutPreferenceBoolean(sw, pref, editor, "auto_caps");
		copyOutPreferenceBoolean(sw, pref, editor, "autoforward_toggle_12key");
		copyOutPreferenceString(sw, pref, editor, DefaultPreferencesInitializer.KEY_AUTOFORWARD_TIMEOUT);
		copyOutPreferenceBoolean(sw, pref, editor, "can_flick_arrow_key");
		copyOutPreferenceBoolean(sw, pref, editor, "can_flick_mode_key");
		copyOutPreferenceString(sw, pref, editor, "candidate_font_size");
		copyOutPreferenceBoolean(sw, pref, editor, "candidate_leftrightkey");
		copyOutPreferenceString(sw, pref, editor, "candidateview_height_mode2");
		copyOutPreferenceBoolean(sw, pref, editor, "change_alphamode");
		copyOutPreferenceBoolean(sw, pref, editor, "change_alphanum_12key");
		copyOutPreferenceBoolean(sw, pref, editor, "change_alphanum_12key_onhardkey");
		copyOutPreferenceBoolean(sw, pref, editor, "change_kana_12key");
		copyOutPreferenceBoolean(sw, pref, editor, "change_kana_12key_onhardkey");
		copyOutPreferenceBoolean(sw, pref, editor, "change_noalpha_qwerty");
		copyOutPreferenceBoolean(sw, pref, editor, "change_noalpha_qwerty_onhardkey");
		copyOutPreferenceBoolean(sw, pref, editor, "change_nonumber_qwerty");
		copyOutPreferenceBoolean(sw, pref, editor, "change_nonumber_qwerty_onhardkey");
		copyOutPreferenceBoolean(sw, pref, editor, "change_num_12key");
		copyOutPreferenceBoolean(sw, pref, editor, "change_num_12key_onhardkey");
		copyOutPreferenceString(sw, pref, editor, "convert_keymap_type");
		copyOutPreferenceString(sw, pref, editor, "cutpasteaction_byime");
		copyOutPreferenceBoolean(sw, pref, editor, "english_predict_12key");
		copyOutPreferenceBoolean(sw, pref, editor, "english_predict_qwerty");
		copyOutPreferenceBoolean(sw, pref, editor, "flick_guide");
		copyOutPreferenceString(sw, pref, editor, "flick_sensitivity_mode");
		copyOutPreferenceString(sw, pref, editor, "hidden_softkeyboard4");
		copyOutPreferenceString(sw, pref, editor, "input_mode");
		copyOutPreferenceString(sw, pref, editor, "input_mode_next");
		copyOutPreferenceString(sw, pref, editor, "input_mode_next_onhardkey");
		copyOutPreferenceString(sw, pref, editor, "input_mode_start");
		copyOutPreferenceString(sw, pref, editor, "input_mode_start_onhardkey");
		copyOutPreferenceBoolean(sw, pref, editor, "is_skip_space");
		copyOutPreferenceBoolean(sw, pref, editor, "kana12_space_zen");
		copyOutPreferenceString(sw, pref, editor, "mainview_height_mode2");
		copyOutPreferenceString(sw, pref, editor, "nico_candidate_lines");
		copyOutPreferenceBoolean(sw, pref, editor, "nico_candidate_vertical");
		copyOutPreferenceString(sw, pref, editor, "nicoflick_mode");
		copyOutPreferenceBoolean(sw, pref, editor, "nospace_candidate2");
		copyOutPreferenceBoolean(sw, pref, editor, "no_flip_screen");
		copyOutPreferenceString(sw, pref, editor, "qwerty_kana_mode3");
		copyOutPreferenceBoolean(sw, pref, editor, "qwerty_matrix_mode");
		copyOutPreferenceBoolean(sw, pref, editor, "qwerty_space_zen");
		copyOutPreferenceBoolean(sw, pref, editor, "qwerty_swap_minienter");
		copyOutPreferenceBoolean(sw, pref, editor, "qwerty_swap_shift_alt");
		copyOutPreferenceString(sw, pref, editor, "shiftkey_style");
		copyOutPreferenceBoolean(sw, pref, editor, "show_candidate_fulllist_button");
		copyOutPreferenceBoolean(sw, pref, editor, "shrink_candidate_lines");
		copyOutPreferenceString(sw, pref, editor, "soft_candidate_font_size");
		copyOutPreferenceString(sw, pref, editor, "soft_candidateview_height_mode2");
		copyOutPreferenceString(sw, pref, editor, "soft_nico_candidate_lines");
		copyOutPreferenceBoolean(sw, pref, editor, "soft_nico_candidate_vertical");
		copyOutPreferenceBoolean(sw, pref, editor, "soft_show_candidate_fulllist_button");
		copyOutPreferenceBoolean(sw, pref, editor, "soft_shrink_candidate_lines");
		copyOutPreferenceBoolean(sw, pref, editor, "space_below_keyboard");
		copyOutPreferenceString(sw, pref, editor, "subten_12key_mode2");
		copyOutPreferenceString(sw, pref, editor, "subten_qwerty_mode");
		copyOutPreferenceBoolean(sw, pref, editor, "symbol_addsymbolemoji_12key");
		copyOutPreferenceBoolean(sw, pref, editor, "symbol_addsymbolemoji_qwerty");
		copyOutPreferenceBoolean(sw, pref, editor, "tsu_du_ltu");
		copyOutPreferenceBoolean(sw, pref, editor, "use_12key_shift");
		copyOutPreferenceBoolean(sw, pref, editor, "use_12key_subten");
		copyOutPreferenceBoolean(sw, pref, editor, "use_email_kana");
		copyOutPreferenceBoolean(sw, pref, editor, "use_qwerty_subten");
		copyOutPreferenceBoolean(sw, pref, editor, "use_zenkaku_to_moji");

		editor.commit();
	}

	private void copyInPreferenceString(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key) {
		final String inKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(inKey)) {
			editor.putString(key, pref.getString(inKey, ""));
		} else {
			editor.remove(key);
		}
	}

	private void copyInPreferenceBoolean(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key) {
		final String inKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(inKey)) {
			editor.putBoolean(key, pref.getBoolean(inKey, false));
		} else {
			editor.remove(key);
		}
	}

	private void copyOutPreferenceString(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key) {
		final String outKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(key)) {
			editor.putString(outKey, pref.getString(key, ""));
		}
	}

	private void copyOutPreferenceBoolean(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key) {
		final String outKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(key)) {
			editor.putBoolean(outKey, pref.getBoolean(key, false));
		}
	}
}
