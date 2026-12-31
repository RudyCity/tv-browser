package io.rudycity.tvbrowser;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

/** Dedicated browser-owned touch rail, never over renderer content. */
final class BrowserEdgeSwipeView extends View {
    private final boolean left;
    private final Runnable navigate;
    private final BrowserGesturePolicy.Session gesture;
    private final Paint chevronPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chevronPath = new Path();
    private final int handleWidth;
    private final int thresholdPx;
    private final int touchSlopPx;
    private static final long IDLE_FADE_MS = 2500;
    private static final long FADE_MS = 450;
    private int systemGutter;
    private float startX, startY;
    private float progress;
    private float presence = 1f;
    private boolean tracking;
    private boolean pressed;
    private ValueAnimator releaseAnimator;
    private ValueAnimator presenceAnimator;
    private final Runnable fadeRunnable = () -> animatePresence(0f, FADE_MS);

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
        chevronPaint.setStyle(Paint.Style.STROKE);
        chevronPaint.setStrokeWidth(dp(2.5f));
        chevronPaint.setStrokeCap(Paint.Cap.ROUND);
        chevronPaint.setStrokeJoin(Paint.Join.ROUND);
        chevronPaint.setShadowLayer(dp(3), 0, dp(1), 0x80000000);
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
        float scale = .7f + .3f * presence + expand * .25f;
        float inset = dp(11) - (1f - presence) * dp(3) + expand * dp(2);
        float centerX = left ? getWidth() - inset : inset;
        float dir = left ? -1f : 1f;
        float cx = centerX + dir * progress * dp(2);
        float halfW = dp(5) * scale, halfH = dp(9) * scale;
        chevronPaint.setColor(lerpColor(RudyDialogUi.MUTED, RudyDialogUi.ACCENT, progress));
        chevronPaint.setAlpha(Math.round(255 * (.35f + .65f * presence)));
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
    private void scheduleFade() {
        removeCallbacks(fadeRunnable);
        postDelayed(fadeRunnable, IDLE_FADE_MS);
    }
    private void showFull() {
        removeCallbacks(fadeRunnable);
        animatePresence(1f, 160);
    }
    private void animatePresence(float target, long duration) {
        cancelPresence();
        if (presence == target) {
            invalidate();
            return;
        }
        presenceAnimator = ValueAnimator.ofFloat(presence, target);
        presenceAnimator.setDuration(duration);
        presenceAnimator.setInterpolator(new DecelerateInterpolator());
        presenceAnimator.addUpdateListener(animation -> {
            presence = (Float) animation.getAnimatedValue();
            invalidate();
        });
        presenceAnimator.start();
    }
    private void cancelPresence() {
        if (presenceAnimator != null) {
            presenceAnimator.cancel();
            presenceAnimator = null;
        }
    }
    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (changed != this) return;
        removeCallbacks(fadeRunnable);
        cancelPresence();
        presence = 1f;
        invalidate();
        if (visibility == View.VISIBLE) scheduleFade();
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == View.VISIBLE) scheduleFade();
    }
    private void release() {
        cancelRelease();
        scheduleFade();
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
        cancelPresence();
        removeCallbacks(fadeRunnable);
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
                showFull();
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
