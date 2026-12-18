package net.gorry.android.input.nicownng;

import android.content.SharedPreferences;
import android.view.KeyEvent;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Unit tests for CustomHardKeyHook state machine and DefaultPreferencesInitializer.
 */
public class CustomHardKeyAndDefaultsTest {

	private static final class RecordingCallback implements CustomHardKeyHook.Callback {
		Runnable scheduledRunnable;
		long scheduledDelayMs = -1;
		int cancelCount = 0;
		final List<String> events = new ArrayList<>();

		@Override
		public void scheduleLongPress(final Runnable action, final long delayMs) {
			scheduledRunnable = action;
			scheduledDelayMs = delayMs;
		}

		@Override
		public void cancelLongPress(final Runnable action) {
			if (scheduledRunnable == action) {
				scheduledRunnable = null;
				cancelCount++;
			}
		}

		void triggerLongPress() {
			assertNotNull("Expected a scheduled long-press timer", scheduledRunnable);
			final Runnable r = scheduledRunnable;
			scheduledRunnable = null;
			r.run();
		}

		@Override
		public void onSendVirtualKey(final int keyCode) {
			events.add("VIRTUAL:" + keyCode);
		}

		@Override
		public void onSendShiftKeyDown() {
			events.add("SHIFT_DOWN");
		}

		@Override
		public void onSendShiftKeyUp() {
			events.add("SHIFT_UP");
		}

		@Override
		public void onCycleInputMode() {
			events.add("CYCLE_MODE");
		}

		@Override
		public void onDispatchOriginalShortPress(final int keyCode, final KeyEvent originalDownEvent) {
			events.add("ORIG_SHORT:" + keyCode);
		}

		@Override
		public void onDispatchOriginalBackLongPress(final KeyEvent originalDownEvent) {
			events.add("ORIG_BACK_LONG");
		}
	}

	private static final class InMemorySharedPreferences implements SharedPreferences {
		final Map<String, Object> data = new HashMap<>();

		@Override public Map<String, ?> getAll() { return new HashMap<>(data); }
		@Override public String getString(String key, String defValue) {
			Object v = data.get(key);
			return (v instanceof String) ? (String) v : defValue;
		}
		@Override public Set<String> getStringSet(String key, Set<String> defValues) { return defValues; }
		@Override public int getInt(String key, int defValue) {
			Object v = data.get(key);
			return (v instanceof Integer) ? (Integer) v : defValue;
		}
		@Override public long getLong(String key, long defValue) {
			Object v = data.get(key);
			return (v instanceof Long) ? (Long) v : defValue;
		}
		@Override public float getFloat(String key, float defValue) {
			Object v = data.get(key);
			return (v instanceof Float) ? (Float) v : defValue;
		}
		@Override public boolean getBoolean(String key, boolean defValue) {
			Object v = data.get(key);
			return (v instanceof Boolean) ? (Boolean) v : defValue;
		}
		@Override public boolean contains(String key) { return data.containsKey(key); }
		@Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
		@Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}

		@Override
		public Editor edit() {
			return new Editor() {
				final Map<String, Object> staged = new HashMap<>();
				@Override public Editor putString(String key, String value) { staged.put(key, value); return this; }
				@Override public Editor putStringSet(String key, Set<String> values) { staged.put(key, values); return this; }
				@Override public Editor putInt(String key, int value) { staged.put(key, value); return this; }
				@Override public Editor putLong(String key, long value) { staged.put(key, value); return this; }
				@Override public Editor putFloat(String key, float value) { staged.put(key, value); return this; }
				@Override public Editor putBoolean(String key, boolean value) { staged.put(key, value); return this; }
				@Override public Editor remove(String key) { staged.put(key, null); return this; }
				@Override public Editor clear() { data.clear(); staged.clear(); return this; }
				@Override public boolean commit() { apply(); return true; }
				@Override public void apply() {
					for (Map.Entry<String, Object> e : staged.entrySet()) {
						if (e.getValue() == null) {
							data.remove(e.getKey());
						} else {
							data.put(e.getKey(), e.getValue());
						}
					}
					staged.clear();
				}
			};
		}
	}

	@Test
	public void testStarLongPressEnterAndShortPressOriginal() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Long press STAR -> ENTER
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, true));
		assertEquals(500L, cb.scheduledDelayMs);
		cb.triggerLongPress();
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_STAR, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_ENTER, cb.events.get(0));

		// Short press STAR -> original STAR
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_STAR, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("ORIG_SHORT:" + KeyEvent.KEYCODE_STAR, cb.events.get(0));
	}

	@Test
	public void testBackShortPressDelAndLongPressOriginalBack() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Short press BACK -> DEL
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_BACK, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_DEL, cb.events.get(0));

		// Long press BACK -> normal BACK
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true));
		cb.triggerLongPress();
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_BACK, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("ORIG_BACK_LONG", cb.events.get(0));
	}

	@Test
	public void testMenuShortModeAndLongShift() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Short press MENU -> cycle input mode
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_MENU, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("CYCLE_MODE", cb.events.get(0));

		// Long press MENU -> SHIFT_DOWN while held, SHIFT_UP on release
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, true));
		cb.triggerLongPress();
		assertEquals(1, cb.events.size());
		assertEquals("SHIFT_DOWN", cb.events.get(0));
		// Pressing DPAD_RIGHT while holding MENU Shift must pass through without dropping Shift
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, null, true));
		assertFalse(hook.onKeyUp(KeyEvent.KEYCODE_DPAD_RIGHT, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_MENU, null, true));
		assertEquals(2, cb.events.size());
		assertEquals("SHIFT_UP", cb.events.get(1));
	}

	@Test
	public void testZeroLongPressSpaceAndFastRollover() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Long press 0 -> SPACE
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_0, null, true));
		cb.triggerLongPress();
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_0, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_SPACE, cb.events.get(0));

		// Fast rollover: press 0, then press 2 before releasing 0
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_0, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_2, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("ORIG_SHORT:" + KeyEvent.KEYCODE_0, cb.events.get(0));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_0, null, true));
		// Must not double-fire 0 on release
		assertEquals(1, cb.events.size());
	}

	@Test
	public void testDisabledFlagsAndHiddenKeyboardPassThrough() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Hidden input view -> never consume
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, false));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, false));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, false));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_0, null, false));

		// Timeout clamping (150..1000) and disabling individual switches
		hook.updateConfig(false, false, true, false, false, 50);
		assertEquals(150, hook.getLongPressTimeoutMs());
		hook.updateConfig(false, false, true, false, false, 2000);
		assertEquals(1000, hook.getLongPressTimeoutMs());

		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_0, null, true));

		// Menu short-only triggers immediately on down without timer
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, true));
		assertNull(cb.scheduledRunnable);
		assertEquals(1, cb.events.size());
		assertEquals("CYCLE_MODE", cb.events.get(0));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_MENU, null, true));
		assertEquals(1, cb.events.size());
	}

	@Test
	public void testDefaultPreferencesInitializerFullAndIdempotent() {
		final InMemorySharedPreferences prefs = new InMemorySharedPreferences();

		assertTrue(DefaultPreferencesInitializer.ensureDefaultsInitialized(prefs));

		// Verify key defaults from user XML
		assertFalse(prefs.getBoolean("auto_caps", true));
		assertTrue(prefs.getBoolean("autoforward_toggle_12key", false));
		assertTrue(prefs.getBoolean("autoforward_toggle_12key_portrait", false));
		assertTrue(prefs.getBoolean("autoforward_toggle_12key_landscape", false));
		assertEquals("2", prefs.getString("candidate_font_size", ""));
		assertEquals("3", prefs.getString("candidate_font_size_landscape", ""));
		assertEquals("2", prefs.getString("emoji_type", ""));
		assertEquals("1", prefs.getString("emoji_type_portrait", ""));
		assertEquals("4", prefs.getString("flick_sensitivity_mode", ""));
		assertEquals("input_normal", prefs.getString("input_mode", ""));
		assertEquals("1", prefs.getString("key_sound_vol", ""));
		assertEquals("keyboard_android_default", prefs.getString("keyboard_skin", ""));
		assertEquals("2", prefs.getString("mainview_height_mode2_portrait", ""));
		assertEquals("4", prefs.getString("mainview_height_mode2_landscape", ""));
		assertEquals("3", prefs.getString("qwerty_kana_mode3_landscape", ""));
		assertTrue(prefs.getBoolean("use_zenkaku_to_moji", false));
		assertFalse(prefs.getBoolean("use_zenkaku_to_moji_landscape", true));
		assertTrue(prefs.getBoolean("use_zenkaku_to_moji_portrait", false));

		// Verify new auto-cursor timeout defaults (1000ms)
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout", ""));
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout_portrait", ""));
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout_landscape", ""));

		// Verify new custom hard-key defaults (all ON, 500ms)
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_STAR_LONG_ENTER, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_MENU_LONG_SHIFT, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, false));
		assertEquals(500, prefs.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, -1));

		// Verify theme mode default & open_help_first & init flag
		assertEquals(ThemeHelper.MODE_SYSTEM, prefs.getString(ThemeHelper.PREF_THEME_MODE, ""));
		assertTrue(prefs.getBoolean("open_help_first", false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED, false));

		// Verify exact total key count: 191 XML keys + 3 timeout keys + 6 hardkey keys + app_theme_mode + open_help_first + init flag = 203
		assertEquals(203, prefs.getAll().size());

		// Simulate user changing values and running initializer again: must NOT overwrite
		prefs.edit()
				.putBoolean("autoforward_toggle_12key", false)
				.putString("autoforward_toggle_12key_timeout", "500")
				.putBoolean(CustomHardKeyHook.PREF_STAR_LONG_ENTER, false)
				.putInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, 300)
				.putString(ThemeHelper.PREF_THEME_MODE, ThemeHelper.MODE_DARK)
				.commit();

		assertFalse(DefaultPreferencesInitializer.ensureDefaultsInitialized(prefs));
		assertFalse(prefs.getBoolean("autoforward_toggle_12key", true));
		assertEquals("500", prefs.getString("autoforward_toggle_12key_timeout", ""));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_STAR_LONG_ENTER, true));
		assertEquals(300, prefs.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, -1));
		assertEquals(ThemeHelper.MODE_DARK, prefs.getString(ThemeHelper.PREF_THEME_MODE, ""));
	}

	@Test
	public void testThemeHelperManualAndSystemModes() {
		final int uiLight = android.content.res.Configuration.UI_MODE_NIGHT_NO;
		final int uiDark = android.content.res.Configuration.UI_MODE_NIGHT_YES;

		// System mode follows OS uiMode
		assertFalse(ThemeHelper.isDarkMode(ThemeHelper.MODE_SYSTEM, uiLight));
		assertTrue(ThemeHelper.isDarkMode(ThemeHelper.MODE_SYSTEM, uiDark));

		// Manual Light overrides OS dark
		assertFalse(ThemeHelper.isDarkMode(ThemeHelper.MODE_LIGHT, uiLight));
		assertFalse(ThemeHelper.isDarkMode(ThemeHelper.MODE_LIGHT, uiDark));

		// Manual Dark overrides OS light
		assertTrue(ThemeHelper.isDarkMode(ThemeHelper.MODE_DARK, uiLight));
		assertTrue(ThemeHelper.isDarkMode(ThemeHelper.MODE_DARK, uiDark));
	}
}
