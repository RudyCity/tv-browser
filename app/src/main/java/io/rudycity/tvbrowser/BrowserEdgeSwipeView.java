package io.rudycity.tvbrowser;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/** Dedicated browser-owned touch rail, never over renderer content. */
final class BrowserEdgeSwipeView extends View {
    private final boolean left;
    private final Runnable navigate;
    private final BrowserGesturePolicy.Session gesture;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int handleWidth;
    private int systemGutter;
    private float startX, startY;
    private boolean tracking;

    BrowserEdgeSwipeView(Context context, boolean left, Runnable navigate) {
        super(context);
        this.left = left;
        this.navigate = navigate;
        handleWidth = dp(18);
        gesture = new BrowserGesturePolicy.Session(left ? BrowserGesturePolicy.Mode.BACK
                : BrowserGesturePolicy.Mode.FORWARD, dp(BrowserGesturePolicy.THRESHOLD_DP));
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false); // Existing toolbar/menu Back/Forward remain the accessible equivalent.
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(3));
        paint.setColor(RudyDialogUi.MUTED);
    }
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }
    void setSystemGutter(int pixels) {
        systemGutter = Math.max(0, pixels);
        ViewGroup.LayoutParams lp = getLayoutParams();
        if (lp != null && lp.width != systemGutter + handleWidth) {
            lp.width = systemGutter + handleWidth;
            setLayoutParams(lp);
        }
        invalidate();
    }
    int initialWidth() { return handleWidth; }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float x = left ? getWidth() - handleWidth * .5f : handleWidth * .5f;
        float mid = getHeight() * .5f;
        canvas.drawLine(x, mid - dp(18), x, mid + dp(18), paint);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            tracking = isEnabled() && e.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER
                    && (left ? e.getX() >= systemGutter : e.getX() < getWidth() - systemGutter);
            gesture.begin(tracking);
            startX = e.getRawX(); startY = e.getRawY();
            return tracking;
        }
        if (!tracking) return false;
        if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_CANCEL
                || e.getPointerCount() != 1) {
            gesture.cancel();
            tracking = false;
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = e.getRawX() - startX, dy = e.getRawY() - startY;
            if (Math.max(Math.abs(dx), Math.abs(dy)) >= dp(14)
                    && !BrowserGesturePolicy.matches(left ? BrowserGesturePolicy.Mode.BACK
                            : BrowserGesturePolicy.Mode.FORWARD, dx, dy, dp(14))) {
                gesture.cancel();
                tracking = false;
            }
        }
        if (action == MotionEvent.ACTION_UP) {
            tracking = false;
            if (gesture.finish(e.getRawX() - startX, e.getRawY() - startY)) navigate.run();
        }
        return true;
    }
}
