/**
 *
 * AiCiA - Android IRC Client
 *
 * Copyright (C)2010 GORRY.
 *
 */

package com.hyperwnn.input;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.DynamicDrawableSpan;
import android.text.style.ImageSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnLongClickListener;
import android.view.ViewGroup;
import android.view.WindowManager.LayoutParams;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.appcompat.widget.AppCompatButton;

/**
 *
 * IMEモード選択ポップアップ
 *
 */
public class MyPopupInputImeMode {
	private static final String TAG = "PopupInputMode";
	private static final boolean V = false;
	@SuppressWarnings("unused")
	private static final boolean D = false;
	@SuppressWarnings("unused")
	private static final boolean I = false;

	private static final int WC = ViewGroup.LayoutParams.WRAP_CONTENT;
	private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT;
	@SuppressWarnings("unused")
	private static final int FP = ViewGroup.LayoutParams.FILL_PARENT;

	private Context me;

	private PopupWindow mPopupWindow;
	private LinearLayout mLayout;
	private LinearLayout mButtonLayout;
	private LinearLayout[] mButtonLayoutH;
	private int mButtonWidth;
	private int mButtonHeight;
	private int mButtonNumX;
	private int mButtonNumY;
	private Button[] mButton = null;
	private Drawable[] mButtonIcon = null;
	private int mClickResult = -1;
	private boolean mEnableLongClick = true;
	private boolean mOutsideTouchable = false;
	private OnMyPopupInputListener mOnMyPopupInputListener = null;
	private int mSelectedX = 0;
	private int mSelectedY = 0;
	private int mActiveX = -1;
	private int mActiveY = -1;

	private int mSurfaceBgColor;
	private int mHeaderBgColor;
	private int mKeyBgColor;
	private int mKeyBgCheckedColor;
	private int mKeyStrokeColor;
	private int mKeyTextColor;
	private int mKeyIconColor;
	private int mActiveTextColor;
	private int mSelectedBgColor;
	private int mSelectedTextColor;
	private int mAccentColor;
	private int mSecondaryTextColor;

	private int dpToPx(final float dp) {
		return Math.round(dp * me.getResources().getDisplayMetrics().density);
	}

	private GradientDrawable makeCardBackground(final int fillColor, final int strokeColor, final float strokeDp, final float radiusDp) {
		final GradientDrawable gd = new GradientDrawable();
		gd.setShape(GradientDrawable.RECTANGLE);
		gd.setCornerRadius(dpToPx(radiusDp));
		gd.setColor(fillColor);
		gd.setStroke(Math.max(1, dpToPx(strokeDp)), strokeColor);
		return gd;
	}

	private GradientDrawable makeTileBackground(final boolean focused, final boolean active) {
		if (focused) {
			return makeCardBackground(mSelectedBgColor, mAccentColor, 1.5f, 8f);
		}
		if (active) {
			return makeCardBackground(mKeyBgCheckedColor, mAccentColor, 1.5f, 8f);
		}
		return makeCardBackground(mKeyBgColor, mKeyStrokeColor, 1f, 8f);
	}

	/**
	 * コンストラクタ
	 * @param context コンテキスト
	 */
	MyPopupInputImeMode(final Context context, int w, int h, int btnw, int btnh) {
		if (V) Log.v(TAG, "PopupInputMode()");

		me = context;
		final Resources res = me.getResources();
		final int screenW = res.getDisplayMetrics().widthPixels;
		final int outerMargin = dpToPx(16);
		final int cardPad = dpToPx(6);
		final int tileGap = dpToPx(3);
		final int targetTotalW = Math.min(screenW - outerMargin, dpToPx(360));
		final int innerW = Math.max(dpToPx(180), targetTotalW - cardPad * 2);
		final int maxBtnW = Math.max(dpToPx(34), (innerW - tileGap * Math.max(0, w - 1)) / Math.max(1, w));
		mButtonWidth = maxBtnW;
		mButtonHeight = Math.min(dpToPx(42), Math.max(dpToPx(38), btnh > 0 ? btnh : dpToPx(40)));
		mButtonNumX = w;
		mButtonNumY = h;
		mButton = new Button[w * h];
		mButtonIcon = new Drawable[w * h];
		mButtonLayoutH = new LinearLayout[h];

		mSurfaceBgColor = res.getColor(R.color.ime_surface_bg);
		mHeaderBgColor = res.getColor(R.color.candidate_back);
		mKeyBgColor = res.getColor(R.color.ime_key_bg);
		mKeyBgCheckedColor = res.getColor(R.color.ime_key_bg_checked);
		mKeyStrokeColor = res.getColor(R.color.ime_key_stroke);
		mKeyTextColor = res.getColor(R.color.ime_key_text);
		mKeyIconColor = res.getColor(R.color.ime_key_icon);
		mActiveTextColor = res.getColor(R.color.ime_mode_active);
		mSelectedBgColor = res.getColor(R.color.ime_cand_selected_bg);
		mSelectedTextColor = res.getColor(R.color.ime_cand_selected_text);
		mAccentColor = res.getColor(R.color.theme_accent);
		mSecondaryTextColor = res.getColor(R.color.theme_text_secondary);

		// Outer rounded card matching MiniBarMenuView / SymbolPickerView
		mLayout = new LinearLayout(me);
		mLayout.setOrientation(LinearLayout.VERTICAL);
		mLayout.setLayoutParams(new LinearLayout.LayoutParams(WC, WC));
		mLayout.setPadding(cardPad, cardPad, cardPad, cardPad);
		mLayout.setBackground(makeCardBackground(mSurfaceBgColor, mKeyStrokeColor, 1f, 12f));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			mLayout.setElevation(dpToPx(8));
		}

		// Top header bar (title + D-pad hint)
		final LinearLayout header = new LinearLayout(me);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setBackground(makeCardBackground(mHeaderBgColor, mKeyStrokeColor, 1f, 6f));
		header.setPadding(dpToPx(8), dpToPx(5), dpToPx(8), dpToPx(5));
		final int gridTotalW = mButtonWidth * w + tileGap * Math.max(0, w - 1);
		final LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(gridTotalW, WC);
		headerLp.bottomMargin = dpToPx(6);
		mLayout.addView(header, headerLp);

		final TextView titleView = new TextView(me);
		titleView.setText("入力モード");
		titleView.setTextColor(mKeyTextColor);
		titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		titleView.setTypeface(Typeface.DEFAULT_BOLD);
		titleView.setSingleLine(true);
		titleView.setIncludeFontPadding(false);
		header.addView(titleView, new LinearLayout.LayoutParams(WC, WC));

		final TextView hintView = new TextView(me);
		hintView.setText("[十字キー]選択　[戻る]閉じる");
		hintView.setTextColor(mSecondaryTextColor);
		hintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f);
		hintView.setSingleLine(true);
		hintView.setEllipsize(TextUtils.TruncateAt.END);
		hintView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
		hintView.setIncludeFontPadding(false);
		final LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(0, WC, 1f);
		hintLp.leftMargin = dpToPx(6);
		header.addView(hintView, hintLp);

		// 5x2 tile grid
		mButtonLayout = new LinearLayout(me);
		mButtonLayout.setOrientation(LinearLayout.VERTICAL);
		mButtonLayout.setLayoutParams(new LinearLayout.LayoutParams(gridTotalW, WC));
		mLayout.addView(mButtonLayout);

		final int textsize = Math.min(14, Math.max(12, HyperWnnJAJP.getInstance().candidatesViewTextSize()));
		final int padH = dpToPx(2);
		final int padV = dpToPx(2);

		for (int y = 0; y < h; y++) {
			mButtonLayoutH[y] = new LinearLayout(me);
			mButtonLayoutH[y].setOrientation(LinearLayout.HORIZONTAL);
			final LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(MP, WC);
			if (y > 0) {
				rowLp.topMargin = tileGap;
			}
			mButtonLayoutH[y].setLayoutParams(rowLp);
			mButtonLayoutH[y].setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL | Gravity.CLIP_VERTICAL);
			mButtonLayout.addView(mButtonLayoutH[y]);

			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				mButton[i] = new AppCompatButton(me);
				final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(mButtonWidth, mButtonHeight);
				if (x > 0) {
					lp.leftMargin = tileGap;
				}
				mButton[i].setLayoutParams(lp);
				mButton[i].setMinWidth(0);
				mButton[i].setMinimumWidth(0);
				mButton[i].setMinHeight(0);
				mButton[i].setMinimumHeight(0);
				mButton[i].setAllCaps(false);
				mButton[i].setIncludeFontPadding(false);
				mButton[i].setBackground(makeTileBackground(false, false));
				mButton[i].setTextColor(mKeyTextColor);
				mButton[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textsize);
				mButton[i].setOnClickListener(mMyButtonClickListener);
				mButton[i].setOnLongClickListener(mMyButtonLongClickListener);
				mButton[i].setVisibility(View.GONE);
				mButton[i].setGravity(Gravity.CENTER | Gravity.CLIP_VERTICAL);
				mButton[i].setSingleLine(true);
				mButton[i].setEllipsize(null);
				mButton[i].setPadding(padH, padV, padH, padV);
				mButton[i].setFocusable(false);
				mButtonLayoutH[y].addView(mButton[i]);
			}
		}

		mPopupWindow = new PopupWindow(me);
		mPopupWindow.setWindowLayoutMode(WC, WC);
		mPopupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
		mPopupWindow.setContentView(mLayout);
	}

	/**
	 * Marks the currently active input mode tile so it remains subtly highlighted
	 * even when the D-pad selection cursor moves to another item.
	 */
	public void setActivePosition(final int x, final int y) {
		mActiveX = x;
		mActiveY = y;
		updateSelectionVisuals();
	}

	/**
	 * Set the currently highlighted item for hardware D-pad navigation.
	 */
	public void setSelectedPosition(final int x, final int y) {
		mSelectedX = Math.max(0, Math.min(mButtonNumX - 1, x));
		mSelectedY = Math.max(0, Math.min(mButtonNumY - 1, y));
		updateSelectionVisuals();
	}

	private void updateSelectionVisuals() {
		if (mButton == null) {
			return;
		}
		for (int y = 0; y < mButtonNumY; y++) {
			for (int x = 0; x < mButtonNumX; x++) {
				final int pos = y * mButtonNumX + x;
				final Button btn = mButton[pos];
				if (btn == null) {
					continue;
				}
				final boolean focused = (mSelectedX == x && mSelectedY == y);
				final boolean active = (mActiveX == x && mActiveY == y);
				btn.setSelected(focused);
				btn.setBackground(makeTileBackground(focused, active));
				final int textColor = focused
						? mSelectedTextColor
						: (active ? mActiveTextColor : mKeyTextColor);
				final int iconColor = focused
						? mSelectedTextColor
						: (active ? mActiveTextColor : mKeyIconColor);
				btn.setTextColor(textColor);
				btn.setTypeface((focused || active) ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
				if (mButtonIcon != null && mButtonIcon[pos] != null) {
					mButtonIcon[pos].setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
					btn.invalidate();
				}
			}
		}
	}

	/**
	 * Handle physical hardware D-pad / Enter / Back navigation while the popup is shown.
	 *
	 * @return {@code true} if the key was handled by the popup.
	 */
	public boolean handleKeyDown(final int keyCode, final int repeatCount) {
		if (!isShowing()) {
			return false;
		}
		final int totalCols = mButtonNumX;
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_LEFT:
				mSelectedX = (mSelectedX - 1 + totalCols) % totalCols;
				updateSelectionVisuals();
				return true;
			case KeyEvent.KEYCODE_DPAD_RIGHT:
				mSelectedX = (mSelectedX + 1) % totalCols;
				updateSelectionVisuals();
				return true;
			case KeyEvent.KEYCODE_DPAD_UP:
				if (mButtonNumY > 1) {
					mSelectedY = (mSelectedY - 1 + mButtonNumY) % mButtonNumY;
					updateSelectionVisuals();
				}
				return true;
			case KeyEvent.KEYCODE_DPAD_DOWN:
				if (mButtonNumY > 1) {
					mSelectedY = (mSelectedY + 1) % mButtonNumY;
					updateSelectionVisuals();
				}
				return true;
			case KeyEvent.KEYCODE_DPAD_CENTER:
			case KeyEvent.KEYCODE_ENTER:
			case KeyEvent.KEYCODE_NUMPAD_ENTER:
				if (repeatCount == 0) {
					activateSelectedItem();
				}
				return true;
			case KeyEvent.KEYCODE_BACK:
				if (repeatCount == 0) {
					cancel();
				}
				return true;
			default:
				return false;
		}
	}

	private void activateSelectedItem() {
		final int pos = mSelectedY * mButtonNumX + mSelectedX;
		if (mButton != null && pos >= 0 && pos < mButton.length && mButton[pos] != null) {
			mClickResult = pos + OnMyPopupInputListener.CLICKED;
			if (mOnMyPopupInputListener != null) {
				mOnMyPopupInputListener.onInput(mClickResult);
			}
			safeDismiss();
		}
	}

	/**
	 * 入力リスナの設定
	 * @param onMyPopupInputListener 入力リスナ
	 */
	public void setOnMyPopupInputListener(OnMyPopupInputListener onMyPopupInputListener) {
		mOnMyPopupInputListener = onMyPopupInputListener;
	}
	
	/**
	 * ポップアップの外側にタッチメッセージを出すかどうかを設定
	 * @param sw スイッチ
	 */
	public void setOutsideTouchable(boolean sw) {
		mOutsideTouchable = sw;
	}
	
	public boolean isShowing() {
		return mPopupWindow != null && mPopupWindow.isShowing();
	}

	/**
	 * ポップアップ表示
	 * @param v 親ビュー
	 */
	public void show(View v) {
		if (v == null || v.getWindowToken() == null) {
			return;
		}
		updateSelectionVisuals();
		mPopupWindow.setSoftInputMode(LayoutParams.SOFT_INPUT_STATE_UNCHANGED);
		// Keep non-focusable so the host EditText and InputConnection never lose focus
		// (focusable IME popups trigger hideWindow() -> mDirectInputMode=true on modern Android).
		mPopupWindow.setFocusable(false);
		mPopupWindow.setTouchable(true);
		mPopupWindow.setOutsideTouchable(true);
		mPopupWindow.setTouchInterceptor(mOnTouchListener);
		try {
			mPopupWindow.showAtLocation(v, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, dpToPx(6));
		} catch (final Exception e) {
			Log.w(TAG, "showAtLocation failed", e);
		}
	}
	
	private View.OnTouchListener mOnTouchListener = new View.OnTouchListener() {
		@Override
		public boolean onTouch(View v, MotionEvent event) {
			int w = v.getWidth();
			int h = v.getHeight();
			int x = (int)event.getX();
			int y = (int)event.getY();
			if ((x >= 0) && (x < w) && (y >= 0) && (y < h)) {
				return false;
			}
			if (event.getAction() == MotionEvent.ACTION_OUTSIDE || event.getAction() == MotionEvent.ACTION_DOWN) {
				cancel();
			}
			return true;
		}
	};

	private void safeDismiss() {
		try {
			if (mPopupWindow != null && mPopupWindow.isShowing()) {
				mPopupWindow.dismiss();
			}
		} catch (final Exception ignored) {
		}
	}

	/**
	 * キャンセル
	 */
	public void cancel() {
		mClickResult = OnMyPopupInputListener.CANCEL;
		if (mOnMyPopupInputListener != null) {
			mOnMyPopupInputListener.onInput(mClickResult);
		}
		safeDismiss();
	}
	
	/**
	 * ボタンクリック時の応答
	 */
	private final OnClickListener mMyButtonClickListener = new OnClickListener() {
		@Override
		public void onClick(final View v) {
			if (!v.isShown()) {
				return;
			}
			for (int i=0; i<mButton.length; i++) {
				if (v == mButton[i]) {
					mClickResult = i+OnMyPopupInputListener.CLICKED;
					if (mOnMyPopupInputListener != null) {
						mOnMyPopupInputListener.onInput(mClickResult);
					}
					safeDismiss();
					return;
				}
			}
		}
	};

	/**
	 * ボタンロングクリック時の応答
	 */
	private final OnLongClickListener mMyButtonLongClickListener = new OnLongClickListener() {
		@Override
		public boolean onLongClick(final View v) {
			if (!mEnableLongClick) {
				return false;
			}
			if (!v.isShown()) {
				return false;
			}
			for (int i=0; i<mButton.length; i++) {
				if (v == mButton[i]) {
					mClickResult = i+OnMyPopupInputListener.LONGCLICKED;
					if (mOnMyPopupInputListener != null) {
						mOnMyPopupInputListener.onInput(mClickResult);
					}
					safeDismiss();
					return true;
				}
			}
			return false;
		}
	};

	/**
	 * ボタンにテキストを登録
	 * @param x 登録位置
	 * @param y 登録位置
	 * @param text テキスト
	 */
	public void setItemText(final int x, final int y, final String text) {
		if (V) Log.v(TAG, "setItemText()");
		int pos = y*mButtonNumX + x;
		if (text != null && text.length() >= 3) {
			mButton[pos].setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		} else if (text != null && text.length() == 2) {
			mButton[pos].setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		} else {
			mButton[pos].setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		}
		mButton[pos].setText(text);
		mButton[pos].setVisibility(View.VISIBLE);
	}

	/**
	 * ボタンにアイコンを登録
	 * @param x 登録位置
	 * @param y 登録位置
	 * @param bmp アイコン
	 */
	public void setItemIcon(final int x, int y, final Bitmap bmp) {
		if (V) Log.v(TAG, "setItemIcon()");
		final Resources res = me.getResources();
		final BitmapDrawable drawable = new BitmapDrawable(res, bmp);
		setItemDrawable(x, y, drawable, bmp.getWidth(), bmp.getHeight());
	}

	/**
	 * ボタンにDrawableリソース（VectorDrawable対応）を登録
	 */
	public void setItemDrawableRes(final int x, final int y, final int resId) {
		final Drawable d = androidx.appcompat.content.res.AppCompatResources.getDrawable(me, resId);
		if (d == null) {
			return;
		}
		final Drawable mutated = d.mutate();
		setItemDrawable(x, y, mutated, mutated.getIntrinsicWidth(), mutated.getIntrinsicHeight());
	}

	private static final class CenteredImageSpan extends ImageSpan {
		CenteredImageSpan(final Drawable drawable) {
			super(drawable, DynamicDrawableSpan.ALIGN_BOTTOM);
		}

		@Override
		public void draw(
				final Canvas canvas,
				final CharSequence text,
				final int start,
				final int end,
				final float x,
				final int top,
				final int y,
				final int bottom,
				final android.graphics.Paint paint) {
			final Drawable d = getDrawable();
			if (d == null) {
				return;
			}
			canvas.save();
			final int dh = d.getBounds().height();
			final int transY = top + (bottom - top - dh) / 2;
			canvas.translate(x, transY);
			d.draw(canvas);
			canvas.restore();
		}
	}

	private void setItemDrawable(final int x, final int y, final Drawable drawable, final int srcW, final int srcH) {
		final int pos = y * mButtonNumX + x;
		final int maxW = Math.min(dpToPx(28), Math.max(dpToPx(18), mButtonWidth - dpToPx(14)));
		final int maxH = Math.min(dpToPx(22), Math.max(dpToPx(16), mButtonHeight - dpToPx(16)));
		int dw = (srcW > 0) ? srcW : maxW;
		int dh = (srcH > 0) ? srcH : maxH;
		final float scale = Math.min((float) maxW / (float) dw, (float) maxH / (float) dh);
		dw = Math.max(dpToPx(14), Math.round(dw * scale));
		dh = Math.max(dpToPx(12), Math.round(dh * scale));
		drawable.setBounds(0, 0, dw, dh);
		drawable.setColorFilter(mKeyIconColor, PorterDuff.Mode.SRC_IN);
		if (mButtonIcon != null && pos >= 0 && pos < mButtonIcon.length) {
			mButtonIcon[pos] = drawable;
		}
		final ImageSpan span = new CenteredImageSpan(drawable);
		final SpannableString spannable = new SpannableString(" ");
		spannable.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		mButton[pos].setText(spannable);
		mButton[pos].setVisibility(View.VISIBLE);
	}

	/**
	 * ロングクリックの有効/無効を設定
	 * @param enable 有効にするならtrue
	 */
	public void setLongClickEnable(final boolean enable) {
		if (V) Log.v(TAG, "setLongClickEnable()");
		mEnableLongClick = enable;
	}
}
