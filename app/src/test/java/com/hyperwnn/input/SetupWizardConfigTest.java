package com.hyperwnn.input;

import android.content.SharedPreferences;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link SetupWizardConfig} step visibility, candidate-row defaults,
 * and optimal preference synthesis.
 */
public class SetupWizardConfigTest {

	private static final class MapSharedPreferences implements SharedPreferences {
		final Map<String, Object> data = new HashMap<String, Object>();

		@Override public Map<String, ?> getAll() { return new HashMap<String, Object>(data); }
		@Override public String getString(String key, String defValue) {
			Object v = data.get(key);
			return (v instanceof String) ? (String) v : defValue;
		}
		@SuppressWarnings("unchecked")
		@Override public Set<String> getStringSet(String key, Set<String> defValues) {
			Object v = data.get(key);
			return (v instanceof Set) ? (Set<String>) v : defValues;
		}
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
		@Override public Editor edit() {
			return new Editor() {
				final Map<String, Object> staged = new HashMap<String, Object>();
				final Set<String> removed = new HashSet<String>();
				boolean clearAll = false;

				@Override public Editor putString(String k, String v) { staged.put(k, v); return this; }
				@Override public Editor putStringSet(String k, Set<String> v) { staged.put(k, v); return this; }
				@Override public Editor putInt(String k, int v) { staged.put(k, v); return this; }
				@Override public Editor putLong(String k, long v) { staged.put(k, v); return this; }
				@Override public Editor putFloat(String k, float v) { staged.put(k, v); return this; }
				@Override public Editor putBoolean(String k, boolean v) { staged.put(k, v); return this; }
				@Override public Editor remove(String k) { removed.add(k); return this; }
				@Override public Editor clear() { clearAll = true; return this; }
				@Override public boolean commit() { apply(); return true; }
				@Override public void apply() {
					if (clearAll) data.clear();
					for (String k : removed) data.remove(k);
					data.putAll(staged);
				}
			};
		}
	}

	@Test
	public void defaultCandidateLines_fiveForMiniKeyAndOneForSoftware() {
		assertEquals(5, SetupWizardConfig.defaultCandLinesForStyle(SetupWizardConfig.STYLE_MINIKEY));
		assertEquals(1, SetupWizardConfig.defaultCandLinesForStyle(SetupWizardConfig.STYLE_QWERTY));
		assertEquals(1, SetupWizardConfig.defaultCandLinesForStyle(SetupWizardConfig.STYLE_12KEY));

		assertEquals(5, SetupWizardConfig.maxCandLinesForStyle(SetupWizardConfig.STYLE_MINIKEY));
		assertEquals(2, SetupWizardConfig.maxCandLinesForStyle(SetupWizardConfig.STYLE_QWERTY));
		assertEquals(2, SetupWizardConfig.maxCandLinesForStyle(SetupWizardConfig.STYLE_12KEY));

		final SetupWizardConfig cfg = new SetupWizardConfig();
		assertEquals(5, cfg.kanaCandLines);
		cfg.setKanaStyle(SetupWizardConfig.STYLE_QWERTY);
		assertEquals(1, cfg.kanaCandLines);
		cfg.setKanaStyle(SetupWizardConfig.STYLE_12KEY);
		assertEquals(1, cfg.kanaCandLines);
		cfg.setKanaStyle(SetupWizardConfig.STYLE_MINIKEY);
		assertEquals(5, cfg.kanaCandLines);
	}

	@Test
	public void customHardKeyStep_shownAtMostOnceAndOnlyWhenCheckedOnMiniKey() {
		final SetupWizardConfig cfg = new SetupWizardConfig();
		// All 3 mini-key checked -> still exactly 6 steps (shown once after step 5)
		assertTrue(cfg.shouldShowCustomHardKeyStep());
		assertEquals(6, cfg.getTotalSteps());

		// Uncheck all 3 -> skipped (5 steps)
		cfg.kanaCustomHardKey = false;
		cfg.alphaCustomHardKey = false;
		cfg.numCustomHardKey = false;
		assertFalse(cfg.shouldShowCustomHardKeyStep());
		assertEquals(5, cfg.getTotalSteps());

		// Only Number mode mini-key checked -> shown once (6 steps)
		cfg.setKanaStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.setAlphaStyle(SetupWizardConfig.STYLE_QWERTY);
		cfg.setNumStyle(SetupWizardConfig.STYLE_MINIKEY);
		cfg.numCustomHardKey = true;
		assertTrue(cfg.shouldShowCustomHardKeyStep());
		assertEquals(6, cfg.getTotalSteps());

		// All software keyboards -> skipped even if checkboxes were previously true
		cfg.kanaCustomHardKey = true;
		cfg.alphaCustomHardKey = true;
		cfg.setNumStyle(SetupWizardConfig.STYLE_12KEY);
		assertFalse(cfg.shouldShowCustomHardKeyStep());
		assertEquals(5, cfg.getTotalSteps());
	}

	@Test
	public void applyToPreferences_mixedSetupGeneratesOptimalPreferencesAndRoundTrips() {
		final MapSharedPreferences pref = new MapSharedPreferences();
		final SetupWizardConfig cfg = new SetupWizardConfig();
		cfg.setKanaStyle(SetupWizardConfig.STYLE_MINIKEY);
		cfg.kanaCandLines = 5;
		cfg.kanaCustomHardKey = true;
		cfg.setAlphaStyle(SetupWizardConfig.STYLE_QWERTY);
		cfg.alphaCandLines = 2;
		cfg.setNumStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.zeroLongSpace = false;
		cfg.longPressTimeoutMs = 450;

		cfg.applyToPreferences(pref);

		assertTrue(pref.getBoolean(SetupWizardConfig.PREF_SETUP_COMPLETED, false));
		assertEquals(SetupWizardConfig.STYLE_MINIKEY, pref.getString(SetupWizardConfig.PREF_KBD_KANA, ""));
		assertEquals(SetupWizardConfig.STYLE_QWERTY, pref.getString(SetupWizardConfig.PREF_KBD_ALPHA, ""));
		assertEquals(SetupWizardConfig.STYLE_12KEY, pref.getString(SetupWizardConfig.PREF_KBD_NUM, ""));

		assertTrue(pref.getBoolean("change_kana_12key_portrait", false));
		assertFalse(pref.getBoolean("change_alphanum_12key_portrait", true));
		assertTrue(pref.getBoolean("change_num_12key_portrait", false));
		assertTrue(pref.getBoolean("use_12key_subten_portrait", false));
		assertFalse(pref.getBoolean("use_qwerty_subten_portrait", true));
		assertEquals("2", pref.getString("hidden_softkeyboard4_portrait", ""));
		assertEquals("2", pref.getString("nicoflick_mode_portrait", ""));
		assertEquals("5", pref.getString("nico_candidate_lines_portrait", ""));
		assertEquals("2", pref.getString("soft_nico_candidate_lines_portrait", ""));
		assertEquals("", pref.getString(SetupWizardConfig.PREF_CAND_LINES_ALPHA, "nonempty"));

		assertTrue(pref.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, false));
		assertTrue(pref.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, false));
		assertFalse(pref.getBoolean(CustomHardKeyHook.PREF_ZERO_LONG_SPACE, true));
		assertEquals(450, pref.getInt(CustomHardKeyHook.PREF_LONGPRESS_TIMEOUT, -1));

		final SetupWizardConfig reloaded = SetupWizardConfig.loadFromPreferences(pref);
		assertEquals(SetupWizardConfig.STYLE_MINIKEY, reloaded.kanaStyle);
		assertEquals(5, reloaded.kanaCandLines);
		assertEquals(SetupWizardConfig.STYLE_QWERTY, reloaded.alphaStyle);
		assertEquals(2, reloaded.alphaCandLines);
		assertEquals(SetupWizardConfig.STYLE_12KEY, reloaded.numStyle);
		assertTrue(reloaded.backLongBack);
		assertFalse(reloaded.zeroLongSpace);
		assertEquals(450, reloaded.longPressTimeoutMs);
	}

	@Test
	public void applyToPreferences_allSoftwareDisablesCustomHardKeyHooks() {
		final MapSharedPreferences pref = new MapSharedPreferences();
		final SetupWizardConfig cfg = new SetupWizardConfig();
		cfg.setKanaStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.kanaCandLines = 1;
		cfg.setAlphaStyle(SetupWizardConfig.STYLE_QWERTY);
		cfg.alphaCandLines = 2;
		cfg.setNumStyle(SetupWizardConfig.STYLE_12KEY);

		cfg.applyToPreferences(pref);

		assertFalse(pref.getBoolean("use_12key_subten", true));
		assertFalse(pref.getBoolean("change_onhardkey", true));
		assertFalse(pref.getBoolean("different_pl", true));
		assertFalse(pref.getBoolean(CustomHardKeyHook.PREF_BACK_SHORT_DEL, true));
		assertFalse(pref.getBoolean(CustomHardKeyHook.PREF_BACK_LONG_BACK, true));
		assertFalse(pref.getBoolean(CustomHardKeyHook.PREF_MENU_SHORT_MODE, true));
		assertFalse(pref.getBoolean(CustomHardKeyHook.PREF_CALL_LONG_SHIFT, true));
		assertEquals("1", pref.getString("soft_nico_candidate_lines", ""));
		assertEquals("2", pref.getString(SetupWizardConfig.PREF_CAND_LINES_ALPHA, ""));
	}

	@Test
	public void miniKeyKanaInputMode_appliedAndRoundTripped() {
		final MapSharedPreferences pref = new MapSharedPreferences();
		final SetupWizardConfig cfg = new SetupWizardConfig();
		cfg.setKanaStyle(SetupWizardConfig.STYLE_MINIKEY);
		cfg.setKanaInputMode(HyperWnn.INPUTMODE_2TOUCH);
		cfg.setAlphaStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.setNumStyle(SetupWizardConfig.STYLE_MINIKEY);

		cfg.applyToPreferences(pref);
		assertEquals(HyperWnn.INPUTMODE_2TOUCH, pref.getString("input_mode", ""));
		assertEquals(HyperWnn.INPUTMODE_2TOUCH, pref.getString("input_mode_portrait", ""));
		// 2-touch disables flick mode automatically
		assertEquals("0", pref.getString("nicoflick_mode", ""));

		final SetupWizardConfig reloaded = SetupWizardConfig.loadFromPreferences(pref);
		assertEquals(HyperWnn.INPUTMODE_2TOUCH, reloaded.kanaInputMode);

		// Switching Japanese to software keyboard resets effective input_mode to normal toggle
		cfg.setKanaStyle(SetupWizardConfig.STYLE_QWERTY);
		cfg.applyToPreferences(pref);
		assertEquals(HyperWnn.INPUTMODE_NORMAL, pref.getString("input_mode", ""));
	}

	@Test
	public void slideOutHardKeyOverride_preservedAcrossWizardApply() {
		final MapSharedPreferences pref = new MapSharedPreferences();
		// User explicitly configured slide-out hardware keyboard settings
		pref.edit()
				.putBoolean("change_onhardkey", true)
				.putBoolean(SetupWizardConfig.PREF_CHANGE_ONHARDKEY_USER_CONFIGURED, true)
				.putBoolean(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY, true)
				.putBoolean("change_kana_12key_onhardkey", false)
				.putBoolean("change_kana_12key_onhardkey_portrait", false)
				.commit();

		final SetupWizardConfig cfg = new SetupWizardConfig();
		cfg.setKanaStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.setAlphaStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.setNumStyle(SetupWizardConfig.STYLE_12KEY);
		cfg.applyToPreferences(pref);

		// Wizard must preserve user's slide-out hardware keyboard override & its *_onhardkey values
		assertTrue(pref.getBoolean("change_onhardkey", false));
		assertTrue(pref.getBoolean(SetupWizardConfig.PREF_MINIMIZE_ONHARDKEY, false));
		assertFalse(pref.getBoolean("change_kana_12key_onhardkey", true));
		assertFalse(pref.getBoolean("change_kana_12key_onhardkey_portrait", true));
		// While normal (closed) mode uses the wizard selection (software 10-key)
		assertTrue(pref.getBoolean("change_kana_12key", false));
		assertEquals(SetupWizardConfig.STYLE_12KEY, pref.getString(SetupWizardConfig.PREF_KBD_KANA, ""));
	}

	@Test
	public void shouldLaunchSetupWizard_handlesFreshInstallReinstallUpdateAndSkip() throws Exception {
		final MapSharedPreferences pref = new MapSharedPreferences();

		// 1. Brand new install -> must launch wizard
		assertTrue(SetupWizardConfig.shouldLaunchSetupWizard(pref, 1000L, false));

		// 2. Completed or skipped on install 1000L -> must NOT re-launch on same install (even if IME not enabled)
		SetupWizardConfig.markSetupCompleted(pref, 1000L);
		assertFalse(SetupWizardConfig.shouldLaunchSetupWizard(pref, 1000L, false));
		assertFalse(SetupWizardConfig.shouldLaunchSetupWizard(pref, 1000L, true));

		// 3. Uninstall & reinstall gets a new firstInstallTime (2000L) -> MUST launch wizard even if prefs restored
		assertTrue(SetupWizardConfig.shouldLaunchSetupWizard(pref, 2000L, false));

		// 4. Legacy backup restored (PREF_SETUP_COMPLETED=true, no install timestamp):
		//    - IME disabled (reinstall) -> MUST launch wizard
		//    - IME enabled (in-place update) -> skip wizard and backfill install time
		final MapSharedPreferences legacyPref = new MapSharedPreferences();
		legacyPref.edit().putBoolean(SetupWizardConfig.PREF_SETUP_COMPLETED, true).commit();
		assertTrue(SetupWizardConfig.shouldLaunchSetupWizard(legacyPref, 3000L, false));
		assertFalse(SetupWizardConfig.shouldLaunchSetupWizard(legacyPref, 3000L, true));
		SetupWizardConfig.backfillCompletedInstallTimeIfNeeded(legacyPref, 3000L);
		assertEquals(3000L, legacyPref.getLong(SetupWizardConfig.PREF_SETUP_COMPLETED_INSTALL_TIME, 0L));

		// 5. Verify AndroidManifest disables Auto Backup so uninstall/reinstall starts clean
		java.io.File manifest = new java.io.File("src/main/AndroidManifest.xml");
		if (!manifest.isFile()) {
			manifest = new java.io.File("app/src/main/AndroidManifest.xml");
		}
		assertTrue("AndroidManifest.xml should exist", manifest.isFile());
		final String manifestXml = new String(
				java.nio.file.Files.readAllBytes(manifest.toPath()),
				java.nio.charset.StandardCharsets.UTF_8);
		assertTrue("AndroidManifest must disable allowBackup",
				manifestXml.contains("android:allowBackup=\"false\""));
	}
}
