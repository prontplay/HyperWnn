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
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.android.material.appbar.MaterialToolbar;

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
	private MaterialToolbar mToolbar;
	private MyDocumentTreeSelector mMyDocumentTreeSelector;
	private MyDocumentFileSelector mMyDocumentFileSelector;

	@Override
	public void onCreate(final Bundle savedInstanceState) {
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

		WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
		setContentView(R.layout.activity_setting);

		final View rootView = findViewById(R.id.settings_root);
		mToolbar = findViewById(R.id.settings_toolbar);
		if (mToolbar != null) {
			setSupportActionBar(mToolbar);
			mToolbar.setNavigationOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(final View v) {
					onSupportNavigateUp();
				}
			});
		}

		if (rootView != null) {
			ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
				final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
				if (mToolbar != null) {
					mToolbar.setPadding(bars.left, bars.top, bars.right, 0);
					final android.view.ViewGroup.LayoutParams lp = mToolbar.getLayoutParams();
					if (lp != null) {
						final android.util.TypedValue tv = new android.util.TypedValue();
						int actionBarH = Math.round(56f * getResources().getDisplayMetrics().density);
						if (getTheme().resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
							actionBarH = android.util.TypedValue.complexToDimensionPixelSize(
									tv.data, getResources().getDisplayMetrics());
						}
						lp.height = actionBarH + bars.top;
						mToolbar.setLayoutParams(lp);
					}
				}
				final View fragContainer = findViewById(R.id.fragment_setting);
				if (fragContainer != null) {
					fragContainer.setPadding(bars.left, 0, bars.right, bars.bottom);
				}
				return insets;
			});
		}

		if (savedInstanceState == null) {
			mFragment = new FragmentHyperWnnSetting();
			final FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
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
		final FragmentManager fm = getSupportFragmentManager();
		final int count = fm.getBackStackEntryCount();
		final boolean hasBackStack = count > 0;
		if (bar != null) {
			bar.setDisplayHomeAsUpEnabled(hasBackStack);
			bar.setDisplayShowHomeEnabled(hasBackStack);
		}
		if (mToolbar != null) {
			if (hasBackStack) {
				mToolbar.setNavigationIcon(R.drawable.ic_pref_back);
			} else {
				mToolbar.setNavigationIcon(null);
			}
		}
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
	public boolean onPreferenceStartFragment(@NonNull final PreferenceFragmentCompat caller, @NonNull final Preference pref) {
		final Bundle args = pref.getExtras();
		final Fragment fragment = getSupportFragmentManager().getFragmentFactory().instantiate(
				getClassLoader(),
				pref.getFragment()
		);
		fragment.setArguments(args);
		fragment.setTargetFragment(caller, 0);
		final String titleStr = (pref.getTitle() != null) ? pref.getTitle().toString() : null;
		if (titleStr != null) {
			setTitle(titleStr);
		}
		getSupportFragmentManager()
				.beginTransaction()
				.setCustomAnimations(
						R.anim.m3_frag_enter,
						R.anim.m3_frag_exit,
						R.anim.m3_frag_pop_enter,
						R.anim.m3_frag_pop_exit)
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
