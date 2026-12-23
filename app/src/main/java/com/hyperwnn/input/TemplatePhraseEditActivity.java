package com.hyperwnn.input;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import java.util.List;

/**
 * DayNight-styled management screen for editing, adding, deleting, and resetting
 * template phrases (定型文) used in the mini-bar menu.
 */
public class TemplatePhraseEditActivity extends AppCompatActivity {

	private SharedPreferences mPref;
	private LinearLayout mListContainer;

	@Override
	protected void onCreate(final Bundle savedInstanceState) {
		ThemeHelper.applyActivityThemeMode(this);
		super.onCreate(savedInstanceState);
		mPref = PreferenceManager.getDefaultSharedPreferences(this);
		setTitle("定型文の編集");
		if (getSupportActionBar() != null) {
			getSupportActionBar().setDisplayHomeAsUpEnabled(true);
		}

		final Resources res = getResources();
		final int bgColor = res.getColor(R.color.theme_window_bg);
		final int textColor = res.getColor(R.color.theme_text_primary);
		final int subColor = res.getColor(R.color.theme_text_secondary);

		final LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(bgColor);
		root.setPadding(dp(12), dp(12), dp(12), dp(12));

		final TextView desc = new TextView(this);
		desc.setText("タップで編集・削除できます。ミニキー「メニュー ＞ 呼出 ＞ 定型文」からすぐに呼び出せます。");
		desc.setTextColor(subColor);
		desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		desc.setPadding(dp(4), 0, dp(4), dp(10));
		root.addView(desc);

		final LinearLayout actionsRow = new LinearLayout(this);
		actionsRow.setOrientation(LinearLayout.HORIZONTAL);
		actionsRow.setPadding(0, 0, 0, dp(10));

		final Button addBtn = new Button(this);
		addBtn.setText("＋ 定型文を追加");
		addBtn.setAllCaps(false);
		final LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
				0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		addLp.rightMargin = dp(8);
		addBtn.setLayoutParams(addLp);
		addBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				showPhraseDialog(-1, "");
			}
		});
		actionsRow.addView(addBtn);

		final Button resetBtn = new Button(this);
		resetBtn.setText("初期値に戻す");
		resetBtn.setAllCaps(false);
		resetBtn.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		resetBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				new AlertDialog.Builder(TemplatePhraseEditActivity.this)
						.setTitle("初期値に戻す")
						.setMessage("定型文を初期プリセット10件に戻しますか？")
						.setPositiveButton("戻す", new DialogInterface.OnClickListener() {
							@Override
							public void onClick(final DialogInterface dialog, final int which) {
								TemplatePhraseStore.resetToDefaults(mPref);
								rebuildList();
								Toast.makeText(TemplatePhraseEditActivity.this, "定型文を初期値に戻しました", Toast.LENGTH_SHORT).show();
							}
						})
						.setNegativeButton("キャンセル", null)
						.show();
			}
		});
		actionsRow.addView(resetBtn);
		root.addView(actionsRow);

		final ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		mListContainer = new LinearLayout(this);
		mListContainer.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(mListContainer);
		root.addView(scroll);

		final Button doneBtn = new Button(this);
		doneBtn.setText("閉じる");
		doneBtn.setAllCaps(false);
		doneBtn.setTextColor(textColor);
		final LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		doneLp.topMargin = dp(8);
		doneBtn.setLayoutParams(doneLp);
		doneBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(final View v) {
				finish();
			}
		});
		root.addView(doneBtn);

		setContentView(root);
		rebuildList();
	}

	@Override
	public boolean onSupportNavigateUp() {
		finish();
		return true;
	}

	private void rebuildList() {
		mListContainer.removeAllViews();
		final List<String> phrases = TemplatePhraseStore.loadPhrases(mPref);
		final Resources res = getResources();
		final int cardBg = res.getColor(R.color.ime_key_bg);
		final int strokeColor = res.getColor(R.color.ime_key_stroke);
		final int textColor = res.getColor(R.color.theme_text_primary);
		final int subColor = res.getColor(R.color.theme_text_secondary);

		if (phrases.isEmpty()) {
			final TextView empty = new TextView(this);
			empty.setText("定型文が登録されていません。「＋ 定型文を追加」から登録してください。");
			empty.setTextColor(subColor);
			empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			empty.setGravity(Gravity.CENTER);
			empty.setPadding(dp(12), dp(24), dp(12), dp(24));
			mListContainer.addView(empty);
			return;
		}

		for (int i = 0; i < phrases.size(); i++) {
			final int index = i;
			final String phrase = phrases.get(i);
			final TextView row = new TextView(this);
			row.setText(phrase);
			row.setTextColor(textColor);
			row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			row.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
			row.setPadding(dp(14), dp(12), dp(14), dp(12));
			row.setFocusable(true);
			row.setClickable(true);

			final GradientDrawable bg = new GradientDrawable();
			bg.setShape(GradientDrawable.RECTANGLE);
			bg.setCornerRadius(dp(8));
			bg.setColor(cardBg);
			bg.setStroke(Math.max(1, dp(1)), strokeColor);
			row.setBackground(bg);

			final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.bottomMargin = dp(8);
			row.setLayoutParams(lp);
			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(final View v) {
					showPhraseDialog(index, phrase);
				}
			});
			mListContainer.addView(row);
		}
	}

	private void showPhraseDialog(final int index, final String currentText) {
		final EditText input = new EditText(this);
		input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
		input.setHint("定型文を入力");
		input.setText(currentText);
		input.setSelection(input.getText().length());

		final AlertDialog.Builder builder = new AlertDialog.Builder(this)
				.setTitle(index >= 0 ? "定型文を編集" : "定型文を追加")
				.setView(input)
				.setPositiveButton("保存", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(final DialogInterface dialog, final int which) {
						final String text = input.getText().toString().trim();
						if (text.isEmpty()) {
							Toast.makeText(TemplatePhraseEditActivity.this, "文字を入力してください", Toast.LENGTH_SHORT).show();
							return;
						}
						if (index >= 0) {
							TemplatePhraseStore.updatePhrase(mPref, index, text);
						} else {
							TemplatePhraseStore.addPhrase(mPref, text);
						}
						rebuildList();
					}
				})
				.setNegativeButton("キャンセル", null);

		if (index >= 0) {
			builder.setNeutralButton("削除", new DialogInterface.OnClickListener() {
				@Override
				public void onClick(final DialogInterface dialog, final int which) {
					TemplatePhraseStore.removePhrase(mPref, index);
					rebuildList();
				}
			});
		}
		builder.show();
	}

	private int dp(final float v) {
		return Math.round(v * getResources().getDisplayMetrics().density);
	}
}
