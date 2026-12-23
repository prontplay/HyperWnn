package com.hyperwnn.input;

import android.content.SharedPreferences;
import android.view.KeyEvent;

/**
 * Pure-Java state machine for distinguishing hardware center-key short press vs long press
 * inside inline IME views such as {@link SymbolPickerView} and {@link MiniBarMenuView}.
 *
 * Keeps the active key code until {@link #onKeyUp(int)} even after long-press fires so any
 * trailing OS key-repeat events emitted while the user keeps holding the key are absorbed.
 */
public class CenterKeyLongPressHelper {
	public interface Scheduler {
		void schedule(Runnable action, long delayMs);
		void cancel(Runnable action);
	}

	private static final int NO_KEY = -1;

	private final Scheduler mScheduler;
	private int mActiveKeyCode = NO_KEY;
	private boolean mLongPressFired = false;
	private Runnable mShortPressAction = null;
	private Runnable mLongPressAction = null;

	private final Runnable mTimeoutRunnable = new Runnable() {
		@Override
		public void run() {
			handleTimeout();
		}
	};

	public CenterKeyLongPressHelper(final Scheduler scheduler) {
		mScheduler = scheduler;
	}

	public static boolean isCenterKey(final int keyCode) {
		return keyCode == KeyEvent.KEYCODE_DPAD_CENTER
				|| keyCode == KeyEvent.KEYCODE_ENTER
				|| keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER;
	}

	public static int resolveTimeoutMs(final SharedPreferences pref) {
		if (pref == null) {
			return CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS;
		}
		try {
			final int raw = pref.getInt(
					CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT,
					CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS);
			return CustomHardKeyHook.clampTimeout(raw);
		} catch (final ClassCastException ignored) {
			return CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS;
		}
	}

	public boolean isTracking() {
		return mActiveKeyCode != NO_KEY;
	}

	/**
	 * Absorbs key-repeat events belonging to the currently tracked center key.
	 * If a different key or a fresh press ({@code repeatCount == 0}) arrives,
	 * cancels the pending long-press and returns {@code false} so the caller
	 * processes the new event normally.
	 */
	public boolean consumeRepeatIfTracking(final int keyCode, final int repeatCount) {
		if (mActiveKeyCode == NO_KEY) {
			return false;
		}
		if (keyCode == mActiveKeyCode && repeatCount > 0) {
			return true;
		}
		cancel();
		return false;
	}

	public void beginLongPress(
			final int keyCode,
			final long timeoutMs,
			final Runnable shortPressAction,
			final Runnable longPressAction) {
		cancel();
		mActiveKeyCode = keyCode;
		mLongPressFired = false;
		mShortPressAction = shortPressAction;
		mLongPressAction = longPressAction;
		mScheduler.schedule(mTimeoutRunnable, CustomHardKeyHook.clampTimeout((int) timeoutMs));
	}

	public boolean onKeyUp(final int keyCode) {
		if (mActiveKeyCode == NO_KEY || keyCode != mActiveKeyCode) {
			return false;
		}
		mScheduler.cancel(mTimeoutRunnable);
		final boolean firedLong = mLongPressFired;
		final Runnable shortAction = mShortPressAction;
		resetState();
		if (!firedLong && shortAction != null) {
			shortAction.run();
		}
		return true;
	}

	public void cancel() {
		mScheduler.cancel(mTimeoutRunnable);
		resetState();
	}

	private void handleTimeout() {
		if (mActiveKeyCode == NO_KEY || mLongPressFired) {
			return;
		}
		mLongPressFired = true;
		final Runnable longAction = mLongPressAction;
		mShortPressAction = null;
		mLongPressAction = null;
		// Keep mActiveKeyCode until onKeyUp so trailing key-repeat events are absorbed.
		if (longAction != null) {
			longAction.run();
		}
	}

	private void resetState() {
		mActiveKeyCode = NO_KEY;
		mLongPressFired = false;
		mShortPressAction = null;
		mLongPressAction = null;
	}
}
