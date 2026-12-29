package io.rudycity.tvbrowser;

/** Shared touch gesture policy; presentation layers supply pixel thresholds. */
public final class BrowserGesturePolicy {
    public enum Mode { BACK, FORWARD, REVEAL, DISMISS }
    public static final float THRESHOLD_DP = 64f;
    private BrowserGesturePolicy() {}

    public static boolean matches(Mode mode, float dx, float dy, float threshold) {
        if (Float.isNaN(dx) || Float.isInfinite(dx) || Float.isNaN(dy)
                || Float.isInfinite(dy) || !(threshold > 0)) return false;
        float x = Math.abs(dx), y = Math.abs(dy);
        if (mode == Mode.DISMISS) return dy >= threshold && y >= x * 1.5f;
        if (x < threshold || x < y * 1.5f) return false;
        return mode == Mode.REVEAL || (mode == Mode.BACK ? dx > 0 : dx < 0);
    }

    /** Commit at most once; cancellation/second pointer invalidates the gesture. */
    public static final class Session {
        private final Mode mode;
        private final float threshold;
        private boolean active;
        public Session(Mode mode, float threshold) { this.mode = mode; this.threshold = threshold; }
        public void begin(boolean eligible) { active = eligible; }
        public void cancel() { active = false; }
        public boolean finish(float dx, float dy) {
            boolean result = active && matches(mode, dx, dy, threshold);
            active = false;
            return result;
        }
    }
}
