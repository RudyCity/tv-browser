package io.rudycity.tvbrowser;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

/** Dedicated browser-owned touch rail, never over renderer content. */
final class BrowserEdgeSwipeView extends View {
    private final boolean left;
    private final Runnable navigate;
    private final BrowserGesturePolicy.Session gesture;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chevronPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chevronPath = new Path();
    private final RectF pill = new RectF();
    private final int handleWidth;
    private final int thresholdPx;
    private final int touchSlopPx;
    private int systemGutter;
    private float startX, startY;
    private float progress;
    private boolean tracking;
    private boolean pressed;
    private ValueAnimator releaseAnimator;

    BrowserEdgeSwipeView(Context context, boolean left, Runnable navigate) {
        super(context);
        this.left = left;
        this.navigate = navigate;
        handleWidth = dp(28);
        thresholdPx = dp(BrowserGesturePolicy.THRESHOLD_DP);
        touchSlopPx = dp(14);
        gesture = new BrowserGesturePolicy.Session(left ? BrowserGesturePolicy.Mode.BACK
                : BrowserGesturePolicy.Mode.FORWARD, thresholdPx);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false); // Existing toolbar/menu Back/Forward remain the accessible equivalent.
        setLayerType(View.LAYER_TYPE_SOFTWARE, null); // Paint shadow needs a software layer.
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setShadowLayer(dp(6), 0, dp(2), 0x59000000);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        chevronPaint.setStyle(Paint.Style.STROKE);
        chevronPaint.setStrokeWidth(dp(2));
        chevronPaint.setStrokeCap(Paint.Cap.ROUND);
        chevronPaint.setStrokeJoin(Paint.Join.ROUND);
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
        float mid = getHeight() * .5f;
        float expand = Math.max(progress, pressed ? .3f : 0f);
        float pillW = dp(16) + expand * dp(6);
        float pillH = Math.min(dp(48) + expand * dp(16),
                Math.max(dp(32), getHeight() - dp(24)));
        float gap = dp(4) * (1f - progress);
        float top = mid - pillH * .5f;
        if (left) {
            pill.set(getWidth() - gap - pillW, top, getWidth() - gap, top + pillH);
        } else {
            pill.set(gap, top, gap + pillW, top + pillH);
        }
        float radius = pillW * .5f;
        fillPaint.setColor(withAlpha(
                lerpColor(RudyDialogUi.SURFACE_ELEVATED, RudyDialogUi.ACCENT, progress),
                .9f + .1f * progress));
        strokePaint.setColor(lerpColor(RudyDialogUi.BORDER_SUBTLE, RudyDialogUi.ACCENT, progress));
        chevronPaint.setColor(lerpColor(RudyDialogUi.MUTED, RudyDialogUi.ON_ACCENT, progress));
        canvas.drawRoundRect(pill, radius, radius, fillPaint);
        canvas.drawRoundRect(pill, radius, radius, strokePaint);
        float dir = left ? -1f : 1f;
        float shift = dir * progress * dp(2);
        float cx = pill.centerX() + shift, halfW = dp(4.5f), halfH = dp(8);
        chevronPath.reset();
        chevronPath.moveTo(cx - dir * halfW, mid - halfH);
        chevronPath.lineTo(cx + dir * halfW, mid);
        chevronPath.lineTo(cx - dir * halfW, mid + halfH);
        canvas.drawPath(chevronPath, chevronPaint);
    }
    private static int channel(int from, int to, float fraction) {
        return Math.round(from + (to - from) * fraction);
    }
    private static int lerpColor(int from, int to, float fraction) {
        return Color.argb(
                channel(Color.alpha(from), Color.alpha(to), fraction),
                channel(Color.red(from), Color.red(to), fraction),
                channel(Color.green(from), Color.green(to), fraction),
                channel(Color.blue(from), Color.blue(to), fraction));
    }
    private static int withAlpha(int color, float alpha) {
        return Color.argb(Math.round(255 * alpha), Color.red(color), Color.green(color),
                Color.blue(color));
    }
    private void release() {
        cancelRelease();
        if (progress <= 0f) {
            invalidate();
            return;
        }
        releaseAnimator = ValueAnimator.ofFloat(progress, 0f);
        releaseAnimator.setDuration(180);
        releaseAnimator.setInterpolator(new DecelerateInterpolator());
        releaseAnimator.addUpdateListener(animation -> {
            progress = (Float) animation.getAnimatedValue();
            invalidate();
        });
        releaseAnimator.start();
    }
    private void cancelRelease() {
        if (releaseAnimator != null) {
            releaseAnimator.cancel();
            releaseAnimator = null;
        }
    }
    @Override protected void onDetachedFromWindow() {
        cancelRelease();
        super.onDetachedFromWindow();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            tracking = isEnabled() && e.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER
                    && (left ? e.getX() >= systemGutter : e.getX() < getWidth() - systemGutter);
            gesture.begin(tracking);
            startX = e.getRawX(); startY = e.getRawY();
            pressed = tracking;
            if (tracking) {
                cancelRelease();
                progress = 0f;
                invalidate();
            }
            return tracking;
        }
        if (!tracking) return false;
        if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_CANCEL
                || e.getPointerCount() != 1) {
            gesture.cancel();
            tracking = false;
            pressed = false;
            release();
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = e.getRawX() - startX, dy = e.getRawY() - startY;
            if (Math.max(Math.abs(dx), Math.abs(dy)) >= touchSlopPx
                    && !BrowserGesturePolicy.matches(left ? BrowserGesturePolicy.Mode.BACK
                            : BrowserGesturePolicy.Mode.FORWARD, dx, dy, touchSlopPx)) {
                gesture.cancel();
                tracking = false;
                pressed = false;
                release();
                return true;
            }
            float inward = left ? dx : -dx;
            progress = Math.max(0f, Math.min(1f, inward / thresholdPx));
            invalidate();
        }
        if (action == MotionEvent.ACTION_UP) {
            tracking = false;
            pressed = false;
            if (gesture.finish(e.getRawX() - startX, e.getRawY() - startY)) navigate.run();
            release();
        }
        return true;
    }
}
