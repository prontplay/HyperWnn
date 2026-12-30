package com.hyperwnn.input;

import android.content.SharedPreferences;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.Assert.*;

/**
 * Unit tests verifying the modernized 2-layer settings redesign:
 * - StringSeekBarPreference 1..10 <-> "0".."9" compatibility
 * - SettingsDependencyHelper dependency checks and unified duplicate-toggle sync
 * - XML tree invariants (max depth <= 3, no duplicate keys, no retired keys/classes, no typos)
 */
public class SettingsRedesignTest {

	private static final String NS_APP = "http://schemas.android.com/apk/res-auto";
	private static final String NS_AND = "http://schemas.android.com/apk/res/android";

	private static final class InMemoryPrefs implements SharedPreferences {
		final Map<String, Object> map = new HashMap<>();

		@Override public Map<String, ?> getAll() { return new HashMap<>(map); }
		@Override public String getString(String key, String defValue) {
			Object v = map.get(key);
			return (v instanceof String) ? (String) v : defValue;
		}
		@Override public Set<String> getStringSet(String key, Set<String> defValues) { return defValues; }
		@Override public int getInt(String key, int defValue) {
			Object v = map.get(key);
			return (v instanceof Integer) ? (Integer) v : defValue;
		}
		@Override public long getLong(String key, long defValue) {
			Object v = map.get(key);
			return (v instanceof Long) ? (Long) v : defValue;
		}
		@Override public float getFloat(String key, float defValue) {
			Object v = map.get(key);
			return (v instanceof Float) ? (Float) v : defValue;
		}
		@Override public boolean getBoolean(String key, boolean defValue) {
			Object v = map.get(key);
			return (v instanceof Boolean) ? (Boolean) v : defValue;
		}
		@Override public boolean contains(String key) { return map.containsKey(key); }
		@Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
		@Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}

		@Override
		public Editor edit() {
			return new Editor() {
				final Map<String, Object> staged = new HashMap<>();
				@Override public Editor putString(String k, String v) { staged.put(k, v); return this; }
				@Override public Editor putStringSet(String k, Set<String> v) { staged.put(k, v); return this; }
				@Override public Editor putInt(String k, int v) { staged.put(k, v); return this; }
				@Override public Editor putLong(String k, long v) { staged.put(k, v); return this; }
				@Override public Editor putFloat(String k, float v) { staged.put(k, v); return this; }
				@Override public Editor putBoolean(String k, boolean v) { staged.put(k, v); return this; }
				@Override public Editor remove(String k) { staged.put(k, null); return this; }
				@Override public Editor clear() { map.clear(); staged.clear(); return this; }
				@Override public boolean commit() { apply(); return true; }
				@Override public void apply() {
					for (Map.Entry<String, Object> e : staged.entrySet()) {
						if (e.getValue() == null) map.remove(e.getKey());
						else map.put(e.getKey(), e.getValue());
					}
					staged.clear();
				}
			};
		}
	}

	private static File resolveResFile(final String relativePath) {
		File f = new File("src/main/res/" + relativePath);
		if (!f.isFile()) {
			f = new File("app/src/main/res/" + relativePath);
		}
		assertTrue("Expected resource file: " + relativePath, f.isFile());
		return f;
	}

	private static String getAttr(final Element el, final String name) {
		final String v1 = el.getAttributeNS(NS_APP, name);
		if (v1 != null && !v1.isEmpty()) return v1;
		final String v2 = el.getAttributeNS(NS_AND, name);
		if (v2 != null && !v2.isEmpty()) return v2;
		return el.getAttribute(name);
	}

	@Test
	public void stringSeekBar_convertsLegacyRangeAndLabelsCorrectly() {
		assertEquals(1, StringSeekBarPreference.storedToDisplay("0", 3));
		assertEquals(3, StringSeekBarPreference.storedToDisplay("2", 1));
		assertEquals(5, StringSeekBarPreference.storedToDisplay("4", 1));
		assertEquals(10, StringSeekBarPreference.storedToDisplay("9", 1));
		assertEquals(1, StringSeekBarPreference.storedToDisplay("-5", 3));
		assertEquals(10, StringSeekBarPreference.storedToDisplay("99", 3));
		assertEquals(3, StringSeekBarPreference.storedToDisplay("invalid", 3));
		assertEquals(4, StringSeekBarPreference.storedToDisplay(null, 4));

		assertEquals("0", StringSeekBarPreference.displayToStored(1));
		assertEquals("2", StringSeekBarPreference.displayToStored(3));
		assertEquals("9", StringSeekBarPreference.displayToStored(10));
		assertEquals("0", StringSeekBarPreference.displayToStored(0));
		assertEquals("9", StringSeekBarPreference.displayToStored(15));

		assertEquals("1 (最小)", StringSeekBarPreference.formatLevelLabel(1));
		assertEquals("5", StringSeekBarPreference.formatLevelLabel(5));
		assertEquals("10 (最大)", StringSeekBarPreference.formatLevelLabel(10));
	}

	@Test
	public void dependencyHelper_checksAndSyncsUnifiedSwitches() {
		// Flick detail dependency
		assertFalse(SettingsDependencyHelper.isFlickDetailEnabled("0"));
		assertFalse(SettingsDependencyHelper.isFlickDetailEnabled(null));
		assertTrue(SettingsDependencyHelper.isFlickDetailEnabled("1"));
		assertTrue(SettingsDependencyHelper.isFlickDetailEnabled("2"));

		// Subten mode dependency
		assertFalse(SettingsDependencyHelper.isSubtenModeEnabled(false));
		assertTrue(SettingsDependencyHelper.isSubtenModeEnabled(true));

		// 2-touch-only options dependency
		assertFalse(SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(HyperWnn.INPUTMODE_NORMAL));
		assertFalse(SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(HyperWnn.INPUTMODE_NICO2));
		assertTrue(SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(HyperWnn.INPUTMODE_NICO));
		assertTrue(SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(HyperWnn.INPUTMODE_BELL));
		assertTrue(SettingsDependencyHelper.isTwoTouchOnlyOptionEnabled(HyperWnn.INPUTMODE_2TOUCH));

		// Unified space zen & english predict sync
		final InMemoryPrefs prefs = new InMemoryPrefs();
		SettingsDependencyHelper.writeUnifiedSpaceZen(prefs, false);
		assertFalse(prefs.getBoolean("kana12_space_zen", true));
		assertFalse(prefs.getBoolean("kana12_space_zen_portrait", true));
		assertFalse(prefs.getBoolean("kana12_space_zen_landscape", true));
		assertFalse(prefs.getBoolean("qwerty_space_zen", true));
		assertFalse(prefs.getBoolean("qwerty_space_zen_portrait", true));
		assertFalse(prefs.getBoolean("qwerty_space_zen_landscape", true));
		assertFalse(SettingsDependencyHelper.readUnifiedSpaceZen(prefs));

		SettingsDependencyHelper.writeUnifiedEnglishPredict(prefs, false);
		assertFalse(prefs.getBoolean("english_predict_12key", true));
		assertFalse(prefs.getBoolean("english_predict_12key_portrait", true));
		assertFalse(prefs.getBoolean("english_predict_12key_landscape", true));
		assertFalse(prefs.getBoolean("english_predict_qwerty", true));
		assertFalse(prefs.getBoolean("english_predict_qwerty_portrait", true));
		assertFalse(prefs.getBoolean("english_predict_qwerty_landscape", true));
		assertFalse(SettingsDependencyHelper.readUnifiedEnglishPredict(prefs));

		SettingsDependencyHelper.writeUnifiedSpaceZen(prefs, true);
		SettingsDependencyHelper.writeUnifiedEnglishPredict(prefs, true);
		assertTrue(SettingsDependencyHelper.readUnifiedSpaceZen(prefs));
		assertTrue(SettingsDependencyHelper.readUnifiedEnglishPredict(prefs));
	}

	@Test
	public void settingsXmlTree_enforcesDepthKeysCleanupAndFragmentUnification() throws Exception {
		final Set<String> seenKeys = new HashSet<>();
		final Set<String> retiredKeys = new HashSet<>();
		retiredKeys.add("fullscreen");
		retiredKeys.add("key_userkeysound");
		retiredKeys.add("import_userkeysound");
		retiredKeys.add("export_usersymbol");
		retiredKeys.add("import_usersymbol");
		retiredKeys.add("initialize_usersymbol");

		final int[] maxDepth = { 0 };
		final DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
		dbf.setNamespaceAware(true);

		inspectXml(dbf, "hyperwnn_pref_ja", 1, seenKeys, retiredKeys, maxDepth);

		assertTrue("Settings tree depth must be <= 3, was " + maxDepth[0], maxDepth[0] <= 3);
		assertTrue("Must contain select_input_method", seenKeys.contains("select_input_method"));
		assertTrue("Must contain launch_setup_wizard", seenKeys.contains("launch_setup_wizard"));
		assertTrue("Must contain unified_space_zen", seenKeys.contains("unified_space_zen"));
		assertTrue("Must contain unified_english_predict", seenKeys.contains("unified_english_predict"));
		assertTrue("Must contain open_app_permissions", seenKeys.contains("open_app_permissions"));
		assertTrue("Must contain cutpasteaction_byime", seenKeys.contains("cutpasteaction_byime"));
		assertTrue("Must contain custom_hardkey_back_long_back", seenKeys.contains("custom_hardkey_back_long_back"));
		assertTrue("Must contain pref_cat_hk_back", seenKeys.contains("pref_cat_hk_back"));
		assertTrue("Must contain pref_cat_hk_menu", seenKeys.contains("pref_cat_hk_menu"));
		assertTrue("Must contain pref_cat_hk_call", seenKeys.contains("pref_cat_hk_call"));
		assertTrue("Must contain pref_cat_hk_zero", seenKeys.contains("pref_cat_hk_zero"));
		assertTrue("Must contain pref_cat_hk_common", seenKeys.contains("pref_cat_hk_common"));
		assertFalse("Duplicate raw key kana12_space_zen must not appear in XML", seenKeys.contains("kana12_space_zen"));
		assertFalse("Duplicate raw key qwerty_space_zen must not appear in XML", seenKeys.contains("qwerty_space_zen"));
		assertFalse("Duplicate raw key english_predict_12key must not appear in XML", seenKeys.contains("english_predict_12key"));
		assertFalse("Duplicate raw key english_predict_qwerty must not appear in XML", seenKeys.contains("english_predict_qwerty"));

		// Verify strings cleanup: no typo and no user-facing [@!?] strings
		final String jaStrings = new String(
				Files.readAllBytes(resolveResFile("values-ja/strings.xml").toPath()),
				StandardCharsets.UTF_8);
		assertFalse("Broken parenthesis typo must be fixed", jaStrings.contains("※ニコ２では常に切り替わります）"));
		assertFalse("User-facing [@!?]キー must be replaced with ユーザー記号", jaStrings.contains("[@!?]キー"));
		assertFalse("Retired fullscreen string must be removed", jaStrings.contains("preference_hyperwnn_fullscreen"));
		assertFalse("Retired key_userkeysound string must be removed", jaStrings.contains("preference_key_userkeysound_title"));

		// Verify updated D-pad hint text in candidates.xml
		final String candidatesXml = new String(
				Files.readAllBytes(resolveResFile("layout/candidates.xml").toPath()),
				StandardCharsets.UTF_8);
		assertTrue("candidates.xml must use [十字キー]選択", candidatesXml.contains("[十字キー]選択"));
		assertFalse("candidates.xml must not use old [十字]選択", candidatesXml.contains("[十字]選択"));
	}

	private void inspectXml(
			final DocumentBuilderFactory dbf,
			final String xmlName,
			final int depth,
			final Set<String> seenKeys,
			final Set<String> retiredKeys,
			final int[] maxDepth) throws Exception {
		if (depth > maxDepth[0]) {
			maxDepth[0] = depth;
		}
		assertTrue("Exceeded max depth 3 at " + xmlName + " (depth=" + depth + ")", depth <= 3);

		final File xmlFile = resolveResFile("xml/" + xmlName + ".xml");
		final Document doc = dbf.newDocumentBuilder().parse(xmlFile);
		walkNode(dbf, doc.getDocumentElement(), xmlName, depth, seenKeys, retiredKeys, maxDepth);
	}

	private void walkNode(
			final DocumentBuilderFactory dbf,
			final Node parent,
			final String xmlName,
			final int depth,
			final Set<String> seenKeys,
			final Set<String> retiredKeys,
			final int[] maxDepth) throws Exception {
		final NodeList children = parent.getChildNodes();
		for (int i = 0; i < children.getLength(); i++) {
			final Node n = children.item(i);
			if (n.getNodeType() != Node.ELEMENT_NODE) {
				continue;
			}
			final Element el = (Element) n;
			final String tag = el.getTagName();
			if ("extra".equals(tag) || "intent".equals(tag)) {
				continue;
			}
			final String key = getAttr(el, "key");
			if (key != null && !key.isEmpty()) {
				assertFalse("Retired key found in " + xmlName + ": " + key, retiredKeys.contains(key));
				assertTrue("Duplicate key found in settings tree: " + key + " (" + xmlName + ")", seenKeys.add(key));
			}
			final String frag = getAttr(el, "fragment");
			if (frag != null && !frag.isEmpty()) {
				assertEquals("All sub-screens must unify onto FragmentSettingXmlScreen",
						"com.hyperwnn.input.FragmentSettingXmlScreen", frag);
				String childXml = null;
				final NodeList extras = el.getElementsByTagName("extra");
				for (int j = 0; j < extras.getLength(); j++) {
					final Element ex = (Element) extras.item(j);
					if ("xml_name".equals(getAttr(ex, "name"))) {
						childXml = getAttr(ex, "value");
					}
				}
				assertNotNull("FragmentSettingXmlScreen entry must specify xml_name in " + xmlName, childXml);
				inspectXml(dbf, childXml, depth + 1, seenKeys, retiredKeys, maxDepth);
			}
			if ("PreferenceCategory".equals(tag)) {
				walkNode(dbf, el, xmlName, depth, seenKeys, retiredKeys, maxDepth);
			}
		}
	}

	@Test
	public void widgetLayouts_useRequiredAndroidXPreferenceIds() throws Exception {
		final String switchXml = new String(
				Files.readAllBytes(resolveResFile("layout/pref_widget_material_switch.xml").toPath()),
				StandardCharsets.UTF_8);
		assertTrue("SwitchPreferenceCompat requires @+id/switchWidget",
				switchXml.contains("android:id=\"@+id/switchWidget\""));
		assertFalse("Must not use @android:id/switch_widget with SwitchPreferenceCompat",
				switchXml.contains("@android:id/switch_widget"));

		final String seekbarXml = new String(
				Files.readAllBytes(resolveResFile("layout/pref_material_seekbar.xml").toPath()),
				StandardCharsets.UTF_8);
		assertTrue("SeekBarPreference requires @+id/seekbar",
				seekbarXml.contains("android:id=\"@+id/seekbar\""));
		assertTrue("SeekBarPreference requires @+id/seekbar_value",
				seekbarXml.contains("android:id=\"@+id/seekbar_value\""));
		assertFalse("SeekBar must remain clickable for touch dragging",
				seekbarXml.contains("android:clickable=\"false\""));
	}
}
