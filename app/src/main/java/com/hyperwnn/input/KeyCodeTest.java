/**
 * ◇
 */
package com.hyperwnn.input;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

/**
 * Hardware keypad / keycode diagnostic test screen.
 * Captures key events both directly via {@link #dispatchKeyEvent(KeyEvent)} and via explicit
 * broadcasts from {@link HyperWnn} when the IME intercepts keys first.
 *
 * @author gorry
 */
public class KeyCodeTest extends AppCompatActivity implements View.OnClickListener {

	public static final String ACTION_KEYCODE_TEST = "com.hyperwnn.input.HYPERWNN_KEYCODETEST_ACTION";

	private static final String TAG = "KeyCodeTest";
	private static final boolean I = true;

	private Button mClearLogButton;
	private Button mCopyLogButton;
	private Button mCloseButton;
	private EditText mKeycodeText;
	private TextView mKeycodeLog;
	private ScrollView mKeycodeScrollView;

	private final Handler mHandler = new Handler(Looper.getMainLooper());
	private IntentFilter mIntentFilter;
	private MyBroadcastReceiver mReceiver = null;

	// Deduplicate identical physical events observed by both IME and Activity
	private int mLastAction = -1;
	private int mLastKeyCode = -1;
	private long mLastEventTime = -1L;

	@Override
	public void onCreate(final Bundle icicle) {
		if (I) Log.i(TAG, "onCreate()");
		ThemeHelper.applyActivityThemeMode(this);
		super.onCreate(icicle);

		setTitle(R.string.dialog_keycode_test_title);
		setContentView(R.layout.keycode_test);

		mKeycodeScrollView = findViewById(R.id.keycode_scrollview);
		mKeycodeLog = findViewById(R.id.keycode_log);
		mKeycodeText = findViewById(R.id.keycode_text);

		mClearLogButton = findViewById(R.id.dialog_button_clearlog);
		mClearLogButton.setOnClickListener(this);

		mCopyLogButton = findViewById(R.id.dialog_button_copylog);
		mCopyLogButton.setOnClickListener(this);

		mCloseButton = findViewById(R.id.dialog_button_close);
		mCloseButton.setOnClickListener(this);
	}

	@Override
	protected void onResume() {
		if (I) Log.i(TAG, "onResume()");
		super.onResume();

		myRegisterReceiver();

		if (mKeycodeText != null) {
			mKeycodeText.requestFocus();
		}
		mHandler.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || mKeycodeText == null) {
					return;
				}
				final InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (manager != null) {
					manager.showSoftInput(mKeycodeText, InputMethodManager.SHOW_IMPLICIT);
				}
			}
		}, 200);
	}

	@Override
	protected void onPause() {
		if (I) Log.i(TAG, "onPause()");
		mHandler.removeCallbacksAndMessages(null);

		if (mKeycodeText != null) {
			final InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
			if (imm != null) {
				imm.hideSoftInputFromWindow(mKeycodeText.getWindowToken(), 0);
			}
		}

		myUnregisterReceiver();
		super.onPause();
	}

	@Override
	public void onDestroy() {
		if (I) Log.i(TAG, "onDestroy()");
		myUnregisterReceiver();
		super.onDestroy();
	}

	@Override
	public boolean dispatchKeyEvent(final KeyEvent event) {
		if (event != null) {
			final int action = event.getAction();
			if (action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP) {
				final int keyCode = event.getKeyCode();
				final String name = KeyEvent.keyCodeToString(keyCode);
				final String msg;
				if (action == KeyEvent.ACTION_DOWN) {
					msg = String.format("Down: %s (code=%d/0x%02X, scan=0x%02X, meta=0x%X, char=0x%X)",
							name, keyCode, keyCode, event.getScanCode(), event.getMetaState(), event.getUnicodeChar());
				} else {
					msg = String.format("Up:   %s (code=%d/0x%02X, scan=0x%02X)",
							name, keyCode, keyCode, event.getScanCode());
				}
				appendLogDedup(action, keyCode, event.getEventTime(), msg);
			}
		}
		return super.dispatchKeyEvent(event);
	}

	private void appendLogDedup(final int action, final int keyCode, final long eventTime, final String message) {
		if (message == null || mKeycodeLog == null) {
			return;
		}
		if (eventTime > 0L && action == mLastAction && keyCode == mLastKeyCode && eventTime == mLastEventTime) {
			return;
		}
		mLastAction = action;
		mLastKeyCode = keyCode;
		mLastEventTime = eventTime;

		if (mKeycodeLog.length() > 0) {
			mKeycodeLog.append("\n");
		}
		mKeycodeLog.append(message);
		if (mKeycodeScrollView != null) {
			mKeycodeScrollView.post(new Runnable() {
				@Override
				public void run() {
					if (mKeycodeScrollView != null) {
						mKeycodeScrollView.fullScroll(View.FOCUS_DOWN);
					}
				}
			});
		}
	}

	/** @see android.view.View.OnClickListener */
	@Override
	public void onClick(final View v) {
		final int id = v.getId();
		if (id == R.id.dialog_button_close) {
			finish();
		} else if (id == R.id.dialog_button_clearlog) {
			mKeycodeText.setText("");
			mKeycodeLog.setText("");
			mKeycodeScrollView.scrollTo(0, 0);
		} else if (id == R.id.dialog_button_copylog) {
			final ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
			if (cm != null) {
				cm.setPrimaryClip(ClipData.newPlainText("HyperWnn KeyCodeTest", mKeycodeLog.getText()));
				Toast.makeText(this, R.string.dialog_button_copylog, Toast.LENGTH_SHORT).show();
			}
		}
	}

	private class MyBroadcastReceiver extends BroadcastReceiver {
		@Override
		public void onReceive(final Context context, final Intent intent) {
			if (intent == null) {
				return;
			}
			final String message = intent.getStringExtra("message");
			final int action = intent.getIntExtra("action", -1);
			final int keyCode = intent.getIntExtra("keyCode", -1);
			final long eventTime = intent.getLongExtra("eventTime", -1L);
			appendLogDedup(action, keyCode, eventTime, message);
		}
	}

	@SuppressLint("UnspecifiedRegisterReceiverFlag")
	private void myRegisterReceiver() {
		if (mReceiver == null) {
			mReceiver = new MyBroadcastReceiver();
			mIntentFilter = new IntentFilter(ACTION_KEYCODE_TEST);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
				registerReceiver(mReceiver, mIntentFilter, Context.RECEIVER_NOT_EXPORTED);
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				registerReceiver(mReceiver, mIntentFilter, Context.RECEIVER_EXPORTED);
			} else {
				registerReceiver(mReceiver, mIntentFilter);
			}
		}
		HyperWnn.setKeyCodeTestMode(true);
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
		pref.edit().putBoolean("keycode_test", true).apply();
	}

	private void myUnregisterReceiver() {
		HyperWnn.setKeyCodeTestMode(false);
		final SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
		pref.edit().putBoolean("keycode_test", false).apply();

		if (mReceiver != null) {
			try {
				unregisterReceiver(mReceiver);
			} catch (final Exception ignored) {
			}
			mReceiver = null;
		}
	}
}
