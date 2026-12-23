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

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import net.gorry.mydocument.MyDocumentFileSelector;
import net.gorry.mydocument.MyDocumentTreeSelector;

public class ActivityHyperWnnSetting extends AppCompatActivity implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

	private static final String ROOT_FRAGMENT_TAG = "root_setting_fragment";
	public static final String EXTRA_SKIP_SETUP_WIZARD = "skip_setup_wizard";

	public static ActivityHyperWnnSetting me;
	public static ActivityHyperWnnSetting getInstance() {
		return me;
	}

	private FragmentHyperWnnSetting mFragment;
	private MyDocumentTreeSelector mMyDocumentTreeSelector;
	private MyDocumentFileSelector mMyDocumentFileSelector;


	@Override public void onCreate(final Bundle savedInstanceState) {
		DefaultPreferencesInitializer.ensureDefaultsInitialized(this);
		ThemeHelper.applyActivityThemeMode(this);
		super.onCreate(savedInstanceState);

		if (savedInstanceState == null && !getIntent().getBooleanExtra(EXTRA_SKIP_SETUP_WIZARD, false)) {
			final SharedPreferences pref = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
			final long firstInstallTime = SetupWizardConfig.getCurrentFirstInstallTime(this);
			final boolean imeEnabled = FragmentHyperWnnSetting.isThisImeEnabled(this);
			if (SetupWizardConfig.shouldLaunchSetupWizard(pref, firstInstallTime, imeEnabled)) {
				final android.content.Intent wizardIntent = new android.content.Intent(this, SetupWizardActivity.class);
				wizardIntent.putExtra(SetupWizardActivity.EXTRA_OPEN_SETTINGS_ON_FINISH, true);
				startActivity(wizardIntent);
				finish();
				return;
			}
			SetupWizardConfig.backfillCompletedInstallTimeIfNeeded(pref, firstInstallTime);
		}

		me = this;

		mMyDocumentTreeSelector = new MyDocumentTreeSelector(this);
		mMyDocumentFileSelector = new MyDocumentFileSelector(this);

		setContentView(R.layout.activity_setting);
		if (savedInstanceState == null) {
			mFragment = new FragmentHyperWnnSetting();
			FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
			transaction
				.replace(R.id.fragment_setting, mFragment, ROOT_FRAGMENT_TAG)
				.commit();
		} else {
			final Fragment existing = getSupportFragmentManager().findFragmentByTag(ROOT_FRAGMENT_TAG);
			if (existing instanceof FragmentHyperWnnSetting) {
				mFragment = (FragmentHyperWnnSetting) existing;
			}
		}

		getSupportFragmentManager().addOnBackStackChangedListener(new FragmentManager.OnBackStackChangedListener() {
			@Override
			public void onBackStackChanged() {
				updateActionBarNavigation();
			}
		});
		updateActionBarNavigation();
		if (savedInstanceState == null && getWindow() != null && getWindow().getDecorView() != null) {
			getWindow().getDecorView().post(new Runnable() {
				@Override
				public void run() {
					if (!isFinishing()) {
						MiniMenuPermissionActivity.requestInitialPermissionsIfNeeded(ActivityHyperWnnSetting.this, 4202);
					}
				}
			});
		}
	}

	private void updateActionBarNavigation() {
		final ActionBar bar = getSupportActionBar();
		if (bar == null) {
			return;
		}
		final FragmentManager fm = getSupportFragmentManager();
		final int count = fm.getBackStackEntryCount();
		final boolean hasBackStack = count > 0;
		bar.setDisplayHomeAsUpEnabled(hasBackStack);
		if (!hasBackStack) {
			setTitle(R.string.preference_ime_setting_app);
		} else {
			final String entryTitle = fm.getBackStackEntryAt(count - 1).getName();
			if (entryTitle != null && !entryTitle.isEmpty()) {
				setTitle(entryTitle);
			}
		}
	}

	@Override
	public void onWindowFocusChanged(final boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus) {
			final FragmentHyperWnnSetting f = getFragment();
			if (f != null) {
				f.updateSelectInputMethodPreference();
			}
		}
	}

	public void copyInPreferences(final boolean sw, final SharedPreferences pref) {
		final FragmentHyperWnnSetting f = getFragment();
		if (f != null) {
			f.copyInPreferences(sw, pref);
		}
	}

	public void copyOutPreferences(final boolean sw, final SharedPreferences pref) {
		final FragmentHyperWnnSetting f = getFragment();
		if (f != null) {
			f.copyOutPreferences(sw, pref);
		}
	}

	public MyDocumentTreeSelector getMyDocumentTreeSelector() {
		return mMyDocumentTreeSelector;
	}

	public MyDocumentFileSelector getMyDocumentFileSelector() {
		return mMyDocumentFileSelector;
	}

	@Override
	public boolean onSupportNavigateUp() {
		if (getSupportFragmentManager().popBackStackImmediate()) {
			return true;
		}
		return super.onSupportNavigateUp();
	}


	@Override
	public boolean onPreferenceStartFragment(@NonNull PreferenceFragmentCompat caller, @NonNull Preference pref) {
		Bundle args = pref.getExtras();
		Fragment fragment = getSupportFragmentManager().getFragmentFactory().instantiate(
				getClassLoader(),
				pref.getFragment()
		);
		fragment.setArguments(args);
		fragment.setTargetFragment(caller, 0);
		final String titleStr = (pref.getTitle() != null) ? pref.getTitle().toString() : null;
		if (titleStr != null) {
			setTitle(titleStr);
		}
		// Replace the existing Fragment with the new Fragment
		getSupportFragmentManager()
				.beginTransaction()
				.replace(R.id.fragment_setting, fragment)
				.addToBackStack(titleStr)
				.commit();
		return true;
	}

	public FragmentHyperWnnSetting getFragment() {
		if (mFragment == null) {
			final Fragment existing = getSupportFragmentManager().findFragmentByTag(ROOT_FRAGMENT_TAG);
			if (existing instanceof FragmentHyperWnnSetting) {
				mFragment = (FragmentHyperWnnSetting) existing;
			}
		}
		return mFragment;
	}

}
