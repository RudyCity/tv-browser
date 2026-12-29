package io.rudycity.tvbrowser;

import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.KeyboardShortcutGroup;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SearchEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import androidx.annotation.DoNotInline;
import androidx.annotation.RequiresApi;

import java.util.List;
import java.util.Objects;

/** Routes browser shortcuts before the focused view without replacing its normal dispatch. */
final class BrowserWindowCallback implements Window.Callback {
    interface KeyHandler {
        boolean handle(KeyEvent event);
    }

    private final Window.Callback original;
    private final KeyHandler keyHandler;

    BrowserWindowCallback(Window.Callback original, KeyHandler keyHandler) {
        this.original = Objects.requireNonNull(original);
        this.keyHandler = Objects.requireNonNull(keyHandler);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return keyHandler.handle(event) || original.dispatchKeyEvent(event);
    }

    @Override public boolean dispatchKeyShortcutEvent(KeyEvent event) {
        return original.dispatchKeyShortcutEvent(event);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        return original.dispatchTouchEvent(event);
    }

    @Override public boolean dispatchTrackballEvent(MotionEvent event) {
        return original.dispatchTrackballEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return original.dispatchGenericMotionEvent(event);
    }

    @Override public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event) {
        return original.dispatchPopulateAccessibilityEvent(event);
    }

    @Override public View onCreatePanelView(int featureId) {
        return original.onCreatePanelView(featureId);
    }

    @Override public boolean onCreatePanelMenu(int featureId, Menu menu) {
        return original.onCreatePanelMenu(featureId, menu);
    }

    @Override public boolean onPreparePanel(int featureId, View view, Menu menu) {
        return original.onPreparePanel(featureId, view, menu);
    }

    @Override public boolean onMenuOpened(int featureId, Menu menu) {
        return original.onMenuOpened(featureId, menu);
    }

    @Override public boolean onMenuItemSelected(int featureId, MenuItem item) {
        return original.onMenuItemSelected(featureId, item);
    }

    @Override public void onWindowAttributesChanged(WindowManager.LayoutParams attrs) {
        original.onWindowAttributesChanged(attrs);
    }

    @Override public void onContentChanged() {
        original.onContentChanged();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        original.onWindowFocusChanged(hasFocus);
    }

    @Override public void onAttachedToWindow() {
        original.onAttachedToWindow();
    }

    @Override public void onDetachedFromWindow() {
        original.onDetachedFromWindow();
    }

    @Override public void onPanelClosed(int featureId, Menu menu) {
        original.onPanelClosed(featureId, menu);
    }

    @Override public boolean onSearchRequested() {
        return original.onSearchRequested();
    }

    @RequiresApi(23)
    @Override public boolean onSearchRequested(SearchEvent event) {
        return Api23.search(original, event);
    }

    @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback callback) {
        return original.onWindowStartingActionMode(callback);
    }

    @RequiresApi(23)
    @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback callback, int type) {
        return Api23.startActionMode(original, callback, type);
    }

    @Override public void onActionModeStarted(ActionMode mode) {
        original.onActionModeStarted(mode);
    }

    @Override public void onActionModeFinished(ActionMode mode) {
        original.onActionModeFinished(mode);
    }

    @RequiresApi(24)
    @Override public void onProvideKeyboardShortcuts(List<KeyboardShortcutGroup> data,
                                                    Menu menu, int deviceId) {
        Api24.provideKeyboardShortcuts(original, data, menu, deviceId);
    }

    @RequiresApi(26)
    @Override public void onPointerCaptureChanged(boolean hasCapture) {
        Api26.pointerCaptureChanged(original, hasCapture);
    }

    // Keep framework calls introduced after API 19 in version-specific classes.
    @RequiresApi(23)
    private static final class Api23 {
        @DoNotInline
        static boolean search(Window.Callback callback, SearchEvent event) {
            return callback.onSearchRequested(event);
        }

        @DoNotInline
        static ActionMode startActionMode(Window.Callback callback,
                                         ActionMode.Callback action, int type) {
            return callback.onWindowStartingActionMode(action, type);
        }
    }

    @RequiresApi(24)
    private static final class Api24 {
        @DoNotInline
        static void provideKeyboardShortcuts(Window.Callback callback,
                                             List<KeyboardShortcutGroup> data,
                                             Menu menu, int deviceId) {
            callback.onProvideKeyboardShortcuts(data, menu, deviceId);
        }
    }

    @RequiresApi(26)
    private static final class Api26 {
        @DoNotInline
        static void pointerCaptureChanged(Window.Callback callback, boolean hasCapture) {
            callback.onPointerCaptureChanged(hasCapture);
        }
    }
}
