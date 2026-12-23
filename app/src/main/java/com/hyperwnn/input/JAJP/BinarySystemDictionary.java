package com.hyperwnn.input.JAJP;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.os.Build;
import android.util.Log;

import com.hyperwnn.input.WnnPOS;
import com.hyperwnn.input.WnnWord;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Zero-copy memory-mapped binary Japanese dictionary ("NWGD" v1) generated from Mozc OSS dictionary.
 * Supports O(log N) exact search, prefix search, and 12-key dakuten/small-kana fuzzy prefix search.
 * Thread-safe: uses absolute ByteBuffer reads only (never mutates buffer position).
 */
public class BinarySystemDictionary {
    private static final String TAG = "BinarySystemDictionary";

    public static final String ASSET_NAME = "sys_dic_ja.bin";
    private static final String CACHE_DIR_NAME = "dic_cache";
    private static final String CACHE_FILE_PREFIX = "sys_dic_ja_";
    private static final Object CACHE_LOCK = new Object();

    private static final int MAGIC = 0x4E574744; // "NWGD"
    private static final int VERSION = 1;
    private static final int HEADER_SIZE = 36;
    private static final int YOMI_RECORD_SIZE = 12;
    private static final int ENTRY_RECORD_SIZE = 12;
    private static final int NORM_RECORD_SIZE = 12;

    public static final int FLAG_JIRITSU = 0x01;
    public static final int FLAG_PREDICT = 0x02;
    public static final int FLAG_READING_CORRECTION = 0x04;
    public static final int FLAG_PROPER = 0x08;

    /**
     * Functional opener used for lazy extraction of compressed dictionary streams.
     */
    public interface StreamOpener {
        InputStream open() throws IOException;
    }

    private final ByteBuffer mBuf;
    private final int mYomiCount;
    private final int mEntryCount;
    private final int mNormCount;
    private final int mEntryTableOffset;
    private final int mNormTableOffset;
    private final int mNormIdsOffset;
    private final int mStringPoolOffset;

    private BinarySystemDictionary(ByteBuffer buf) throws IOException {
        buf.order(ByteOrder.BIG_ENDIAN);
        int cap = buf.capacity();
        if (cap < HEADER_SIZE) {
            throw new IOException("Dictionary too small");
        }
        int magic = buf.getInt(0);
        int version = buf.getInt(4);
        if (magic != MAGIC || version != VERSION) {
            throw new IOException("Invalid dictionary header: magic=0x"
                    + Integer.toHexString(magic) + " version=" + version);
        }
        int yomiCount = buf.getInt(8);
        int entryCount = buf.getInt(12);
        int normCount = buf.getInt(16);
        int entryTableOffset = buf.getInt(20);
        int normTableOffset = buf.getInt(24);
        int normIdsOffset = buf.getInt(28);
        int stringPoolOffset = buf.getInt(32);

        if (yomiCount < 0 || entryCount < 0 || normCount < 0
                || entryTableOffset < HEADER_SIZE
                || normTableOffset < entryTableOffset
                || normIdsOffset < normTableOffset
                || stringPoolOffset < normIdsOffset
                || stringPoolOffset > cap
                || HEADER_SIZE + (long) yomiCount * YOMI_RECORD_SIZE > entryTableOffset
                || entryTableOffset + (long) entryCount * ENTRY_RECORD_SIZE > normTableOffset
                || normTableOffset + (long) normCount * NORM_RECORD_SIZE > normIdsOffset) {
            throw new IOException("Corrupted or truncated dictionary header");
        }
        if (yomiCount > 0 && stringPoolOffset >= cap) {
            throw new IOException("Truncated dictionary string pool");
        }

        mBuf = buf;
        mYomiCount = yomiCount;
        mEntryCount = entryCount;
        mNormCount = normCount;
        mEntryTableOffset = entryTableOffset;
        mNormTableOffset = normTableOffset;
        mNormIdsOffset = normIdsOffset;
        mStringPoolOffset = stringPoolOffset;
    }

    /**
     * Load from Android Context: uses direct APK mmap when uncompressed,
     * or extracts once to private non-backed-up storage and memory-maps the cached file
     * when compressed inside the APK (avoids holding ~9MB on the Java heap).
     */
    public static BinarySystemDictionary loadFromAssets(Context context, String assetName) {
        if (context == null) {
            return null;
        }
        final AssetManager assets = context.getAssets();
        if (assets == null) {
            return null;
        }
        // Fast path: uncompressed asset in APK
        BinarySystemDictionary mapped = tryLoadUncompressedAsset(assets, assetName);
        if (mapped != null) {
            return mapped;
        }
        // Compressed asset path: extract once to private cache dir and mmap
        File baseDir = context.getNoBackupFilesDir();
        if (baseDir == null) {
            baseDir = context.getCacheDir();
        }
        if (baseDir == null) {
            return loadFromAssets(assets, assetName);
        }
        File cacheDir = new File(baseDir, CACHE_DIR_NAME);
        String cacheFileName = buildCacheFileName(context);
        try {
            return loadFromStreamCached(() -> assets.open(assetName), cacheDir, cacheFileName);
        } catch (IOException e) {
            Log.w(TAG, "Cached mmap extraction failed, falling back to in-memory load: " + assetName, e);
            return loadFromAssets(assets, assetName);
        }
    }

    /**
     * Load from Android AssetManager using zero-copy mmap when uncompressed,
     * falling back to stream load if compressed.
     */
    public static BinarySystemDictionary loadFromAssets(AssetManager assets, String assetName) {
        if (assets == null) {
            return null;
        }
        BinarySystemDictionary mapped = tryLoadUncompressedAsset(assets, assetName);
        if (mapped != null) {
            return mapped;
        }
        // Fallback when asset is compressed in APK and no Context is available
        try (InputStream is = assets.open(assetName)) {
            return new BinarySystemDictionary(ByteBuffer.wrap(readAllBytes(is)));
        } catch (IOException e) {
            Log.w(TAG, "Failed to load binary dictionary: " + assetName, e);
            return null;
        }
    }

    private static BinarySystemDictionary tryLoadUncompressedAsset(AssetManager assets, String assetName) {
        try (AssetFileDescriptor afd = assets.openFd(assetName);
             FileInputStream fis = afd.createInputStream();
             FileChannel channel = fis.getChannel()) {
            ByteBuffer mapped = channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.getStartOffset(),
                    afd.getDeclaredLength());
            return new BinarySystemDictionary(mapped);
        } catch (IOException ignored) {
            return null;
        }
    }

    /**
     * Extract a compressed dictionary stream once into cacheDir/cacheFileName and memory-map it.
     * Subsequent calls reuse the extracted file directly via zero-copy mmap without invoking opener.
     * Also removes stale cached versions matching sys_dic_ja_*.bin.
     */
    public static BinarySystemDictionary loadFromStreamCached(
            StreamOpener opener, File cacheDir, String cacheFileName) throws IOException {
        synchronized (CACHE_LOCK) {
            if (!cacheDir.exists() && !cacheDir.mkdirs() && !cacheDir.isDirectory()) {
                throw new IOException("Cannot create dictionary cache dir: " + cacheDir);
            }
            File target = new File(cacheDir, cacheFileName);
            if (target.isFile() && target.length() >= HEADER_SIZE) {
                try {
                    return loadFromFile(target);
                } catch (IOException corrupt) {
                    // Remove corrupted cache file and re-extract
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
            }

            // Clean up older cached versions and leftover temp files
            File[] existing = cacheDir.listFiles();
            if (existing != null) {
                for (File f : existing) {
                    String name = f.getName();
                    if ((name.startsWith(CACHE_FILE_PREFIX) && !name.equals(cacheFileName))
                            || name.endsWith(".tmp")) {
                        //noinspection ResultOfMethodCallIgnored
                        f.delete();
                    }
                }
            }

            File tmpFile = new File(cacheDir, cacheFileName + ".tmp");
            try (InputStream is = opener.open();
                 FileOutputStream fos = new FileOutputStream(tmpFile)) {
                byte[] buf = new byte[32768];
                int n;
                while ((n = is.read(buf)) >= 0) {
                    if (n > 0) {
                        fos.write(buf, 0, n);
                    }
                }
                fos.flush();
            } catch (IOException e) {
                //noinspection ResultOfMethodCallIgnored
                tmpFile.delete();
                throw e;
            }

            if (target.exists() && !target.delete()) {
                //noinspection ResultOfMethodCallIgnored
                tmpFile.delete();
                throw new IOException("Failed to replace old cached dictionary: " + target);
            }
            if (!tmpFile.renameTo(target)) {
                //noinspection ResultOfMethodCallIgnored
                tmpFile.delete();
                throw new IOException("Failed to rename cached dictionary to: " + target);
            }
            return loadFromFile(target);
        }
    }

    private static String buildCacheFileName(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            if (pm != null) {
                PackageInfo pi = pm.getPackageInfo(context.getPackageName(), 0);
                if (pi != null) {
                    long vc = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                            ? pi.getLongVersionCode()
                            : pi.versionCode;
                    return CACHE_FILE_PREFIX + VERSION + "_" + vc + "_" + pi.lastUpdateTime + ".bin";
                }
            }
        } catch (Exception ignored) {
            // Fall through to default tag
        }
        return CACHE_FILE_PREFIX + VERSION + "_default.bin";
    }

    private static byte[] readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] tmp = new byte[32768];
        int n;
        while ((n = is.read(tmp)) >= 0) {
            if (n > 0) {
                bos.write(tmp, 0, n);
            }
        }
        return bos.toByteArray();
    }

    /**
     * Load directly from a file on disk (used by JVM unit tests and tools).
     */
    public static BinarySystemDictionary loadFromFile(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             FileChannel channel = fis.getChannel()) {
            ByteBuffer mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
            return new BinarySystemDictionary(mapped);
        }
    }

    public int getYomiCount() {
        return mYomiCount;
    }

    public int getEntryCount() {
        return mEntryCount;
    }

    /**
     * Fast O(log N) check for whether any entry starts with the given reading prefix.
     */
    public boolean hasPrefix(String prefix) {
        if (prefix == null || prefix.isEmpty() || mYomiCount == 0) {
            return false;
        }
        byte[] keyBytes = prefix.getBytes(StandardCharsets.UTF_8);
        int idx = lowerBoundYomi(keyBytes);
        if (idx >= mYomiCount) {
            return false;
        }
        int recOff = HEADER_SIZE + idx * YOMI_RECORD_SIZE;
        int yStrOff = mBuf.getInt(recOff);
        int yByteLen = mBuf.getShort(recOff + 4) & 0xFFFF;
        return startsWithBytes(mStringPoolOffset + yStrOff, yByteLen, keyBytes);
    }

    /**
     * Normalize hiragana reading for 12-key toggle/flick fuzzy search
     * (strips dakuten/handakuten and maps small kana to large kana).
     */
    public static String normalize12KeyYomi(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            sb.append(normalize12KeyChar(s.charAt(i)));
        }
        return sb.toString();
    }

    private static char normalize12KeyChar(char c) {
        switch (c) {
            case 'ぁ': return 'あ';
            case 'ぃ': return 'い';
            case 'ぅ': return 'う';
            case 'ぇ': return 'え';
            case 'ぉ': return 'お';
            case 'が': return 'か';
            case 'ぎ': return 'き';
            case 'ぐ': return 'く';
            case 'げ': return 'け';
            case 'ご': return 'こ';
            case 'ざ': return 'さ';
            case 'じ': return 'し';
            case 'ず': return 'す';
            case 'ぜ': return 'せ';
            case 'ぞ': return 'そ';
            case 'だ': return 'た';
            case 'ぢ': return 'ち';
            case 'っ':
            case 'づ': return 'つ';
            case 'で': return 'て';
            case 'ど': return 'と';
            case 'ば':
            case 'ぱ': return 'は';
            case 'び':
            case 'ぴ': return 'ひ';
            case 'ぶ':
            case 'ぷ': return 'ふ';
            case 'べ':
            case 'ぺ': return 'へ';
            case 'ぼ':
            case 'ぽ': return 'ほ';
            case 'ゃ': return 'や';
            case 'ゅ': return 'ゆ';
            case 'ょ': return 'よ';
            case 'ゎ': return 'わ';
            case 'ゔ': return 'う';
            default: return c;
        }
    }

    /**
     * Directional 12-key fuzzy prefix check:
     * <ul>
     *   <li>Plain (unaccented, full-size) characters in {@code input} may match their
     *       dakuten, handakuten, or small-kana variants in {@code candidateYomi}
     *       (e.g., {@code "かつこう"} -&gt; {@code "がっこう"}, {@code "ちよつと"} -&gt; {@code "ちょっと"}).</li>
     *   <li>Explicitly accented (dakuten/handakuten) or small-kana characters in {@code input}
     *       must match {@code candidateYomi} identically at that position so explicit input
     *       like {@code "にほんご"} never surfaces unaccented words like {@code "にほんこく"}.</li>
     * </ul>
     */
    public static boolean matches12KeyFuzzyPrefix(String input, String candidateYomi) {
        if (input == null || candidateYomi == null) {
            return false;
        }
        int len = input.length();
        if (candidateYomi.length() < len) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            char inChar = input.charAt(i);
            char candChar = candidateYomi.charAt(i);
            if (inChar == candChar) {
                continue;
            }
            if (normalize12KeyChar(inChar) != inChar) {
                return false;
            }
            if (normalize12KeyChar(candChar) != inChar) {
                return false;
            }
        }
        return true;
    }

    /**
     * Exact match search (used for single/consecutive clause conversion and exact lookup).
     *
     * @param yomi        exact reading
     * @param jiritsuOnly if true, only returns entries with FLAG_JIRITSU (usable in clause conversion)
     * @param maxResults  maximum number of entries to return
     * @param freqBase    output frequency lower bound (e.g., 400)
     * @param freqHigh    output frequency upper bound (e.g., 520)
     */
    public List<WnnWord> searchExact(String yomi, boolean jiritsuOnly, int maxResults, int freqBase, int freqHigh) {
        List<WnnWord> result = new ArrayList<>();
        if (yomi == null || yomi.isEmpty() || mYomiCount == 0) {
            return result;
        }
        byte[] keyBytes = yomi.getBytes(StandardCharsets.UTF_8);
        int idx = binarySearchYomiExact(keyBytes);
        if (idx < 0) {
            return result;
        }
        int recOff = HEADER_SIZE + idx * YOMI_RECORD_SIZE;
        int count = mBuf.getShort(recOff + 6) & 0xFFFF;
        int start = mBuf.getInt(recOff + 8);
        for (int i = 0; i < count && result.size() < maxResults; i++) {
            int eOff = mEntryTableOffset + (start + i) * ENTRY_RECORD_SIZE;
            int flags = mBuf.get(eOff + 5) & 0xFF;
            if (jiritsuOnly && (flags & FLAG_JIRITSU) == 0) {
                continue;
            }
            String cand = readString(mBuf.getInt(eOff), mBuf.get(eOff + 4) & 0xFF);
            int posL = mBuf.getShort(eOff + 6) & 0xFFFF;
            int posR = mBuf.getShort(eOff + 8) & 0xFFFF;
            int rawFreq = mBuf.getShort(eOff + 10) & 0xFFFF;
            int mappedFreq = scaleFreq(rawFreq, freqBase, freqHigh);
            result.add(new WnnWord(cand, yomi, new WnnPOS(posL, posR), mappedFreq));
        }
        return result;
    }

    /**
     * Prediction search supporting exact-match boost, prefix matching, reading correction,
     * and optional 12-key dakuten/small-kana fuzzy matching.
     *
     * @param prefix      input reading
     * @param exactOnly   if true, only exact reading matches are returned
     * @param fuzzy12Key  if true, also searches normalized 12-key index
     * @param maxResults  maximum number of candidates
     */
    public List<WnnWord> searchPredict(String prefix, boolean exactOnly, boolean fuzzy12Key, int maxResults) {
        if (prefix == null || prefix.isEmpty() || mYomiCount == 0) {
            return Collections.emptyList();
        }
        HashMap<String, WnnWord> bestByCand = new HashMap<>();
        byte[] keyBytes = prefix.getBytes(StandardCharsets.UTF_8);

        // 1. Direct yomi_index lookup (exact + prefix)
        int startIdx = lowerBoundYomi(keyBytes);
        int scannedYomis = 0;
        // Scan up to 160 matching yomi buckets (fast even for 1-char prefixes)
        int maxYomiScan = exactOnly ? 1 : (prefix.length() == 1 ? 180 : 140);
        for (int idx = startIdx; idx < mYomiCount && scannedYomis < maxYomiScan; idx++) {
            int recOff = HEADER_SIZE + idx * YOMI_RECORD_SIZE;
            int yStrOff = mBuf.getInt(recOff);
            int yByteLen = mBuf.getShort(recOff + 4) & 0xFFFF;
            if (!startsWithBytes(mStringPoolOffset + yStrOff, yByteLen, keyBytes)) {
                break;
            }
            boolean isExact = (yByteLen == keyBytes.length);
            if (exactOnly && !isExact) {
                break;
            }
            scannedYomis++;
            String yomi = readString(yStrOff, yByteLen);
            int extraChars = Math.max(0, yomi.length() - prefix.length());
            int count = mBuf.getShort(recOff + 6) & 0xFFFF;
            int eStart = mBuf.getInt(recOff + 8);
            int perYomiCap = isExact ? 24 : (prefix.length() == 1 ? 3 : 6);
            int added = 0;
            for (int i = 0; i < count && added < perYomiCap; i++) {
                int eOff = mEntryTableOffset + (eStart + i) * ENTRY_RECORD_SIZE;
                int flags = mBuf.get(eOff + 5) & 0xFF;
                if ((flags & FLAG_PREDICT) == 0) {
                    continue;
                }
                int rawFreq = mBuf.getShort(eOff + 10) & 0xFFFF;
                // Score: exact match gets strong boost; longer suffix gets gentle decay
                int score = rawFreq;
                if (isExact) {
                    if ((flags & FLAG_READING_CORRECTION) != 0) {
                        score = rawFreq + 15; // helpful, but does not override real exact words
                    } else {
                        score = rawFreq + 140;
                    }
                } else {
                    score = rawFreq - Math.min(180, extraChars * 22);
                    if ((flags & FLAG_PROPER) != 0 && prefix.length() <= 2) {
                        score -= 40;
                    }
                }
                String cand = readString(mBuf.getInt(eOff), mBuf.get(eOff + 4) & 0xFF);
                int posL = mBuf.getShort(eOff + 6) & 0xFFFF;
                int posR = mBuf.getShort(eOff + 8) & 0xFFFF;
                putIfBetter(bestByCand, cand, yomi, posL, posR, score);
                added++;
            }
        }

        // 2. 12-key fuzzy search via normalized index (e.g. "かつこう" -> "学校", "ちよつと" -> "ちょっと")
        if (fuzzy12Key && !exactOnly && mNormCount > 0) {
            String normPrefix = normalize12KeyYomi(prefix);
            byte[] normBytes = normPrefix.getBytes(StandardCharsets.UTF_8);
            int normStart = lowerBoundNorm(normBytes);
            int maxNormScan = (normPrefix.length() == 1) ? 40 : 80;
            int scannedNorms = 0;
            for (int nIdx = normStart; nIdx < mNormCount && scannedNorms < maxNormScan; nIdx++) {
                int nRecOff = mNormTableOffset + nIdx * NORM_RECORD_SIZE;
                int nStrOff = mBuf.getInt(nRecOff);
                int nByteLen = mBuf.getShort(nRecOff + 4) & 0xFFFF;
                if (!startsWithBytes(mStringPoolOffset + nStrOff, nByteLen, normBytes)) {
                    break;
                }
                boolean normExact = (nByteLen == normBytes.length);
                scannedNorms++;
                int yidCount = mBuf.getShort(nRecOff + 6) & 0xFFFF;
                int yidStart = mBuf.getInt(nRecOff + 8);
                int yidCap = Math.min(yidCount, 12);
                for (int j = 0; j < yidCap; j++) {
                    int yomiId = mBuf.getInt(mNormIdsOffset + (yidStart + j) * 4);
                    int yRecOff = HEADER_SIZE + yomiId * YOMI_RECORD_SIZE;
                    int yStrOff = mBuf.getInt(yRecOff);
                    int yByteLen = mBuf.getShort(yRecOff + 4) & 0xFFFF;
                    String yomi = readString(yStrOff, yByteLen);
                    // Skip if already covered by direct exact prefix match, or if the candidate
                    // drops/changes an explicitly typed dakuten, handakuten, or small-kana character.
                    if (yomi.startsWith(prefix) || !matches12KeyFuzzyPrefix(prefix, yomi)) {
                        continue;
                    }
                    int extraChars = Math.max(0, yomi.length() - prefix.length());
                    int count = mBuf.getShort(yRecOff + 6) & 0xFFFF;
                    int eStart = mBuf.getInt(yRecOff + 8);
                    int perYomiCap = normExact ? 6 : 2;
                    int added = 0;
                    for (int i = 0; i < count && added < perYomiCap; i++) {
                        int eOff = mEntryTableOffset + (eStart + i) * ENTRY_RECORD_SIZE;
                        int flags = mBuf.get(eOff + 5) & 0xFF;
                        if ((flags & FLAG_PREDICT) == 0 || (flags & FLAG_READING_CORRECTION) != 0) {
                            continue;
                        }
                        int rawFreq = mBuf.getShort(eOff + 10) & 0xFFFF;
                        // Slightly penalized compared to exact-accented readings,
                        // yet high enough to surface prominently when user omits dakuten/small-kana
                        int score = normExact
                                ? (rawFreq + 75)
                                : (rawFreq - 55 - Math.min(180, extraChars * 25));
                        String cand = readString(mBuf.getInt(eOff), mBuf.get(eOff + 4) & 0xFF);
                        int posL = mBuf.getShort(eOff + 6) & 0xFFFF;
                        int posR = mBuf.getShort(eOff + 8) & 0xFFFF;
                        putIfBetter(bestByCand, cand, yomi, posL, posR, score);
                        added++;
                    }
                }
            }
        }

        List<WnnWord> list = new ArrayList<>(bestByCand.values());
        Collections.sort(list, new Comparator<WnnWord>() {
            @Override
            public int compare(WnnWord a, WnnWord b) {
                int c = Integer.compare(b.frequency, a.frequency);
                if (c != 0) return c;
                return Integer.compare(a.stroke.length(), b.stroke.length());
            }
        });
        if (list.size() > maxResults) {
            return list.subList(0, maxResults);
        }
        return list;
    }

    private static void putIfBetter(HashMap<String, WnnWord> map, String cand, String yomi,
                                    int posL, int posR, int score) {
        WnnWord prev = map.get(cand);
        if (prev == null || score > prev.frequency) {
            map.put(cand, new WnnWord(cand, yomi, new WnnPOS(posL, posR), score));
        }
    }

    private static int scaleFreq(int rawFreq, int base, int high) {
        if (high <= base) {
            return base;
        }
        int clamped = Math.max(0, Math.min(1000, rawFreq));
        return base + (clamped * (high - base)) / 1000;
    }

    private int binarySearchYomiExact(byte[] key) {
        int lo = 0;
        int hi = mYomiCount - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int recOff = HEADER_SIZE + mid * YOMI_RECORD_SIZE;
            int strOff = mBuf.getInt(recOff);
            int strLen = mBuf.getShort(recOff + 4) & 0xFFFF;
            int cmp = compareBytes(mStringPoolOffset + strOff, strLen, key);
            if (cmp < 0) {
                lo = mid + 1;
            } else if (cmp > 0) {
                hi = mid - 1;
            } else {
                return mid;
            }
        }
        return -1;
    }

    private int lowerBoundYomi(byte[] prefix) {
        int lo = 0;
        int hi = mYomiCount;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            int recOff = HEADER_SIZE + mid * YOMI_RECORD_SIZE;
            int strOff = mBuf.getInt(recOff);
            int strLen = mBuf.getShort(recOff + 4) & 0xFFFF;
            if (compareBytes(mStringPoolOffset + strOff, strLen, prefix) < 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private int lowerBoundNorm(byte[] prefix) {
        int lo = 0;
        int hi = mNormCount;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            int recOff = mNormTableOffset + mid * NORM_RECORD_SIZE;
            int strOff = mBuf.getInt(recOff);
            int strLen = mBuf.getShort(recOff + 4) & 0xFFFF;
            if (compareBytes(mStringPoolOffset + strOff, strLen, prefix) < 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private int compareBytes(int bufOff, int bufLen, byte[] key) {
        int minLen = Math.min(bufLen, key.length);
        for (int i = 0; i < minLen; i++) {
            int a = mBuf.get(bufOff + i) & 0xFF;
            int b = key[i] & 0xFF;
            if (a != b) {
                return a - b;
            }
        }
        return bufLen - key.length;
    }

    private boolean startsWithBytes(int bufOff, int bufLen, byte[] prefix) {
        if (bufLen < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (mBuf.get(bufOff + i) != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private String readString(int relOff, int byteLen) {
        byte[] bytes = new byte[byteLen];
        int absOff = mStringPoolOffset + relOff;
        for (int i = 0; i < byteLen; i++) {
            bytes[i] = mBuf.get(absOff + i);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
