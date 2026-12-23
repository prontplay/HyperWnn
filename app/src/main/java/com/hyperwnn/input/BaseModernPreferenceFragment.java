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

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceViewHolder;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Shared base class for all modernized Material 3 settings screens.
 * Groups consecutive rows into rounded cards with thin inset internal dividers,
 * clear D-Pad focus outlines, and compact spacing tailored for 480x640 screens.
 */
public abstract class BaseModernPreferenceFragment extends PreferenceFragmentCompat {

	private static final int POS_NONE = 0;
	private static final int POS_SINGLE = 1;
	private static final int POS_TOP = 2;
	private static final int POS_MIDDLE = 3;
	private static final int POS_BOTTOM = 4;

	@Override
	public RecyclerView onCreateRecyclerView(
			@NonNull final LayoutInflater inflater,
			@NonNull final ViewGroup parent,
			@Nullable final Bundle savedInstanceState) {
		final RecyclerView rv = super.onCreateRecyclerView(inflater, parent, savedInstanceState);
		final Context ctx = requireContext();
		final float density = ctx.getResources().getDisplayMetrics().density;
		final int bottomPad = Math.round(24f * density);
		rv.setClipToPadding(false);
		rv.setClipChildren(false);
		rv.setPadding(0, Math.round(4f * density), 0, bottomPad);
		rv.setBackgroundColor(ContextCompat.getColor(ctx, R.color.m3_settings_bg));
		rv.addItemDecoration(new CardDividerDecoration(ctx));
		return rv;
	}

	@Override
	public void onViewCreated(@NonNull final View view, @Nullable final Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		setDivider(null);
		setDividerHeight(0);
	}

	@Override
	@NonNull
	protected RecyclerView.Adapter<?> onCreateAdapter(@NonNull final PreferenceScreen preferenceScreen) {
		return new ModernCardAdapter(preferenceScreen);
	}

	private static boolean isCardRow(@Nullable final Preference pref) {
		return pref != null
				&& !(pref instanceof PreferenceCategory)
				&& !(pref instanceof StatusCardPreference);
	}

	@SuppressLint("RestrictedApi")
	private static int computeCardPosition(@NonNull final PreferenceGroupAdapter adapter, final int position) {
		final Preference current = adapter.getItem(position);
		if (!isCardRow(current)) {
			return POS_NONE;
		}
		final boolean hasPrev = (position > 0) && isCardRow(adapter.getItem(position - 1));
		final boolean hasNext = (position + 1 < adapter.getItemCount()) && isCardRow(adapter.getItem(position + 1));
		if (!hasPrev && !hasNext) {
			return POS_SINGLE;
		}
		if (!hasPrev) {
			return POS_TOP;
		}
		if (!hasNext) {
			return POS_BOTTOM;
		}
		return POS_MIDDLE;
	}

	@SuppressLint("RestrictedApi")
	private static final class ModernCardAdapter extends PreferenceGroupAdapter {
		ModernCardAdapter(@NonNull final PreferenceScreen screen) {
			super(screen);
		}

		@Override
		public void onBindViewHolder(@NonNull final PreferenceViewHolder holder, final int position) {
			super.onBindViewHolder(holder, position);
			final Preference pref = getItem(position);
			if (pref instanceof StatusCardPreference || pref instanceof PreferenceCategory) {
				return;
			}
			final int posType = computeCardPosition(this, position);
			final int bgRes;
			switch (posType) {
				case POS_SINGLE:
					bgRes = R.drawable.bg_pref_card_single;
					break;
				case POS_TOP:
					bgRes = R.drawable.bg_pref_card_top;
					break;
				case POS_MIDDLE:
					bgRes = R.drawable.bg_pref_card_middle;
					break;
				case POS_BOTTOM:
					bgRes = R.drawable.bg_pref_card_bottom;
					break;
				default:
					bgRes = 0;
					break;
			}
			if (bgRes != 0) {
				holder.itemView.setBackgroundResource(bgRes);
			}
			// Dim disabled rows cleanly for visual feedback
			final boolean enabled = pref.isEnabled();
			holder.itemView.setAlpha(enabled ? 1.0f : 0.48f);

			// Add subtle trailing chevron on fragment/intent navigation rows without custom widgets
			final ViewGroup widgetFrame = (ViewGroup) holder.findViewById(android.R.id.widget_frame);
			if (widgetFrame != null) {
				final boolean isNavRow = !(pref instanceof androidx.preference.TwoStatePreference)
						&& !(pref instanceof androidx.preference.SeekBarPreference)
						&& !(pref instanceof androidx.preference.ListPreference)
						&& (pref.getFragment() != null || pref.getIntent() != null);
				final View existing = widgetFrame.findViewWithTag("m3_chevron");
				if (isNavRow) {
					if (existing == null && widgetFrame.getChildCount() == 0) {
						final ImageView chevron = new ImageView(holder.itemView.getContext());
						chevron.setTag("m3_chevron");
						chevron.setImageResource(R.drawable.ic_pref_chevron);
						chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
						widgetFrame.addView(chevron);
					}
					widgetFrame.setVisibility(View.VISIBLE);
				} else if (existing != null) {
					widgetFrame.removeView(existing);
					if (widgetFrame.getChildCount() == 0) {
						widgetFrame.setVisibility(View.GONE);
					}
				}
			}
		}
	}

	@SuppressLint("RestrictedApi")
	private static final class CardDividerDecoration extends RecyclerView.ItemDecoration {
		private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final int mDividerHeight;
		private final int mGapBetweenCards;
		private final int mGapInsideCard;
		private final int mInsetLeft;
		private final int mInsetRight;

		CardDividerDecoration(@NonNull final Context ctx) {
			final float d = ctx.getResources().getDisplayMetrics().density;
			mPaint.setColor(ContextCompat.getColor(ctx, R.color.m3_divider_inset));
			mDividerHeight = Math.max(1, Math.round(0.8f * d));
			mGapBetweenCards = Math.round(4f * d);
			mGapInsideCard = Math.round(1.5f * d);
			mInsetLeft = Math.round(28f * d);
			mInsetRight = Math.round(26f * d);
		}

		@Override
		public void getItemOffsets(
				@NonNull final Rect outRect,
				@NonNull final View view,
				@NonNull final RecyclerView parent,
				@NonNull final RecyclerView.State state) {
			final RecyclerView.Adapter<?> raw = parent.getAdapter();
			if (!(raw instanceof PreferenceGroupAdapter)) {
				return;
			}
			final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) raw;
			final int pos = parent.getChildAdapterPosition(view);
			if (pos < 0 || pos >= adapter.getItemCount()) {
				return;
			}
			final int posType = computeCardPosition(adapter, pos);
			if (posType == POS_TOP || posType == POS_MIDDLE) {
				outRect.bottom = mGapInsideCard;
			} else if (posType == POS_BOTTOM || posType == POS_SINGLE) {
				outRect.bottom = mGapBetweenCards;
			}
		}

		@Override
		public void onDrawOver(
				@NonNull final Canvas c,
				@NonNull final RecyclerView parent,
				@NonNull final RecyclerView.State state) {
			final RecyclerView.Adapter<?> raw = parent.getAdapter();
			if (!(raw instanceof PreferenceGroupAdapter)) {
				return;
			}
			final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) raw;
			final int childCount = parent.getChildCount();
			for (int i = 0; i < childCount; i++) {
				final View child = parent.getChildAt(i);
				final int pos = parent.getChildAdapterPosition(child);
				if (pos < 0 || pos >= adapter.getItemCount()) {
					continue;
				}
				final int posType = computeCardPosition(adapter, pos);
				if (posType == POS_TOP || posType == POS_MIDDLE) {
					final float top = child.getBottom() + (mGapInsideCard - mDividerHeight) / 2f;
					c.drawRect(
							child.getLeft() + mInsetLeft,
							top,
							child.getRight() - mInsetRight,
							top + mDividerHeight,
							mPaint);
				}
			}
		}
	}
}
