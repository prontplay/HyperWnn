package com.hyperwnn.input;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;
import android.view.KeyEvent;

import org.junit.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class CenterKeyLongPressHelperTest {

	private static final class FakeScheduler implements CenterKeyLongPressHelper.Scheduler {
		Runnable pending;
		long lastDelayMs = -1L;
		int cancelCount = 0;

		@Override
		public void schedule(final Runnable action, final long delayMs) {
			pending = action;
			lastDelayMs = delayMs;
		}

		@Override
		public void cancel(final Runnable action) {
			if (pending == action) {
				pending = null;
			}
			cancelCount++;
		}

		void fire() {
			final Runnable r = pending;
			pending = null;
			if (r != null) {
				r.run();
			}
		}
	}

	private static SharedPreferences fakePrefs(final Map<String, Object> map) {
		return (SharedPreferences) Proxy.newProxyInstance(
				SharedPreferences.class.getClassLoader(),
				new Class<?>[] { SharedPreferences.class },
				(proxy, method, args) -> {
					if ("getInt".equals(method.getName())) {
						final String key = (String) args[0];
						final int def = (Integer) args[1];
						if (!map.containsKey(key)) {
							return def;
						}
						final Object val = map.get(key);
						if (val instanceof Integer) {
							return val;
						}
						throw new ClassCastException("Not an int: " + key);
					}
					return null;
				});
	}

	@Test
	public void isCenterKey_recognizesSupportedCenterKeysOnly() {
		assertTrue(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_DPAD_CENTER));
		assertTrue(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_ENTER));
		assertTrue(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_NUMPAD_ENTER));
		assertFalse(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_DPAD_UP));
		assertFalse(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_BACK));
		assertFalse(CenterKeyLongPressHelper.isCenterKey(KeyEvent.KEYCODE_MENU));
	}

	@Test
	public void shortPress_runsShortActionOnceAndCancelsTimer() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);
		final AtomicInteger shortCount = new AtomicInteger();
		final AtomicInteger longCount = new AtomicInteger();

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 500, shortCount::incrementAndGet, longCount::incrementAndGet);
		assertTrue(helper.isTracking());
		assertNotNull(scheduler.pending);
		assertEquals(500L, scheduler.lastDelayMs);

		assertTrue(helper.onKeyUp(KeyEvent.KEYCODE_DPAD_CENTER));
		assertFalse(helper.isTracking());
		assertNull(scheduler.pending);
		assertEquals(1, shortCount.get());
		assertEquals(0, longCount.get());

		// Unmatched key up is ignored
		assertFalse(helper.onKeyUp(KeyEvent.KEYCODE_DPAD_CENTER));
		assertEquals(1, shortCount.get());
	}

	@Test
	public void longPress_absorbsRepeatsBeforeAndAfterFireAndSkipsShortAction() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);
		final AtomicInteger shortCount = new AtomicInteger();
		final AtomicInteger longCount = new AtomicInteger();

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 450, shortCount::incrementAndGet, longCount::incrementAndGet);
		assertTrue(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_CENTER, 1));
		assertTrue(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_CENTER, 2));
		assertEquals(0, shortCount.get());
		assertEquals(0, longCount.get());

		// Timer fires while still held
		scheduler.fire();
		assertEquals(1, longCount.get());
		assertEquals(0, shortCount.get());
		// Still tracking until key-up so trailing repeats are swallowed
		assertTrue(helper.isTracking());
		assertTrue(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_CENTER, 3));
		assertTrue(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_CENTER, 4));
		assertEquals(1, longCount.get());
		assertEquals(0, shortCount.get());

		// Key release consumes event without running shortAction
		assertTrue(helper.onKeyUp(KeyEvent.KEYCODE_DPAD_CENTER));
		assertFalse(helper.isTracking());
		assertEquals(1, longCount.get());
		assertEquals(0, shortCount.get());
	}

	@Test
	public void otherKeyDuringHold_cancelsPendingLongPress() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);
		final AtomicInteger shortCount = new AtomicInteger();
		final AtomicInteger longCount = new AtomicInteger();

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 500, shortCount::incrementAndGet, longCount::incrementAndGet);
		assertFalse(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_DOWN, 0));
		assertFalse(helper.isTracking());
		assertNull(scheduler.pending);

		// Late fire or release must do nothing
		scheduler.fire();
		assertFalse(helper.onKeyUp(KeyEvent.KEYCODE_DPAD_CENTER));
		assertEquals(0, shortCount.get());
		assertEquals(0, longCount.get());
	}

	@Test
	public void freshPressOfSameKeyDuringTracking_cancelsAndLetsCallerHandle() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);
		final AtomicInteger shortCount = new AtomicInteger();
		final AtomicInteger longCount = new AtomicInteger();

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 500, shortCount::incrementAndGet, longCount::incrementAndGet);
		assertFalse(helper.consumeRepeatIfTracking(KeyEvent.KEYCODE_DPAD_CENTER, 0));
		assertFalse(helper.isTracking());
		assertNull(scheduler.pending);
		assertEquals(0, shortCount.get());
		assertEquals(0, longCount.get());
	}

	@Test
	public void cancel_resetsStateAndPreventsCallbacks() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);
		final AtomicInteger shortCount = new AtomicInteger();
		final AtomicInteger longCount = new AtomicInteger();

		helper.beginLongPress(KeyEvent.KEYCODE_ENTER, 500, shortCount::incrementAndGet, longCount::incrementAndGet);
		helper.cancel();
		assertFalse(helper.isTracking());
		assertNull(scheduler.pending);
		assertFalse(helper.onKeyUp(KeyEvent.KEYCODE_ENTER));
		assertEquals(0, shortCount.get());
		assertEquals(0, longCount.get());
	}

	@Test
	public void resolveTimeoutMs_handlesNullDefaultsClampingAndTypeMismatch() {
		assertEquals(CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS, CenterKeyLongPressHelper.resolveTimeoutMs(null));

		final Map<String, Object> empty = new HashMap<>();
		assertEquals(CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS, CenterKeyLongPressHelper.resolveTimeoutMs(fakePrefs(empty)));

		final Map<String, Object> low = new HashMap<>();
		low.put(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, 50);
		assertEquals(CustomHardKeyHook.MIN_LONGPRESS_TIMEOUT_MS, CenterKeyLongPressHelper.resolveTimeoutMs(fakePrefs(low)));

		final Map<String, Object> high = new HashMap<>();
		high.put(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, 2500);
		assertEquals(CustomHardKeyHook.MAX_LONGPRESS_TIMEOUT_MS, CenterKeyLongPressHelper.resolveTimeoutMs(fakePrefs(high)));

		final Map<String, Object> normal = new HashMap<>();
		normal.put(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, 350);
		assertEquals(350, CenterKeyLongPressHelper.resolveTimeoutMs(fakePrefs(normal)));

		final Map<String, Object> wrongType = new HashMap<>();
		wrongType.put(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, "500");
		assertEquals(CustomHardKeyHook.DEFAULT_LONGPRESS_TIMEOUT_MS, CenterKeyLongPressHelper.resolveTimeoutMs(fakePrefs(wrongType)));
	}

	@Test
	public void beginLongPress_clampsDelayPassedToScheduler() {
		final FakeScheduler scheduler = new FakeScheduler();
		final CenterKeyLongPressHelper helper = new CenterKeyLongPressHelper(scheduler);

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 10, null, null);
		assertEquals(CustomHardKeyHook.MIN_LONGPRESS_TIMEOUT_MS, scheduler.lastDelayMs);

		helper.beginLongPress(KeyEvent.KEYCODE_DPAD_CENTER, 5000, null, null);
		assertEquals(CustomHardKeyHook.MAX_LONGPRESS_TIMEOUT_MS, scheduler.lastDelayMs);
	}

	@Test
	public void symbolPickerAndMiniBarMenu_haveNoToastsAndWireKeyUp() throws Exception {
		final File symbolFile = findSourceFile("app/src/main/java/com/hyperwnn/input/SymbolPickerView.java");
		final File miniBarFile = findSourceFile("app/src/main/java/com/hyperwnn/input/MiniBarMenuView.java");
		final String symbolSrc = new String(Files.readAllBytes(symbolFile.toPath()), StandardCharsets.UTF_8);
		final String miniBarSrc = new String(Files.readAllBytes(miniBarFile.toPath()), StandardCharsets.UTF_8);

		assertFalse("SymbolPickerView should not show Toast", symbolSrc.contains("Toast.makeText"));
		assertFalse("SymbolPickerView should not import Toast", symbolSrc.contains("import android.widget.Toast;"));
		assertFalse("MiniBarMenuView should not show Toast", miniBarSrc.contains("Toast.makeText"));
		assertFalse("MiniBarMenuView should not import Toast", miniBarSrc.contains("import android.widget.Toast;"));

		assertTrue(symbolSrc.contains("handleKeyDown(final int keyCode, final int repeatCount)"));
		assertTrue(symbolSrc.contains("handleKeyUp(final int keyCode)"));
		assertTrue(miniBarSrc.contains("handleKeyDown(final int keyCode, final int repeatCount)"));
		assertTrue(miniBarSrc.contains("handleKeyUp(final int keyCode)"));

		// Verify consumeRepeatIfTracking precedes clip overlay check in MiniBarMenuView
		final int repeatIdx = miniBarSrc.indexOf("mCenterKeyLongPress.consumeRepeatIfTracking(keyCode, repeatCount)");
		final int overlayIdx = miniBarSrc.indexOf("if (isClipActionMenuShowing())");
		assertTrue(repeatIdx > 0 && overlayIdx > repeatIdx);
	}

	private static File findSourceFile(final String repoRelativePath) {
		final File direct = new File(repoRelativePath);
		if (direct.exists()) {
			return direct;
		}
		final File fromApp = new File("..", repoRelativePath);
		if (fromApp.exists()) {
			return fromApp;
		}
		throw new AssertionError("Cannot locate source file: " + repoRelativePath + " (cwd=" + new File(".").getAbsolutePath() + ")");
	}
}
