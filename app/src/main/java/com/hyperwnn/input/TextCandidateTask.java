package com.hyperwnn.input;

import android.os.AsyncTask;
import android.util.Log;

public class TextCandidateTask extends AsyncTask<Integer, Integer, Integer> {
	private static final String TAG = "TextCandidateTask";

	private static String M() {
		StackTraceElement[] es = new Exception().getStackTrace();
		int count = 1; while (es[count].getMethodName().contains("$")) count++;
		return es[count].getFileName()+"("+es[count].getLineNumber()+"): "+es[count].getMethodName()+"()";
	}

	private static final boolean T = false; // true;

	private static final int kFIRST_WAIT  = 500;
	private static final int kSECOND_WAIT = 50;
	private static final int kUPDATE_WAIT = 50;

	private TextCandidatesViewManager mManager = null;
	private volatile boolean mIsCancel = false;
	private volatile boolean mIsUpdate = false;
	private int     mMaxLine  = 0;
	private final boolean[] mIsEnd;
	/*
	 * 
	 */
	public TextCandidateTask(final TextCandidatesViewManager inmanager) {
		if (T) Log.v(TAG, M()+"@in: inmanager="+inmanager);

		mManager   = inmanager;
		mIsCancel  = false;
		mIsUpdate  = false;
		mMaxLine   = Math.max(1, Math.min(mManager.getMaxLine(), TextCandidatesViewManager.LINE_NUM_MAX));
		mIsEnd = new boolean[mMaxLine];

		if (T) Log.v(TAG, M()+"@out");
	}

	public void requestCancel() {
		mIsCancel = true;
	}

	/*
	 * 
	 */
	@Override
	protected Integer doInBackground(final Integer... params) {
		if (T) Log.v(TAG, M()+"@in: params="+params);

		if (mManager == null || null == mManager.mConverter) {
			return 0;
		}
		int retcode = 0;
		/* Get candidates */
		final int maxline = Math.min(mMaxLine, mIsEnd.length);
		int iI = 0;
		int endcount;
		for (iI = 0; iI < maxline; ++iI) {
			mIsEnd[iI] = false;
		}

		retcode = waitTask(kFIRST_WAIT);
		if (1 == retcode) {
			return 1;
		}

		while (true) {
			if (mIsCancel || isCancelled()) {
				return 1;
			}
			if (true == mIsUpdate) {
				retcode = waitTask(kSECOND_WAIT);
				if (1 == retcode) {
					return 1;
				}
			}
			// check endcount
			endcount = 0;
			for (iI = 0; iI < maxline; ++iI) {
				if (true == mIsEnd[iI]) {
					endcount++;
				}
			}
			if (endcount >= maxline) {
				//endTask();
				if (T) Log.v(TAG, M()+"@out: 0");
				return 0;
			}
			if (mIsCancel || isCancelled()) {
				if (T) Log.v(TAG, M()+"@out: 1");
				return 1;
			}
			mIsUpdate = true;

			publishProgress(0);
		} // while

	}
	/*
	 * 
	 */
	private int waitTask(final int waittime) {
		if (T) Log.v(TAG, M()+"@in: waittime="+waittime);

		int count = 0;
		while(count < waittime) {
			if (mIsCancel || isCancelled()) {
				if (T) Log.v(TAG, M()+"@out: 1");
				return 1;
			}

			try {
				Thread.sleep(kUPDATE_WAIT);
			} catch (final Exception e) {
				return 1;
			}

			count += kUPDATE_WAIT;
		}

		if (T) Log.v(TAG, M()+"@out: 0");
		return 0;
	}
	/*
	 * 
	 */
	@Override
	protected void onPostExecute(final Integer result) {
		if (T) Log.v(TAG, M()+"@in: result="+result);

		if (!mIsCancel && (null != result) && (0 == result) && mManager != null) {
			mManager.display1stLastSetup();
		}

		if (T) Log.v(TAG, M()+"@out");
	}
	/*
	 * 
	 */
	@Override
	protected void onCancelled() {
		if (T) Log.v(TAG, M()+"@in");

		mIsCancel = true;
		if (mManager != null) {
			mManager.cancelTask();
		}

		if (T) Log.v(TAG, M()+"@out");
	}
	/*
	 * 
	 */
	@Override
	protected void onProgressUpdate(final Integer...params) {
		if (T) Log.v(TAG, M()+"@in: params="+params);

		if (mIsCancel || isCancelled() || mManager == null) {
			mIsUpdate = false;
			if (T) Log.v(TAG, M()+"@out");
			return;
		}
		boolean inv = false;
		final int maxline = Math.min(mMaxLine, mIsEnd.length);
		int totalwidth = 0;
		for (int j=0; j<TextCandidatesViewManager.FULL_VIEW_DIV; j++) {
			int w = 0;
			for (int i = 0; i < maxline; ++i) {
				final int getwidth = mManager.calc1stCandidates(i, mManager.mCandidateViewWidth);
				if (getwidth >= w) {
					w = getwidth;
				}
			}
			for (int i = 0; i < maxline; ++i) {
				if (w == 0) {
					mIsEnd[i] = true;	// end draw line
				}
				else{
					mIsEnd[i] = mManager.display1stCandidates(i, w);
					inv = true;
				}
			}
			totalwidth += w;
			if (totalwidth >= mManager.mCandidateViewWidth || w == 0) break;
		}
		if (inv) {
			mManager.invalidate1stView();
		}
		mIsUpdate = false;
		if (T) Log.v(TAG, M()+"@out");
	}
}
