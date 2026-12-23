package com.hyperwnn.input;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight translucent Activity and shared helper to request runtime permissions
 * (READ_CONTACTS / READ_CALL_LOG) in a single batch on initial launch or on demand
 * from the IME Service.
 */
public class MiniMenuPermissionActivity extends Activity {

	public static final String EXTRA_PERMISSION = "com.hyperwnn.input.EXTRA_PERMISSION";
	public static final String EXTRA_PERMISSION_ALL = "ALL";
	public static final String PREF_KEY_INITIAL_PERMS_REQUESTED = "minibar_initial_permissions_requested_v1";
	private static final int REQ_CODE_PERMISSION = 4101;

	public static final String[] REQUIRED_PERMISSIONS = new String[] {
		Manifest.permission.READ_CONTACTS,
		Manifest.permission.READ_CALL_LOG
	};

	private String[] mRequestedPermissions;

	public static String[] getMissingPermissions(final Context context) {
		if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			return new String[0];
		}
		final Context appCtx = context.getApplicationContext();
		final List<String> missing = new ArrayList<String>();
		for (int i = 0; i < REQUIRED_PERMISSIONS.length; i++) {
			final String perm = REQUIRED_PERMISSIONS[i];
			if (appCtx.checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
				missing.add(perm);
			}
		}
		return missing.toArray(new String[missing.size()]);
	}

	public static boolean areAllGranted(final Context context) {
		return getMissingPermissions(context).length == 0;
	}

	/**
	 * Requests all missing mini-bar menu permissions together once on initial app launch.
	 */
	public static boolean requestInitialPermissionsIfNeeded(final Activity activity, final int requestCode) {
		if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			return false;
		}
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(activity.getApplicationContext());
		if (pref.getBoolean(PREF_KEY_INITIAL_PERMS_REQUESTED, false)) {
			return false;
		}
		final String[] missing = getMissingPermissions(activity);
		pref.edit().putBoolean(PREF_KEY_INITIAL_PERMS_REQUESTED, true).apply();
		if (missing.length == 0) {
			return false;
		}
		activity.requestPermissions(missing, requestCode);
		return true;
	}

	/**
	 * Requests all currently missing mini-bar menu permissions in one batch.
	 */
	public static boolean requestAllMissingPermissions(final Activity activity, final int requestCode) {
		if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			return false;
		}
		final String[] missing = getMissingPermissions(activity);
		if (missing.length == 0) {
			return false;
		}
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(activity.getApplicationContext());
		pref.edit().putBoolean(PREF_KEY_INITIAL_PERMS_REQUESTED, true).apply();
		activity.requestPermissions(missing, requestCode);
		return true;
	}

	@Override
	protected void onCreate(final Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
			finish();
			return;
		}
		final Intent intent = getIntent();
		final String target = (intent != null) ? intent.getStringExtra(EXTRA_PERMISSION) : null;
		if (target == null || target.isEmpty() || EXTRA_PERMISSION_ALL.equals(target)) {
			mRequestedPermissions = getMissingPermissions(this);
		} else if (checkSelfPermission(target) != PackageManager.PERMISSION_GRANTED) {
			mRequestedPermissions = new String[] { target };
		} else {
			mRequestedPermissions = new String[0];
		}

		if (mRequestedPermissions.length == 0) {
			finish();
			return;
		}
		requestPermissions(mRequestedPermissions, REQ_CODE_PERMISSION);
	}

	@Override
	public void onRequestPermissionsResult(
			final int requestCode,
			final String[] permissions,
			final int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == REQ_CODE_PERMISSION) {
			boolean allGranted = (grantResults != null && grantResults.length > 0);
			if (allGranted) {
				for (int i = 0; i < grantResults.length; i++) {
					if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
						allGranted = false;
						break;
					}
				}
			}
			if (allGranted) {
				Toast.makeText(this, "権限を許可しました。再度メニューから呼び出してください。", Toast.LENGTH_SHORT).show();
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mRequestedPermissions != null) {
				boolean permanentlyDenied = false;
				for (int i = 0; i < mRequestedPermissions.length; i++) {
					final String p = mRequestedPermissions[i];
					if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED
							&& !shouldShowRequestPermissionRationale(p)) {
						permanentlyDenied = true;
						break;
					}
				}
				if (permanentlyDenied) {
					Toast.makeText(this, "アプリ情報から権限を許可してください。", Toast.LENGTH_LONG).show();
					try {
						final Intent appSettings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
						appSettings.setData(Uri.fromParts("package", getPackageName(), null));
						startActivity(appSettings);
					} catch (final Exception ignored) {
						// Ignore
					}
				} else {
					Toast.makeText(this, "権限が許可されませんでした。", Toast.LENGTH_SHORT).show();
				}
			}
		}
		finish();
	}
}
