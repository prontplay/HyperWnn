package net.gorry.android.input.nicownng.JAJP;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.util.Log;

import net.gorry.android.input.nicownng.WnnPOS;
import net.gorry.android.input.nicownng.WnnWord;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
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
        if (buf.capacity() < HEADER_SIZE) {
            throw new IOException("Dictionary too small");
        }
        int magic = buf.getInt(0);
        int version = buf.getInt(4);
        if (magic != MAGIC || version != VERSION) {
            throw new IOException("Invalid dictionary header: magic=0x"
                    + Integer.toHexString(magic) + " version=" + version);
        }
        mBuf = buf;
        mYomiCount = buf.getInt(8);
        mEntryCount = buf.getInt(12);
        mNormCount = buf.getInt(16);
        mEntryTableOffset = buf.getInt(20);
        mNormTableOffset = buf.getInt(24);
        mNormIdsOffset = buf.getInt(28);
        mStringPoolOffset = buf.getInt(32);
    }

    /**
     * Load from Android AssetManager using zero-copy mmap when uncompressed,
     * falling back to stream load if compressed.
     */
    public static BinarySystemDictionary loadFromAssets(AssetManager assets, String assetName) {
        if (assets == null) {
            return null;
        }
        try (AssetFileDescriptor afd = assets.openFd(assetName);
             FileInputStream fis = afd.createInputStream();
             FileChannel channel = fis.getChannel()) {
            ByteBuffer mapped = channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.getStartOffset(),
                    afd.getDeclaredLength());
            return new BinarySystemDictionary(mapped);
        } catch (IOException mmapErr) {
            // Fallback when asset is compressed in APK
            try (InputStream is = assets.open(assetName)) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] tmp = new byte[16384];
                int n;
                while ((n = is.read(tmp)) >= 0) {
                    bos.write(tmp, 0, n);
                }
                return new BinarySystemDictionary(ByteBuffer.wrap(bos.toByteArray()));
            } catch (IOException e) {
                Log.w(TAG, "Failed to load binary dictionary: " + assetName, e);
                return null;
            }
        }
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
                    // Skip if already covered by direct exact prefix match
                    if (yomi.startsWith(prefix)) {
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
