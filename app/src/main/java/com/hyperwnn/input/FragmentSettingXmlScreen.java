package com.hyperwnn.input;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;

/**
 * Reusable PreferenceFragmentCompat for 3rd-level settings sub-screens specified via
 * {@code <extra android:name="xml_name" android:value="..." />}.
 * Automatically wires interactive preference listeners (theme mode, custom hardkey timeout,
 * 2-touch/flick mutual exclusion, keycode test launcher, and open source license viewer)
 * whenever those keys exist.
 */
public class FragmentSettingXmlScreen extends BaseSettingSubFragment {
	private static final String TAG = "FragmentSettingXmlScreen";

	public static final String EXTRA_XML_NAME = "xml_name";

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

	private void wireInteractivePreferences() {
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
							final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(getContext());
							pref.edit().putString(ThemeHelper.PREF_THEME_MODE, mode).commit();
						}
						ThemeHelper.applyActivityThemeMode(mode);
						notifySaveAndReload();
					}
					return true;
				}
			});
		}

		// 3. 12-key input_mode <-> nicoflick_mode mutual exclusion
		final PreferenceScreen prefScreen = getPreferenceScreen();
		final ActivityHyperWnnSetting activity = ActivityHyperWnnSetting.getInstance();
		if (activity != null && activity.getFragment() != null && prefScreen != null
				&& (prefScreen.findPreference("nicoflick_mode") != null
				|| prefScreen.findPreference("input_mode") != null)) {
			activity.getFragment().onCreatePreferences_Keyboard_12key(prefScreen);
		}

		// 4. Keycode test tool launcher (launch directly from foreground settings Activity)
		final Preference keycodeTest = findPreference("keycode_test");
		if (keycodeTest != null) {
			keycodeTest.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(final Preference preference) {
					final Context ctx = getContext();
					if (ctx != null) {
						ctx.startActivity(new android.content.Intent(ctx, KeyCodeTest.class));
					}
					return true;
				}
			});
		}

		// 5. Open Source Licenses full-text viewer (Apache 2.0, Mozc BSD-3-Clause, NAIST IPAdic, ICOT)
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

		// 6. Clear wizard Alpha candidate-line override when user manually edits candidate rows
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

		// 7. Keep wizard per-group style keys synchronized when user manually toggles 12-key flags in Advanced settings
		wireManual12KeySync("change_kana_12key", SetupWizardConfig.PREF_KBD_KANA);
		wireManual12KeySync("change_alphanum_12key", SetupWizardConfig.PREF_KBD_ALPHA);
		wireManual12KeySync("change_num_12key", SetupWizardConfig.PREF_KBD_NUM);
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
