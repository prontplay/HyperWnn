package com.hyperwnn.input;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

/**
 * Resolution-independent vector-text drawable for the input mode toggle key (あ A 1).
 * Draws crisp anti-aliased glyphs at native screen DPI with bold accent highlighting and
 * a subtle indicator bar under the currently active input mode.
 */
public class ModeKeyDrawable extends Drawable {

	private final String[] mTokens;
	private final int mActiveIndex;
	private final int mIntrinsicWidth;
	private final int mIntrinsicHeight;
	private final float mDensity;

	private final Paint mActivePaint;
	private final Paint mInactivePaint;
	private final Paint mIndicatorPaint;
	private final RectF mIndicatorRect = new RectF();

	public ModeKeyDrawable(
			final Resources res,
			final String[] tokens,
			final int activeIndex,
			final int activeColor,
			final int inactiveColor) {
		this(res, tokens, activeIndex, activeColor, inactiveColor, 0, 0);
	}

	public ModeKeyDrawable(
			final Resources res,
			final String[] tokens,
			final int activeIndex,
			final int activeColor,
			final int inactiveColor,
			final int keyWidth,
			final int keyHeight) {
		mTokens = (tokens != null && tokens.length == 3) ? tokens : new String[] { "あ", "A", "1" };
		mActiveIndex = (activeIndex >= 0 && activeIndex < 3) ? activeIndex : 0;
		final DisplayMetrics dm = (res != null) ? res.getDisplayMetrics() : null;
		mDensity = (dm != null && dm.density > 0f) ? dm.density : 2.0f;

		final int defaultW = Math.round(58f * mDensity);
		final int defaultH = Math.round(28f * mDensity);
		final int padH = Math.round(10f * mDensity);
		final int padV = Math.round(8f * mDensity);
		mIntrinsicWidth = (keyWidth > padH) ? Math.min(defaultW, keyWidth - padH) : defaultW;
		mIntrinsicHeight = (keyHeight > padV) ? Math.min(defaultH, keyHeight - padV) : defaultH;

		mActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
		mActivePaint.setColor(activeColor);
		mActivePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
		mActivePaint.setTextAlign(Paint.Align.CENTER);

		mInactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
		mInactivePaint.setColor(inactiveColor);
		mInactivePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
		mInactivePaint.setTextAlign(Paint.Align.CENTER);

		mIndicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mIndicatorPaint.setColor(activeColor);
		mIndicatorPaint.setStyle(Paint.Style.FILL);
	}

	/**
	 * Build a crisp ModeKeyDrawable matching DefaultSoftKeyboard.KEYMODE_JA_* constants.
	 */
	public static ModeKeyDrawable forKeyMode(
			final Resources res,
			final int keyMode,
			final int activeColor,
			final int inactiveColor) {
		return forKeyMode(res, keyMode, activeColor, inactiveColor, 0, 0);
	}

	/**
	 * Build a crisp ModeKeyDrawable sized to fit cleanly inside the target key bounds.
	 */
	public static ModeKeyDrawable forKeyMode(
			final Resources res,
			final int keyMode,
			final int activeColor,
			final int inactiveColor,
			final int keyWidth,
			final int keyHeight) {
		final String[] tokens;
		final int activeIdx;
		switch (keyMode) {
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_KATAKANA:
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_NICO_KATAKANA:
				tokens = new String[] { "カ", "A", "1" };
				activeIdx = 0;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_HALF_KATAKANA:
			case DefaultSoftKeyboard.KEYMODE_JA_HALF_NICO_KATAKANA:
				tokens = new String[] { "ｶﾅ", "A", "1" };
				activeIdx = 0;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_ALPHABET:
				tokens = new String[] { "あ", "Ａ", "1" };
				activeIdx = 1;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_HALF_ALPHABET:
				tokens = new String[] { "あ", "A", "1" };
				activeIdx = 1;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_NUMBER:
				tokens = new String[] { "あ", "A", "１" };
				activeIdx = 2;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_HALF_NUMBER:
			case DefaultSoftKeyboard.KEYMODE_JA_HALF_PHONE:
				tokens = new String[] { "あ", "A", "1" };
				activeIdx = 2;
				break;
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_HIRAGANA:
			case DefaultSoftKeyboard.KEYMODE_JA_FULL_NICO:
			default:
				tokens = new String[] { "あ", "A", "1" };
				activeIdx = 0;
				break;
		}
		return new ModeKeyDrawable(res, tokens, activeIdx, activeColor, inactiveColor, keyWidth, keyHeight);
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
		final Rect bounds = getBounds();
		final float w = (bounds.width() > 0) ? bounds.width() : mIntrinsicWidth;
		final float h = (bounds.height() > 0) ? bounds.height() : mIntrinsicHeight;
		if (w <= 0f || h <= 0f) {
			return;
		}

		// Size text cleanly relative to drawable bounds so it stays razor-sharp and never overflows
		final float slotW = w / 3f;
		final float activeSize = Math.min(h * 0.62f, slotW * 0.88f);
		final float inactiveSize = activeSize * 0.84f;
		mActivePaint.setTextSize(activeSize);
		mInactivePaint.setTextSize(inactiveSize);

		final Paint.FontMetrics fmActive = mActivePaint.getFontMetrics();
		final float indicatorH = Math.max(1.5f, Math.min(2f * mDensity, h * 0.10f));
		final float centerY = bounds.top + (h - indicatorH) * 0.5f;
		final float activeBaseline = centerY - (fmActive.ascent + fmActive.descent) * 0.5f;

		final Paint.FontMetrics fmInactive = mInactivePaint.getFontMetrics();
		final float inactiveBaseline = centerY - (fmInactive.ascent + fmInactive.descent) * 0.5f;

		for (int i = 0; i < 3; i++) {
			final float cx = bounds.left + slotW * (i + 0.5f);
			final String token = mTokens[i];
			final boolean isActive = (i == mActiveIndex);
			final Paint p = isActive ? mActivePaint : mInactivePaint;
			final float prevSize = p.getTextSize();
			final float tw = p.measureText(token);
			final float maxTokenW = slotW * 0.90f;
			float drawBaseline = isActive ? activeBaseline : inactiveBaseline;
			if (tw > maxTokenW && tw > 0f) {
				p.setTextSize(prevSize * (maxTokenW / tw));
				final Paint.FontMetrics fmScaled = p.getFontMetrics();
				drawBaseline = centerY - (fmScaled.ascent + fmScaled.descent) * 0.5f;
			}
			canvas.drawText(token, cx, drawBaseline, p);
			p.setTextSize(prevSize);

			if (isActive) {
				final float barW = Math.min(slotW * 0.78f, Math.max(activeSize * 0.85f, 8f * mDensity));
				final float barTop = bounds.bottom - indicatorH;
				mIndicatorRect.set(cx - barW * 0.5f, barTop, cx + barW * 0.5f, bounds.bottom);
				final float r = indicatorH * 0.5f;
				canvas.drawRoundRect(mIndicatorRect, r, r, mIndicatorPaint);
			}
		}
	}

	@Override
	public void setAlpha(final int alpha) {
		mActivePaint.setAlpha(alpha);
		mInactivePaint.setAlpha(alpha);
		mIndicatorPaint.setAlpha(alpha);
	}

	@Override
	public void setColorFilter(final ColorFilter colorFilter) {
		// Intentionally ignored so flat icon tinting never overrides the two-tone mode highlight
	}

	@Override
	public int getOpacity() {
		return PixelFormat.TRANSLUCENT;
	}
}
