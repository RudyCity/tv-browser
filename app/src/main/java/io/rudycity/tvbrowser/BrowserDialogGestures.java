package io.rudycity.tvbrowser;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.ListView;

/** Opt-in ordinary list/header touches, never permission or security dialogs. */
final class BrowserDialogGestures {
    private BrowserDialogGestures() {}

    static TextView dismissHeader(Context context, String label, Runnable dismiss) {
        TextView header = new TextView(context);
        float density = context.getResources().getDisplayMetrics().density;
        header.setText(label);
        header.setTextColor(RudyDialogUi.TEXT);
        header.setTextSize(20);
        header.setPadding((int)(24 * density), (int)(18 * density),
                (int)(24 * density), (int)(18 * density));
        header.setOnTouchListener(new Listener(BrowserGesturePolicy.Mode.DISMISS, density, true, dismiss));
        return header;
    }

    static void revealOnSwipe(View view, Runnable reveal) {
        view.setOnTouchListener(new Listener(BrowserGesturePolicy.Mode.REVEAL,
                view.getResources().getDisplayMetrics().density, false, reveal));
    }

    interface RowAction { void run(int index); }

    static void revealListSwipe(ListView list, RowAction reveal) {
        final int[] row = {-1};
        Listener listener = new Listener(BrowserGesturePolicy.Mode.REVEAL,
                list.getResources().getDisplayMetrics().density, false,
                () -> reveal.run(row[0]));
        list.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN)
                row[0] = list.pointToPosition((int)e.getX(), (int)e.getY());
            return listener.onTouch(v, e);
        });
    }

    private static final class Listener implements View.OnTouchListener {
        private final BrowserGesturePolicy.Mode mode;
        private final BrowserGesturePolicy.Session session;
        private final float claimThreshold;
        private final boolean header;
        private final Runnable action;
        private boolean tracking, claimed;
        private float sx, sy;

        Listener(BrowserGesturePolicy.Mode mode, float density, boolean header, Runnable action) {
            this.mode = mode; this.header = header; this.action = action;
            session = new BrowserGesturePolicy.Session(mode, density * BrowserGesturePolicy.THRESHOLD_DP);
            claimThreshold = 14 * density;
        }

        @Override public boolean onTouch(View v, MotionEvent e) {
            int event = e.getActionMasked();
            if (event == MotionEvent.ACTION_DOWN) {
                tracking = e.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;
                claimed = false; sx = e.getRawX(); sy = e.getRawY();
                session.begin(tracking);
                return header && tracking;
            }
            if (!tracking) return claimed;
            float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
            if (event == MotionEvent.ACTION_POINTER_DOWN || event == MotionEvent.ACTION_CANCEL
                    || e.getPointerCount() != 1) {
                session.cancel(); tracking = false;
                v.setPressed(false);
                return header || claimed;
            }
            if (event == MotionEvent.ACTION_MOVE && !claimed) {
                if (BrowserGesturePolicy.matches(mode, dx, dy, claimThreshold)) {
                    claimed = true;
                    v.setPressed(false);
                    // Cancel the original button/list press before consuming drag events.
                    MotionEvent cancel = MotionEvent.obtain(e);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    v.onTouchEvent(cancel);
                    cancel.recycle();
                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (Math.max(Math.abs(dx), Math.abs(dy)) >= claimThreshold) {
                    session.cancel(); tracking = false;
                }
            }
            if (event == MotionEvent.ACTION_UP) {
                tracking = false;
                boolean completed = claimed && session.finish(dx, dy);
                if (completed) {
                    v.setPressed(false);
                    action.run();
                    return true;
                }
            }
            return header || claimed;
        }
    }
}
