package com.hyperwnn.input.JAJP;

import com.hyperwnn.input.ComposingText;
import com.hyperwnn.input.HyperWnnDictionaryImpl;
import com.hyperwnn.input.StrSegment;
import com.hyperwnn.input.WnnDictionary;
import com.hyperwnn.input.WnnPOS;
import com.hyperwnn.input.WnnWord;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for upgraded OpenWnn engine (Option A):
 * - Mozc-OSS-based BinarySystemDictionary (exact, prefix, reading correction, 12-key fuzzy)
 * - DynamicCandidateConverter (date, time, era, 4-digit shortcuts, calculator)
 * - Smart learning dictionary frequency weighting & decay
 * - End-to-end prediction, live consecutive-clause prediction, and clause conversion
 */
public class ConversionEngineUpgradeTest {

    private static BinarySystemDictionary sSysDic;

    @BeforeClass
    public static void loadBinaryDict() throws Exception {
        File f = new File("src/main/assets/sys_dic_ja.bin");
        if (!f.exists()) {
            f = new File("app/src/main/assets/sys_dic_ja.bin");
        }
        assertTrue("sys_dic_ja.bin must exist at " + f.getAbsolutePath(), f.exists());
        sSysDic = BinarySystemDictionary.loadFromFile(f);
        assertTrue("Dictionary should have >100k entries", sSysDic.getEntryCount() >= 100000);
    }

    @Test
    public void testModernVocabularyAndReadingCorrection() {
        assertTopContains(sSysDic.searchPredict("すまほ", false, false, 10), "スマホ", 3);
        assertTopContains(sSysDic.searchPredict("あぷり", false, false, 10), "アプリ", 3);
        assertTopContains(sSysDic.searchPredict("おつかれさまです", false, false, 10), "お疲れ様です", 2);
        assertTopContains(sSysDic.searchPredict("しんじゅく", false, false, 10), "新宿", 3);
        assertTopContains(sSysDic.searchPredict("れいわ", false, false, 10), "令和", 3);
        // Reading correction from Mozc reading_correction.tsv
        assertTopContains(sSysDic.searchPredict("ふいんき", false, false, 10), "雰囲気", 5);
    }

    @Test
    public void test12KeyFuzzyDakutenAndSmallKanaPrediction() {
        // Omitting dakuten / handakuten / small kana on physical 10-key or 12-key toggle
        assertTopContains(sSysDic.searchPredict("かつこう", false, true, 15), "学校", 5);
        assertTopContains(sSysDic.searchPredict("ちよつと", false, true, 15), "ちょっと", 5);
        assertTopContains(sSysDic.searchPredict("きよう", false, true, 15), "今日", 5);
        assertTopContains(sSysDic.searchPredict("はそこん", false, true, 15), "パソコン", 5);
        // Mixed explicit dakuten + omitted small kana still matches
        assertTopContains(sSysDic.searchPredict("がつこう", false, true, 15), "学校", 5);
    }

    @Test
    public void testExplicitDakutenHandakutenSmallKanaNotDropped() {
        // Directional matcher rules
        assertTrue(BinarySystemDictionary.matches12KeyFuzzyPrefix("かつこう", "がっこう"));
        assertTrue(BinarySystemDictionary.matches12KeyFuzzyPrefix("がつこう", "がっこう"));
        assertTrue(BinarySystemDictionary.matches12KeyFuzzyPrefix("はそこん", "ぱそこん"));
        assertTrue(BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", "にほんご"));
        assertTrue(BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", "にほんごのうりょく"));

        // Explicit dakuten / handakuten / small kana MUST NOT degrade into unaccented or different accent
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", "にほんこく"));
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", "にほんこくない"));
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", "にほんこうくう"));
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("ぱそこん", "はそこん"));
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("ぱそこん", "ばそこん"));
        assertFalse(BinarySystemDictionary.matches12KeyFuzzyPrefix("ちょっと", "ちよつと"));

        // Real dictionary regression check for "にほんご"
        List<WnnWord> nihongo = sSysDic.searchPredict("にほんご", false, true, 20);
        assertTopContains(nihongo, "日本語", 1);
        for (WnnWord w : nihongo) {
            assertTrue(
                    "Explicit dakuten input にほんご must not return unaccented reading: "
                            + w.candidate + " (" + w.stroke + ")",
                    BinarySystemDictionary.matches12KeyFuzzyPrefix("にほんご", w.stroke));
            assertFalse("Must not surface 日本国外 for にほんご", "日本国外".equals(w.candidate));
            assertFalse("Must not surface 日本国内 for にほんご", "日本国内".equals(w.candidate));
            assertFalse("Must not surface 日本国民 for にほんご", "日本国民".equals(w.candidate));
            assertFalse("Must not surface 日本国 for にほんご", "日本国".equals(w.candidate));
            assertFalse("Must not surface 日本航空 for にほんご", "日本航空".equals(w.candidate));
        }
    }

    @Test
    public void testVerbAndAdjectiveStemsForConjugation() {
        List<WnnWord> tabe = sSysDic.searchExact("たべ", true, 10, 390, 535);
        assertTrue("食べ stem should exist", containsCandWithPosR(tabe, "食べ", 95));

        List<WnnWord> ka = sSysDic.searchExact("か", true, 20, 390, 535);
        assertTrue("書 V5_K stem should exist", containsCandWithPosR(ka, "書", 85));
        assertTrue("買 V5_W stem should exist", containsCandWithPosR(ka, "買", 93));

        List<WnnWord> atarashi = sSysDic.searchExact("あたらし", true, 10, 390, 535);
        assertTrue("新し ADJ_I stem should exist", containsCandWithPosR(atarashi, "新し", 77));
    }

    @Test
    public void testDynamicDateTimeEraAndCalculator() {
        DynamicCandidateConverter dyn = new DynamicCandidateConverter();
        Calendar fixed = new GregorianCalendar(2026, Calendar.DECEMBER, 18, 21, 45);

        List<WnnWord> today = dyn.generate("きょう", "kyou", fixed);
        assertTopContains(today, "2026/12/18", 2);
        assertTopContains(today, "2026年12月18日", 3);
        assertTopContains(today, "12月18日(金)", 4);
        assertTopContains(today, "令和8年12月18日", 6);

        List<WnnWord> tomorrow = dyn.generate("あした", "ashita", fixed);
        assertTopContains(tomorrow, "2026/12/19", 2);

        List<WnnWord> nowTime = dyn.generate("いま", "ima", fixed);
        assertTopContains(nowTime, "21:45", 2);
        assertTopContains(nowTime, "21時45分", 3);

        List<WnnWord> year = dyn.generate("2026", "2026", fixed);
        assertTopContains(year, "令和8年", 2);

        List<WnnWord> mmdd = dyn.generate("1218", "1218", fixed);
        assertTopContains(mmdd, "12/18", 3);
        assertTopContains(mmdd, "12:18", 5);

        List<WnnWord> calc1 = dyn.generate("120*8=", "120*8=", fixed);
        assertEquals("960", calc1.get(0).candidate);

        List<WnnWord> calc2 = dyn.generate("1500+300=", "1500+300=", fixed);
        assertEquals("1800", calc2.get(0).candidate);
        assertTopContains(calc2, "1,800", 2);
    }

    @Test
    public void testSmartLearningFrequencyWeightAndDecay() {
        long now = 1_800_000_000_000L;
        int once = com.hyperwnn.input.LearningScoreCalculator.computeLearnFrequency(600, 1, now, now);
        int twice = com.hyperwnn.input.LearningScoreCalculator.computeLearnFrequency(600, 2, now, now);
        int five = com.hyperwnn.input.LearningScoreCalculator.computeLearnFrequency(600, 5, now, now);

        assertTrue("Single accidental commit should stay modest (" + once + ")", once < 550);
        assertTrue("Second selection should climb above single (" + twice + " > " + once + ")", twice > once);
        assertTrue("Frequent selections should climb above base (" + five + " > 600)", five > 600);

        long ninetyDaysAgo = now - (90L * 24L * 60L * 60L * 1000L);
        int decayed = com.hyperwnn.input.LearningScoreCalculator.computeLearnFrequency(600, 2, ninetyDaysAgo, now);
        assertTrue("90-day old entry should decay (" + decayed + " < " + twice + ")", decayed < twice);
    }

    @Test
    public void testEnginePredictionAndConsecutiveClauseConversion() {
        StubClauseDictionary stubDict = new StubClauseDictionary();
        HyperWnnEngineJAJP engine = new HyperWnnEngineJAJP(stubDict, sSysDic);
        engine.init();
        engine.setKeyboardType(HyperWnnEngineJAJP.KEYBOARD_KEYPAD12);
        engine.setSpecialCandidateOnKana12KeyToggleMode(1);

        // 1. Live consecutive-clause prediction for multi-clause input
        ComposingText phrase = makeComposing("すまほをかった");
        engine.predict(phrase, 0, -1);
        List<String> preds = collectCandidates(engine, 15);
        assertTrue("Live sentence prediction should contain スマホを買った, got: " + preds,
                preds.contains("スマホを買った"));

        // 2. Explicit consecutive clause conversion (LAYER2) - cursor=0 matches HyperWnnJAJP.startConvert
        ComposingText convText = makeComposing("あたらしいすまほをかった");
        convText.setCursor(ComposingText.LAYER1, 0);
        engine.convert(convText);
        String converted = convText.toString(ComposingText.LAYER2);
        assertEquals("新しいスマホを買った", converted);

        // 3. 12-key fuzzy prediction in engine
        ComposingText fuzzy = makeComposing("かつこう");
        engine.predict(fuzzy, 0, -1);
        List<String> fuzzyPreds = collectCandidates(engine, 10);
        assertTrue("12-key fuzzy should predict 学校, got: " + fuzzyPreds,
                fuzzyPreds.subList(0, Math.min(5, fuzzyPreds.size())).contains("学校"));

        // 4. Calculator candidate at rank 1
        ComposingText calc = makeComposing("250*4=");
        engine.predict(calc, 0, -1);
        WnnWord first = engine.getNextCandidate();
        assertNotNull(first);
        assertEquals("1000", first.candidate);

        // 5. Relative date candidate after 今日
        ComposingText today = makeComposing("きょう");
        engine.predict(today, 0, -1);
        List<String> todayPreds = collectCandidates(engine, 10);
        assertEquals("今日", todayPreds.get(0));
        boolean hasDateSlash = false;
        for (String s : todayPreds) {
            if (s.matches("\\d{4}/\\d{2}/\\d{2}")) {
                hasDateSlash = true;
                break;
            }
        }
        assertTrue("Date candidate should appear for きょう: " + todayPreds, hasDateSlash);
    }

    @Test
    public void testCachedMmapExtractionAndReuse() throws Exception {
        File src = new File("src/main/assets/sys_dic_ja.bin");
        if (!src.exists()) {
            src = new File("app/src/main/assets/sys_dic_ja.bin");
        }
        assertTrue(src.exists());

        File tempDir = java.nio.file.Files.createTempDirectory("dic_cache_test").toFile();
        try {
            // Create a stale old cache file and a leftover temp file
            File stale = new File(tempDir, "sys_dic_ja_1_old.bin");
            File leftoverTmp = new File(tempDir, "sys_dic_ja_1_new.bin.tmp");
            assertTrue(stale.createNewFile());
            assertTrue(leftoverTmp.createNewFile());

            final File sourceFile = src;
            final int[] openCount = {0};
            BinarySystemDictionary.StreamOpener opener = () -> {
                openCount[0]++;
                return new java.io.FileInputStream(sourceFile);
            };

            String cacheName = "sys_dic_ja_1_test.bin";
            BinarySystemDictionary first = BinarySystemDictionary.loadFromStreamCached(opener, tempDir, cacheName);
            assertEquals("First load should extract once", 1, openCount[0]);
            assertEquals(sSysDic.getYomiCount(), first.getYomiCount());
            assertEquals(sSysDic.getEntryCount(), first.getEntryCount());
            assertFalse("Stale cache file should be cleaned up", stale.exists());
            assertFalse("Leftover tmp file should be cleaned up", leftoverTmp.exists());
            assertTrue("Extracted cache file should exist", new File(tempDir, cacheName).isFile());
            assertTopContains(first.searchPredict("すまほ", false, false, 10), "スマホ", 3);

            // Second load must reuse cached mmap without invoking stream opener again
            BinarySystemDictionary second = BinarySystemDictionary.loadFromStreamCached(opener, tempDir, cacheName);
            assertEquals("Second load must reuse cached file without re-extracting", 1, openCount[0]);
            assertEquals(sSysDic.getEntryCount(), second.getEntryCount());
            assertTopContains(second.searchPredict("しんじゅく", false, false, 10), "新宿", 3);
        } finally {
            File[] files = tempDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
            //noinspection ResultOfMethodCallIgnored
            tempDir.delete();
        }
    }

    private static ComposingText makeComposing(String hiragana) {
        ComposingText ct = new ComposingText();
        for (int i = 0; i < hiragana.length(); i++) {
            String ch = hiragana.substring(i, i + 1);
            ct.insertStrSegment(ComposingText.LAYER0, ComposingText.LAYER1, new StrSegment(ch));
        }
        return ct;
    }

    private static List<String> collectCandidates(HyperWnnEngineJAJP engine, int limit) {
        List<String> out = new ArrayList<>();
        WnnWord w;
        while (out.size() < limit && (w = engine.getNextCandidate()) != null) {
            out.add(w.candidate);
        }
        return out;
    }

    private static void assertTopContains(List<WnnWord> list, String expected, int maxRank) {
        int lim = Math.min(maxRank, list.size());
        List<String> top = new ArrayList<>();
        for (int i = 0; i < lim; i++) {
            String c = list.get(i).candidate;
            top.add(c);
            if (expected.equals(c)) {
                return;
            }
        }
        fail("Expected '" + expected + "' within top " + maxRank + ", actual top=" + top);
    }

    private static boolean containsCandWithPosR(List<WnnWord> list, String cand, int posR) {
        for (WnnWord w : list) {
            if (cand.equals(w.candidate) && w.partOfSpeech.right == posR) {
                return true;
            }
        }
        return false;
    }

    /**
     * Minimal WnnDictionary stub supplying OpenWnn's POS IDs, connect matrix,
     * and basic ancillary words (fuzokugo) for JVM clause-conversion testing.
     */
    private static class StubClauseDictionary implements WnnDictionary {
        private final byte[][] matrix = new byte[260][300];
        private final Map<String, List<WnnWord>> fzkMap = new HashMap<>();
        private boolean fzkEnabled = false;
        private List<WnnWord> currentResults = new ArrayList<>();
        private int cursor = 0;

        StubClauseDictionary() {
            // Terminal POS: V1=1, V2=2, V3=3
            // Nouns (37, 40, 45, 101, 120), adverbs (61), interjections (66) can terminate clauses
            int[] terminable = {37, 40, 42, 45, 61, 63, 64, 66, 67, 80, 101, 120, 200, 201, 202, 203};
            for (int r : terminable) {
                matrix[1][r] = 1;
                matrix[2][r] = 1;
                matrix[3][r] = 1;
            }
            // Fuzokugo connections:
            // Particles (left=210, right=200): を, は, が, に, で, へ, の, と
            int[] nounLike = {37, 40, 42, 45, 101, 120};
            for (int r : nounLike) {
                matrix[210][r] = 1;
            }
            // Adj-I ending い (left=211, right=201) connects from ADJ_I (77)
            matrix[211][77] = 1;
            // V5_W past った (left=212, right=202) connects from V5_W (93)
            matrix[212][93] = 1;
            // V1_E past た / ます (left=213, right=203) connects from V1_E (95)
            matrix[213][95] = 1;

            for (String p : Arrays.asList("を", "は", "が", "に", "で", "へ", "の", "と")) {
                fzkMap.put(p, Arrays.asList(new WnnWord(p, p, new WnnPOS(210, 200), 450)));
            }
            fzkMap.put("い", Arrays.asList(new WnnWord("い", "い", new WnnPOS(211, 201), 450)));
            fzkMap.put("った", Arrays.asList(new WnnWord("った", "った", new WnnPOS(212, 202), 450)));
            fzkMap.put("た", Arrays.asList(new WnnWord("た", "た", new WnnPOS(213, 203), 450)));
            fzkMap.put("ます", Arrays.asList(new WnnWord("ます", "ます", new WnnPOS(213, 203), 450)));
        }

        @Override public boolean isActive() { return true; }
        @Override public void setInUseState(boolean flag) {}
        @Override public int clearDictionary() { fzkEnabled = false; return 0; }
        @Override public int setDictionary(int index, int base, int high) {
            if (index == 6) fzkEnabled = true;
            return 0;
        }
        @Override public void clearApproxPattern() {}
        @Override public int setApproxPattern(String src, String dst) { return 0; }
        @Override public int setApproxPattern(int approxPattern) { return 0; }
        @Override public int searchWord(int operation, int order, String keyString) {
            currentResults = new ArrayList<>();
            cursor = 0;
            if (fzkEnabled && operation == SEARCH_EXACT) {
                List<WnnWord> hits = fzkMap.get(keyString);
                if (hits != null) currentResults.addAll(hits);
            }
            return currentResults.isEmpty() ? 0 : 1;
        }
        @Override public int searchWord(int operation, int order, String keyString, WnnWord wnnWord) {
            return searchWord(operation, order, keyString);
        }
        @Override public WnnWord getNextWord() { return getNextWord(0); }
        @Override public WnnWord getNextWord(int length) {
            if (cursor >= currentResults.size()) return null;
            return currentResults.get(cursor++);
        }
        @Override public WnnWord[] getUserDictionaryWords() { return new WnnWord[0]; }
        @Override public byte[][] getConnectMatrix() { return matrix; }
        @Override public WnnPOS getPOS(int type) {
            switch (type) {
                case POS_TYPE_V1: return new WnnPOS(1, 1);
                case POS_TYPE_V2: return new WnnPOS(2, 2);
                case POS_TYPE_V3: return new WnnPOS(3, 3);
                case POS_TYPE_MEISI: return new WnnPOS(190, 37);
                case POS_TYPE_SUUJI: return new WnnPOS(190, 2);
                case POS_TYPE_KIGOU: return new WnnPOS(186, 32);
                default: return new WnnPOS(190, 37);
            }
        }
        @Override public int clearUserDictionary() { return 0; }
        @Override public int clearLearnDictionary() { return 0; }
        @Override public int addWordToUserDictionary(WnnWord[] word, Runnable progress) { return 0; }
        @Override public int addWordToUserDictionary(WnnWord word) { return 0; }
        @Override public int removeWordFromUserDictionary(WnnWord[] word) { return 0; }
        @Override public int removeWordFromUserDictionary(WnnWord word) { return 0; }
        @Override public int learnWord(WnnWord word) { return 0; }
        @Override public int learnWord(WnnWord word, WnnWord previousWord) { return 0; }
        @Override public int forgetWord(WnnWord word) { return 0; }
    }
}
