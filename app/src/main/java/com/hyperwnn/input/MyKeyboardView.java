/**
 * 
 */
package com.hyperwnn.input;

import java.util.HashMap;
import java.util.List;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.inputmethodservice.Keyboard;
import android.inputmethodservice.Keyboard.Key;
import android.inputmethodservice.KeyboardView;
import android.os.Build;
import android.os.Handler;
import android.os.Message;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.MeasureSpec;
import android.view.ViewGroup.LayoutParams;
import android.view.inputmethod.EditorInfo;
import android.widget.PopupWindow;
import android.widget.TextView;

/**
 * 
 * キーボードビュー
 * 
 * @author GORRY
 *
 */
public class MyKeyboardView extends KeyboardView {
	private static final String TAG = "MyKeyboardView";
	private static final boolean V = false;

	private DefaultSoftKeyboard mDefaultSoftKeyboard;
	private int mVerticalCorrection;
	private boolean mDayNightIconTintEnabled = false;
	private boolean mComposing = false;
	private static final HashMap<String, Bitmap> sModeIconCache = new HashMap<String, Bitmap>();
	private static final java.util.WeakHashMap<Bitmap, Bitmap> sModeIconOriginals = new java.util.WeakHashMap<Bitmap, Bitmap>();

	/**
	 * @param context context
	 * @param attrs attrs
	 */
	public MyKeyboardView(Context context, AttributeSet attrs) {
		super(context, attrs);
		getAttrs(context, attrs, 0/*com.android.internal.R.attr.keyboardViewStyle*/);
	}

	/**
	 * @param context context 
	 * @param attrs attrs
	 * @param defStyle defStyle
	 */
	public MyKeyboardView(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		getAttrs(context, attrs, defStyle);
	}

	public void setDayNightIconTintEnabled(final boolean enabled) {
		mDayNightIconTintEnabled = enabled;
		refreshKeyIconTints();
	}

	public void setComposing(final boolean composing) {
		if (mComposing != composing) {
			mComposing = composing;
			refreshKeyIconTints();
			invalidateAllKeys();
		}
	}

	@Override
	public void setKeyboard(final Keyboard keyboard) {
		applyIconTintsToKeyboard(keyboard);
		super.setKeyboard(keyboard);
	}

	public void refreshKeyIconTints() {
		applyIconTintsToKeyboard(getKeyboard());
	}

	private static boolean isModeToggleKey(final Key key) {
		if (key == null || key.codes == null || key.codes.length == 0) {
			return false;
		}
		final int code = key.codes[0];
		return (code == DefaultSoftKeyboard.KEYCODE_JP12_TOGGLE_MODE)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_TOGGLE_MODE2)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_TOGGLE_MODE)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_TOGGLE_MODE2)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_TOGGLE_MODE_TOP)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_TOGGLE_MODE_BACK);
	}

	private static boolean isDynamicSpaceKey(final Key key) {
		if (key == null || key.codes == null || key.codes.length == 0) {
			return false;
		}
		final int code = key.codes[0];
		return (code == DefaultSoftKeyboard.KEYCODE_QWERTY_ZEN_SPACE)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_ZEN_SPACE_SHIFT)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_SPACE)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_SPACE_SHIFT);
	}

	private static boolean isPlainSpaceKey(final Key key) {
		if (key == null || key.codes == null || key.codes.length == 0) {
			return false;
		}
		final int code = key.codes[0];
		return (code == 32)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_ZEN_SPACE2)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_ZEN_SPACE2_SHIFT);
	}

	private static boolean isDynamicEnterKey(final Key key) {
		if (key == null || key.codes == null || key.codes.length == 0) {
			return false;
		}
		final int code = key.codes[0];
		return (code == DefaultSoftKeyboard.KEYCODE_QWERTY_ENTER)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_MINIENTER)
				|| (code == DefaultSoftKeyboard.KEYCODE_QWERTY_MINIENTER2)
				|| (code == DefaultSoftKeyboard.KEYCODE_JP12_ENTER);
	}

	/**
	 * Recolor mode-toggle icon bitmaps (which highlight the active mode glyph in bright green
	 * and inactive glyphs in neutral gray) into crisp two-tone DayNight colors so the current
	 * input mode stands out clearly on both light and dark keyboards.
	 */
	private Drawable recolorModeIcon(final Resources res, final Drawable src, final int activeColor, final int inactiveColor) {
		if (!(src instanceof BitmapDrawable)) {
			return null;
		}
		Bitmap srcBmp = ((BitmapDrawable) src).getBitmap();
		if (srcBmp == null) {
			return null;
		}
		final Bitmap orig = sModeIconOriginals.get(srcBmp);
		if (orig != null && !orig.isRecycled()) {
			srcBmp = orig;
		}
		final int w = srcBmp.getWidth();
		final int h = srcBmp.getHeight();
		if (w <= 0 || h <= 0) {
			return null;
		}
		final String cacheKey = System.identityHashCode(srcBmp) + "_" + activeColor + "_" + inactiveColor;
		Bitmap cached = sModeIconCache.get(cacheKey);
		if (cached == null || cached.isRecycled()) {
			final int[] pixels = new int[w * h];
			srcBmp.getPixels(pixels, 0, w, 0, 0, w, h);

			final int actR = Color.red(activeColor);
			final int actG = Color.green(activeColor);
			final int actB = Color.blue(activeColor);
			final int inactR = Color.red(inactiveColor);
			final int inactG = Color.green(inactiveColor);
			final int inactB = Color.blue(inactiveColor);

			boolean hasAccent = false;
			for (int i = 0; i < pixels.length; i++) {
				final int p = pixels[i];
				final int a = Color.alpha(p);
				if (a == 0) {
					continue;
				}
				final int g = Color.green(p);
				final int b = Color.blue(p);
				if ((g - b) >= 20) {
					hasAccent = true;
					final int boostedA = Math.min(255, (a * 145) / 100);
					pixels[i] = Color.argb(boostedA, actR, actG, actB);
				} else {
					final int mutedA = (a * 72) / 100;
					pixels[i] = Color.argb(mutedA, inactR, inactG, inactB);
				}
			}
			if (!hasAccent) {
				return null;
			}
			cached = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
			cached.setDensity(srcBmp.getDensity());
			cached.setPixels(pixels, 0, w, 0, 0, w, h);
			if (sModeIconCache.size() > 64) {
				sModeIconCache.clear();
			}
			sModeIconCache.put(cacheKey, cached);
			sModeIconOriginals.put(cached, srcBmp);
		}
		final BitmapDrawable out = new BitmapDrawable(res, cached);
		out.setBounds(src.getBounds());
		return out;
	}

	private static int getSymbolMushroomStyle(final Key key, final int iconResId, final float density) {
		if (key == null || key.codes == null || key.codes.length == 0) {
			return -1;
		}
		if (iconResId == R.drawable.key_qwerty_sym || iconResId == R.drawable.key_qwerty_sym_b) {
			return SymbolMushroomKeyDrawable.STYLE_SYMBOL_ONLY;
		}
		final int code = key.codes[0];
		if (code == DefaultSoftKeyboard.KEYCODE_QWERTY_EMOJI) {
			if (key.width > 0 && key.width < Math.round(30f * density)) {
				return SymbolMushroomKeyDrawable.STYLE_SYMBOL_ONLY;
			}
			if (key.width > 0 && key.height > 0 && key.width < Math.round(52f * density)
					&& key.width <= key.height * 1.35f) {
				return SymbolMushroomKeyDrawable.STYLE_STACKED_SYM_MUSHROOM;
			}
			return SymbolMushroomKeyDrawable.STYLE_HORIZONTAL_SYM_MUSHROOM;
		}
		if (code == DefaultSoftKeyboard.KEYCODE_JP12_EMOJI) {
			if (key.width > 0 && key.height > 0 && key.width > key.height * 1.55f) {
				return SymbolMushroomKeyDrawable.STYLE_HORIZONTAL_SYM_MUSHROOM;
			}
			return SymbolMushroomKeyDrawable.STYLE_STACKED_SYM_MUSHROOM;
		}
		return -1;
	}

	private void applyIconTintsToKeyboard(final Keyboard keyboard) {
		if (keyboard == null) {
			return;
		}
		final List<Key> keys = keyboard.getKeys();
		if (keys == null) {
			return;
		}
		final Resources res = getResources();
		final float density = res.getDisplayMetrics().density;
		final int iconColor = res.getColor(R.color.ime_key_icon);
		final int effectiveKeyColor = mDayNightIconTintEnabled ? iconColor : Color.WHITE;
		final int previewIconColor = res.getColor(R.color.ime_preview_text);
		final int modeActiveColor = res.getColor(R.color.ime_mode_active);
		final int modeInactiveColor = res.getColor(R.color.ime_mode_inactive);
		final MyHeightKeyboard mhk = (keyboard instanceof MyHeightKeyboard) ? (MyHeightKeyboard) keyboard : null;
		final int effectivePreviewColor = mDayNightIconTintEnabled ? previewIconColor : Color.WHITE;
		for (int i = 0; i < keys.size(); i++) {
			final Key key = keys.get(i);
			final int iconResId = (mhk != null) ? mhk.getKeyIconResId(key) : 0;
			if (key.icon != null) {
				final int symStyle = getSymbolMushroomStyle(key, iconResId, density);
				if (isModeToggleKey(key)) {
					if (mDefaultSoftKeyboard != null) {
						key.icon = ModeKeyDrawable.forKeyMode(
								res,
								mDefaultSoftKeyboard.getCurrentKeyMode(),
								modeActiveColor,
								modeInactiveColor,
								key.width,
								key.height);
					} else if (mDayNightIconTintEnabled) {
						final Drawable twoTone = recolorModeIcon(res, key.icon, modeActiveColor, modeInactiveColor);
						if (twoTone != null) {
							key.icon = twoTone;
						}
					}
				} else if (isDynamicSpaceKey(key)) {
					key.icon = SoftKeyIconDrawable.createSpaceKey(res, mComposing, effectiveKeyColor, key.width, key.height);
				} else if (isPlainSpaceKey(key)) {
					key.icon = SoftKeyIconDrawable.createSpaceKey(res, false, effectiveKeyColor, key.width, key.height);
				} else if (isDynamicEnterKey(key)) {
					key.icon = SoftKeyIconDrawable.createEnterKey(res, mComposing, effectiveKeyColor, key.width, key.height);
				} else if (symStyle >= 0) {
					key.icon = new SymbolMushroomKeyDrawable(res, symStyle, effectiveKeyColor, key.width, key.height);
				} else {
					final Drawable crisp = SoftKeyIconDrawable.create(res, iconResId, effectiveKeyColor, key.width, key.height);
					if (crisp != null) {
						key.icon = crisp;
					} else {
						final Drawable icon = key.icon.mutate();
						if (mDayNightIconTintEnabled) {
							icon.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
						} else {
							icon.clearColorFilter();
						}
						key.icon = icon;
					}
				}
			}
			key.iconPreview = null;
		}
	}

	private void getAttrs(Context context, AttributeSet attrs, int defStyle) {
		Resources res = getResources();
		mVerticalCorrection = res.getDimensionPixelSize(R.dimen.vertical_correction);
		if (getId() == android.R.id.keyboardView) {
			mDayNightIconTintEnabled = true;
		}
		setPreviewEnabled(false);
	}

	@Override
	protected boolean onLongPress(Key popupKey) {
		return super.onLongPress(popupKey);
	}

	@Override
	public void closing() {
		super.closing();
	}

	public static final int NOT_A_KEY = -1;

	private int mCurrentKeyIndex = NOT_A_KEY;
	private Key[] mKeys;
	private int mProximityThreshold;
	private int mLastFlingDir;

	private static int MAX_NEARBY_KEYS = 12;
	private int[] mDistances = new int[MAX_NEARBY_KEYS];

	private void computeProximityThreshold(Keyboard keyboard) {
		if (keyboard == null) return;
		final Key[] keys = mKeys;
		if (keys == null) return;
		int length = keys.length;
		int dimensionSum = 0;
		for (int i = 0; i < length; i++) {
			Key key = keys[i];
			dimensionSum += Math.min(key.width, key.height) + key.gap;
		}
		if (dimensionSum < 0 || length == 0) return;
		mProximityThreshold = (int) (dimensionSum * 1.4f / length);
		mProximityThreshold *= mProximityThreshold; // Square it
	}

	/**
	 * Initializes key geometry cache for touch hit-testing. Legacy key preview popups are removed.
	 */
	public void initShowPreview() {
		setPreviewEnabled(false);
		Keyboard keyboard = getKeyboard();
		if (keyboard == null) {
			mKeys = null;
			return;
		}
		List<Key> keys = keyboard.getKeys();
		mKeys = (keys != null) ? keys.toArray(new Key[keys.size()]) : new Key[0];
		computeProximityThreshold(keyboard);
		mLastFlingDir = -1;
	}

	/**
	 * No-op retained for callers after legacy key preview popup removal.
	 */
	public void fadePreview() {
		mCurrentKeyIndex = NOT_A_KEY;
		mLastFlingDir = -1;
	}

	/**
	 * Tracks key index and flick direction without showing any legacy key preview popup.
	 */
	public void showPreview(int keyIndex, int flingDir) {
		mLastFlingDir = flingDir;
		mCurrentKeyIndex = keyIndex;
	}

	public int getKeyIndices(int x, int y, int[] allKeys) {
		final Key[] keys = mKeys;
		final Keyboard kbd = getKeyboard();
		if (keys == null || kbd == null) {
			return NOT_A_KEY;
		}
		int primaryIndex = NOT_A_KEY;
		int closestKey = NOT_A_KEY;
		int closestKeyDist = mProximityThreshold + 1;
		java.util.Arrays.fill(mDistances, Integer.MAX_VALUE);
		int [] nearestKeyIndices = kbd.getNearestKeys(x, y);
		if (nearestKeyIndices == null) {
			return NOT_A_KEY;
		}
		final int keyCount = nearestKeyIndices.length;
		for (int i = 0; i < keyCount; i++) {
			final int index = nearestKeyIndices[i];
			if (index < 0 || index >= keys.length) continue;
			final Key key = keys[index];
			int dist = 0;
			boolean isInside = key.isInside(x,y);
			if (isInside) {
				primaryIndex = nearestKeyIndices[i];
			}

			if (((isProximityCorrectionEnabled() 
					&& (dist = key.squaredDistanceFrom(x, y)) < mProximityThreshold) 
					|| isInside)
					&& key.codes != null && key.codes.length > 0 && key.codes[0] > 32) {
				// Find insertion point
				final int nCodes = key.codes.length;
				if (dist < closestKeyDist) {
					closestKeyDist = dist;
					closestKey = nearestKeyIndices[i];
				}
				
				if (allKeys == null) continue;
				
				for (int j = 0; j < mDistances.length; j++) {
					if (mDistances[j] > dist) {
						// Make space for nCodes codes
						System.arraycopy(mDistances, j, mDistances, j + nCodes,
								mDistances.length - j - nCodes);
						System.arraycopy(allKeys, j, allKeys, j + nCodes,
								allKeys.length - j - nCodes);
						for (int c = 0; c < nCodes; c++) {
							allKeys[j + c] = key.codes[c];
							mDistances[j + c] = dist;
						}
						break;
					}
				}
			}
		}
		if (primaryIndex == NOT_A_KEY) {
			primaryIndex = closestKey;
		}
		return primaryIndex;
	}

	public int getLastFlingDir() {
		return mLastFlingDir;
	}
	
	public void resetKeyboardFlingDir() {
		mLastFlingDir = -1;
	}

	public boolean isPreviewPopupShown() {
		return false;
	}

	/**
	 * @param kbd keyboard
	 */
	public void setDefaultKeyboardView(DefaultSoftKeyboard kbd) {
		mDefaultSoftKeyboard = kbd;
		if (getKeyboard() != null) {
			refreshKeyIconTints();
		}
	}

	/**
	 * @return VerticalCorrection
	 */
	public int getVerticalCorrection() {
		return mVerticalCorrection;
	}

	/**
	 * @param pref pref
	 * @param editor editor
	 */
	public void setPreferences(final SharedPreferences pref, final EditorInfo editor) {
		setPreviewEnabled(false);
	}

	@Override
	public void invalidateKey(int keyIndex) {
		if (Build.VERSION.SDK_INT >= 8) {
			super.invalidateKey(keyIndex);
		} else {
			// OS2.1バグ回避
			super.invalidateAllKeys();
		}
	}

	@Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Build.VERSION.SDK_INT >= 20) {
            requestApplyInsets();
        }
    }

}
