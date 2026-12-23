package com.hyperwnn.input;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.SparseArray;

/**
 * Resolution-independent native Canvas drawable for soft keyboard button icons.
 * Renders crisp vector geometry and native FreeType glyphs at exact screen pixel density,
 * dynamically sized to each key's bounds so icons never blur on compact hdpi screens or
 * overflow narrow QWERTY keys.
 */
public class SoftKeyIconDrawable extends Drawable {

	private static final int KIND_DEL = 1;
	private static final int KIND_DEL_STACKED = 2;
	private static final int KIND_ENTER_JP = 3;
	private static final int KIND_ENTER_JP_STACKED = 4;
	private static final int KIND_ENTER = 5;
	private static final int KIND_SPACE_CONV = 6;
	private static final int KIND_SPACE = 7;
	private static final int KIND_ZEN_SPACE = 8;
	private static final int KIND_SHIFT = 9;
	private static final int KIND_SHIFTLOCK = 10;
	private static final int KIND_ARROW_LEFT = 11;
	private static final int KIND_ARROW_RIGHT = 12;
	private static final int KIND_ARROW_UP = 13;
	private static final int KIND_ARROW_DOWN = 14;
	private static final int KIND_12_ARROW_LEFT = 15;
	private static final int KIND_12_ARROW_RIGHT = 16;
	private static final int KIND_12_ARROW_UP = 17;
	private static final int KIND_12_ARROW_DOWN = 18;
	private static final int KIND_REVERSE = 19;
	private static final int KIND_TWO_LINE_TEXT = 20;
	private static final int KIND_SINGLE_TEXT = 21;
	private static final int KIND_12_KANA = 22;
	private static final int KIND_12_FLICK = 23;
	private static final int KIND_12_ALPHA = 24;
	private static final int KIND_12_ASTER_ENTER = 25;
	private static final int KIND_12_KANA_ASTER_ENTER = 26;
	private static final int KIND_12_FLICK_KANA_ASTER = 27;
	private static final int KIND_MINIBAR_MENU = 28;

	private static final class Spec {
		final int kind;
		final String a;
		final String b;
		final String c;
		final String d;
		final String e;

		Spec(final int kind) {
			this(kind, null, null, null, null, null);
		}

		Spec(final int kind, final String a) {
			this(kind, a, null, null, null, null);
		}

		Spec(final int kind, final String a, final String b) {
			this(kind, a, b, null, null, null);
		}

		Spec(final int kind, final String a, final String b, final String c) {
			this(kind, a, b, c, null, null);
		}

		Spec(final int kind, final String a, final String b, final String c, final String d, final String e) {
			this.kind = kind;
			this.a = a;
			this.b = b;
			this.c = c;
			this.d = d;
			this.e = e;
		}
	}

	private static SparseArray<Spec> sSpecs;

	private static synchronized SparseArray<Spec> getSpecs() {
		if (sSpecs != null) {
			return sSpecs;
		}
		final SparseArray<Spec> m = new SparseArray<Spec>(160);

		// Function / action keys (normal & _b preview variants)
		putPair(m, R.drawable.key_qwerty_del, R.drawable.key_qwerty_del_b, new Spec(KIND_DEL));
		putPair(m, R.drawable.key_12key_del, R.drawable.key_12key_del_b, new Spec(KIND_DEL_STACKED));
		putPair(m, R.drawable.key_qwerty_enter_jp, R.drawable.key_qwerty_enter_jp_b, new Spec(KIND_ENTER_JP));
		putPair(m, R.drawable.key_12key_enter_jp, R.drawable.key_12key_enter_jp_b, new Spec(KIND_ENTER_JP_STACKED));
		putPair(m, R.drawable.key_qwerty_enter, R.drawable.key_qwerty_enter_b, new Spec(KIND_ENTER));
		putPair(m, R.drawable.key_12key_enter, R.drawable.key_12key_enter_b, new Spec(KIND_ENTER));
		putPair(m, R.drawable.key_qwerty_space_conv, R.drawable.key_qwerty_space_conv_b, new Spec(KIND_SPACE_CONV));
		putPair(m, R.drawable.key_12key_space_jp, R.drawable.key_12key_space_jp_b, new Spec(KIND_SPACE_CONV));
		putPair(m, R.drawable.key_qwerty_space, R.drawable.key_qwerty_space_b, new Spec(KIND_SPACE));
		putPair(m, R.drawable.key_12key_space, R.drawable.key_12key_space_b, new Spec(KIND_SPACE));
		putPair(m, R.drawable.key_qwerty_zen_space, R.drawable.key_qwerty_zen_space_b, new Spec(KIND_ZEN_SPACE));
		putPair(m, R.drawable.key_12key_zen_space, R.drawable.key_12key_zen_space_b, new Spec(KIND_ZEN_SPACE));
		putPair(m, R.drawable.key_qwerty_shift, R.drawable.key_qwerty_shift_b, new Spec(KIND_SHIFT));
		putPair(m, R.drawable.key_qwerty_shiftlock, R.drawable.key_qwerty_shiftlock_b, new Spec(KIND_SHIFTLOCK));

		putPair(m, R.drawable.key_qwerty_left, R.drawable.key_qwerty_left_b, new Spec(KIND_ARROW_LEFT));
		putPair(m, R.drawable.key_qwerty_right, R.drawable.key_qwerty_right_b, new Spec(KIND_ARROW_RIGHT));
		putPair(m, R.drawable.key_qwerty_up, R.drawable.key_qwerty_up_b, new Spec(KIND_ARROW_UP));
		putPair(m, R.drawable.key_qwerty_down, R.drawable.key_qwerty_down_b, new Spec(KIND_ARROW_DOWN));

		putPair(m, R.drawable.key_12key_left, R.drawable.key_12key_left_b, new Spec(KIND_12_ARROW_LEFT));
		putPair(m, R.drawable.key_12key_right, R.drawable.key_12key_right_b, new Spec(KIND_12_ARROW_RIGHT));
		putPair(m, R.drawable.key_12key_up, R.drawable.key_12key_up_b, new Spec(KIND_12_ARROW_UP));
		putPair(m, R.drawable.key_12key_down, R.drawable.key_12key_down_b, new Spec(KIND_12_ARROW_DOWN));

		putPair(m, R.drawable.key_12key_reverse, R.drawable.key_12key_reverse_b, new Spec(KIND_REVERSE));
		putPair(m, R.drawable.key_12key_eisukana, R.drawable.key_12key_eisukana_b, new Spec(KIND_TWO_LINE_TEXT, "英数", "カナ"));
		putPair(m, R.drawable.key_qwerty_eisu_kana, R.drawable.key_qwerty_eisu_kana_b, new Spec(KIND_TWO_LINE_TEXT, "英数", "カナ"));
		putPair(m, R.drawable.key_12key_usersymbol, R.drawable.key_12key_usersymbol_b, new Spec(KIND_SINGLE_TEXT, "@!?"));
		m.put(R.drawable.key_minibar_menu, new Spec(KIND_MINIBAR_MENU, "メニュー"));

		// 12-key Hiragana (toggle)
		putPair(m, R.drawable.key_12key_hiragana1, R.drawable.key_12key_hiragana1_b, new Spec(KIND_12_KANA, "あ", "1", ".@"));
		putPair(m, R.drawable.key_12key_hiragana2, R.drawable.key_12key_hiragana2_b, new Spec(KIND_12_KANA, "か", "2", "ABC"));
		putPair(m, R.drawable.key_12key_hiragana3, R.drawable.key_12key_hiragana3_b, new Spec(KIND_12_KANA, "さ", "3", "DEF"));
		putPair(m, R.drawable.key_12key_hiragana4, R.drawable.key_12key_hiragana4_b, new Spec(KIND_12_KANA, "た", "4", "GHI"));
		putPair(m, R.drawable.key_12key_hiragana5, R.drawable.key_12key_hiragana5_b, new Spec(KIND_12_KANA, "な", "5", "JKL"));
		putPair(m, R.drawable.key_12key_hiragana6, R.drawable.key_12key_hiragana6_b, new Spec(KIND_12_KANA, "は", "6", "MNO"));
		putPair(m, R.drawable.key_12key_hiragana7, R.drawable.key_12key_hiragana7_b, new Spec(KIND_12_KANA, "ま", "7", "PQRS"));
		putPair(m, R.drawable.key_12key_hiragana8, R.drawable.key_12key_hiragana8_b, new Spec(KIND_12_KANA, "や", "8", "TUV"));
		putPair(m, R.drawable.key_12key_hiragana9, R.drawable.key_12key_hiragana9_b, new Spec(KIND_12_KANA, "ら", "9", "WXYZ"));
		putPair(m, R.drawable.key_12key_hiragana0, R.drawable.key_12key_hiragana0_b, new Spec(KIND_12_KANA, "わ", "0", "ー"));

		// 12-key Hiragana (flick: center, left, up, right, down)
		putPair(m, R.drawable.key_12key_flick_hiragana1, R.drawable.key_12key_flick_hiragana1_b, new Spec(KIND_12_FLICK, "あ", "い", "う", "え", "お"));
		putPair(m, R.drawable.key_12key_flick_hiragana2, R.drawable.key_12key_flick_hiragana2_b, new Spec(KIND_12_FLICK, "か", "き", "く", "け", "こ"));
		putPair(m, R.drawable.key_12key_flick_hiragana3, R.drawable.key_12key_flick_hiragana3_b, new Spec(KIND_12_FLICK, "さ", "し", "す", "せ", "そ"));
		putPair(m, R.drawable.key_12key_flick_hiragana4, R.drawable.key_12key_flick_hiragana4_b, new Spec(KIND_12_FLICK, "た", "ち", "つ", "て", "と"));
		putPair(m, R.drawable.key_12key_flick_hiragana5, R.drawable.key_12key_flick_hiragana5_b, new Spec(KIND_12_FLICK, "な", "に", "ぬ", "ね", "の"));
		putPair(m, R.drawable.key_12key_flick_hiragana6, R.drawable.key_12key_flick_hiragana6_b, new Spec(KIND_12_FLICK, "は", "ひ", "ふ", "へ", "ほ"));
		putPair(m, R.drawable.key_12key_flick_hiragana7, R.drawable.key_12key_flick_hiragana7_b, new Spec(KIND_12_FLICK, "ま", "み", "む", "め", "も"));
		putPair(m, R.drawable.key_12key_flick_hiragana8, R.drawable.key_12key_flick_hiragana8_b, new Spec(KIND_12_FLICK, "や", "", "ゆ", "", "よ"));
		putPair(m, R.drawable.key_12key_flick_hiragana9, R.drawable.key_12key_flick_hiragana9_b, new Spec(KIND_12_FLICK, "ら", "り", "る", "れ", "ろ"));
		putPair(m, R.drawable.key_12key_flick_hiragana0, R.drawable.key_12key_flick_hiragana0_b, new Spec(KIND_12_FLICK, "わ", "を", "ん", "ー", ""));

		// 12-key Katakana (toggle)
		putPair(m, R.drawable.key_12key_katakana1, R.drawable.key_12key_katakana1_b, new Spec(KIND_12_KANA, "ア", "1", ".@"));
		putPair(m, R.drawable.key_12key_katakana2, R.drawable.key_12key_katakana2_b, new Spec(KIND_12_KANA, "カ", "2", "ABC"));
		putPair(m, R.drawable.key_12key_katakana3, R.drawable.key_12key_katakana3_b, new Spec(KIND_12_KANA, "サ", "3", "DEF"));
		putPair(m, R.drawable.key_12key_katakana4, R.drawable.key_12key_katakana4_b, new Spec(KIND_12_KANA, "タ", "4", "GHI"));
		putPair(m, R.drawable.key_12key_katakana5, R.drawable.key_12key_katakana5_b, new Spec(KIND_12_KANA, "ナ", "5", "JKL"));
		putPair(m, R.drawable.key_12key_katakana6, R.drawable.key_12key_katakana6_b, new Spec(KIND_12_KANA, "ハ", "6", "MNO"));
		putPair(m, R.drawable.key_12key_katakana7, R.drawable.key_12key_katakana7_b, new Spec(KIND_12_KANA, "マ", "7", "PQRS"));
		putPair(m, R.drawable.key_12key_katakana8, R.drawable.key_12key_katakana8_b, new Spec(KIND_12_KANA, "ヤ", "8", "TUV"));
		putPair(m, R.drawable.key_12key_katakana9, R.drawable.key_12key_katakana9_b, new Spec(KIND_12_KANA, "ラ", "9", "WXYZ"));
		putPair(m, R.drawable.key_12key_katakana0, R.drawable.key_12key_katakana0_b, new Spec(KIND_12_KANA, "ワ", "0", "ー"));

		// 12-key Katakana (flick)
		putPair(m, R.drawable.key_12key_flick_katakana1, R.drawable.key_12key_flick_katakana1_b, new Spec(KIND_12_FLICK, "ア", "イ", "ウ", "エ", "オ"));
		putPair(m, R.drawable.key_12key_flick_katakana2, R.drawable.key_12key_flick_katakana2_b, new Spec(KIND_12_FLICK, "カ", "キ", "ク", "ケ", "コ"));
		putPair(m, R.drawable.key_12key_flick_katakana3, R.drawable.key_12key_flick_katakana3_b, new Spec(KIND_12_FLICK, "サ", "シ", "ス", "セ", "ソ"));
		putPair(m, R.drawable.key_12key_flick_katakana4, R.drawable.key_12key_flick_katakana4_b, new Spec(KIND_12_FLICK, "タ", "チ", "ツ", "テ", "ト"));
		putPair(m, R.drawable.key_12key_flick_katakana5, R.drawable.key_12key_flick_katakana5_b, new Spec(KIND_12_FLICK, "ナ", "ニ", "ヌ", "ネ", "ノ"));
		putPair(m, R.drawable.key_12key_flick_katakana6, R.drawable.key_12key_flick_katakana6_b, new Spec(KIND_12_FLICK, "ハ", "ヒ", "フ", "ヘ", "ホ"));
		putPair(m, R.drawable.key_12key_flick_katakana7, R.drawable.key_12key_flick_katakana7_b, new Spec(KIND_12_FLICK, "マ", "ミ", "ム", "メ", "モ"));
		putPair(m, R.drawable.key_12key_flick_katakana8, R.drawable.key_12key_flick_katakana8_b, new Spec(KIND_12_FLICK, "ヤ", "", "ユ", "", "ヨ"));
		putPair(m, R.drawable.key_12key_flick_katakana9, R.drawable.key_12key_flick_katakana9_b, new Spec(KIND_12_FLICK, "ラ", "リ", "ル", "レ", "ロ"));
		putPair(m, R.drawable.key_12key_flick_katakana0, R.drawable.key_12key_flick_katakana0_b, new Spec(KIND_12_FLICK, "ワ", "ヲ", "ン", "ー", ""));

		// 12-key Alphabet (toggle)
		putPair(m, R.drawable.key_12key_alpha1, R.drawable.key_12key_alpha1_b, new Spec(KIND_12_ALPHA, ".@-_", "1"));
		putPair(m, R.drawable.key_12key_alpha2, R.drawable.key_12key_alpha2_b, new Spec(KIND_12_ALPHA, "ABC", "2"));
		putPair(m, R.drawable.key_12key_alpha3, R.drawable.key_12key_alpha3_b, new Spec(KIND_12_ALPHA, "DEF", "3"));
		putPair(m, R.drawable.key_12key_alpha4, R.drawable.key_12key_alpha4_b, new Spec(KIND_12_ALPHA, "GHI", "4"));
		putPair(m, R.drawable.key_12key_alpha5, R.drawable.key_12key_alpha5_b, new Spec(KIND_12_ALPHA, "JKL", "5"));
		putPair(m, R.drawable.key_12key_alpha6, R.drawable.key_12key_alpha6_b, new Spec(KIND_12_ALPHA, "MNO", "6"));
		putPair(m, R.drawable.key_12key_alpha7, R.drawable.key_12key_alpha7_b, new Spec(KIND_12_ALPHA, "PQRS", "7"));
		putPair(m, R.drawable.key_12key_alpha8, R.drawable.key_12key_alpha8_b, new Spec(KIND_12_ALPHA, "TUV", "8"));
		putPair(m, R.drawable.key_12key_alpha9, R.drawable.key_12key_alpha9_b, new Spec(KIND_12_ALPHA, "WXYZ", "9"));
		putPair(m, R.drawable.key_12key_alpha0, R.drawable.key_12key_alpha0_b, new Spec(KIND_12_ALPHA, "ー", "0"));

		// 12-key Alphabet (flick)
		putPair(m, R.drawable.key_12key_flick_alpha1, R.drawable.key_12key_flick_alpha1_b, new Spec(KIND_12_FLICK, "・", "/", "@", ":", "1"));
		putPair(m, R.drawable.key_12key_flick_alpha2, R.drawable.key_12key_flick_alpha2_b, new Spec(KIND_12_FLICK, "A", "B", "C", "\"", "2"));
		putPair(m, R.drawable.key_12key_flick_alpha3, R.drawable.key_12key_flick_alpha3_b, new Spec(KIND_12_FLICK, "D", "E", "F", "'", "3"));
		putPair(m, R.drawable.key_12key_flick_alpha4, R.drawable.key_12key_flick_alpha4_b, new Spec(KIND_12_FLICK, "G", "H", "I", "<", "4"));
		putPair(m, R.drawable.key_12key_flick_alpha5, R.drawable.key_12key_flick_alpha5_b, new Spec(KIND_12_FLICK, "J", "K", "L", "&", "5"));
		putPair(m, R.drawable.key_12key_flick_alpha6, R.drawable.key_12key_flick_alpha6_b, new Spec(KIND_12_FLICK, "M", "N", "O", ">", "6"));
		putPair(m, R.drawable.key_12key_flick_alpha7, R.drawable.key_12key_flick_alpha7_b, new Spec(KIND_12_FLICK, "P", "Q", "R", "S", "7"));
		putPair(m, R.drawable.key_12key_flick_alpha8, R.drawable.key_12key_flick_alpha8_b, new Spec(KIND_12_FLICK, "T", "U", "V", "$", "8"));
		putPair(m, R.drawable.key_12key_flick_alpha9, R.drawable.key_12key_flick_alpha9_b, new Spec(KIND_12_FLICK, "W", "X", "Y", "Z", "9"));
		putPair(m, R.drawable.key_12key_flick_alpha0, R.drawable.key_12key_flick_alpha0_b, new Spec(KIND_12_FLICK, "ー", "(", "0", ")", ""));

		// 12-key Aster / Sharp
		putPair(m, R.drawable.key_12key_alpha_aster, R.drawable.key_12key_alpha_aster_b, new Spec(KIND_SINGLE_TEXT, "A⇔a"));
		putPair(m, R.drawable.key_12key_flick_alpha_aster, R.drawable.key_12key_flick_alpha_aster_b, new Spec(KIND_SINGLE_TEXT, "A⇔a"));
		putPair(m, R.drawable.key_12key_alpha_aster_enter, R.drawable.key_12key_alpha_aster_enter_b, new Spec(KIND_12_ASTER_ENTER));
		putPair(m, R.drawable.key_12key_flick_alpha_aster_enter, R.drawable.key_12key_flick_alpha_aster_enter_b, new Spec(KIND_12_ASTER_ENTER));
		putPair(m, R.drawable.key_12key_alpha_sharp, R.drawable.key_12key_alpha_sharp_b, new Spec(KIND_SINGLE_TEXT, ",.?!"));
		putPair(m, R.drawable.key_12key_flick_alpha_sharp, R.drawable.key_12key_flick_alpha_sharp_b, new Spec(KIND_12_FLICK, ",", "・", "?", "!", ""));

		putPair(m, R.drawable.key_12key_hiragana_aster, R.drawable.key_12key_hiragana_aster_b, new Spec(KIND_TWO_LINE_TEXT, "゛ ゜", "大⇔小"));
		putPair(m, R.drawable.key_12key_katakana_aster, R.drawable.key_12key_katakana_aster_b, new Spec(KIND_TWO_LINE_TEXT, "゛ ゜", "大⇔小"));
		putPair(m, R.drawable.key_12key_flick_hiragana_aster, R.drawable.key_12key_flick_hiragana_aster_b, new Spec(KIND_12_FLICK_KANA_ASTER));
		putPair(m, R.drawable.key_12key_flick_katakana_aster, R.drawable.key_12key_flick_katakana_aster_b, new Spec(KIND_12_FLICK_KANA_ASTER));
		putPair(m, R.drawable.key_12key_hiragana_aster_enter, R.drawable.key_12key_hiragana_aster_enter_b, new Spec(KIND_12_KANA_ASTER_ENTER));
		putPair(m, R.drawable.key_12key_katakana_aster_enter, R.drawable.key_12key_katakana_aster_enter_b, new Spec(KIND_12_KANA_ASTER_ENTER));
		putPair(m, R.drawable.key_12key_flick_hiragana_aster_enter, R.drawable.key_12key_flick_hiragana_aster_enter_b, new Spec(KIND_12_KANA_ASTER_ENTER));
		putPair(m, R.drawable.key_12key_flick_katakana_aster_enter, R.drawable.key_12key_flick_katakana_aster_enter_b, new Spec(KIND_12_KANA_ASTER_ENTER));

		putPair(m, R.drawable.key_12key_hiragana_sharp, R.drawable.key_12key_hiragana_sharp_b, new Spec(KIND_SINGLE_TEXT, "、。"));
		putPair(m, R.drawable.key_12key_katakana_sharp, R.drawable.key_12key_katakana_sharp_b, new Spec(KIND_SINGLE_TEXT, "、。"));
		putPair(m, R.drawable.key_12key_flick_hiragana_sharp, R.drawable.key_12key_flick_hiragana_sharp_b, new Spec(KIND_12_FLICK, "、", "。", "?", "!", ""));
		putPair(m, R.drawable.key_12key_flick_katakana_sharp, R.drawable.key_12key_flick_katakana_sharp_b, new Spec(KIND_12_FLICK, "、", "。", "?", "!", ""));

		sSpecs = m;
		return sSpecs;
	}

	private static void putPair(final SparseArray<Spec> map, final int normalId, final int previewId, final Spec spec) {
		map.put(normalId, spec);
		map.put(previewId, spec);
	}

	/**
	 * Creates a crisp native-resolution drawable for the given {@code R.drawable.key_*} resource ID,
	 * or returns {@code null} if the resource is not handled here.
	 */
	public static Drawable create(
			final Resources res,
			final int iconResId,
			final int color,
			final int keyWidth,
			final int keyHeight) {
		if (res == null || iconResId == 0) {
			return null;
		}
		if (iconResId == R.drawable.key_mushroom || iconResId == R.drawable.key_mushroom_b) {
			return new SymbolMushroomKeyDrawable(res, SymbolMushroomKeyDrawable.STYLE_MUSHROOM_ONLY, color, keyWidth, keyHeight);
		}
		if (iconResId == R.drawable.key_qwerty_sym || iconResId == R.drawable.key_qwerty_sym_b) {
			return new SymbolMushroomKeyDrawable(res, SymbolMushroomKeyDrawable.STYLE_SYMBOL_ONLY, color, keyWidth, keyHeight);
		}
		final Spec spec = getSpecs().get(iconResId);
		if (spec == null) {
			return null;
		}
		return new SoftKeyIconDrawable(res, spec, color, keyWidth, keyHeight);
	}

	/**
	 * Creates the dynamic Space / Convert key label ("変換" while composing, "スペース" otherwise).
	 */
	public static Drawable createSpaceKey(
			final Resources res,
			final boolean composing,
			final int color,
			final int keyWidth,
			final int keyHeight) {
		if (res == null) {
			return null;
		}
		final Spec spec = new Spec(composing ? KIND_SPACE_CONV : KIND_SPACE);
		return new SoftKeyIconDrawable(res, spec, color, keyWidth, keyHeight);
	}

	/**
	 * Creates the dynamic Enter / Confirm key ("確定" while composing, crisp return symbol ↵ otherwise).
	 */
	public static Drawable createEnterKey(
			final Resources res,
			final boolean composing,
			final int color,
			final int keyWidth,
			final int keyHeight) {
		if (res == null) {
			return null;
		}
		final Spec spec = new Spec(composing ? KIND_ENTER_JP : KIND_ENTER);
		return new SoftKeyIconDrawable(res, spec, color, keyWidth, keyHeight);
	}

	/**
	 * Pure-Java helper returning the expected Space/Convert label for unit tests.
	 */
	public static String getSpaceKeyLabel(final boolean composing) {
		return composing ? "変換" : "スペース";
	}

	/**
	 * Pure-Java helper returning the expected Enter/Confirm label or symbol for unit tests.
	 */
	public static String getEnterKeyLabel(final boolean composing) {
		return composing ? "確定" : "↵";
	}

	private final Spec mSpec;
	private final float mDensity;
	private final int mIntrinsicWidth;
	private final int mIntrinsicHeight;

	private final Paint mFillPaint;
	private final Paint mStrokePaint;
	private final Paint mTextPaint;
	private final Paint mSubTextPaint;
	private final Path mPath = new Path();
	private final RectF mRect = new RectF();

	private SoftKeyIconDrawable(
			final Resources res,
			final Spec spec,
			final int color,
			final int keyWidth,
			final int keyHeight) {
		mSpec = spec;
		final DisplayMetrics dm = res.getDisplayMetrics();
		mDensity = (dm != null && dm.density > 0f) ? dm.density : 2.0f;

		if (keyWidth > 0 && keyHeight > 0) {
			final int padH = Math.round((keyWidth < 36f * mDensity ? 4f : 8f) * mDensity);
			final int padV = Math.round((keyHeight < 40f * mDensity ? 4f : 7f) * mDensity);
			final int maxW = Math.round(140f * mDensity);
			final int maxH = Math.round(48f * mDensity);
			mIntrinsicWidth = Math.max(Math.round(12f * mDensity), Math.min(maxW, keyWidth - padH));
			mIntrinsicHeight = Math.max(Math.round(12f * mDensity), Math.min(maxH, keyHeight - padV));
		} else {
			mIntrinsicWidth = Math.round(48f * mDensity);
			mIntrinsicHeight = Math.round(34f * mDensity);
		}

		mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mFillPaint.setColor(color);
		mFillPaint.setStyle(Paint.Style.FILL);

		mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mStrokePaint.setColor(color);
		mStrokePaint.setStyle(Paint.Style.STROKE);
		mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
		mStrokePaint.setStrokeJoin(Paint.Join.ROUND);

		mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
		mTextPaint.setColor(color);
		mTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
		mTextPaint.setTextAlign(Paint.Align.CENTER);

		final int subAlpha = Math.round(Color.alpha(color) * 0.72f);
		final int subColor = Color.argb(subAlpha, Color.red(color), Color.green(color), Color.blue(color));
		mSubTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
		mSubTextPaint.setColor(subColor);
		mSubTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
		mSubTextPaint.setTextAlign(Paint.Align.CENTER);
	}

	@Override
	public int getIntrinsicWidth() {
		return mIntrinsicWidth;
	}

	@Override
	public int getIntrinsicHeight() {
		return mIntrinsicHeight;
	}

	@Override
	public void draw(final Canvas canvas) {
		final Rect b = getBounds();
		final float w = (b.width() > 0) ? b.width() : mIntrinsicWidth;
		final float h = (b.height() > 0) ? b.height() : mIntrinsicHeight;
		if (w <= 0f || h <= 0f) {
			return;
		}
		final float cx = b.centerX();
		final float cy = b.centerY();

		switch (mSpec.kind) {
			case KIND_DEL:
			case KIND_DEL_STACKED: {
				final float gh = Math.min(h * 0.56f, w * 0.44f);
				final float gw = Math.min(w * 0.74f, gh * 1.42f);
				drawBackspaceGlyph(canvas, cx, cy, gw, gh);
				break;
			}
			case KIND_ENTER_JP:
			case KIND_ENTER_JP_STACKED:
				drawFittedText(canvas, "確定", cx, cy, w * 0.90f, Math.min(h * 0.52f, 15.5f * mDensity), mTextPaint);
				break;
			case KIND_ENTER:
				drawReturnGlyph(canvas, cx, cy, Math.min(w * 0.36f, Math.min(h * 0.72f, 22f * mDensity)),
						Math.min(h * 0.44f, 16f * mDensity));
				break;
			case KIND_SPACE_CONV:
				drawFittedText(canvas, "変換", cx, cy, w * 0.90f, Math.min(h * 0.52f, 15.5f * mDensity), mTextPaint);
				break;
			case KIND_SPACE:
				drawFittedText(canvas, "スペース", cx, cy, w * 0.92f, Math.min(h * 0.50f, 15f * mDensity), mTextPaint);
				break;
			case KIND_ZEN_SPACE:
				drawZenSpaceSquare(canvas, cx, cy, Math.min(w, h) * 0.58f);
				break;
			case KIND_SHIFT:
				drawShiftGlyph(canvas, cx, cy, Math.min(w, h) * 0.68f, false);
				break;
			case KIND_SHIFTLOCK:
				drawShiftGlyph(canvas, cx, cy, Math.min(w, h) * 0.68f, true);
				break;
			case KIND_ARROW_LEFT:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.74f, h * 0.58f), 0, false);
				break;
			case KIND_ARROW_RIGHT:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.74f, h * 0.58f), 2, false);
				break;
			case KIND_ARROW_UP:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.66f, h * 0.58f), 1, false);
				break;
			case KIND_ARROW_DOWN:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.66f, h * 0.58f), 3, false);
				break;
			case KIND_12_ARROW_LEFT:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.56f, h * 0.58f), 0, true);
				break;
			case KIND_12_ARROW_RIGHT:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.56f, h * 0.58f), 2, true);
				break;
			case KIND_12_ARROW_UP:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.56f, h * 0.58f), 1, true);
				break;
			case KIND_12_ARROW_DOWN:
				drawArrowGlyph(canvas, cx, cy, Math.min(w * 0.56f, h * 0.58f), 3, true);
				break;
			case KIND_REVERSE:
				drawReverseGlyph(canvas, cx, cy, Math.min(w * 0.60f, h * 0.62f));
				break;
			case KIND_TWO_LINE_TEXT:
				drawFittedText(canvas, mSpec.a, cx, b.top + h * 0.30f, w * 0.94f, h * 0.38f, mTextPaint);
				drawFittedText(canvas, mSpec.b, cx, b.top + h * 0.74f, w * 0.94f, h * 0.38f, mTextPaint);
				break;
			case KIND_SINGLE_TEXT:
				drawFittedText(canvas, mSpec.a, cx, cy, w * 0.94f, h * 0.56f, mTextPaint);
				break;
			case KIND_12_KANA:
				drawFittedText(canvas, mSpec.a, cx, b.top + h * 0.36f, w * 0.88f, h * 0.54f, mTextPaint);
				drawFittedText(canvas, mSpec.b, b.left + w * 0.20f, b.top + h * 0.82f, w * 0.32f, h * 0.28f, mSubTextPaint);
				drawFittedText(canvas, mSpec.c, b.left + w * 0.66f, b.top + h * 0.82f, w * 0.60f, h * 0.26f, mSubTextPaint);
				break;
			case KIND_12_ALPHA:
				drawFittedText(canvas, mSpec.a, cx, b.top + h * 0.38f, w * 0.92f, h * 0.44f, mTextPaint);
				drawFittedText(canvas, mSpec.b, cx, b.top + h * 0.80f, w * 0.60f, h * 0.28f, mSubTextPaint);
				break;
			case KIND_12_FLICK:
				drawFlickCross(canvas, b, w, h, mSpec.a, mSpec.b, mSpec.c, mSpec.d, mSpec.e);
				break;
			case KIND_12_ASTER_ENTER: {
				final float gh = Math.min(h * 0.32f, w * 0.28f);
				final float gw = Math.min(w * 0.48f, gh * 1.85f);
				drawReturnGlyph(canvas, cx, b.top + h * 0.28f, gw, gh);
				drawFittedText(canvas, "A⇔a", cx, b.top + h * 0.74f, w * 0.92f, h * 0.34f, mTextPaint);
				break;
			}
			case KIND_12_KANA_ASTER_ENTER: {
				drawFittedText(canvas, "゛゜", b.left + w * 0.26f, b.top + h * 0.28f, w * 0.42f, h * 0.34f, mTextPaint);
				final float gh = Math.min(h * 0.28f, w * 0.24f);
				final float gw = Math.min(w * 0.34f, gh * 1.75f);
				drawReturnGlyph(canvas, b.left + w * 0.72f, b.top + h * 0.28f, gw, gh);
				drawFittedText(canvas, "大⇔小", cx, b.top + h * 0.74f, w * 0.94f, h * 0.34f, mTextPaint);
				break;
			}
			case KIND_12_FLICK_KANA_ASTER:
				drawFittedText(canvas, "大⇔小", cx, b.top + h * 0.30f, w * 0.92f, h * 0.34f, mTextPaint);
				drawFittedText(canvas, "゛", b.left + w * 0.26f, b.top + h * 0.70f, w * 0.36f, h * 0.42f, mTextPaint);
				drawFittedText(canvas, "゜", b.left + w * 0.74f, b.top + h * 0.70f, w * 0.36f, h * 0.42f, mTextPaint);
				break;
			case KIND_MINIBAR_MENU:
				drawMenuIconText(canvas, cx, cy, w, h, mSpec.a);
				break;
		}
	}

	private void drawMenuIconText(
			final Canvas canvas,
			final float cx,
			final float cy,
			final float w,
			final float h,
			final String label) {
		float textSize = Math.min(h * 0.56f, 15.0f * mDensity);
		mTextPaint.setTextSize(textSize);
		float textW = mTextPaint.measureText(label);
		float iconH = Math.min(h * 0.40f, textSize * 0.78f);
		float iconW = iconH * 1.20f;
		float gap = Math.max(3f * mDensity, iconH * 0.32f);
		float totalW = iconW + gap + textW;
		final float maxW = w * 0.92f;
		if (totalW > maxW && totalW > 0f) {
			final float scale = maxW / totalW;
			textSize *= scale;
			iconH *= scale;
			iconW *= scale;
			gap *= scale;
			mTextPaint.setTextSize(textSize);
			textW = mTextPaint.measureText(label);
			totalW = iconW + gap + textW;
		}
		final float startX = cx - totalW * 0.5f;
		final float left = startX;
		final float right = startX + iconW;
		final float halfH = iconH * 0.5f;
		mStrokePaint.setStrokeWidth(Math.max(1.5f * mDensity, iconH * 0.17f));
		canvas.drawLine(left, cy - halfH, right, cy - halfH, mStrokePaint);
		canvas.drawLine(left, cy, right, cy, mStrokePaint);
		canvas.drawLine(left, cy + halfH, right, cy + halfH, mStrokePaint);

		final Paint.FontMetrics fm = mTextPaint.getFontMetrics();
		final float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
		canvas.drawText(label, right + gap + textW * 0.5f, baseline, mTextPaint);
	}

	private void drawFittedText(
			final Canvas canvas,
			final String text,
			final float cx,
			final float cy,
			final float maxW,
			final float targetSize,
			final Paint paint) {
		if (text == null || text.length() == 0 || maxW <= 0f || targetSize <= 0f) {
			return;
		}
		float size = Math.max(7f * mDensity, targetSize);
		paint.setTextSize(size);
		final float tw = paint.measureText(text);
		if (tw > maxW && tw > 0f) {
			size *= (maxW / tw);
			paint.setTextSize(size);
		}
		final Paint.FontMetrics fm = paint.getFontMetrics();
		final float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
		canvas.drawText(text, cx, baseline, paint);
	}

	private void drawHorizontalIconText(
			final Canvas canvas,
			final float cx,
			final float cy,
			final float w,
			final float h,
			final boolean isDel,
			final String label) {
		float textSize = Math.min(h * 0.50f, w * 0.28f);
		mTextPaint.setTextSize(textSize);
		float textW = mTextPaint.measureText(label);
		float iconH = isDel ? Math.min(h * 0.48f, textSize * 1.05f) : Math.min(h * 0.42f, textSize * 0.92f);
		float iconW = isDel ? iconH * 1.38f : iconH * 1.65f;
		float gap = Math.max(2.5f * mDensity, iconH * 0.22f);
		float totalW = iconW + gap + textW;
		final float maxW = w * 0.94f;
		if (totalW > maxW && totalW > 0f) {
			final float scale = maxW / totalW;
			textSize *= scale;
			iconH *= scale;
			iconW *= scale;
			gap *= scale;
			mTextPaint.setTextSize(textSize);
			textW = mTextPaint.measureText(label);
			totalW = iconW + gap + textW;
		}
		final float startX = cx - totalW * 0.5f;
		if (isDel) {
			drawBackspaceGlyph(canvas, startX + iconW * 0.5f, cy, iconW, iconH);
		} else {
			drawReturnGlyph(canvas, startX + iconW * 0.5f, cy, iconW, iconH);
		}
		final Paint.FontMetrics fm = mTextPaint.getFontMetrics();
		final float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
		canvas.drawText(label, startX + iconW + gap + textW * 0.5f, baseline, mTextPaint);
	}

	private void drawBackspaceGlyph(final Canvas canvas, final float cx, final float cy, final float gw, final float gh) {
		final float sw = Math.max(1.3f * mDensity, gh * 0.115f);
		mStrokePaint.setStrokeWidth(sw);
		final float left = cx - gw * 0.5f;
		final float right = cx + gw * 0.5f;
		final float top = cy - gh * 0.5f;
		final float bottom = cy + gh * 0.5f;
		final float tip = left + gw * 0.30f;

		mPath.reset();
		mPath.moveTo(left, cy);
		mPath.lineTo(tip, top);
		mPath.lineTo(right, top);
		mPath.lineTo(right, bottom);
		mPath.lineTo(tip, bottom);
		mPath.close();
		canvas.drawPath(mPath, mStrokePaint);

		// Clean crisp '×' inside the right box portion
		final float xCx = (tip + right) * 0.5f;
		final float r = Math.min((right - tip) * 0.26f, gh * 0.24f);
		canvas.drawLine(xCx - r, cy - r, xCx + r, cy + r, mStrokePaint);
		canvas.drawLine(xCx + r, cy - r, xCx - r, cy + r, mStrokePaint);
	}

	private void drawReturnGlyph(final Canvas canvas, final float cx, final float cy, final float gw, final float gh) {
		final float sw = Math.max(1.4f * mDensity, gh * 0.14f);
		mStrokePaint.setStrokeWidth(sw);
		final float left = cx - gw * 0.5f;
		final float right = cx + gw * 0.5f;
		final float top = cy - gh * 0.44f;
		final float shaftY = cy + gh * 0.16f;
		final float headLen = Math.min(gw * 0.30f, gh * 0.44f);
		final float headHalfH = Math.min(gh * 0.34f, headLen * 0.85f);

		// L-shaped return stem
		mPath.reset();
		mPath.moveTo(right, top);
		mPath.lineTo(right, shaftY);
		mPath.lineTo(left + headLen * 0.55f, shaftY);
		canvas.drawPath(mPath, mStrokePaint);

		// Crisp filled left arrowhead
		mPath.reset();
		mPath.moveTo(left, shaftY);
		mPath.lineTo(left + headLen, shaftY - headHalfH);
		mPath.lineTo(left + headLen, shaftY + headHalfH);
		mPath.close();
		canvas.drawPath(mPath, mFillPaint);
	}

	private void drawSpaceBracket(final Canvas canvas, final float cx, final float cy, final float gw, final float gh) {
		final float sw = Math.max(1.4f * mDensity, gh * 0.24f);
		mStrokePaint.setStrokeWidth(sw);
		final float halfW = gw * 0.5f;
		final float top = cy - gh * 0.45f;
		final float bottom = cy + gh * 0.45f;
		mPath.reset();
		mPath.moveTo(cx - halfW, top);
		mPath.lineTo(cx - halfW, bottom);
		mPath.lineTo(cx + halfW, bottom);
		mPath.lineTo(cx + halfW, top);
		canvas.drawPath(mPath, mStrokePaint);
	}

	private void drawZenSpaceSquare(final Canvas canvas, final float cx, final float cy, final float size) {
		final float sw = Math.max(1.3f * mDensity, size * 0.08f);
		final float dash = Math.max(2.0f * mDensity, size * 0.14f);
		mStrokePaint.setStrokeWidth(sw);
		mStrokePaint.setPathEffect(new DashPathEffect(new float[] { dash, dash * 0.85f }, 0f));
		final float half = size * 0.5f;
		mRect.set(cx - half, cy - half, cx + half, cy + half);
		canvas.drawRect(mRect, mStrokePaint);
		mStrokePaint.setPathEffect(null);
	}

	private void drawShiftGlyph(final Canvas canvas, final float cx, final float cy, final float size, final boolean filled) {
		final float sw = Math.max(1.45f * mDensity, size * 0.085f);
		mStrokePaint.setStrokeWidth(sw);
		final float top = cy - size * 0.50f;
		final float shoulderY = cy + size * 0.02f;
		final float baseY = cy + size * 0.30f;
		final float barY = cy + size * 0.48f;
		final float wingW = size * 0.48f;
		final float stemW = size * 0.21f;

		mPath.reset();
		mPath.moveTo(cx, top);
		mPath.lineTo(cx + wingW, shoulderY);
		mPath.lineTo(cx + stemW, shoulderY);
		mPath.lineTo(cx + stemW, baseY);
		mPath.lineTo(cx - stemW, baseY);
		mPath.lineTo(cx - stemW, shoulderY);
		mPath.lineTo(cx - wingW, shoulderY);
		mPath.close();

		if (filled) {
			canvas.drawPath(mPath, mFillPaint);
		} else {
			canvas.drawPath(mPath, mStrokePaint);
		}
		canvas.drawLine(cx - stemW * 1.15f, barY, cx + stemW * 1.15f, barY, mStrokePaint);
	}

	/**
	 * @param dir 0=left, 1=up, 2=right, 3=down
	 */
	private void drawArrowGlyph(
			final Canvas canvas,
			final float cx,
			final float cy,
			final float size,
			final int dir,
			final boolean withFlickBar) {
		final float halfLen = size * 0.48f;
		final float headHalfW = size * 0.38f;
		final float stemHalfW = size * 0.16f;
		final float neck = -halfLen + size * 0.46f;

		canvas.save();
		canvas.translate(cx, cy);
		if (dir == 1) {
			canvas.rotate(90f);
		} else if (dir == 2) {
			canvas.rotate(180f);
		} else if (dir == 3) {
			canvas.rotate(270f);
		}

		// Arrow pointing left in local coordinates
		mPath.reset();
		mPath.moveTo(-halfLen, 0f);
		mPath.lineTo(neck, -headHalfW);
		mPath.lineTo(neck, -stemHalfW);
		mPath.lineTo(halfLen, -stemHalfW);
		mPath.lineTo(halfLen, stemHalfW);
		mPath.lineTo(neck, stemHalfW);
		mPath.lineTo(neck, headHalfW);
		mPath.close();
		canvas.drawPath(mPath, mFillPaint);

		if (withFlickBar) {
			final float barX = halfLen * 0.25f;
			final float barH = headHalfW * 0.82f;
			final float barW = Math.max(1.4f * mDensity, size * 0.09f);
			mRect.set(barX - barW * 0.5f, -barH, barX + barW * 0.5f, barH);
			canvas.drawRect(mRect, mFillPaint);
		}
		canvas.restore();
	}

	private void drawReverseGlyph(final Canvas canvas, final float cx, final float cy, final float size) {
		final float sw = Math.max(1.8f * mDensity, size * 0.14f);
		mStrokePaint.setStrokeWidth(sw);
		final float r = size * 0.28f;
		final float topY = cy - r;
		final float botY = cy + r;
		final float rightX = cx + size * 0.16f;
		final float leftX = cx - size * 0.24f;

		// Smooth U-turn stem
		mPath.reset();
		mPath.moveTo(leftX, botY);
		mPath.lineTo(rightX, botY);
		mRect.set(rightX - r, topY, rightX + r, botY);
		mPath.arcTo(mRect, 90f, -180f, false);
		mPath.lineTo(leftX + size * 0.08f, topY);
		canvas.drawPath(mPath, mStrokePaint);

		// Crisp filled left arrowhead at top-left
		final float tipX = leftX - size * 0.16f;
		final float headW = size * 0.26f;
		final float headHalfH = size * 0.23f;
		mPath.reset();
		mPath.moveTo(tipX, topY);
		mPath.lineTo(tipX + headW, topY - headHalfH);
		mPath.lineTo(tipX + headW, topY + headHalfH);
		mPath.close();
		canvas.drawPath(mPath, mFillPaint);
	}

	private void drawFlickCross(
			final Canvas canvas,
			final Rect b,
			final float w,
			final float h,
			final String center,
			final String left,
			final String up,
			final String right,
			final String down) {
		final float cx = b.centerX();
		final float cy = b.centerY();
		final float mainSize = Math.min(h * 0.44f, w * 0.36f);
		final float subSize = Math.min(h * 0.24f, w * 0.20f);
		drawFittedText(canvas, center, cx, cy, w * 0.46f, mainSize, mTextPaint);
		if (up != null && up.length() > 0) {
			drawFittedText(canvas, up, cx, b.top + h * 0.14f, w * 0.36f, subSize, mSubTextPaint);
		}
		if (down != null && down.length() > 0) {
			drawFittedText(canvas, down, cx, b.top + h * 0.87f, w * 0.36f, subSize, mSubTextPaint);
		}
		if (left != null && left.length() > 0) {
			drawFittedText(canvas, left, b.left + w * 0.15f, cy, w * 0.26f, subSize, mSubTextPaint);
		}
		if (right != null && right.length() > 0) {
			drawFittedText(canvas, right, b.left + w * 0.85f, cy, w * 0.26f, subSize, mSubTextPaint);
		}
	}

	@Override
	public void setAlpha(final int alpha) {
		mFillPaint.setAlpha(alpha);
		mStrokePaint.setAlpha(alpha);
		mTextPaint.setAlpha(alpha);
		mSubTextPaint.setAlpha(Math.round(alpha * 0.72f));
	}

	@Override
	public void setColorFilter(final ColorFilter colorFilter) {
		mFillPaint.setColorFilter(colorFilter);
		mStrokePaint.setColorFilter(colorFilter);
		mTextPaint.setColorFilter(colorFilter);
		mSubTextPaint.setColorFilter(colorFilter);
	}

	@Override
	public int getOpacity() {
		return PixelFormat.TRANSLUCENT;
	}
}
