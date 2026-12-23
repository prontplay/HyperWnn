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
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

/**
 * Emphasized Material 3 status card preference at the top of the HyperWnn settings screen
 * reflecting whether the IME is disabled, enabled (not selected), or currently active.
 */
public class StatusCardPreference extends Preference {

	public static final int STATE_DISABLED = 0;
	public static final int STATE_ENABLED_UNSELECTED = 1;
	public static final int STATE_SELECTED = 2;

	private int mStatusState = STATE_DISABLED;
	private String mBadgeText = "";

	public StatusCardPreference(@NonNull final Context context, @Nullable final AttributeSet attrs, final int defStyleAttr, final int defStyleRes) {
		super(context, attrs, defStyleAttr, defStyleRes);
		init();
	}

	public StatusCardPreference(@NonNull final Context context, @Nullable final AttributeSet attrs, final int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		init();
	}

	public StatusCardPreference(@NonNull final Context context, @Nullable final AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	public StatusCardPreference(@NonNull final Context context) {
		super(context);
		init();
	}

	private void init() {
		setLayoutResource(R.layout.pref_status_card);
		setPersistent(false);
		setSelectable(true);
	}

	public void setStatusState(final int state, final String badgeText) {
		mStatusState = state;
		mBadgeText = (badgeText != null) ? badgeText : "";
		notifyChanged();
	}

	@Override
	public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
		super.onBindViewHolder(holder);
		final Context ctx = getContext();
		final View root = holder.itemView;
		final View iconContainer = holder.findViewById(R.id.status_icon_container);
		final ImageView icon = (ImageView) holder.findViewById(R.id.status_icon);
		final TextView title = (TextView) holder.findViewById(android.R.id.title);
		final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
		final TextView badge = (TextView) holder.findViewById(R.id.status_badge);

		final int bgRes;
		final int badgeBgRes;
		final int iconRes;
		final int fgColor;
		final int subColor;

		if (mStatusState == STATE_SELECTED) {
			bgRes = R.drawable.bg_status_card_selected;
			badgeBgRes = R.drawable.bg_status_icon_badge;
			iconRes = R.drawable.ic_pref_status_check;
			fgColor = ContextCompat.getColor(ctx, R.color.m3_status_selected_fg);
			subColor = ContextCompat.getColor(ctx, R.color.m3_status_selected_sub);
		} else if (mStatusState == STATE_ENABLED_UNSELECTED) {
			bgRes = R.drawable.bg_status_card_enabled;
			badgeBgRes = R.drawable.bg_status_icon_badge_enabled;
			iconRes = R.drawable.ic_pref_status_keyboard;
			fgColor = ContextCompat.getColor(ctx, R.color.m3_status_enabled_fg);
			subColor = ContextCompat.getColor(ctx, R.color.m3_status_enabled_sub);
		} else {
			bgRes = R.drawable.bg_status_card_disabled;
			badgeBgRes = R.drawable.bg_status_icon_badge_disabled;
			iconRes = R.drawable.ic_pref_status_warning;
			fgColor = ContextCompat.getColor(ctx, R.color.m3_status_disabled_fg);
			subColor = ContextCompat.getColor(ctx, R.color.m3_status_disabled_sub);
		}

		root.setBackgroundResource(bgRes);
		if (iconContainer != null) {
			iconContainer.setBackgroundResource(badgeBgRes);
		}
		if (icon != null) {
			icon.setImageResource(iconRes);
		}
		if (title != null) {
			title.setTextColor(fgColor);
		}
		if (summary != null) {
			summary.setTextColor(subColor);
		}
		if (badge != null) {
			badge.setBackgroundResource(badgeBgRes);
			badge.setTextColor(fgColor);
			badge.setText(mBadgeText);
			badge.setVisibility(mBadgeText.isEmpty() ? View.GONE : View.VISIBLE);
		}
	}
}
