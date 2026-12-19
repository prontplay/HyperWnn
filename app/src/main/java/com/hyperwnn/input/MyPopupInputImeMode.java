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
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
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
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;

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
	private ImageButton mCloseButton = null;
	private int mClickResult = -1;
	private boolean mEnableLongClick = true;
	private boolean mOutsideTouchable = false;
	private OnMyPopupInputListener mOnMyPopupInputListener = null;
	private int mSelectedX = 0;
	private int mSelectedY = 0;
	private int mKeyTextColor;
	private int mKeyIconColor;
	private int mSelectedTextColor;

	private int dpToPx(final float dp) {
		return Math.round(dp * me.getResources().getDisplayMetrics().density);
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
		final int closeW = dpToPx(36);
		final int closeMargin = dpToPx(4);
		final int popupPad = dpToPx(12);
		final int outerMargin = dpToPx(12);
		final int maxBtnW = Math.max(dpToPx(36), (screenW - outerMargin - popupPad - closeW - closeMargin) / Math.max(1, w));
		mButtonWidth = (btnw > 0) ? Math.min(btnw, maxBtnW) : maxBtnW;
		mButtonHeight = Math.min(dpToPx(46), Math.max(btnh, dpToPx(42)));
		mButtonNumX = w;
		mButtonNumY = h;
		mButton = new Button[w*h];
		mButtonIcon = new Drawable[w*h];
		mButtonLayoutH = new LinearLayout[h];

		mKeyTextColor = res.getColor(R.color.ime_key_text);
		mKeyIconColor = res.getColor(R.color.ime_key_icon);
		mSelectedTextColor = res.getColor(R.color.ime_mode_active);

		mButtonLayout = new LinearLayout(me);
		mButtonLayout.setOrientation(LinearLayout.VERTICAL);
		mButtonLayout.setLayoutParams(new LinearLayout.LayoutParams(WC, WC));

		final int textsize = Math.min(16, Math.max(13, HyperWnnJAJP.getInstance().candidatesViewTextSize()));
		final int padH = dpToPx(2);
		final int padV = dpToPx(2);

		for (int y=0; y<h; y++) {
			mButtonLayoutH[y] = new LinearLayout(me);
			mButtonLayoutH[y].setOrientation(LinearLayout.HORIZONTAL);
			mButtonLayoutH[y].setLayoutParams(new LinearLayout.LayoutParams(WC, WC));
			mButtonLayoutH[y].setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL|Gravity.CLIP_VERTICAL);
			mButtonLayout.addView(mButtonLayoutH[y]);

			for (int x=0; x<w; x++) {
				int i = y*w+x;
				mButton[i] = new AppCompatButton(me);
				final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(mButtonWidth, mButtonHeight);
				mButton[i].setLayoutParams(lp);
				mButton[i].setMinWidth(0);
				mButton[i].setMinimumWidth(0);
				mButton[i].setMinHeight(0);
				mButton[i].setMinimumHeight(0);
				mButton[i].setAllCaps(false);
				mButton[i].setIncludeFontPadding(false);
				mButton[i].setBackgroundResource(R.drawable.bg_popup_key);
				mButton[i].setTextColor(mKeyTextColor);
				mButton[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textsize);
				mButton[i].setOnClickListener(mMyButtonClickListener);
				mButton[i].setOnLongClickListener(mMyButtonLongClickListener);
				mButton[i].setVisibility(View.GONE);
				mButton[i].setGravity(Gravity.CENTER|Gravity.CLIP_VERTICAL);
				mButton[i].setSingleLine(true);
				mButton[i].setEllipsize(null);
				mButton[i].setPadding(padH, padV, padH, padV);
				mButton[i].setFocusable(false);
				mButtonLayoutH[y].addView(mButton[i]);
			}
		}

		mLayout = new LinearLayout(me);
		mLayout.setOrientation(LinearLayout.HORIZONTAL);
		mLayout.setLayoutParams(new LinearLayout.LayoutParams(WC, WC));
		mLayout.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL|Gravity.CLIP_VERTICAL);
		mLayout.setBackgroundResource(R.drawable.bg_keyboard_popup);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			mLayout.setElevation(dpToPx(6));
		}
		mLayout.addView(mButtonLayout);

		mCloseButton = new ImageButton(me);
		final LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(closeW, closeW);
		closeLp.leftMargin = closeMargin;
		mCloseButton.setLayoutParams(closeLp);
		mCloseButton.setBackgroundResource(R.drawable.bg_popup_key);
		mCloseButton.setImageResource(R.drawable.ic_popup_close);
		mCloseButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
		final int closePad = dpToPx(8);
		mCloseButton.setPadding(closePad, closePad, closePad, closePad);
		mCloseButton.setOnClickListener(mCancelButtonClickListener);
		mCloseButton.setFocusable(false);
		mLayout.addView(mCloseButton);

		mPopupWindow = new PopupWindow(me);
		mPopupWindow.setWindowLayoutMode(WC, WC);
		mPopupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
		mPopupWindow.setContentView(mLayout);
	}

	/**
	 * Set the currently highlighted item for hardware D-pad navigation.
	 * {@code x == mButtonNumX} represents the close (×) button.
	 */
	public void setSelectedPosition(final int x, final int y) {
		mSelectedX = Math.max(0, Math.min(mButtonNumX, x));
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
				final boolean selected = (mSelectedX == x && mSelectedY == y);
				btn.setSelected(selected);
				btn.setTextColor(selected ? mSelectedTextColor : mKeyTextColor);
				if (mButtonIcon != null && mButtonIcon[pos] != null) {
					mButtonIcon[pos].setColorFilter(selected ? mSelectedTextColor : mKeyIconColor, PorterDuff.Mode.SRC_IN);
					btn.invalidate();
				}
			}
		}
		if (mCloseButton != null) {
			mCloseButton.setSelected(mSelectedX == mButtonNumX);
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
		final int totalCols = mButtonNumX + 1; // 0..mButtonNumX-1 = grid buttons, mButtonNumX = close button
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
				if (mSelectedX < mButtonNumX && mButtonNumY > 1) {
					mSelectedY = (mSelectedY - 1 + mButtonNumY) % mButtonNumY;
					updateSelectionVisuals();
				}
				return true;
			case KeyEvent.KEYCODE_DPAD_DOWN:
				if (mSelectedX < mButtonNumX && mButtonNumY > 1) {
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
		if (mSelectedX >= mButtonNumX) {
			cancel();
			return;
		}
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
	 * Cancelボタンクリック時の応答
	 */
	private final OnClickListener mCancelButtonClickListener = new OnClickListener() {
		@Override
		public void onClick(final View v) {
			cancel();
		}
	};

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
