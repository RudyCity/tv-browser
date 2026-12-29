package io.rudycity.tvbrowser;

import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** Save/restore the browser window around a renderer-requested fullscreen session. */
final class FullscreenWindowState {
    private final Window window;
    private final View root;
    private final View decor;
    private final int oldUi;
    private final boolean oldFullscreen;
    private final int oldLeft, oldTop, oldRight, oldBottom;
    private final int oldCutout;
    private final Api30State modern;

    FullscreenWindowState(Window window, View root) {
        this.window = window;
        this.root = root;
        decor = window.getDecorView();
        oldUi = decor.getSystemUiVisibility();
        oldFullscreen = (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_FULLSCREEN) != 0;
        oldLeft = root.getPaddingLeft();
        oldTop = root.getPaddingTop();
        oldRight = root.getPaddingRight();
        oldBottom = root.getPaddingBottom();
        oldCutout = Build.VERSION.SDK_INT >= 28 ? Api28.getCutout(window) : 0;
        modern = Build.VERSION.SDK_INT >= 30 ? new Api30State(window, oldUi, oldFullscreen) : null;
    }

    void apply() {
        if (Build.VERSION.SDK_INT >= 28) Api28.setCutout(window,
                Build.VERSION.SDK_INT >= 30 ? Api30State.alwaysCutout() : Api28.shortEdgesCutout());
        if (Build.VERSION.SDK_INT < 30 || modern == null || !modern.hide()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            decor.setSystemUiVisibility(oldUi
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
        root.setPadding(0, 0, 0, 0);
        requestInsets();
    }

    void restore() {
        if (Build.VERSION.SDK_INT >= 28) Api28.setCutout(window, oldCutout);
        if (oldFullscreen) window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        decor.setSystemUiVisibility(oldUi);
        if (Build.VERSION.SDK_INT >= 30 && modern != null) modern.restore();
        root.setPadding(oldLeft, oldTop, oldRight, oldBottom);
        requestInsets();
    }

    private void requestInsets() {
        if (Build.VERSION.SDK_INT >= 20) root.requestApplyInsets();
        else root.requestFitSystemWindows();
    }

    @androidx.annotation.RequiresApi(28)
    private static final class Api28 {
        static int shortEdgesCutout() { return WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES; }
        static int getCutout(Window w) { return w.getAttributes().layoutInDisplayCutoutMode; }
        static void setCutout(Window w, int mode) {
            WindowManager.LayoutParams lp = w.getAttributes();
            if (lp.layoutInDisplayCutoutMode != mode) {
                lp.layoutInDisplayCutoutMode = mode;
                w.setAttributes(lp);
            }
        }
    }

    @androidx.annotation.RequiresApi(30)
    private static final class Api30State {
        private final Window window;
        static int alwaysCutout() { return WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS; }
        private final int behavior;
        private final boolean statusVisible, navigationVisible;
        Api30State(Window window, int oldUi, boolean oldFullscreen) {
            this.window = window;
            WindowInsetsController c = window.getInsetsController();
            behavior = c == null ? WindowInsetsController.BEHAVIOR_SHOW_BARS_BY_SWIPE : c.getSystemBarsBehavior();
            WindowInsets original = window.getDecorView().getRootWindowInsets();
            statusVisible = original != null ? original.isVisible(WindowInsets.Type.statusBars())
                    : !oldFullscreen && (oldUi & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0;
            navigationVisible = original != null ? original.isVisible(WindowInsets.Type.navigationBars())
                    : (oldUi & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0;
        }
        boolean hide() {
            WindowInsetsController c = window.getInsetsController();
            if (c == null) return false;
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsets.Type.systemBars());
            return true;
        }
        void restore() {
            WindowInsetsController c = window.getInsetsController();
            if (c == null) return;
            c.setSystemBarsBehavior(behavior);
            if (statusVisible) c.show(WindowInsets.Type.statusBars());
            else c.hide(WindowInsets.Type.statusBars());
            if (navigationVisible) c.show(WindowInsets.Type.navigationBars());
            else c.hide(WindowInsets.Type.navigationBars());
        }
    }
}
