package net.gorry.android.input.nicownng.JAJP;

import net.gorry.android.input.nicownng.WnnPOS;
import net.gorry.android.input.nicownng.WnnWord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Generates dynamic rule-based conversion candidates commonly expected on modern
 * feature phones and smartphones:
 *  - Relative dates / time / weekday / Japanese imperial era (きょう, あした, いま, ことし, れいわ...)
 *  - 4-digit year <-> Japanese era (2026 -> 令和8年)
 *  - 4-digit MMDD / HHMM shortcuts (1218 -> 12/18, 12月18日, 12:18)
 *  - Simple arithmetic calculator (e.g. "120*8=" -> "960", "960")
 */
public class DynamicCandidateConverter {
    private static final String[] WEEKDAYS_JA = {"", "日", "月", "火", "水", "木", "金", "土"};
    private static final DecimalFormat COMMA_INT_FORMAT = new DecimalFormat("#,###");

    private WnnPOS mPosDefault = new WnnPOS(190, 37);

    public void setDefaultPOS(WnnPOS pos) {
        if (pos != null) {
            mPosDefault = pos;
        }
    }

    public List<WnnWord> generate(String inputHiragana, String inputRomaji) {
        return generate(inputHiragana, inputRomaji, Calendar.getInstance());
    }

    /**
     * Package/test-friendly entry point accepting explicit Calendar.
     */
    public List<WnnWord> generate(String inputHiragana, String inputRomaji, Calendar now) {
        List<WnnWord> list = new ArrayList<>();
        if (inputHiragana == null || inputHiragana.isEmpty()) {
            return list;
        }

        // 1. Simple calculator (e.g. "120*8=", "1500+300=", "100/4=")
        String exprSource = (inputRomaji != null && inputRomaji.endsWith("="))
                ? inputRomaji
                : (inputHiragana.endsWith("=") ? inputHiragana : null);
        if (exprSource != null && exprSource.length() >= 4) {
            String calc = evaluateSimpleExpression(exprSource.substring(0, exprSource.length() - 1));
            if (calc != null) {
                list.add(new WnnWord(calc, inputHiragana, mPosDefault, 950));
                String withComma = formatWithCommaIfInteger(calc);
                if (withComma != null && !withComma.equals(calc)) {
                    list.add(new WnnWord(withComma, inputHiragana, mPosDefault, 940));
                }
                list.add(new WnnWord(exprSource + calc, inputHiragana, mPosDefault, 920));
                return list;
            }
        }

        // 2. Date / Time / Era keywords
        if ("きょう".equals(inputHiragana) || "きよう".equals(inputHiragana)) {
            addDateCandidates(list, inputHiragana, now, 0);
        } else if ("あした".equals(inputHiragana) || "あす".equals(inputHiragana)) {
            addDateCandidates(list, inputHiragana, now, 1);
        } else if ("あさって".equals(inputHiragana) || "あさつて".equals(inputHiragana)) {
            addDateCandidates(list, inputHiragana, now, 2);
        } else if ("きのう".equals(inputHiragana)) {
            addDateCandidates(list, inputHiragana, now, -1);
        } else if ("おととい".equals(inputHiragana)) {
            addDateCandidates(list, inputHiragana, now, -2);
        } else if ("いま".equals(inputHiragana) || "じかん".equals(inputHiragana)) {
            addTimeCandidates(list, inputHiragana, now);
        } else if ("ことし".equals(inputHiragana)) {
            addYearCandidates(list, inputHiragana, now.get(Calendar.YEAR));
        } else if ("らいねん".equals(inputHiragana)) {
            addYearCandidates(list, inputHiragana, now.get(Calendar.YEAR) + 1);
        } else if ("きょねん".equals(inputHiragana) || "きよねん".equals(inputHiragana)) {
            addYearCandidates(list, inputHiragana, now.get(Calendar.YEAR) - 1);
        } else if ("こんげつ".equals(inputHiragana)) {
            addMonthCandidates(list, inputHiragana, now, 0);
        } else if ("らいげつ".equals(inputHiragana)) {
            addMonthCandidates(list, inputHiragana, now, 1);
        } else if ("せんげつ".equals(inputHiragana)) {
            addMonthCandidates(list, inputHiragana, now, -1);
        } else if ("れいわ".equals(inputHiragana)) {
            int rYear = now.get(Calendar.YEAR) - 2018;
            if (rYear >= 1) {
                list.add(new WnnWord("令和" + rYear + "年", inputHiragana, mPosDefault, 500));
            }
        } else if ("ようび".equals(inputHiragana)) {
            String wd = WEEKDAYS_JA[now.get(Calendar.DAY_OF_WEEK)];
            list.add(new WnnWord(wd + "曜日", inputHiragana, mPosDefault, 520));
            list.add(new WnnWord("(" + wd + ")", inputHiragana, mPosDefault, 500));
        }

        // 3. 4-digit numeric shortcuts (year -> Japanese era, MMDD -> date, HHMM -> time)
        String digits = toHalfDigitsIfAllDigits(inputHiragana);
        if (digits != null && digits.length() == 4) {
            int val = Integer.parseInt(digits);
            int hi = val / 100;
            int lo = val % 100;
            // Year -> Japanese era
            String era = toJapaneseEraYear(val);
            if (era != null) {
                list.add(new WnnWord(era, inputHiragana, mPosDefault, 520));
            }
            // MMDD
            if (hi >= 1 && hi <= 12 && lo >= 1 && lo <= 31) {
                list.add(new WnnWord(String.format(Locale.US, "%d/%d", hi, lo), inputHiragana, mPosDefault, 510));
                list.add(new WnnWord(String.format(Locale.US, "%d月%d日", hi, lo), inputHiragana, mPosDefault, 505));
            }
            // HHMM
            if (hi >= 0 && hi <= 23 && lo >= 0 && lo <= 59) {
                list.add(new WnnWord(String.format(Locale.US, "%d:%02d", hi, lo), inputHiragana, mPosDefault, 500));
                list.add(new WnnWord(String.format(Locale.US, "%d時%02d分", hi, lo), inputHiragana, mPosDefault, 495));
            }
        }

        return list;
    }

    private void addDateCandidates(List<WnnWord> list, String yomi, Calendar base, int dayOffset) {
        Calendar cal = (Calendar) base.clone();
        cal.add(Calendar.DAY_OF_MONTH, dayOffset);
        int y = cal.get(Calendar.YEAR);
        int m = cal.get(Calendar.MONTH) + 1;
        int d = cal.get(Calendar.DAY_OF_MONTH);
        String wd = WEEKDAYS_JA[cal.get(Calendar.DAY_OF_WEEK)];

        list.add(new WnnWord(String.format(Locale.US, "%d/%02d/%02d", y, m, d), yomi, mPosDefault, 530));
        list.add(new WnnWord(String.format(Locale.US, "%d年%d月%d日", y, m, d), yomi, mPosDefault, 525));
        list.add(new WnnWord(String.format(Locale.US, "%d月%d日(%s)", m, d, wd), yomi, mPosDefault, 520));
        list.add(new WnnWord(String.format(Locale.US, "%d/%d", m, d), yomi, mPosDefault, 515));
        String era = toJapaneseEraYear(y);
        if (era != null) {
            list.add(new WnnWord(String.format(Locale.US, "%s%d月%d日", era, m, d), yomi, mPosDefault, 510));
        }
    }

    private void addTimeCandidates(List<WnnWord> list, String yomi, Calendar now) {
        int h = now.get(Calendar.HOUR_OF_DAY);
        int m = now.get(Calendar.MINUTE);
        list.add(new WnnWord(String.format(Locale.US, "%02d:%02d", h, m), yomi, mPosDefault, 530));
        list.add(new WnnWord(String.format(Locale.US, "%d時%02d分", h, m), yomi, mPosDefault, 520));
    }

    private void addYearCandidates(List<WnnWord> list, String yomi, int year) {
        list.add(new WnnWord(year + "年", yomi, mPosDefault, 530));
        String era = toJapaneseEraYear(year);
        if (era != null) {
            list.add(new WnnWord(era, yomi, mPosDefault, 520));
        }
    }

    private void addMonthCandidates(List<WnnWord> list, String yomi, Calendar base, int monthOffset) {
        Calendar cal = (Calendar) base.clone();
        cal.add(Calendar.MONTH, monthOffset);
        int y = cal.get(Calendar.YEAR);
        int m = cal.get(Calendar.MONTH) + 1;
        list.add(new WnnWord(m + "月", yomi, mPosDefault, 525));
        list.add(new WnnWord(String.format(Locale.US, "%d年%d月", y, m), yomi, mPosDefault, 520));
    }

    public static String toJapaneseEraYear(int year) {
        if (year >= 2019) {
            int n = year - 2018;
            return "令和" + (n == 1 ? "元" : n) + "年";
        } else if (year >= 1989) {
            int n = year - 1988;
            return "平成" + (n == 1 ? "元" : n) + "年";
        } else if (year >= 1926) {
            int n = year - 1925;
            return "昭和" + (n == 1 ? "元" : n) + "年";
        }
        return null;
    }

    private static String toHalfDigitsIfAllDigits(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            } else if (c >= '０' && c <= '９') {
                sb.append((char) ('0' + (c - '０')));
            } else {
                return null;
            }
        }
        return sb.toString();
    }

    private static String formatWithCommaIfInteger(String numStr) {
        try {
            if (numStr.indexOf('.') >= 0) {
                return null;
            }
            long v = Long.parseLong(numStr);
            if (Math.abs(v) < 1000) {
                return null;
            }
            return COMMA_INT_FORMAT.format(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Evaluate simple binary/chained arithmetic expressions: +, -, *, / with standard precedence.
     */
    static String evaluateSimpleExpression(String expr) {
        if (expr == null || expr.isEmpty() || expr.length() > 32) {
            return null;
        }
        // Normalize full-width operators/digits
        StringBuilder norm = new StringBuilder(expr.length());
        boolean hasOp = false;
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (c >= '０' && c <= '９') {
                norm.append((char) ('0' + (c - '０')));
            } else if ((c >= '0' && c <= '9') || c == '.') {
                norm.append(c);
            } else if (c == '+' || c == '＋') {
                norm.append('+');
                hasOp = true;
            } else if (c == '-' || c == '－') {
                norm.append('-');
                hasOp = true;
            } else if (c == '*' || c == '＊' || c == '×') {
                norm.append('*');
                hasOp = true;
            } else if (c == '/' || c == '／' || c == '÷') {
                norm.append('/');
                hasOp = true;
            } else {
                return null;
            }
        }
        if (!hasOp) {
            return null;
        }
        try {
            SimpleExprParser p = new SimpleExprParser(norm.toString());
            BigDecimal result = p.parseExpression();
            if (!p.isAtEnd() || result == null) {
                return null;
            }
            BigDecimal stripped = result.stripTrailingZeros();
            if (stripped.scale() < 0) {
                stripped = stripped.setScale(0);
            }
            return stripped.toPlainString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static class SimpleExprParser {
        private final String s;
        private int pos = 0;

        SimpleExprParser(String s) {
            this.s = s;
        }

        boolean isAtEnd() {
            return pos == s.length();
        }

        BigDecimal parseExpression() {
            BigDecimal left = parseTerm();
            while (pos < s.length()) {
                char op = s.charAt(pos);
                if (op == '+' || op == '-') {
                    pos++;
                    BigDecimal right = parseTerm();
                    left = (op == '+') ? left.add(right) : left.subtract(right);
                } else {
                    break;
                }
            }
            return left;
        }

        BigDecimal parseTerm() {
            BigDecimal left = parseNumber();
            while (pos < s.length()) {
                char op = s.charAt(pos);
                if (op == '*' || op == '/') {
                    pos++;
                    BigDecimal right = parseNumber();
                    if (op == '*') {
                        left = left.multiply(right);
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw new ArithmeticException("div by zero");
                        }
                        left = left.divide(right, 6, RoundingMode.HALF_UP);
                    }
                } else {
                    break;
                }
            }
            return left;
        }

        BigDecimal parseNumber() {
            int start = pos;
            if (pos < s.length() && s.charAt(pos) == '-') {
                pos++;
            }
            boolean hasDigit = false;
            boolean hasDot = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c >= '0' && c <= '9') {
                    hasDigit = true;
                    pos++;
                } else if (c == '.' && !hasDot) {
                    hasDot = true;
                    pos++;
                } else {
                    break;
                }
            }
            if (!hasDigit) {
                throw new IllegalArgumentException("Expected number");
            }
            return new BigDecimal(s.substring(start, pos));
        }
    }
}
