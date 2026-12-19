/*
 * Copyright (C) 2008,2009  OMRON SOFTWARE Co., Ltd.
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

package com.hyperwnn.input.EN;

import java.util.Comparator;

import com.hyperwnn.input.HyperWnn;
import com.hyperwnn.input.HyperWnnEN;
import com.hyperwnn.input.HyperWnnEvent;
import com.hyperwnn.input.R;
import com.hyperwnn.input.UserDictionaryToolsEdit;
import com.hyperwnn.input.UserDictionaryToolsList;
import com.hyperwnn.input.WnnWord;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;

/**
 * The user dictionary tool class for English IME.
 *
 * @author Copyright (C) 2009 OMRON SOFTWARE CO., LTD.  All Rights Reserved.
 */
public class UserDictionaryToolsListEN extends UserDictionaryToolsList {
	/**
	 * Constructor
	 */
	public UserDictionaryToolsListEN() {
		mPackageName  = HyperWnn.PACKAGE_NAME;
		mListViewName = mPackageName+".EN.UserDictionaryToolsListEN";
		mEditViewName = mPackageName+".EN.UserDictionaryToolsEditEN";
		mOuterUserDicBaseName = HyperWnn.outerUserDicENBaseName;
		mWritableDicBaseName = HyperWnn.writableDicENBaseName;
		mWritableDicFileName = HyperWnnEN.getInstance().writableDicENFileName;
	}

	/** @see com.hyperwnn.input.UserDictionaryToolsList#headerCreate */
	@Override protected void headerCreate() {
		LinearLayout header = (LinearLayout)findViewById(R.id.user_dictionary_tools_header);
		header.removeAllViews();
		getLayoutInflater().inflate(R.layout.user_dictionary_tools_list_header, header);
	}

	/** @see com.hyperwnn.input.UserDictionaryToolsList#createUserDictionaryToolsEdit */
	@Override protected UserDictionaryToolsEdit createUserDictionaryToolsEdit(final View view1, final View view2) {
		return new UserDictionaryToolsEditEN(view1, view2);
	}

	/** @see com.hyperwnn.input.UserDictionaryToolsList#sendEventToIME */
	@Override protected boolean sendEventToIME(final HyperWnnEvent ev) {
		try {
			return HyperWnnEN.getInstance().onEvent(ev);
		} catch (final Exception ex) {
			/* do nothing if an error occurs */
		}
		return false;
	}

	/** @see com.hyperwnn.input.UserDictionaryToolsList#getComparator */
	@Override protected Comparator<WnnWord> getComparator() {
		return new ListComparatorEN();
	}

	/** Comparator class for sorting the list of English user dictionary */
	protected class ListComparatorEN implements Comparator<WnnWord>{
		public int compare(final WnnWord word1, final WnnWord word2) {
			return word1.stroke.compareTo(word2.stroke);
		};
	}
}
