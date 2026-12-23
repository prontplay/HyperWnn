/*
 * Copyright (C) 2026 HyperWnn Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.hyperwnn.input;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/**
 * Crisp vector-style graphical keyboard preview rendered on Canvas for the Setup Wizard cards.
 * Adapts automatically to Light / Dark DayNight colors and clearly illustrates the difference
 * between Software QWERTY, Software 10-Key, and Hardware Mini-Key layouts across Japanese,
 * Alphabet, and Number input modes.
 */
public class KeyboardSampleView extends View {

	public static final int MODE_KANA = 0;
	public static final int MODE_ALPHA = 1;
	public static final int MODE_NUM = 2;

	private String mStyle = SetupWizardConfig.STYLE_MINIKEY;
	private int mMode = MODE_KANA;

	private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mKeyFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mKeyStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mAccentFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mCandBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
	private final Paint mAccentTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
	private final Paint mMutedTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
	private final RectF mRect = new RectF();

	private int mColorSurface;
	private int mColorKeyBg;
	private int mColorKeyStroke;
	private int mColorKeyText;
	private int mColorAccent;
	private int mColorAccentSoft;
	private int mColorCandBg;
	private int mColorTextSecondary;
	private float mDensity;

	public KeyboardSampleView(final Context context) {
		super(context);
		init(context);
	}

	public KeyboardSampleView(final Context context, final AttributeSet attrs) {
		super(context, attrs);
		init(context);
	}

	public KeyboardSampleView(final Context context, final AttributeSet attrs, final int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		init(context);
	}

	private void init(final Context context) {
		final Resources res = context.getResources();
		mDensity = res.getDisplayMetrics().density;
		mColorSurface = res.getColor(R.color.ime_surface_bg);
		mColorKeyBg = res.getColor(R.color.ime_key_bg);
		mColorKeyStroke = res.getColor(R.color.ime_key_stroke);
		mColorKeyText = res.getColor(R.color.ime_key_text);
		mColorAccent = res.getColor(R.color.theme_primary);
		mColorAccentSoft = res.getColor(R.color.ime_key_bg_checked);
		mColorCandBg = res.getColor(R.color.candidate_back);
		mColorTextSecondary = res.getColor(R.color.theme_text_secondary);

		mBgPaint.setStyle(Paint.Style.FILL);
		mBgPaint.setColor(mColorSurface);

		mKeyFillPaint.setStyle(Paint.Style.FILL);
		mKeyFillPaint.setColor(mColorKeyBg);

		mKeyStrokePaint.setStyle(Paint.Style.STROKE);
		mKeyStrokePaint.setStrokeWidth(Math.max(1f, 0.75f * mDensity));
		mKeyStrokePaint.setColor(mColorKeyStroke);

		mAccentFillPaint.setStyle(Paint.Style.FILL);
		mAccentFillPaint.setColor(mColorAccent);

		mCandBgPaint.setStyle(Paint.Style.FILL);
		mCandBgPaint.setColor(mColorCandBg);

		mTextPaint.setColor(mColorKeyText);
		mTextPaint.setTextAlign(Paint.Align.CENTER);
		mTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

		mAccentTextPaint.setColor(0xFFFFFFFF);
		mAccentTextPaint.setTextAlign(Paint.Align.CENTER);
		mAccentTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

		mMutedTextPaint.setColor(mColorTextSecondary);
		mMutedTextPaint.setTextAlign(Paint.Align.CENTER);
		mMutedTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
	}

	public void setSample(final String style, final int mode) {
		mStyle = SetupWizardConfig.normalizeStyle(style, SetupWizardConfig.STYLE_MINIKEY);
		mMode = mode;
		invalidate();
	}

	@Override
	protected void onDraw(final Canvas canvas) {
		super.onDraw(canvas);
		final float w = getWidth();
		final float h = getHeight();
		if (w <= 0f || h <= 0f) {
			return;
		}
		final float pad = 4f * mDensity;
		final float radius = 8f * mDensity;

		mRect.set(0.5f, 0.5f, w - 0.5f, h - 0.5f);
		canvas.drawRoundRect(mRect, radius, radius, mBgPaint);
		canvas.drawRoundRect(mRect, radius, radius, mKeyStrokePaint);

		final float innerL = pad;
		final float innerT = pad;
		final float innerW = w - pad * 2f;
		final float innerH = h - pad * 2f;

		if (SetupWizardConfig.STYLE_QWERTY.equals(mStyle)) {
			drawQwertySample(canvas, innerL, innerT, innerW, innerH);
		} else if (SetupWizardConfig.STYLE_12KEY.equals(mStyle)) {
			draw12KeySample(canvas, innerL, innerT, innerW, innerH);
		} else {
			drawMiniKeySample(canvas, innerL, innerT, innerW, innerH);
		}
	}

	private void drawQwertySample(final Canvas canvas, final float x, final float y, final float w, final float h) {
		final float gap = 2f * mDensity;
		float curY = y;
		float remainH = h;

		// Optional 1-row candidate strip for Kana/Alpha
		if (mMode != MODE_NUM) {
			final float candH = h * 0.17f;
			drawSingleRowCandidateStrip(canvas, x, curY, w, candH);
			curY += candH + gap;
			remainH -= candH + gap;
		}

		final int rows = 5;
		final float rowH = (remainH - gap * (rows - 1)) / rows;
		final float r = 3f * mDensity;

		// Row 1: 1..0
		final String[] r1 = {"1","2","3","4","5","6","7","8","9","0"};
		drawUniformRow(canvas, x, curY, w, rowH, gap, r, r1, mMode == MODE_NUM);
		curY += rowH + gap;

		// Row 2: q..p + ⌫
		final String[] r2 = (mMode == MODE_ALPHA)
				? new String[]{"Q","W","E","R","T","Y","U","I","O","P","⌫"}
				: new String[]{"q","w","e","r","t","y","u","i","o","p","⌫"};
		final float[] w2 = {8.6f,8.6f,8.6f,8.6f,8.6f,8.6f,8.6f,8.6f,8.6f,8.6f,14f};
		drawWeightedRow(canvas, x, curY, w, rowH, gap, r, r2, w2, -1);
		curY += rowH + gap;

		// Row 3: a..l + ー/-
		final String[] r3 = (mMode == MODE_ALPHA)
				? new String[]{"A","S","D","F","G","H","J","K","L","-"}
				: new String[]{"a","s","d","f","g","h","j","k","l","ー"};
		final float[] w3 = {9.5f,9.5f,9.5f,9.5f,9.5f,9.5f,9.5f,9.5f,9.5f,14.5f};
		drawWeightedRow(canvas, x, curY, w, rowH, gap, r, r3, w3, -1);
		curY += rowH + gap;

		// Row 4
		if (mMode == MODE_KANA) {
			final String[] r4 = {"z","x","c","v","b","n","m","、","。","記号"};
			final float[] w4 = {9.4f,9.4f,9.4f,9.4f,9.4f,9.4f,9.4f,9.4f,9.4f,15.4f};
			drawWeightedRow(canvas, x, curY, w, rowH, gap, r, r4, w4, -1);
		} else {
			final String[] r4 = {"⇧","Z","X","C","V","B","N","M",".","記号"};
			final float[] w4 = {12f,9.2f,9.2f,9.2f,9.2f,9.2f,9.2f,9.2f,9.6f,14f};
			drawWeightedRow(canvas, x, curY, w, rowH, gap, r, r4, w4, -1);
		}
		curY += rowH + gap;

		// Row 5: あA1 + スペース + ↵
		final String[] r5 = {"あA1", "スペース", "↵"};
		final float[] w5 = {24f, 52f, 24f};
		drawWeightedRow(canvas, x, curY, w, rowH, gap, r, r5, w5, 0);
	}

	private void draw12KeySample(final Canvas canvas, final float x, final float y, final float w, final float h) {
		final float gap = 2.5f * mDensity;
		float curY = y;
		float remainH = h;

		if (mMode != MODE_NUM) {
			final float candH = h * 0.17f;
			drawSingleRowCandidateStrip(canvas, x, curY, w, candH);
			curY += candH + gap;
			remainH -= candH + gap;
		}

		final String[][] grid;
		if (mMode == MODE_KANA) {
			grid = new String[][]{
				{"←", "あ", "か", "さ", "⌫"},
				{"→", "た", "な", "は", "␣"},
				{"あA1", "ま", "や", "ら", "↵"},
				{"記号", "゛゜", "わ", "、。", "↵"}
			};
		} else if (mMode == MODE_ALPHA) {
			grid = new String[][]{
				{"←", ".@", "ABC", "DEF", "⌫"},
				{"→", "GHI", "JKL", "MNO", "␣"},
				{"あA1", "PQRS", "TUV", "WXYZ", "↵"},
				{"記号", "Aa", "ー", "?!", "↵"}
			};
		} else {
			grid = new String[][]{
				{"←", "1", "2", "3", "⌫"},
				{"→", "4", "5", "6", "␣"},
				{"あA1", "7", "8", "9", "↵"},
				{"記号", "*", "0", "#", "↵"}
			};
		}

		final int rows = 4;
		final float rowH = (remainH - gap * (rows - 1)) / rows;
		final float r = 3.5f * mDensity;
		final float[] colW = {18f, 21.3f, 21.3f, 21.4f, 18f};
		for (int i = 0; i < rows; i++) {
			final int accentIdx = (i == 2) ? 0 : -1;
			drawWeightedRow(canvas, x, curY, w, rowH, gap, r, grid[i], colW, accentIdx);
			curY += rowH + gap;
		}
	}

	private void drawMiniKeySample(final Canvas canvas, final float x, final float y, final float w, final float h) {
		final float gap = 3f * mDensity;
		final float r = 4f * mDensity;

		// Top badge showing hardware keypad usage
		final float badgeH = h * 0.18f;
		mTextPaint.setTextSize(Math.min(badgeH * 0.65f, 10f * mDensity));
		mMutedTextPaint.setTextSize(Math.min(badgeH * 0.62f, 9.5f * mDensity));
		final String hint = (mMode == MODE_NUM)
				? "物理テンキー（1〜0）で直接入力"
				: "物理テンキー入力 ＋ 広い変換候補（最大5行）";
		drawCenteredText(canvas, hint, x + w * 0.5f, y + badgeH * 0.5f, mMutedTextPaint);

		// Middle: Multi-row candidate preview (for Kana/Alpha) or spacious screen hint (Num)
		final float miniBarH = h * 0.25f;
		final float midTop = y + badgeH + gap;
		final float midH = Math.max(8f * mDensity, h - badgeH - miniBarH - gap * 2f);

		if (mMode != MODE_NUM) {
			mRect.set(x, midTop, x + w, midTop + midH);
			canvas.drawRoundRect(mRect, r, r, mCandBgPaint);
			canvas.drawRoundRect(mRect, r, r, mKeyStrokePaint);

			final String[][] candRows = (mMode == MODE_KANA)
					? new String[][]{
						{"変換", "候補", "漢字", "入力"},
						{"東京", "設定", "快適", "日本語"}
					}
					: new String[][]{
						{"Hello", "Hyper", "Help"},
						{"happy", "home", "here"}
					};
			final float cPad = 3f * mDensity;
			final float cRowH = (midH - cPad * 3f) / 2f;
			for (int row = 0; row < 2; row++) {
				final String[] items = candRows[row];
				final float cellW = (w - cPad * (items.length + 1)) / items.length;
				final float cy = midTop + cPad + row * (cRowH + cPad);
				for (int col = 0; col < items.length; col++) {
					final float cx = x + cPad + col * (cellW + cPad);
					mRect.set(cx, cy, cx + cellW, cy + cRowH);
					final boolean isFirst = (row == 0 && col == 0);
					canvas.drawRoundRect(mRect, 3f * mDensity, 3f * mDensity, isFirst ? mAccentFillPaint : mKeyFillPaint);
					if (!isFirst) {
						canvas.drawRoundRect(mRect, 3f * mDensity, 3f * mDensity, mKeyStrokePaint);
					}
					final Paint tp = isFirst ? mAccentTextPaint : mTextPaint;
					tp.setTextSize(Math.min(cRowH * 0.56f, 10f * mDensity));
					drawCenteredText(canvas, items[col], mRect.centerX(), mRect.centerY(), tp);
				}
			}
		} else {
			// For Number mode, show spacious app area + compact 1-row bar
			mRect.set(x, midTop, x + w, midTop + midH);
			canvas.drawRoundRect(mRect, r, r, mCandBgPaint);
			canvas.drawRoundRect(mRect, r, r, mKeyStrokePaint);
			mMutedTextPaint.setTextSize(Math.min(midH * 0.28f, 10.5f * mDensity));
			drawCenteredText(canvas, "画面を広く使えるスリム表示", mRect.centerX(), mRect.centerY(), mMutedTextPaint);
		}

		// Bottom: Slim 1-row Mini-Key bar
		final float barY = y + h - miniBarH;
		final String modeLabel = (mMode == MODE_KANA) ? "あA1" : ((mMode == MODE_ALPHA) ? "あA1" : "あA1");
		final String[] miniLabels = {modeLabel, "記号", "確定 / ↵"};
		final float[] miniWeights = {33.3f, 33.3f, 33.4f};
		drawWeightedRow(canvas, x, barY, w, miniBarH, gap, r, miniLabels, miniWeights, 0);
	}

	private void drawSingleRowCandidateStrip(final Canvas canvas, final float x, final float y, final float w, final float h) {
		final float r = 3f * mDensity;
		mRect.set(x, y, x + w, y + h);
		canvas.drawRoundRect(mRect, r, r, mCandBgPaint);
		canvas.drawRoundRect(mRect, r, r, mKeyStrokePaint);

		final String[] chips = (mMode == MODE_KANA)
				? new String[]{"変換候補", "入力", "設定", "快適", "∧"}
				: new String[]{"Hello", "Hyper", "Help", "home", "∧"};
		final float[] weights = {26f, 20f, 20f, 22f, 12f};
		final float pad = 2f * mDensity;
		float curX = x + pad;
		final float usableW = w - pad * (chips.length + 1);
		for (int i = 0; i < chips.length; i++) {
			final float cw = usableW * (weights[i] / 100f);
			mRect.set(curX, y + pad * 0.7f, curX + cw, y + h - pad * 0.7f);
			final boolean selected = (i == 0);
			canvas.drawRoundRect(mRect, 2.5f * mDensity, 2.5f * mDensity, selected ? mAccentFillPaint : mKeyFillPaint);
			if (!selected) {
				canvas.drawRoundRect(mRect, 2.5f * mDensity, 2.5f * mDensity, mKeyStrokePaint);
			}
			final Paint tp = selected ? mAccentTextPaint : mTextPaint;
			tp.setTextSize(Math.min(mRect.height() * 0.62f, 9f * mDensity));
			drawCenteredText(canvas, chips[i], mRect.centerX(), mRect.centerY(), tp);
			curX += cw + pad;
		}
	}

	private void drawUniformRow(
			final Canvas canvas, final float x, final float y, final float w, final float h,
			final float gap, final float r, final String[] labels, final boolean accentSoft) {
		final float cellW = (w - gap * (labels.length - 1)) / labels.length;
		final Paint bg = accentSoft ? mKeyFillPaint : mKeyFillPaint;
		for (int i = 0; i < labels.length; i++) {
			final float cx = x + i * (cellW + gap);
			mRect.set(cx, y, cx + cellW, y + h);
			if (accentSoft) {
				mKeyFillPaint.setColor(mColorAccentSoft);
			}
			canvas.drawRoundRect(mRect, r, r, bg);
			if (accentSoft) {
				mKeyFillPaint.setColor(mColorKeyBg);
			}
			canvas.drawRoundRect(mRect, r, r, mKeyStrokePaint);
			mTextPaint.setTextSize(Math.min(h * 0.56f, 9.5f * mDensity));
			drawCenteredText(canvas, labels[i], mRect.centerX(), mRect.centerY(), mTextPaint);
		}
	}

	private void drawWeightedRow(
			final Canvas canvas, final float x, final float y, final float w, final float h,
			final float gap, final float r, final String[] labels, final float[] weights, final int accentIndex) {
		final float totalGap = gap * (labels.length - 1);
		final float usableW = w - totalGap;
		float curX = x;
		for (int i = 0; i < labels.length; i++) {
			final float cw = usableW * (weights[i] / 100f);
			mRect.set(curX, y, curX + cw, y + h);
			final boolean isAccent = (i == accentIndex);
			if (isAccent) {
				mKeyFillPaint.setColor(mColorAccentSoft);
			}
			canvas.drawRoundRect(mRect, r, r, mKeyFillPaint);
			if (isAccent) {
				mKeyFillPaint.setColor(mColorKeyBg);
			}
			canvas.drawRoundRect(mRect, r, r, mKeyStrokePaint);

			final String text = labels[i];
			float ts = Math.min(h * 0.54f, 9.5f * mDensity);
			mTextPaint.setTextSize(ts);
			final float tw = mTextPaint.measureText(text);
			if (tw > cw * 0.86f && tw > 0f) {
				ts = ts * (cw * 0.86f / tw);
				mTextPaint.setTextSize(Math.max(5.5f * mDensity, ts));
			}
			if (isAccent) {
				mTextPaint.setColor(mColorAccent);
				mTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
				drawCenteredText(canvas, text, mRect.centerX(), mRect.centerY(), mTextPaint);
				mTextPaint.setColor(mColorKeyText);
				mTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
			} else {
				drawCenteredText(canvas, text, mRect.centerX(), mRect.centerY(), mTextPaint);
			}
			curX += cw + gap;
		}
	}

	private static void drawCenteredText(final Canvas canvas, final String text, final float cx, final float cy, final Paint paint) {
		final Paint.FontMetrics fm = paint.getFontMetrics();
		final float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
		canvas.drawText(text, cx, baseline, paint);
	}
}
