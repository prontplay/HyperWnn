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
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.TwoStatePreference;

import java.util.List;

/**
 * The control panel preference class for Japanese IME.
 *
 * @author Copyright (C) 2009 OMRON SOFTWARE CO., LTD.  All Rights Reserved.
 */
public class FragmentHyperWnnSetting extends PreferenceFragmentCompat {

	private static final String DIALOG_FRAGMENT_TAG = "com.hyperwnn.input.FragmentHyperWnnSetting";

	private Context me;

	SharedPreferences mPref;
	PreferenceScreen mpsHyperWnnMenu;
	TwoStatePreference mcpDifferentPl;
	TwoStatePreference mcpChangeHardkey;
	ListPreference mlNicoFlickMode;
	ListPreference mlInputMode12key;

	private boolean mDifferent_pl = false;

	private Preference mSelectInputMethod = null;
	private Preference mKeycodeTest = null;

	private boolean mIsLandscape;

	public static FragmentHyperWnnSetting newInstance(String key) {

		FragmentHyperWnnSetting fragment = new FragmentHyperWnnSetting();
		Bundle b = new Bundle(1);
		b.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, key);
		fragment.setArguments(b);
		return fragment;

	}

	public FragmentHyperWnnSetting() {
	}

	@Override
	public void onAttach(Context context) {
		super.onAttach(context);

		me = context;

	}

/*
	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
		super.onCreateView(inflater, container, savedInstanceState);

		return inflater.inflate(R.layout.fragment_setting, container, false);
	}
*/

	@Override
	public void onDisplayPreferenceDialog(Preference preference) {
		if (getParentFragmentManager().findFragmentByTag(DIALOG_FRAGMENT_TAG) != null) {
			 return;
		}

		DialogFragment f = null;
		if (false) {
		} else if (preference instanceof ConfigBackupDialog) {
			f = ConfigBackupDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof ConfigRestoreDialog) {
			f = ConfigRestoreDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserSymbolImportDialog) {
			f = UserSymbolImportDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserSymbolExportDialog) {
			f = UserSymbolExportDialogFragment.newInstance(preference.getKey());
		} else if (preference instanceof UserKeySoundImportDialog) {
			f = UserKeySoundImportDialogFragment.newInstance(preference.getKey());
		} else {
			super.onDisplayPreferenceDialog(preference);
		}
		if (f != null) {
			f.setTargetFragment(this, 0);
			//getFragmentManagerは非推奨。代わりにgetParentFragmentManagerを使用
			f.show(getParentFragmentManager(), DIALOG_FRAGMENT_TAG);
		}
	}


	@Override
	public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {

		DefaultPreferencesInitializer.ensureDefaultsInitialized(me);

		if (HyperWnnEN.getInstance() == null) {
			new HyperWnnEN(me);
		}

		if (HyperWnnJAJP.getInstance() == null) {
			new HyperWnnJAJP(me);
		}
		HyperWnnJAJP.getInstance().initializeEasySetting();
		HyperWnnJAJP.getInstance().convertOldPreferces();
		int orientation = getResources().getConfiguration().orientation;
		mIsLandscape = (orientation == Configuration.ORIENTATION_LANDSCAPE);

		mPref = PreferenceManager.getDefaultSharedPreferences(me);
		// Portrait & landscape settings are unified (different_pl = false) so user edits apply consistently.
		mDifferent_pl = false;

		copyInPreferences(mIsLandscape, mPref);

		if (HyperWnnJAJP.getInstance() == null) {
			new HyperWnnJAJP(me);
		}

		// 縦横メニューの設定
		setPreferencesFromResource(R.xml.hyperwnn_pref_ja, rootKey);

		// 使用するキーボードを選択（未有効時はOSのキーボード有効化画面へ誘導）
		mSelectInputMethod = findPreference("select_input_method");
		if (mSelectInputMethod != null) {
			mSelectInputMethod.setEnabled(true);
			mSelectInputMethod.setOnPreferenceClickListener(onPreferenceClickListener);
			updateSelectInputMethodPreference();
		}

		mpsHyperWnnMenu = (PreferenceScreen)findPreference("hyperwnn_menu");
		if (mpsHyperWnnMenu != null) {
			mpsHyperWnnMenu.setSummary("");
		}
		mcpDifferentPl = findPreference("different_pl");
		if (mcpDifferentPl != null) {
			mcpDifferentPl.setOnPreferenceChangeListener(onPreferenceChangeListener);
		}

		// キーコードテスト
		mKeycodeTest = findPreference("keycode_test");
		if (mKeycodeTest != null) {
			mKeycodeTest.setEnabled(true);
			mKeycodeTest.setOnPreferenceClickListener(onPreferenceClickListener);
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
		} catch (Exception ignored) {
			return false;
		}
	}

	public void updateSelectInputMethodPreference() {
		if (mSelectInputMethod == null || me == null || !isAdded()) {
			return;
		}
		if (!isThisImeEnabled(me)) {
			mSelectInputMethod.setTitle(R.string.preference_enable_input_method_title);
			mSelectInputMethod.setSummary(R.string.preference_enable_input_method_summary);
		} else if (isThisImeSelected(me)) {
			mSelectInputMethod.setTitle(R.string.preference_select_input_method_title);
			mSelectInputMethod.setSummary(R.string.preference_select_input_method_summary_selected);
		} else {
			mSelectInputMethod.setTitle(R.string.preference_select_input_method_title);
			mSelectInputMethod.setSummary(R.string.preference_select_input_method_summary_enabled);
		}
	}

	public void onCreatePreferences_Keyboard_12key(PreferenceScreen prefScreen) {
		// 12キーのフリックモードの制限
		// 自前でprefScreenを取ったり、FragmentからのfindPreference()だと失敗する
		mlNicoFlickMode = (ListPreference)prefScreen.findPreference("nicoflick_mode");
		if (mlNicoFlickMode != null) {
			mlNicoFlickMode.setOnPreferenceChangeListener(onPreferenceChangeListener);
		}
		mlInputMode12key = (ListPreference)prefScreen.findPreference("input_mode");
		if (mlInputMode12key != null) {
			mlInputMode12key.setOnPreferenceChangeListener(onPreferenceChangeListener);
		}
	}

	public void onCreatePreferences_Keyboard_OnHardKey(PreferenceScreen prefScreen) {
		// onhardkey
		// 自前でprefScreenを取ったり、FragmentからのfindPreference()だと失敗する
		mcpChangeHardkey = prefScreen.findPreference("change_onhardkey");
		if (mcpChangeHardkey != null) {
			setPreferenceEnabled_onhardkey(prefScreen);
			mcpChangeHardkey.setOnPreferenceChangeListener(onPreferenceChangeListener);
		}
	}


	private void setPreferenceEnabled_onhardkey(PreferenceScreen prefScreen) {
		if (prefScreen == null || mcpChangeHardkey == null) {
			return;
		}
		final boolean sw = mcpChangeHardkey.isChecked();
		final String[] keys = {
			SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY,
			"change_kana_12key_onhardkey",
			"change_noalpha_qwerty_onhardkey",
			"change_alphanum_12key_onhardkey",
			"change_nonumber_qwerty_onhardkey",
			"change_num_12key_onhardkey",
			"input_mode_start_onhardkey",
			"input_mode_next_onhardkey"
		};
		for (final String key : keys) {
			final Preference p = prefScreen.findPreference(key);
			if (p != null) {
				p.setEnabled(sw);
			}
		}
	}

	public Preference.OnPreferenceChangeListener onPreferenceChangeListener = new Preference.OnPreferenceChangeListener() {
		@Override
		public boolean onPreferenceChange(final Preference p, final Object value) {
			if (p == mcpDifferentPl) {
				mDifferent_pl = false;
				if (mpsHyperWnnMenu != null) {
					mpsHyperWnnMenu.setSummary("");
				}
			}
			else if (p == mcpChangeHardkey) {
				final boolean enabled = Boolean.TRUE.equals(value);
				mcpChangeHardkey.setChecked(enabled);
				if (mPref != null) {
					mPref.edit()
							.putBoolean("change_onhardkey", enabled)
							.putBoolean(SetupWizardConfig.PREF_CHANGE_ONHARDKEY_USER_CONFIGURED, true)
							.apply();
				}
				PreferenceScreen prefScreen = (PreferenceScreen) p.getParent();
				setPreferenceEnabled_onhardkey(prefScreen);
			}
			else if (p == mlNicoFlickMode) {
				ListPreference lp = mlInputMode12key;
				String v = (lp != null) ? lp.getValue() : "";
				if (HyperWnn.INPUTMODE_2TOUCH.equals(v)) {
					ListPreference lp2 = mlNicoFlickMode; 
					String v2 = (String)value;
					if (!("0".equals(v2))) {
						SharedPreferences.Editor editor = mPref.edit();
						editor.putString("nicoflick_mode", "0");
						editor.commit();
						Toast.makeText(me, getString(R.string.toast_2touch_is_not_flickable), Toast.LENGTH_SHORT).show();
						return false;
					}
				}
			}
			else if (p == mlInputMode12key) {
				ListPreference lp = mlInputMode12key;
				String v = (String)value;
				if (HyperWnn.INPUTMODE_2TOUCH.equals(v)) {
					ListPreference lp2 = mlNicoFlickMode; 
					String v2 = lp2.getValue();
					if (!("0".equals(v2))) {
						SharedPreferences.Editor editor = mPref.edit();
						editor.putString("nicoflick_mode", "0");
						editor.commit();
						lp2.setValueIndex(lp2.findIndexOfValue("0"));
						Toast.makeText(me, getString(R.string.toast_2touch_is_not_flickable), Toast.LENGTH_SHORT).show();
					}
				}
			}
			return true;
		}
	};

	public Preference.OnPreferenceClickListener onPreferenceClickListener = new Preference.OnPreferenceClickListener() {
		@Override
		public boolean onPreferenceClick(final Preference p) {
			if (p == mSelectInputMethod) {
				if (me != null) {
					if (!isThisImeEnabled(me)) {
						try {
							final Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
							startActivity(intent);
							Toast.makeText(me, R.string.toast_enable_input_method_guide, Toast.LENGTH_LONG).show();
						} catch (Exception e) {
							try {
								startActivity(new Intent(Settings.ACTION_SETTINGS));
							} catch (Exception ignored) {
								// Ignore if settings cannot be opened
							}
						}
					} else {
						final InputMethodManager imm = (InputMethodManager) me.getSystemService(Context.INPUT_METHOD_SERVICE);
						if (imm != null) {
							imm.showInputMethodPicker();
						}
					}
				}
			}
			else if (p == mKeycodeTest) {
				if (me != null) {
					me.startActivity(new Intent(me, KeyCodeTest.class));
				}
			}
			return true;
		}
	};

	/*
	 *
	 */
	@Override public void onPause() {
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
		mDifferent_pl = false;
		copyOutPreferences(true, mPref);
		copyOutPreferences(false, mPref);

		final SharedPreferences.Editor editor = mPref.edit();
		editor.putBoolean("different_pl", false);
		editor.putBoolean("request_reboot", false);
		editor.commit();

		if (HyperWnnJAJP.getInstance() == null && me != null) {
			new HyperWnnJAJP(me);
		}
		// 一度もキーボードを表示させずに以下を呼ぶとエラーになる
		// HyperWnnJAJP.getInstance().mInputViewManager.closing();
		// HyperWnnJAJP.getInstance().requestHideSelf(0);

		if (HyperWnnJAJP.getInstance() != null) {
			HyperWnnJAJP.getInstance().reloadFlags();
		}
	}

	/*
	 *
	 */
	/*
	@Override
	public boolean onCreateOptionsMenu(final Menu menu) {
		// initialize the menu
		menu.clear();
		// [menu] add a word
		menu.add(0, MENU_RESET_SYMBOL, 0, R.string.preference_hyperwnn_menu_reset_symbol);
		mMenu = menu;
		return super.onCreateOptionsMenu(menu);
	}
	*/
	/*
	 *
	 */
	/*
	@Override
	public boolean onOptionsItemSelected(final MenuItem item) {
		boolean ret;
		switch (item.getItemId()) {
			case MENU_RESET_SYMBOL:
				if (HyperWnnJAJP.getInstance() == null) {
					new HyperWnnJAJP(this);
				}
				HyperWnnJAJP.getInstance().resetSymbol();
				Toast.makeText(getApplicationContext(), R.string.preference_hyperwnn_menu_reset_symbol_success, Toast.LENGTH_LONG).show();

				ret = true;
				break;
			default:
				ret = false;
		}
		return ret;
	}
	*/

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

	private void copyInPreferenceString(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String inKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(inKey)) {
			final String value = pref.getString(inKey, "");
			editor.putString(key, value);
		} else {
			editor.remove(key);
		}
	}

	private void copyInPreferenceInteger(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String inKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(inKey)) {
			final int value = pref.getInt(inKey, 0);
			editor.putInt(key, value);
		} else {
			editor.remove(key);
		}
	}

	private void copyInPreferenceBoolean(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String inKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(inKey)) {
			final Boolean value = pref.getBoolean(inKey, false);
			editor.putBoolean(key, value);
		} else {
			editor.remove(key);
		}
	}


	private void copyOutPreferenceString(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String outKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(key)) {
			final String value = pref.getString(key, "");
			editor.putString(outKey, value);
		}
	}

	private void copyOutPreferenceInteger(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String outKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(key)) {
			final int value = pref.getInt(key, 0);
			editor.putInt(outKey, value);
		}
	}

	private void copyOutPreferenceBoolean(final boolean sw, final SharedPreferences pref, final SharedPreferences.Editor editor, final String key ) {
		final String outKey = key + (sw ? "_landscape" : "_portrait");
		if (pref.contains(key)) {
			final boolean value = pref.getBoolean(key, false);
			editor.putBoolean(outKey, value);
		}
	}
}
