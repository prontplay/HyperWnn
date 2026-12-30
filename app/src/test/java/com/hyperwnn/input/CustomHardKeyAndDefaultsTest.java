package com.hyperwnn.input;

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
		public void onShowInputModeMenu() {
			events.add("SHOW_MODE_MENU");
		}

		@Override
		public void onReverseToggle() {
			events.add("REVERSE_TOGGLE");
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
	public void testStarPassesThroughUnhooked() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// STAR is no longer hooked and passes directly to native IME handling
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, true));
		assertFalse(hook.onKeyUp(KeyEvent.KEYCODE_STAR, null, true));
		assertTrue(cb.events.isEmpty());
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
	public void testBackLongPressDisabledSendsDelImmediatelyWithoutLongPressBack() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);
		hook.updateConfig(true, false, true, true, true, true, true, true, 500);
		assertFalse(hook.isBackLongBackEnabled());

		// Short press BACK with long-press disabled -> immediate DEL on down, no timer scheduled
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true));
		assertNull(cb.scheduledRunnable);
		assertEquals(1, cb.events.size());
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_DEL, cb.events.get(0));

		// Releasing BACK must not double-fire DEL or dispatch normal BACK
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_BACK, null, true));
		assertEquals(1, cb.events.size());

		// Auto-repeat while holding BACK repeats DEL and never fires ORIG_BACK_LONG
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true, 0));
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true, 1));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_BACK, null, true));
		assertFalse(cb.events.contains("ORIG_BACK_LONG"));
		assertEquals(2, cb.events.size());
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_DEL, cb.events.get(0));
		assertEquals("VIRTUAL:" + KeyEvent.KEYCODE_DEL, cb.events.get(1));
	}

	@Test
	public void testMenuShortModeAndLongModeMenuDefault() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Short press MENU -> cycle input mode
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_MENU, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("CYCLE_MODE", cb.events.get(0));

		// Default long press MENU -> SHOW_MODE_MENU (same as あA1 long press), no Shift held
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_MENU, null, true));
		cb.triggerLongPress();
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_MENU, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("SHOW_MODE_MENU", cb.events.get(0));
	}

	@Test
	public void testCallShortReverseAndLongShift() {
		final RecordingCallback cb = new RecordingCallback();
		final CustomHardKeyHook hook = new CustomHardKeyHook(cb);

		// Hidden keyboard -> pass through CALL normally
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, false));

		// Short press CALL -> REVERSE_TOGGLE
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		assertNotNull(cb.scheduledRunnable);
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("REVERSE_TOGGLE", cb.events.get(0));

		// Hold-style long press CALL -> SHIFT_DOWN while held, SHIFT_UP on release when another key was used
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		cb.triggerLongPress();
		assertTrue(hook.isShiftActive());
		assertEquals(1, cb.events.size());
		assertEquals("SHIFT_DOWN", cb.events.get(0));
		// Pressing DPAD_RIGHT or another hooked key (KEYCODE_0) while holding CALL Shift passes through without dropping CALL tracking
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, null, true));
		assertFalse(hook.onKeyUp(KeyEvent.KEYCODE_DPAD_RIGHT, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_0, null, true));
		assertFalse(hook.onKeyUp(KeyEvent.KEYCODE_0, null, true));
		assertTrue(hook.isShiftActive());
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertFalse(hook.isShiftActive());
		assertEquals(2, cb.events.size());
		assertEquals("SHIFT_UP", cb.events.get(1));

		// One-handed long press CALL (released without pressing another key) -> stays latched until toggled off by CALL
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		cb.triggerLongPress();
		assertTrue(hook.isShiftActive());
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertTrue("One-handed CALL long-press should latch Shift", hook.isShiftActive());
		assertEquals(1, cb.events.size());
		// DPAD_LEFT passes through while latched Shift remains active
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_DPAD_LEFT, null, true));
		assertTrue(hook.isShiftActive());
		// Pressing CALL again releases latched Shift
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertFalse(hook.isShiftActive());
		assertEquals(2, cb.events.size());
		assertEquals("SHIFT_UP", cb.events.get(1));

		// When Shift long-press lock (latch) is disabled -> releasing solo CALL long press immediately releases Shift
		cb.events.clear();
		hook.updateConfig(true, true, true, true, true, true, false, 500);
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		cb.triggerLongPress();
		assertTrue(hook.isShiftActive());
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertFalse("With latch disabled, solo CALL release must not latch Shift", hook.isShiftActive());
		assertEquals(2, cb.events.size());
		assertEquals("SHIFT_DOWN", cb.events.get(0));
		assertEquals("SHIFT_UP", cb.events.get(1));
		hook.updateConfig(true, true, true, true, true, true, true, 500);

		// Fast rollover: press CALL then immediately press 2 -> flushes REVERSE_TOGGLE before 2
		cb.events.clear();
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_2, null, true));
		assertEquals(1, cb.events.size());
		assertEquals("REVERSE_TOGGLE", cb.events.get(0));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertEquals(1, cb.events.size());

		// CALL short-only (Shift disabled) -> immediate zero-latency reverse toggle on down
		cb.events.clear();
		hook.updateConfig(true, true, true, true, true, false, 500);
		assertTrue(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		assertNull(cb.scheduledRunnable);
		assertEquals(1, cb.events.size());
		assertEquals("REVERSE_TOGGLE", cb.events.get(0));
		assertTrue(hook.onKeyUp(KeyEvent.KEYCODE_CALL, null, true));
		assertEquals(1, cb.events.size());

		// Both CALL hooks disabled -> pass through
		cb.events.clear();
		hook.updateConfig(true, true, true, true, false, false, 500);
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));
		assertTrue(cb.events.isEmpty());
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
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, false));

		// Timeout clamping (150..1000) and disabling individual switches
		hook.updateConfig(false, true, false, false, false, false, 50);
		assertEquals(150, hook.getLongPressTimeoutMs());
		hook.updateConfig(false, true, false, false, false, false, 2000);
		assertEquals(1000, hook.getLongPressTimeoutMs());

		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_STAR, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_BACK, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_0, null, true));
		assertFalse(hook.onKeyDown(KeyEvent.KEYCODE_CALL, null, true));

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
		assertEquals("2", prefs.getString("candidate_font_size_landscape", ""));
		assertEquals("4", prefs.getString("emoji_type", ""));
		assertEquals("4", prefs.getString("emoji_type_portrait", ""));
		assertEquals("4", prefs.getString("emoji_type_landscape", ""));
		assertEquals("4", prefs.getString("flick_sensitivity_mode", ""));
		assertEquals("input_normal", prefs.getString("input_mode", ""));
		assertEquals("1", prefs.getString("key_sound_vol", ""));
		assertEquals("keyboard_android_default", prefs.getString("keyboard_skin", ""));
		assertEquals("2", prefs.getString("mainview_height_mode2_portrait", ""));
		assertEquals("2", prefs.getString("mainview_height_mode2_landscape", ""));
		assertEquals("0", prefs.getString("qwerty_kana_mode3_landscape", ""));
		assertTrue(prefs.getBoolean("use_zenkaku_to_moji", false));
		assertTrue(prefs.getBoolean("use_zenkaku_to_moji_landscape", false));
		assertTrue(prefs.getBoolean("use_zenkaku_to_moji_portrait", false));

		// Verify retired fullscreen key is no longer initialized
		assertFalse(prefs.contains("fullscreen"));

		// Verify new auto-cursor timeout defaults (1000ms)
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout", ""));
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout_portrait", ""));
		assertEquals("1000", prefs.getString("autoforward_toggle_12key_timeout_landscape", ""));

		// Verify custom hard-key defaults (all 8 ON, 500ms)
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, false));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, false));
		assertEquals(500, prefs.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, -1));

		// Verify software-keyboard candidate bar defaults (max 2 lines, default 1 line)
		assertEquals("1", prefs.getString("soft_nico_candidate_lines", ""));
		assertEquals("1", prefs.getString("soft_nico_candidate_lines_portrait", ""));
		assertEquals("1", prefs.getString("soft_nico_candidate_lines_landscape", ""));
		assertEquals("2", prefs.getString("soft_candidateview_height_mode2", ""));
		assertEquals("2", prefs.getString("soft_candidate_font_size", ""));
		assertTrue(prefs.getBoolean("soft_nico_candidate_vertical", false));
		assertFalse(prefs.getBoolean("soft_shrink_candidate_lines", true));
		assertTrue(prefs.getBoolean("soft_show_candidate_fulllist_button", false));

		// Verify theme mode default, open_help_first & init flags
		assertEquals(ThemeHelper.MODE_SYSTEM, prefs.getString(ThemeHelper.PREF_THEME_MODE, ""));
		assertTrue(prefs.getBoolean("open_help_first", false));
		assertFalse(prefs.getBoolean("different_pl", true));
		assertFalse(prefs.getBoolean("change_onhardkey", true));
		assertTrue(prefs.getBoolean(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY, false));
		assertEquals("2", prefs.getString("hidden_softkeyboard4", ""));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V2, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V3, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V4, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V5, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V6, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V7, false));

		// Verify exact total key count after adding PREF_BACK_LONG_BACK & V7 flag: 228 + 2 = 230
		assertEquals(230, prefs.getAll().size());

		// Simulate user changing values and running initializer again: must NOT overwrite
		prefs.edit()
				.putBoolean("autoforward_toggle_12key", false)
				.putString("autoforward_toggle_12key_timeout", "500")
				.putString("soft_nico_candidate_lines", "2")
				.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false)
				.putBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, false)
				.putBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, false)
				.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, false)
				.putBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, false)
				.putInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, 300)
				.putString(ThemeHelper.PREF_THEME_MODE, ThemeHelper.MODE_DARK)
				.commit();

		assertFalse(DefaultPreferencesInitializer.ensureDefaultsInitialized(prefs));
		assertFalse(prefs.getBoolean("autoforward_toggle_12key", true));
		assertEquals("500", prefs.getString("autoforward_toggle_12key_timeout", ""));
		assertEquals("2", prefs.getString("soft_nico_candidate_lines", ""));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_MENU_LONG_MODE_MENU, true));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_SHORT_REVERSE, true));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true));
		assertFalse(prefs.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT_LATCH, true));
		assertEquals(300, prefs.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, -1));
		assertEquals(ThemeHelper.MODE_DARK, prefs.getString(ThemeHelper.PREF_THEME_MODE, ""));
	}

	@Test
	public void testV7MigrationSetsBackLongBackWithoutOverwritingUserChoice() {
		final InMemorySharedPreferences prefs = new InMemorySharedPreferences();
		prefs.edit()
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V2, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V3, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V4, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V5, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V6, true)
				.commit();
		assertFalse(DefaultPreferencesInitializer.ensureDefaultsInitialized(prefs));
		assertTrue(prefs.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false));
		assertTrue(prefs.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V7, false));

		final InMemorySharedPreferences existingFalse = new InMemorySharedPreferences();
		existingFalse.edit()
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V2, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V3, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V4, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V5, true)
				.putBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V6, true)
				.putBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false)
				.commit();
		assertFalse(DefaultPreferencesInitializer.ensureDefaultsInitialized(existingFalse));
		assertFalse(existingFalse.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true));
		assertTrue(existingFalse.getBoolean(DefaultPreferencesInitializer.KEY_DEFAULTS_INITIALIZED_V7, false));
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
