package com.hyperwnn.input;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;
import androidx.preference.TwoStatePreference;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Reusable Fragment for any modernized settings sub-screen loaded from an XML resource name.
 * Centralizes all interactive preference listeners, dependency enforcement, unified toggle sync,
 * permission prompt routing, wizard sync, and license viewer wiring.
 */
public class FragmentSettingXmlScreen extends BaseSettingSubFragment {
	private static final String TAG = "FragmentSettingXmlScreen";

	public static final String EXTRA_XML_NAME = "xml_name";

	private Preference mPermissionsPref;

	@Override
	public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		final Bundle args = getArguments();
		final String xmlName = (args != null) ? args.getString(EXTRA_XML_NAME) : null;
		if (xmlName == null || xmlName.isEmpty() || getContext() == null) {
			return;
		}
		final int xmlResId = getResources().getIdentifier(xmlName, "xml", getContext().getPackageName());
		if (xmlResId == 0) {
			return;
		}
		setPreferencesFromResource(xmlResId, rootKey);
		wireInteractivePreferences();
	}

	@Override
	public void onResume() {
		super.onResume();
		updatePermissionsPreferenceState();
	}

	private void wireInteractivePreferences() {
		final Context ctx = getContext();
		final SharedPreferences sp = (ctx != null) ? PreferenceManager.getDefaultSharedPreferences(ctx) : null;

		// 1. Custom hardkey long-press SeekBar summary & clamping
		final SeekBarPreference longPressPref = findPreference(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT);
		if (longPressPref != null) {
			final int initialValue = CustomHardKeyHook.clampTimeout(longPressPref.getValue());
			if (initialValue != longPressPref.getValue()) {
				longPressPref.setValue(initialValue);
			}
			longPressPref.setSummary(getString(R.string.preference_custom_hardkey_longpress_timeout_summary, initialValue));
			longPressPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					if (newValue instanceof Integer) {
						final int clamped = CustomHardKeyHook.clampTimeout((Integer) newValue);
						preference.setSummary(getString(R.string.preference_custom_hardkey_longpress_timeout_summary, clamped));
						if (clamped != (Integer) newValue) {
							longPressPref.setValue(clamped);
							return false;
						}
					}
					return true;
				}
			});
		}

		// 2. Manual Light / Dark / System theme mode switch
		final ListPreference themePref = findPreference(ThemeHelper.PREF_THEME_MODE);
		if (themePref != null) {
			themePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					if (newValue instanceof String) {
						final String mode = (String) newValue;
						if (getContext() != null) {
							PreferenceManager.getDefaultSharedPreferences(getContext())
									.edit().putString(ThemeHelper.PREF_THEME_MODE, mode).commit();
						}
						ThemeHelper.applyActivityThemeMode(mode);
						notifySaveAndReload();
					}
					return true;
				}
			});
		}

		// 3. 12-key input_mode <-> nicoflick_mode mutual exclusion + flick detail dependency
		final ListPreference inputModePref = findPreference("input_mode");
		final ListPreference flickModePref = findPreference("nicoflick_mode");
		final Preference flickSensPref = findPreference("flick_sensitivity_mode");
		final Preference flickGuidePref = findPreference("flick_guide");
		if (flickModePref != null) {
			updateFlickDependencies(flickModePref.getValue(), flickSensPref, flickGuidePref);
			flickModePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					final String nextFlick = (newValue instanceof String) ? (String) newValue : "0";
					final String curInput = (inputModePref != null)
							? inputModePref.getValue()
							: (sp != null ? sp.getString("input_mode", HyperWnn.INPUTMODE_NORMAL) : HyperWnn.INPUTMODE_NORMAL);
					if (HyperWnn.INPUTMODE_2TOUCH.equals(curInput) && !"0".equals(nextFlick)) {
						if (sp != null) {
							sp.edit().putString("nicoflick_mode", "0").commit();
						}
						if (getContext() != null) {
							Toast.makeText(getContext(), getString(R.string.toast_2touch_is_not_flickable), Toast.LENGTH_SHORT).show();
						}
						updateFlickDependencies("0", flickSensPref, flickGuidePref);
						return false;
					}
					updateFlickDependencies(nextFlick, flickSensPref, flickGuidePref);
					return true;
				}
			});
		}
		if (inputModePref != null) {
			inputModePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					final String nextInput = (newValue instanceof String) ? (String) newValue : HyperWnn.INPUTMODE_NORMAL;
					if (HyperWnn.INPUTMODE_2TOUCH.equals(nextInput) && flickModePref != null && !"0".equals(flickModePref.getValue())) {
						if (sp != null) {
							sp.edit().putString("nicoflick_mode", "0").commit();
						}
						final int idx = flickModePref.findIndexOfValue("0");
						if (idx >= 0) {
							flickModePref.setValueIndex(idx);
						}
						updateFlickDependencies("0", flickSensPref, flickGuidePref);
						if (getContext() != null) {
							Toast.makeText(getContext(), getString(R.string.toast_2touch_is_not_flickable), Toast.LENGTH_SHORT).show();
						}
					}
					return true;
				}
			});
		}

		// 4. 12-key screen dependencies (use_12key_subten -> subten_12key_mode2, input_mode -> 2-touch-only options)
		final TwoStatePreference subtenPref = findPreference("use_12key_subten");
		final Preference subtenModePref = findPreference("subten_12key_mode2");
		if (subtenPref != null && subtenModePref != null) {
			subtenModePref.setEnabled(SettingsDependencyHelper.isSubtenModeEnabled(subtenPref.isChecked()));
			subtenPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					subtenModePref.setEnabled(SettingsDependencyHelper.isSubtenModeEnabled(Boolean.TRUE.equals(newValue)));
					return true;
				}
			});
		}
		final Preference noFlipPref = findPreference("no_flip_screen");
		final Preference changeAlphaPref = findPreference("change_alphamode");
		if (noFlipPref != null || changeAlphaPref != null) {
			final String curInput = (sp != null)
					? sp.getString("input_mode", HyperWnn.INPUTMODE_NORMAL)
					: HyperWnn.INPUTMODE_NORMAL;
			final boolean twoTouchEnabled = SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(curInput);
			if (noFlipPref != null) {
				noFlipPref.setEnabled(twoTouchEnabled);
			}
			if (changeAlphaPref != null) {
				changeAlphaPref.setEnabled(twoTouchEnabled);
			}
		}

		// 5. Hardware-keyboard-only profile master switch & dependent items
		final TwoStatePreference changeHardkeyPref = findPreference("change_onhardkey");
		if (changeHardkeyPref != null) {
			setOnHardKeyChildrenEnabled(getPreferenceScreen(), changeHardkeyPref.isChecked());
			changeHardkeyPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					final boolean enabled = Boolean.TRUE.equals(newValue);
					if (sp != null) {
						sp.edit()
								.putBoolean("change_onhardkey", enabled)
								.putBoolean(SetupWizardConfig.PREF_CHANGE_ONHARDKEY_USER_CONFIGURED, true)
								.apply();
					}
					setOnHardKeyChildrenEnabled(getPreferenceScreen(), enabled);
					return true;
				}
			});
		}

		// 6. Unified duplicate toggles (sync both underlying keys + orientation suffixes)
		final TwoStatePreference unifiedSpaceZen = findPreference(SettingsDependencyHelper.KEY_UNIFIED_SPACE_ZEN);
		if (unifiedSpaceZen != null && sp != null) {
			unifiedSpaceZen.setChecked(SettingsDependencyHelper.readUnifiedSpaceZen(sp));
			unifiedSpaceZen.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					SettingsDependencyHelper.writeUnifiedSpaceZen(sp, Boolean.TRUE.equals(newValue));
					return true;
				}
			});
		}
		final TwoStatePreference unifiedEnPredict = findPreference(SettingsDependencyHelper.KEY_UNIFIED_ENGLISH_PREDICT);
		if (unifiedEnPredict != null && sp != null) {
			unifiedEnPredict.setChecked(SettingsDependencyHelper.readUnifiedEnglishPredict(sp));
			unifiedEnPredict.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
				@Override
				public boolean onPreferenceChange(final Preference preference, final Object newValue) {
					SettingsDependencyHelper.writeUnifiedEnglishPredict(sp, Boolean.TRUE.equals(newValue));
					return true;
				}
			});
		}

		// 7. Clear wizard Alpha candidate-line override when user manually edits candidate rows
		final Preference.OnPreferenceChangeListener clearAlphaOverride = new Preference.OnPreferenceChangeListener() {
			@Override
			public boolean onPreferenceChange(final Preference preference, final Object newValue) {
				if (getContext() != null) {
					PreferenceManager.getDefaultSharedPreferences(getContext())
							.edit().putString(SetupWizardConfig.PREF_CAND_LINES_ALPHA, "").apply();
				}
				return true;
			}
		};
		final Preference hardLinesPref = findPreference("nico_candidate_lines");
		if (hardLinesPref != null) {
			hardLinesPref.setOnPreferenceChangeListener(clearAlphaOverride);
		}
		final Preference softLinesPref = findPreference("soft_nico_candidate_lines");
		if (softLinesPref != null) {
			softLinesPref.setOnPreferenceChangeListener(clearAlphaOverride);
		}

		// 8. Sync wizard per-group style keys when user manually toggles 12-key flags
		wireManual12KeySync("change_kana_12key", SetupWizardConfig.PREF_KBD_KANA);
		wireManual12KeySync("change_alphanum_12key", SetupWizardConfig.PREF_KBD_ALPHA);
		wireManual12KeySync("change_num_12key", SetupWizardConfig.PREF_KBD_NUM);

		// 9. Call/Contacts permission guidance row
		mPermissionsPref = findPreference(SettingsDependencyHelper.KEY_OPEN_APP_PERMISSIONS);
		if (mPermissionsPref != null) {
			updatePermissionsPreferenceState();
			mPermissionsPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					handlePermissionsClick();
					return true;
				}
			});
		}

		// 10. Keycode test tool launcher
		final Preference keycodeTest = findPreference("keycode_test");
		if (keycodeTest != null) {
			keycodeTest.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					final Context c = getContext();
					if (c != null) {
						c.startActivity(new Intent(c, KeyCodeTest.class));
					}
					return true;
				}
			});
		}

		// 11. Open Source Licenses full-text viewer
		final Preference licensesPref = findPreference("open_source_licenses");
		if (licensesPref != null) {
			licensesPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					showOpenSourceLicensesDialog();
					return true;
				}
			});
		}

		// 12. Dynamic version display in "HyperWnnについて"
		final Preference versionPref = findPreference("hyperwnn_version");
		if (versionPref != null && ctx != null) {
			String versionName = "";
			try {
				versionName = ctx.getPackageManager()
						.getPackageInfo(ctx.getPackageName(), 0).versionName;
			} catch (final Exception e) {
				Log.w(TAG, "Failed to read package versionName", e);
			}
			if (versionName != null && !versionName.isEmpty()) {
				versionPref.setSummary(
						getString(R.string.preference_about_version_format, versionName)
								+ "\n"
								+ getString(R.string.hyperwnn_japanese_copyright));
			}
		}
	}

	private void updateFlickDependencies(
			final String flickModeValue,
			final Preference flickSensPref,
			final Preference flickGuidePref) {
		final boolean enabled = SettingsDependencyHelper.isFlickDetailEnabled(flickModeValue);
		if (flickSensPref != null) {
			flickSensPref.setEnabled(enabled);
		}
		if (flickGuidePref != null) {
			flickGuidePref.setEnabled(enabled);
		}
	}

	private void setOnHardKeyChildrenEnabled(final PreferenceScreen prefScreen, final boolean enabled) {
		if (prefScreen == null) {
			return;
		}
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
				p.setEnabled(enabled);
			}
		}
	}

	private void updatePermissionsPreferenceState() {
		if (mPermissionsPref == null || getContext() == null) {
			return;
		}
		if (MiniMenuPermissionActivity.areAllGranted(getContext())) {
			mPermissionsPref.setSummary(R.string.preference_open_app_permissions_summary_granted);
		} else {
			mPermissionsPref.setSummary(R.string.preference_open_app_permissions_summary_missing);
		}
	}

	private void handlePermissionsClick() {
		final Context ctx = getContext();
		if (ctx == null) {
			return;
		}
		if (!MiniMenuPermissionActivity.areAllGranted(ctx)) {
			final Intent permIntent = new Intent(ctx, MiniMenuPermissionActivity.class);
			permIntent.putExtra(MiniMenuPermissionActivity.EXTRA_PERMISSION, MiniMenuPermissionActivity.EXTRA_PERMISSION_ALL);
			startActivity(permIntent);
			return;
		}
		try {
			final Intent appSettings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
			appSettings.setData(Uri.fromParts("package", ctx.getPackageName(), null));
			startActivity(appSettings);
		} catch (final Exception ignored) {
			// Ignore
		}
	}

	private void wireManual12KeySync(final String toggleKey, final String wizardStyleKey) {
		final Preference pref = findPreference(toggleKey);
		if (pref == null) {
			return;
		}
		pref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
			@Override
			public boolean onPreferenceChange(final Preference preference, final Object newValue) {
				if (getContext() != null && newValue instanceof Boolean) {
					final boolean use12Key = (Boolean) newValue;
					final SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
					final String current = sp.getString(wizardStyleKey, "");
					if (!use12Key) {
						sp.edit().putString(wizardStyleKey, SetupWizardConfig.STYLE_QWERTY).apply();
					} else if (SetupWizardConfig.STYLE_QWERTY.equals(current)) {
						final boolean miniDefault = sp.getBoolean("use_12key_subten", true);
						sp.edit().putString(wizardStyleKey,
								miniDefault ? SetupWizardConfig.STYLE_MINIKEY : SetupWizardConfig.STYLE_12KEY).apply();
					}
				}
				return true;
			}
		});
	}

	private void showOpenSourceLicensesDialog() {
		final Context ctx = getContext();
		if (ctx == null) {
			return;
		}
		final String licenseText = readAssetText(ctx, "licenses.txt");
		final float density = ctx.getResources().getDisplayMetrics().density;
		final int pad = Math.round(16f * density);

		final ScrollView scrollView = new ScrollView(ctx);
		final TextView tv = new TextView(ctx);
		tv.setText(licenseText);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tv.setTypeface(Typeface.MONOSPACE);
		tv.setTextIsSelectable(true);
		tv.setPadding(pad, pad, pad, pad);
		scrollView.addView(tv);

		new AlertDialog.Builder(ctx)
				.setTitle(R.string.preference_open_source_licenses_title)
				.setView(scrollView)
				.setPositiveButton(android.R.string.ok, null)
				.show();
	}

	private static String readAssetText(final Context ctx, final String assetName) {
		final StringBuilder sb = new StringBuilder(18500);
		InputStream is = null;
		BufferedReader reader = null;
		try {
			is = ctx.getAssets().open(assetName);
			reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line).append('\n');
			}
		} catch (final Exception e) {
			Log.w(TAG, "Failed to read asset " + assetName, e);
			return ctx.getString(R.string.hyperwnn_japanese_copyright);
		} finally {
			try {
				if (reader != null) {
					reader.close();
				} else if (is != null) {
					is.close();
				}
			} catch (final Exception ignored) {
			}
		}
		return sb.toString();
	}
}
