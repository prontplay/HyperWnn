package com.hyperwnn.input;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

/**
 * Resolution-independent vector drawable for the symbol key (記号・☺).
 * Renders crisp native-DPI text alongside a geometric vector smiley icon so the button
 * stays razor-sharp at every screen density (including hdpi/tvdpi compact keypad devices).
 */
public class SymbolMushroomKeyDrawable extends Drawable {

	public static final int STYLE_HORIZONTAL_SYM_MUSHROOM = 0;
	public static final int STYLE_STACKED_SYM_MUSHROOM = 1;
	public static final int STYLE_SYMBOL_ONLY = 2;
	public static final int STYLE_MUSHROOM_ONLY = 3;

	private final int mStyle;
	private final float mDensity;
	private final int mIntrinsicWidth;
	private final int mIntrinsicHeight;

	private final Paint mTextPaint;
	private final Paint mFillPaint;
	private final Paint mStrokePaint;
	private final Paint mCutoutPaint;
	private final RectF mRect = new RectF();

	public SymbolMushroomKeyDrawable(final Resources res, final int style, final int color) {
		this(res, style, color, 0, 0);
	}

	public SymbolMushroomKeyDrawable(
			final Resources res,
			final int style,
			final int color,
			final int keyWidth,
			final int keyHeight) {
		mStyle = style;
		final DisplayMetrics dm = (res != null) ? res.getDisplayMetrics() : null;
		mDensity = (dm != null && dm.density > 0f) ? dm.density : 2.0f;

		final int defaultW;
		final int defaultH;
		if (style == STYLE_HORIZONTAL_SYM_MUSHROOM) {
			defaultW = Math.round(62f * mDensity);
			defaultH = Math.round(28f * mDensity);
		} else if (style == STYLE_SYMBOL_ONLY || style == STYLE_MUSHROOM_ONLY) {
			defaultW = Math.round(34f * mDensity);
			defaultH = Math.round(28f * mDensity);
		} else {
			defaultW = Math.round(42f * mDensity);
			defaultH = Math.round(32f * mDensity);
		}
		final int padH = Math.round(10f * mDensity);
		final int padV = Math.round(8f * mDensity);
		mIntrinsicWidth = (keyWidth > padH) ? Math.min(defaultW, keyWidth - padH) : defaultW;
		mIntrinsicHeight = (keyHeight > padV) ? Math.min(defaultH, keyHeight - padV) : defaultH;

		mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
		mTextPaint.setColor(color);
		mTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
		mTextPaint.setTextAlign(Paint.Align.CENTER);

		mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mFillPaint.setColor(color);
		mFillPaint.setStyle(Paint.Style.FILL);

		mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mStrokePaint.setColor(color);
		mStrokePaint.setStyle(Paint.Style.STROKE);
		mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
		mStrokePaint.setStrokeJoin(Paint.Join.ROUND);

		mCutoutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		mCutoutPaint.setStyle(Paint.Style.STROKE);
		mCutoutPaint.setStrokeCap(Paint.Cap.ROUND);
		mCutoutPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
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

		if (mStyle == STYLE_MUSHROOM_ONLY) {
			final float r = Math.min(w, h) * 0.40f;
			drawMushroom(canvas, bounds.centerX(), bounds.centerY(), r);
			return;
		}

		if (mStyle == STYLE_SYMBOL_ONLY) {
			float textSize = Math.min(h * 0.62f, w * 0.45f);
			mTextPaint.setTextSize(textSize);
			final float tw = mTextPaint.measureText("記号");
			if (tw > w * 0.92f && tw > 0f) {
				textSize *= (w * 0.92f / tw);
				mTextPaint.setTextSize(textSize);
			}
			final Paint.FontMetrics fm = mTextPaint.getFontMetrics();
			final float baseline = bounds.centerY() - (fm.ascent + fm.descent) * 0.5f;
			canvas.drawText("記号", bounds.centerX(), baseline, mTextPaint);
			return;
		}

		if (mStyle == STYLE_HORIZONTAL_SYM_MUSHROOM) {
			final String label = "記号・";
			float textSize = Math.min(h * 0.60f, w * 0.28f);
			mTextPaint.setTextSize(textSize);
			float textW = mTextPaint.measureText(label);
			float smileR = Math.min(h * 0.31f, textSize * 0.46f);
			float gap = Math.max(1.0f * mDensity, smileR * 0.18f);
			float totalW = textW + gap + smileR * 2.0f;
			final float maxTotalW = w * 0.94f;
			if (totalW > maxTotalW && totalW > 0f) {
				final float scale = maxTotalW / totalW;
				textSize *= scale;
				smileR *= scale;
				gap *= scale;
				mTextPaint.setTextSize(textSize);
				textW = mTextPaint.measureText(label);
				totalW = textW + gap + smileR * 2.0f;
			}
			final float startX = bounds.centerX() - totalW * 0.5f;

			final Paint.FontMetrics fm = mTextPaint.getFontMetrics();
			final float baseline = bounds.centerY() - (fm.ascent + fm.descent) * 0.5f;
			canvas.drawText(label, startX + textW * 0.5f, baseline, mTextPaint);

			final float smileCx = startX + textW + gap + smileR;
			final float smileCy = bounds.centerY();
			drawSmiley(canvas, smileCx, smileCy, smileR);
			return;
		}

		// Stacked (narrow QWERTY or 12-key): smiley above "記号"
		final float smileR = Math.min(h * 0.20f, w * 0.22f);
		drawSmiley(canvas, bounds.centerX(), bounds.top + h * 0.28f, smileR);

		float textSize = Math.min(h * 0.38f, w * 0.44f);
		mTextPaint.setTextSize(textSize);
		final float tw = mTextPaint.measureText("記号");
		if (tw > w * 0.94f && tw > 0f) {
			textSize *= (w * 0.94f / tw);
			mTextPaint.setTextSize(textSize);
		}
		final Paint.FontMetrics fm = mTextPaint.getFontMetrics();
		final float textCy = bounds.top + h * 0.74f;
		final float baseline = textCy - (fm.ascent + fm.descent) * 0.5f;
		canvas.drawText("記号", bounds.centerX(), baseline, mTextPaint);
	}

	private void drawSmiley(final Canvas canvas, final float cx, final float cy, final float r) {
		if (r <= 1f) {
			return;
		}
		final float sw = Math.max(1.25f * mDensity, r * 0.16f);
		mStrokePaint.setStrokeWidth(sw);
		canvas.drawCircle(cx, cy, r, mStrokePaint);

		final float eyeR = Math.max(1.0f * mDensity, r * 0.13f);
		canvas.drawCircle(cx - r * 0.34f, cy - r * 0.22f, eyeR, mFillPaint);
		canvas.drawCircle(cx + r * 0.34f, cy - r * 0.22f, eyeR, mFillPaint);

		mRect.set(cx - r * 0.50f, cy - r * 0.42f, cx + r * 0.50f, cy + r * 0.52f);
		canvas.drawArc(mRect, 20f, 140f, false, mStrokePaint);
	}

	private void drawMushroom(final Canvas canvas, final float cx, final float cy, final float r) {
		if (r <= 1f) {
			return;
		}
		final float savePad = r * 1.35f;
		final int saveCount = canvas.saveLayer(cx - savePad, cy - savePad, cx + savePad, cy + savePad, null);
		try {
			// Stem: clean rounded outline below cap
			final float sw = Math.max(1.3f * mDensity, r * 0.22f);
			mStrokePaint.setStrokeWidth(sw);
			final float stemHalfW = r * 0.46f;
			final float stemTop = cy + r * 0.04f;
			final float stemBot = cy + r * 0.86f;
			mRect.set(cx - stemHalfW, stemTop, cx + stemHalfW, stemBot);
			canvas.drawRoundRect(mRect, stemHalfW * 0.75f, stemHalfW * 0.75f, mStrokePaint);

			// Cap: solid dome
			mRect.set(cx - r, cy - r * 0.92f, cx + r, cy + r * 0.54f);
			canvas.drawArc(mRect, 180f, 180f, true, mFillPaint);
			// Smooth rounded lower lip of cap
			mRect.set(cx - r, cy - r * 0.24f, cx + r, cy + r * 0.14f);
			canvas.drawRoundRect(mRect, r * 0.18f, r * 0.18f, mFillPaint);

			// Subtle transparent highlight arc on upper-left of cap
			mCutoutPaint.setStrokeWidth(Math.max(1.0f * mDensity, r * 0.16f));
			mRect.set(cx - r * 0.64f, cy - r * 0.68f, cx + r * 0.56f, cy + r * 0.30f);
			canvas.drawArc(mRect, 200f, 68f, false, mCutoutPaint);
		} finally {
			canvas.restoreToCount(saveCount);
		}
	}

	@Override
	public void setAlpha(final int alpha) {
		mTextPaint.setAlpha(alpha);
		mFillPaint.setAlpha(alpha);
		mStrokePaint.setAlpha(alpha);
	}

	@Override
	public void setColorFilter(final ColorFilter colorFilter) {
		mTextPaint.setColorFilter(colorFilter);
		mFillPaint.setColorFilter(colorFilter);
		mStrokePaint.setColorFilter(colorFilter);
	}

	@Override
	public int getOpacity() {
		return PixelFormat.TRANSLUCENT;
	}
}
