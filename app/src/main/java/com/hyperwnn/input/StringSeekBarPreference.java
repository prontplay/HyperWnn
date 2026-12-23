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
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SeekBarPreference;

/**
 * Material 3 SeekBarPreference displaying intuitive 1..10 levels while persisting
 * legacy-compatible string values "0".."9" in SharedPreferences.
 */
public class StringSeekBarPreference extends SeekBarPreference {

	public static final int MIN_DISPLAY_LEVEL = 1;
	public static final int MAX_DISPLAY_LEVEL = 10;

	public StringSeekBarPreference(@NonNull final Context context, @Nullable final AttributeSet attrs, final int defStyleAttr, final int defStyleRes) {
		super(context, attrs, defStyleAttr, defStyleRes);
		init();
	}

	public StringSeekBarPreference(@NonNull final Context context, @Nullable final AttributeSet attrs, final int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		init();
	}

	public StringSeekBarPreference(@NonNull final Context context, @Nullable final AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	public StringSeekBarPreference(@NonNull final Context context) {
		super(context);
		init();
	}

	private void init() {
		setMin(MIN_DISPLAY_LEVEL);
		setMax(MAX_DISPLAY_LEVEL);
		setSeekBarIncrement(1);
		setShowSeekBarValue(true);
		setUpdatesContinuously(true);
	}

	/**
	 * Converts stored string value ("0".."9") to display level (1..10).
	 */
	public static int storedToDisplay(@Nullable final String stored, final int fallbackDisplay) {
		final int safeFallback = clampDisplay(fallbackDisplay);
		if (stored == null || stored.trim().isEmpty()) {
			return safeFallback;
		}
		try {
			final int parsed = Integer.parseInt(stored.trim());
			return clampDisplay(parsed + 1);
		} catch (final NumberFormatException ignored) {
			return safeFallback;
		}
	}

	/**
	 * Converts display level (1..10) to legacy string value ("0".."9").
	 */
	public static String displayToStored(final int displayLevel) {
		return String.valueOf(clampDisplay(displayLevel) - 1);
	}

	public static int clampDisplay(final int displayLevel) {
		if (displayLevel < MIN_DISPLAY_LEVEL) {
			return MIN_DISPLAY_LEVEL;
		}
		if (displayLevel > MAX_DISPLAY_LEVEL) {
			return MAX_DISPLAY_LEVEL;
		}
		return displayLevel;
	}

	public static String formatLevelLabel(final int displayLevel) {
		final int level = clampDisplay(displayLevel);
		if (level == MIN_DISPLAY_LEVEL) {
			return level + " (最小)";
		}
		if (level == MAX_DISPLAY_LEVEL) {
			return level + " (最大)";
		}
		return String.valueOf(level);
	}

	@Override
	protected Object onGetDefaultValue(@NonNull final TypedArray a, final int index) {
		final String defStr = a.getString(index);
		if (defStr != null && !defStr.isEmpty()) {
			try {
				final int parsed = Integer.parseInt(defStr.trim());
				// If XML passes "0".."9" as defaultValue, map to 1..10 display level
				if (parsed >= 0 && parsed <= 9) {
					return parsed + 1;
				}
				return clampDisplay(parsed);
			} catch (final NumberFormatException ignored) {
				// Fallback below
			}
		}
		return 3;
	}

	@Override
	protected void onSetInitialValue(@Nullable final Object defaultValue) {
		final int fallback = (defaultValue instanceof Integer) ? (Integer) defaultValue : 3;
		setValue(getPersistedInt(fallback));
	}

	@Override
	protected int getPersistedInt(final int defaultReturnValue) {
		if (!shouldPersist()) {
			return clampDisplay(defaultReturnValue);
		}
		final SharedPreferences sp = getPreferenceManager() != null
				? getPreferenceManager().getSharedPreferences()
				: PreferenceManager.getDefaultSharedPreferences(getContext());
		if (sp == null) {
			return clampDisplay(defaultReturnValue);
		}
		try {
			final String stored = sp.getString(getKey(), null);
			if (stored != null) {
				return storedToDisplay(stored, defaultReturnValue);
			}
		} catch (final ClassCastException ignored) {
			try {
				return clampDisplay(sp.getInt(getKey(), defaultReturnValue - 1) + 1);
			} catch (final Exception ignored2) {
				// Fall back to default
			}
		}
		return clampDisplay(defaultReturnValue);
	}

	@Override
	protected boolean persistInt(final int value) {
		if (!shouldPersist()) {
			return false;
		}
		final int clamped = clampDisplay(value);
		final String stored = displayToStored(clamped);
		final SharedPreferences sp = getPreferenceManager() != null
				? getPreferenceManager().getSharedPreferences()
				: PreferenceManager.getDefaultSharedPreferences(getContext());
		if (sp == null) {
			return false;
		}
		final String key = getKey();
		final SharedPreferences.Editor editor = sp.edit();
		editor.putString(key, stored);
		editor.putString(key + "_portrait", stored);
		editor.putString(key + "_landscape", stored);
		editor.apply();
		return true;
	}

	@Override
	public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
		super.onBindViewHolder(holder);
		final TextView valueView = (TextView) holder.findViewById(R.id.seekbar_value);
		if (valueView != null) {
			valueView.setText(formatLevelLabel(getValue()));
		}
	}

	@Override
	public void setValue(final int seekBarValue) {
		super.setValue(clampDisplay(seekBarValue));
		notifyChanged();
	}
}
