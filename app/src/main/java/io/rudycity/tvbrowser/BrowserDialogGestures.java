package io.rudycity.tvbrowser;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

/** Opt-in ordinary list/header touches, never permission or security dialogs. */
final class BrowserDialogGestures {
    private static final float REVEAL_MAX_DP = 104f;
    private static final float OVERDRAG_RESISTANCE = 0.22f;
    private static final float MAX_OVERDRAG_RATIO = 1.30f;

    private BrowserDialogGestures() {}

    static boolean matchesRightReveal(float dx, float dy, float threshold) {
        return dx > 0f && BrowserGesturePolicy.matches(BrowserGesturePolicy.Mode.REVEAL, dx, dy, threshold);
    }

    static float dragTranslation(float dx, float maxRevealPx) {
        if (Float.isNaN(dx) || Float.isInfinite(dx) || !(maxRevealPx > 0f) || dx <= 0f) return 0f;
        if (dx <= maxRevealPx) return dx;
        float damped = maxRevealPx + (dx - maxRevealPx) * OVERDRAG_RESISTANCE;
        return Math.min(damped, maxRevealPx * MAX_OVERDRAG_RATIO);
    }

    static TextView dismissHeader(Context context, String label, Runnable dismiss) {
        TextView header = new TextView(context);
        float density = context.getResources().getDisplayMetrics().density;
        header.setText(label);
        header.setTextColor(RudyDialogUi.TEXT);
        header.setTextSize(20);
        header.setPadding((int)(24 * density), (int)(18 * density),
                (int)(24 * density), (int)(18 * density));
        header.setOnTouchListener(new Listener(BrowserGesturePolicy.Mode.DISMISS, density, true, null, dismiss));
        return header;
    }

    static void revealOnSwipe(View view, Runnable reveal) {
        view.setOnTouchListener(new Listener(BrowserGesturePolicy.Mode.REVEAL,
                view.getResources().getDisplayMetrics().density, false, () -> view, reveal));
    }

    interface RowAction { void run(int index); }

    interface TargetViewProvider { View get(); }

    static void revealListSwipe(ListView list, RowAction reveal) {
        final int[] row = {-1};
        final View[] rowView = {null};
        Listener listener = new Listener(BrowserGesturePolicy.Mode.REVEAL,
                list.getResources().getDisplayMetrics().density, false,
                () -> rowView[0],
                () -> reveal.run(row[0]));
        list.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                row[0] = list.pointToPosition((int)e.getX(), (int)e.getY());
                int childIndex = row[0] - list.getFirstVisiblePosition();
                rowView[0] = (row[0] >= 0 && childIndex >= 0 && childIndex < list.getChildCount())
                        ? list.getChildAt(childIndex) : null;
            }
            return listener.onTouch(v, e);
        });
    }

    private static final class Listener implements View.OnTouchListener {
        private final BrowserGesturePolicy.Mode mode;
        private final BrowserGesturePolicy.Session session;
        private final float claimThreshold;
        private final float maxRevealPx;
        private final boolean header;
        private final TargetViewProvider targetProvider;
        private final Runnable action;
        private boolean tracking, claimed;
        private float sx, sy;
        private View activeTarget;

        Listener(BrowserGesturePolicy.Mode mode, float density, boolean header,
                 TargetViewProvider targetProvider, Runnable action) {
            this.mode = mode;
            this.header = header;
            this.targetProvider = targetProvider;
            this.action = action;
            session = new BrowserGesturePolicy.Session(mode, density * BrowserGesturePolicy.THRESHOLD_DP);
            claimThreshold = 14 * density;
            maxRevealPx = REVEAL_MAX_DP * density;
        }

        private boolean matchesDirection(float dx, float dy, float threshold) {
            return mode == BrowserGesturePolicy.Mode.REVEAL
                    ? matchesRightReveal(dx, dy, threshold)
                    : BrowserGesturePolicy.matches(mode, dx, dy, threshold);
        }

        private void resetTarget() {
            if (activeTarget != null) {
                activeTarget.animate().translationX(0f).setDuration(160L).start();
                activeTarget = null;
            }
        }

        @Override public boolean onTouch(View v, MotionEvent e) {
            int event = e.getActionMasked();
            if (event == MotionEvent.ACTION_DOWN) {
                tracking = e.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;
                claimed = false; sx = e.getRawX(); sy = e.getRawY();
                activeTarget = targetProvider != null ? targetProvider.get() : null;
                session.begin(tracking);
                return header && tracking;
            }
            if (!tracking) return claimed;
            float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
            if (event == MotionEvent.ACTION_POINTER_DOWN || event == MotionEvent.ACTION_CANCEL
                    || e.getPointerCount() != 1) {
                session.cancel(); tracking = false;
                v.setPressed(false);
                resetTarget();
                return header || claimed;
            }
            if (event == MotionEvent.ACTION_MOVE && !claimed) {
                if (matchesDirection(dx, dy, claimThreshold)) {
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
                    resetTarget();
                }
            }
            if (event == MotionEvent.ACTION_MOVE && claimed && mode == BrowserGesturePolicy.Mode.REVEAL
                    && activeTarget != null) {
                activeTarget.animate().cancel();
                activeTarget.setTranslationX(dragTranslation(dx, maxRevealPx));
            }
            if (event == MotionEvent.ACTION_UP) {
                tracking = false;
                boolean rightOk = mode != BrowserGesturePolicy.Mode.REVEAL || dx > 0f;
                boolean completed = claimed && rightOk && session.finish(dx, dy);
                resetTarget();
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
