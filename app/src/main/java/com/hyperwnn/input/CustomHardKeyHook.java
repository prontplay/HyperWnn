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

import android.view.KeyEvent;

/**
 * State machine for custom physical hard-key hooks while the IME input view is shown.
 *
 * Supported mappings:
 * - KEYCODE_BACK short press -> KEYCODE_DEL (optional long press -> normal KEYCODE_BACK)
 * - KEYCODE_MENU short press -> cycle input mode (hiragana / alphabet / number)
 * - KEYCODE_MENU long press -> show input mode popup menu (same as long-pressing あA1)
 * - KEYCODE_0 long press -> KEYCODE_SPACE
 * - KEYCODE_CALL short press -> reverse toggle (e.g. か→こ)
 * - KEYCODE_CALL long press -> KEYCODE_SHIFT_LEFT (held until CALL release)
 */
public class CustomHardKeyHook {
	public static final String PREF_BACK_SHORT_DEL = "custom_hardkey_back_short_del";
	public static final String PREF_BACK_LONG_BACK = "custom_hardkey_back_long_back";
	public static final String PREF_MENU_SHORT_MODE = "custom_hardkey_menu_short_mode";
	public static final String PREF_MENU_LONG_MODE_MENU = "custom_hardkey_menu_long_mode_menu";
	public static final String PREF_ZERO_LONG_SPACE = "custom_hardkey_zero_long_space";
	public static final String PREF_CALL_SHORT_REVERSE = "custom_hardkey_call_short_reverse";
	public static final String PREF_CALL_LONG_SHIFT = "custom_hardkey_call_long_shift";
	public static final String PREF_CALL_LONG_SHIFT_LATCH = "custom_hardkey_call_long_shift_latch";
	public static final String PREF_LONGPRESS_TIMEOUT = "custom_hardkey_longpress_timeout";

	public static final int MIN_LONGPRESS_TIMEOUT_MS = 150;
	public static final int MAX_LONGPRESS_TIMEOUT_MS = 1000;
	public static final int DEFAULT_LONGPRESS_TIMEOUT_MS = 500;

	public interface Callback {
		void scheduleLongPress(Runnable action, long delayMs);
		void cancelLongPress(Runnable action);
		void onSendVirtualKey(int keyCode);
		void onSendShiftKeyDown();
		void onSendShiftKeyUp();
		void onCycleInputMode();
		void onShowInputModeMenu();
		void onReverseToggle();
		void onDispatchOriginalShortPress(int keyCode, KeyEvent originalDownEvent);
		void onDispatchOriginalBackLongPress(KeyEvent originalDownEvent);
	}

	private final Callback mCallback;

	private boolean mBackShortDelEnabled = true;
	private boolean mBackLongBackEnabled = true;
	private boolean mMenuShortModeEnabled = true;
	private boolean mMenuLongModeMenuEnabled = true;
	private boolean mZeroLongSpaceEnabled = true;
	private boolean mCallShortReverseEnabled = true;
	private boolean mCallLongShiftEnabled = true;
	private boolean mCallLongShiftLatchEnabled = true;
	private int mLongPressTimeoutMs = DEFAULT_LONGPRESS_TIMEOUT_MS;

	private static final int NO_KEY = -1;
	private int mActiveKeyCode = NO_KEY;
	private KeyEvent mActiveDownEvent = null;
	private boolean mLongPressFired = false;
	private boolean mShortPressFlushed = false;
	private boolean mShiftHeldByCall = false;
	private boolean mShiftUsedWhileHeld = false;
	private boolean mShiftLatchedByCall = false;

	private final Runnable mLongPressRunnable = new Runnable() {
		@Override
		public void run() {
			handleLongPressTimeout();
		}
	};

	public CustomHardKeyHook(final Callback callback) {
		mCallback = callback;
	}

	/**
	 * Returns {@code true} while virtual Shift triggered by CALL long-press is active
	 * (either currently held down or latched for one-handed input).
	 */
	public boolean isShiftActive() {
		return mShiftHeldByCall || mShiftLatchedByCall;
	}

	/**
	 * Releases one-handed latched Shift if active (does not affect currently held CALL Shift).
	 */
	public void clearLatchedShift() {
		if (mShiftLatchedByCall) {
			mShiftLatchedByCall = false;
			if (!mShiftHeldByCall) {
				mCallback.onSendShiftKeyUp();
			}
		}
	}

	public static int clampTimeout(final int timeoutMs) {
		if (timeoutMs < MIN_LONGPRESS_TIMEOUT_MS) {
			return MIN_LONGPRESS_TIMEOUT_MS;
		}
		if (timeoutMs > MAX_LONGPRESS_TIMEOUT_MS) {
			return MAX_LONGPRESS_TIMEOUT_MS;
		}
		return timeoutMs;
	}

	public void updateConfig(
			final boolean backShortDel,
			final boolean menuShortMode,
			final boolean menuLongModeMenu,
			final boolean zeroLongSpace,
			final boolean callShortReverse,
			final boolean callLongShift,
			final int longPressTimeoutMs) {
		updateConfig(
				backShortDel,
				true,
				menuShortMode,
				menuLongModeMenu,
				zeroLongSpace,
				callShortReverse,
				callLongShift,
				true,
				longPressTimeoutMs);
	}

	public void updateConfig(
			final boolean backShortDel,
			final boolean menuShortMode,
			final boolean menuLongModeMenu,
			final boolean zeroLongSpace,
			final boolean callShortReverse,
			final boolean callLongShift,
			final boolean callLongShiftLatch,
			final int longPressTimeoutMs) {
		updateConfig(
				backShortDel,
				true,
				menuShortMode,
				menuLongModeMenu,
				zeroLongSpace,
				callShortReverse,
				callLongShift,
				callLongShiftLatch,
				longPressTimeoutMs);
	}

	public void updateConfig(
			final boolean backShortDel,
			final boolean backLongBack,
			final boolean menuShortMode,
			final boolean menuLongModeMenu,
			final boolean zeroLongSpace,
			final boolean callShortReverse,
			final boolean callLongShift,
			final boolean callLongShiftLatch,
			final int longPressTimeoutMs) {
		mBackShortDelEnabled = backShortDel;
		mBackLongBackEnabled = backLongBack;
		mMenuShortModeEnabled = menuShortMode;
		mMenuLongModeMenuEnabled = menuLongModeMenu;
		mZeroLongSpaceEnabled = zeroLongSpace;
		mCallShortReverseEnabled = callShortReverse;
		mCallLongShiftEnabled = callLongShift;
		mCallLongShiftLatchEnabled = callLongShiftLatch;
		mLongPressTimeoutMs = clampTimeout(longPressTimeoutMs);
		if (!mCallLongShiftEnabled || !mCallLongShiftLatchEnabled) {
			clearLatchedShift();
		}
	}

	public boolean isBackLongBackEnabled() {
		return mBackLongBackEnabled;
	}

	public int getLongPressTimeoutMs() {
		return mLongPressTimeoutMs;
	}

	private boolean isHookedKey(final int keyCode) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_BACK:
				return mBackShortDelEnabled;
			case KeyEvent.KEYCODE_MENU:
				return mMenuShortModeEnabled || mMenuLongModeMenuEnabled;
			case KeyEvent.KEYCODE_0:
				return mZeroLongSpaceEnabled;
			case KeyEvent.KEYCODE_CALL:
				return mCallShortReverseEnabled || mCallLongShiftEnabled;
			default:
				return false;
		}
	}

	/**
	 * Handle a physical key down event.
	 *
	 * @return {@code true} if the event was consumed by this hook.
	 */
	public boolean onKeyDown(final int keyCode, final KeyEvent event, final boolean isInputViewShown) {
		final int repeatCount = (event != null) ? event.getRepeatCount() : 0;
		return onKeyDown(keyCode, event, isInputViewShown, repeatCount);
	}

	boolean onKeyDown(final int keyCode, final KeyEvent event, final boolean isInputViewShown, final int repeatCount) {
		if (!isInputViewShown) {
			reset();
			return false;
		}

		// While CALL is being held down as Shift, keep tracking CALL and let other keys
		// pass through so they receive synthetic META_SHIFT_ON without clobbering mActiveKeyCode.
		if (mShiftHeldByCall && keyCode != KeyEvent.KEYCODE_CALL) {
			mShiftUsedWhileHeld = true;
			return false;
		}

		// While one-handed Shift is latched:
		// - pressing CALL again immediately releases Shift
		// - pressing ENTER / DPAD_CENTER / MENU releases latched Shift before normal handling
		if (mShiftLatchedByCall) {
			if (keyCode == KeyEvent.KEYCODE_CALL) {
				if (repeatCount == 0) {
					mShiftLatchedByCall = false;
					mActiveKeyCode = keyCode;
					mActiveDownEvent = event;
					mLongPressFired = false;
					mShortPressFlushed = true;
					mCallback.onSendShiftKeyUp();
				}
				return true;
			}
			if (keyCode == KeyEvent.KEYCODE_ENTER
					|| keyCode == KeyEvent.KEYCODE_DPAD_CENTER
					|| keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
					|| keyCode == KeyEvent.KEYCODE_MENU) {
				clearLatchedShift();
			}
		}

		// If another key is pressed while a hooked key is waiting for long-press
		// (fast rollover typing), flush the pending short-press first so key order is preserved.
		if (mActiveKeyCode != NO_KEY && mActiveKeyCode != keyCode && !mLongPressFired && !mShortPressFlushed) {
			flushPendingShortPress();
		}

		if (!isHookedKey(keyCode)) {
			return false;
		}

		if (repeatCount > 0) {
			// When BACK long-press normal Back is disabled, holding BACK repeats DEL.
			if (keyCode == KeyEvent.KEYCODE_BACK && mActiveKeyCode == keyCode
					&& mBackShortDelEnabled && !mBackLongBackEnabled) {
				mCallback.onSendVirtualKey(KeyEvent.KEYCODE_DEL);
				return true;
			}
			// Consume auto-repeat for currently tracked hooked key.
			return (mActiveKeyCode == keyCode);
		}

		// If BACK is configured for short-press DEL ONLY (long-press normal Back disabled),
		// trigger DEL immediately on key down with zero latency.
		if (keyCode == KeyEvent.KEYCODE_BACK && mBackShortDelEnabled && !mBackLongBackEnabled) {
			cancelTimerOnly();
			mActiveKeyCode = keyCode;
			mActiveDownEvent = event;
			mLongPressFired = false;
			mShortPressFlushed = true;
			mCallback.onSendVirtualKey(KeyEvent.KEYCODE_DEL);
			return true;
		}

		// If CALL is configured for short-press reverse toggle ONLY (no long-press Shift),
		// trigger immediately on key down for zero-latency reverse toggling.
		if (keyCode == KeyEvent.KEYCODE_CALL && mCallShortReverseEnabled && !mCallLongShiftEnabled) {
			cancelTimerOnly();
			mActiveKeyCode = keyCode;
			mActiveDownEvent = event;
			mLongPressFired = false;
			mShortPressFlushed = true;
			mCallback.onReverseToggle();
			return true;
		}

		// If MENU is configured for short-press mode switch ONLY (no long-press mode menu),
		// trigger immediately on key down and consume the matching key up.
		if (keyCode == KeyEvent.KEYCODE_MENU && mMenuShortModeEnabled && !mMenuLongModeMenuEnabled) {
			cancelTimerOnly();
			mActiveKeyCode = keyCode;
			mActiveDownEvent = event;
			mLongPressFired = false;
			mShortPressFlushed = true;
			mCallback.onCycleInputMode();
			return true;
		}

		cancelTimerOnly();
		mActiveKeyCode = keyCode;
		mActiveDownEvent = event;
		mLongPressFired = false;
		mShortPressFlushed = false;
		mCallback.scheduleLongPress(mLongPressRunnable, mLongPressTimeoutMs);
		return true;
	}

	/**
	 * Handle a physical key up event.
	 *
	 * @return {@code true} if the event was consumed by this hook.
	 */
	public boolean onKeyUp(final int keyCode, final KeyEvent event, final boolean isInputViewShown) {
		if (mActiveKeyCode != keyCode) {
			return false;
		}

		cancelTimerOnly();
		final KeyEvent downEvent = mActiveDownEvent;
		final boolean longFired = mLongPressFired;
		final boolean alreadyFlushed = mShortPressFlushed;
		final boolean shiftHeld = mShiftHeldByCall;
		final boolean shiftUsedWhileHeld = mShiftUsedWhileHeld;

		mActiveKeyCode = NO_KEY;
		mActiveDownEvent = null;
		mLongPressFired = false;
		mShortPressFlushed = false;
		mShiftHeldByCall = false;
		mShiftUsedWhileHeld = false;

		if (longFired) {
			if (keyCode == KeyEvent.KEYCODE_CALL && shiftHeld) {
				if (shiftUsedWhileHeld || !mCallLongShiftLatchEnabled) {
					// Hold-style Shift (or latch disabled): release Shift immediately on CALL up.
					mShiftLatchedByCall = false;
					mCallback.onSendShiftKeyUp();
				} else {
					// One-handed Shift: CALL was long-pressed and released alone -> keep Shift latched.
					mShiftLatchedByCall = true;
				}
			}
			return true;
		}

		if (alreadyFlushed) {
			return true;
		}

		if (!isInputViewShown) {
			return true;
		}

		dispatchShortPressAction(keyCode, downEvent);
		if (keyCode == KeyEvent.KEYCODE_BACK && mShiftLatchedByCall) {
			clearLatchedShift();
		}
		return true;
	}

	/**
	 * Cancel any pending timers and release held shift state when the IME closes or resets.
	 */
	public void reset() {
		cancelTimerOnly();
		final boolean releaseShift = mShiftHeldByCall || mShiftLatchedByCall;
		mActiveKeyCode = NO_KEY;
		mActiveDownEvent = null;
		mLongPressFired = false;
		mShortPressFlushed = false;
		mShiftHeldByCall = false;
		mShiftUsedWhileHeld = false;
		mShiftLatchedByCall = false;
		if (releaseShift) {
			mCallback.onSendShiftKeyUp();
		}
	}

	private void cancelTimerOnly() {
		mCallback.cancelLongPress(mLongPressRunnable);
	}

	private void flushPendingShortPress() {
		cancelTimerOnly();
		final int pendingKey = mActiveKeyCode;
		final KeyEvent downEvent = mActiveDownEvent;
		mShortPressFlushed = true;
		dispatchShortPressAction(pendingKey, downEvent);
	}

	private void handleLongPressTimeout() {
		if (mActiveKeyCode == NO_KEY || mShortPressFlushed || mLongPressFired) {
			return;
		}
		mLongPressFired = true;
		final int keyCode = mActiveKeyCode;
		final KeyEvent downEvent = mActiveDownEvent;

		switch (keyCode) {
			case KeyEvent.KEYCODE_0:
				if (mZeroLongSpaceEnabled) {
					mCallback.onSendVirtualKey(KeyEvent.KEYCODE_SPACE);
				}
				break;
			case KeyEvent.KEYCODE_MENU:
				if (mMenuLongModeMenuEnabled) {
					mCallback.onShowInputModeMenu();
				}
				break;
			case KeyEvent.KEYCODE_CALL:
				if (mCallLongShiftEnabled) {
					mShiftHeldByCall = true;
					mShiftUsedWhileHeld = false;
					mCallback.onSendShiftKeyDown();
				}
				break;
			case KeyEvent.KEYCODE_BACK:
				if (mBackShortDelEnabled && mBackLongBackEnabled) {
					mCallback.onDispatchOriginalBackLongPress(downEvent);
				}
				break;
			default:
				break;
		}
	}

	private void dispatchShortPressAction(final int keyCode, final KeyEvent downEvent) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_BACK:
				if (mBackShortDelEnabled) {
					mCallback.onSendVirtualKey(KeyEvent.KEYCODE_DEL);
				}
				break;
			case KeyEvent.KEYCODE_MENU:
				if (mMenuShortModeEnabled) {
					mCallback.onCycleInputMode();
				} else {
					mCallback.onDispatchOriginalShortPress(keyCode, downEvent);
				}
				break;
			case KeyEvent.KEYCODE_CALL:
				if (mCallShortReverseEnabled) {
					mCallback.onReverseToggle();
				} else {
					mCallback.onDispatchOriginalShortPress(keyCode, downEvent);
				}
				break;
			case KeyEvent.KEYCODE_0:
				mCallback.onDispatchOriginalShortPress(keyCode, downEvent);
				break;
			default:
				break;
		}
	}
}
