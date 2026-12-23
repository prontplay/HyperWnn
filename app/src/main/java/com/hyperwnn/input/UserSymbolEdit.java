/**
 * User symbol editor activity with MaterialToolbar overflow menu for export/import/initialize.
 */
package com.hyperwnn.input;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;

import net.gorry.mydocument.MyDocumentFolderSelector;
import net.gorry.mydocument.MyDocumentTreeSelector;

public class UserSymbolEdit extends AppCompatActivity implements View.OnClickListener {

	private static final String TAG = "UserSymbolEdit";
	private static final String DIR_NAME = "HyperWnn";

	private MyDocumentTreeSelector mDocumentTreeSelector;
	private boolean mIsLandscape;

	@Override
	public void onCreate(final Bundle icicle) {
		ThemeHelper.applyActivityThemeMode(this);
		super.onCreate(icicle);

		mDocumentTreeSelector = new MyDocumentTreeSelector(this);

		mIsLandscape = (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE);
		if (mIsLandscape) {
			if (Build.VERSION.SDK_INT >= 9) {
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
			} else {
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
			}
		} else {
			if (Build.VERSION.SDK_INT >= 9) {
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
			} else {
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
			}
		}

		WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
		setContentView(R.layout.usersymbol_edit);

		final MaterialToolbar toolbar = findViewById(R.id.usersymbol_toolbar);
		if (toolbar != null) {
			setSupportActionBar(toolbar);
			toolbar.setTitle(R.string.dialog_usersymbol_edit_title);
			toolbar.setNavigationIcon(R.drawable.ic_pref_back);
			toolbar.setNavigationOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(final View v) {
					finish();
				}
			});
		}
		final View root = findViewById(R.id.usersymbol_edit_root);
		if (root != null && toolbar != null) {
			ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
				final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
				toolbar.setPadding(bars.left, bars.top, bars.right, 0);
				final android.view.ViewGroup.LayoutParams lp = toolbar.getLayoutParams();
				if (lp != null) {
					final int actionBarH = Math.round(56f * getResources().getDisplayMetrics().density);
					lp.height = actionBarH + bars.top;
					toolbar.setLayoutParams(lp);
				}
				v.setPadding(bars.left, 0, bars.right, bars.bottom);
				return insets;
			});
		}
	}

	@Override
	public boolean onCreateOptionsMenu(final Menu menu) {
		getMenuInflater().inflate(R.menu.menu_usersymbol_edit, menu);
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(@NonNull final MenuItem item) {
		final int id = item.getItemId();
		if (id == android.R.id.home) {
			finish();
			return true;
		}
		if (id == R.id.menu_usersymbol_export) {
			confirmAndExportUserSymbols();
			return true;
		}
		if (id == R.id.menu_usersymbol_import) {
			confirmAndImportUserSymbols();
			return true;
		}
		if (id == R.id.menu_usersymbol_initialize) {
			confirmAndInitializeUserSymbols();
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	private void confirmAndExportUserSymbols() {
		new AlertDialog.Builder(this)
				.setTitle(R.string.preference_hyperwnn_export_usersymbol_title)
				.setMessage(R.string.dialog_hyperwnn_export_usersymbol_message)
				.setPositiveButton(R.string.dialog_button_ok, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(final DialogInterface dialog, final int which) {
						final MyDocumentFolderSelector folder = new MyDocumentFolderSelector(UserSymbolEdit.this);
						folder.setDocumentTreeSelector(mDocumentTreeSelector)
								.setInitialDirectory(DIR_NAME)
								.setSelected((resultCode, dir) -> {
									if (dir != null) {
										try {
											if (HyperWnnJAJP.getInstance() == null) {
												new HyperWnnJAJP(UserSymbolEdit.this);
											}
											SymbolList.copyUserSymbolDicResourceToExternalStorageDirectory(UserSymbolEdit.this, false);
											SymbolList.exportUserSymbolDicFile(UserSymbolEdit.this, dir.getUri());
											Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_export_usersymbol_success, Toast.LENGTH_LONG).show();
											return;
										} catch (final Exception e) {
											Log.w(TAG, "export failed", e);
										}
									}
									Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_export_usersymbol_failed, Toast.LENGTH_LONG).show();
								})
								.setUnselected((resultCode) -> {
								})
								.setWrite(false)
								.setCreateFolder(true)
								.select();
					}
				})
				.setNegativeButton(R.string.dialog_button_cancel, null)
				.show();
	}

	private void confirmAndImportUserSymbols() {
		new AlertDialog.Builder(this)
				.setTitle(R.string.preference_hyperwnn_import_usersymbol_title)
				.setMessage(R.string.dialog_hyperwnn_import_usersymbol_message)
				.setPositiveButton(R.string.dialog_button_ok, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(final DialogInterface dialog, final int which) {
						final MyDocumentFolderSelector folder = new MyDocumentFolderSelector(UserSymbolEdit.this);
						folder.setDocumentTreeSelector(mDocumentTreeSelector)
								.setInitialDirectory(DIR_NAME)
								.setSelected((resultCode, dir) -> {
									if (dir != null) {
										try {
											SymbolList.importUserSymbolDicFile(UserSymbolEdit.this, dir.getUri());
											SymbolList.copyUserSymbolDicResourceToExternalStorageDirectory(UserSymbolEdit.this, false);
											if (HyperWnnJAJP.getInstance() == null) {
												new HyperWnnJAJP(UserSymbolEdit.this);
											}
											if (HyperWnnJAJP.getInstance().reloadSymbol()) {
												Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_import_usersymbol_success, Toast.LENGTH_LONG).show();
												return;
											}
										} catch (final Exception e) {
											Log.w(TAG, "import failed", e);
										}
									}
									Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_import_usersymbol_failed, Toast.LENGTH_LONG).show();
								})
								.setUnselected((resultCode) -> {
								})
								.setWrite(false)
								.setCreateFolder(true)
								.select();
					}
				})
				.setNegativeButton(R.string.dialog_button_cancel, null)
				.show();
	}

	private void confirmAndInitializeUserSymbols() {
		new AlertDialog.Builder(this)
				.setTitle(R.string.preference_hyperwnn_initialize_usersymbol_title)
				.setMessage(R.string.dialog_hyperwnn_initialize_usersymbol_message)
				.setPositiveButton(R.string.dialog_button_ok, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(final DialogInterface dialog, final int which) {
						SymbolList.copyUserSymbolDicResourceToExternalStorageDirectory(UserSymbolEdit.this, true);
						if (HyperWnnJAJP.getInstance() == null) {
							new HyperWnnJAJP(UserSymbolEdit.this);
						}
						if (HyperWnnJAJP.getInstance().reloadSymbol()) {
							Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_initialize_usersymbol_success, Toast.LENGTH_LONG).show();
						} else {
							Toast.makeText(UserSymbolEdit.this, R.string.preference_hyperwnn_initialize_usersymbol_failed, Toast.LENGTH_LONG).show();
						}
					}
				})
				.setNegativeButton(R.string.dialog_button_cancel, null)
				.show();
	}

	@Override
	public void onClick(final View v) {
		if (v.getId() == R.id.dialog_button_close) {
			finish();
		}
	}
}
