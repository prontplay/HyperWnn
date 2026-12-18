package net.gorry.android.input.nicownng;

/**
 * Pure Java scoring helper for the learning dictionary so it can be unit-tested
 * on the JVM without loading native JNI libraries.
 */
public final class LearningScoreCalculator {
    private static final long MILLIS_PER_DAY = 24L * 60L * 60L * 1000L;

    private LearningScoreCalculator() {}

    /**
     * Compute dynamic learning score from base offset, repeated selection count, and recency.
     * - Single selection (useCount == 1): modest boost (base - 65) so one accidental commit
     *   does not permanently override very frequent standard words or multi-use learned words.
     * - Repeated selection (useCount >= 2): climbs steadily above standard dictionary ceiling.
     * - Old unused entries decay gently every 30 days (capped at -60).
     */
    public static int computeLearnFrequency(int baseOffset, int useCount, long lastUsedMillis, long nowMillis) {
        if (baseOffset < 0) {
            return -1;
        }
        int score;
        if (useCount <= 1) {
            score = baseOffset - 65;
        } else if (useCount == 2) {
            score = baseOffset - 10;
        } else {
            score = baseOffset + Math.min(120, (useCount - 2) * 20);
        }
        if (lastUsedMillis > 0 && nowMillis > lastUsedMillis) {
            long ageDays = (nowMillis - lastUsedMillis) / MILLIS_PER_DAY;
            if (ageDays >= 30) {
                int decay = (int) Math.min(60L, (ageDays / 30L) * 15L);
                score -= decay;
            }
        }
        return Math.max(450, score);
    }
}
