package io.rudycity.tvbrowser;

import android.view.View;

/** A single owned rendering surface; standalone Chromium providers must not use system WebView. */
public interface BrowserEngine {
    interface Listener {
        void onPageStarted(String url);
        void onPageFinished(String url, String title);
        void onProgress(int progress);
        void onError(String message);
        void onFullscreenRequested(View view, Runnable closeAction);
        void onFullscreenEnded();
        void onDownloadRequested(String url, String userAgent, String contentDisposition, String mimeType);
        void onEngineCrashed(String message);
        default void onFullscreenChanged(boolean fullscreen) {}
        /** Called only when a new-window destination has been captured without loading it. */
        void onPopupRequested(String openerUrl, String destinationUrl);
    }

    /** Human-readable, unambiguous engine name. */
    String name();
    View view();
    String currentUrl();
    String title();
    String cookieHeader(String url);
    void loadUrl(String url);
    void loadHomeHtml(String html);
    void reload();
    boolean canGoBack();
    void goBack();
    boolean canGoForward();
    void goForward();
    void zoomIn();
    void zoomOut();
    void setDesktopMode(boolean enabled);
    void executeDpadCommand(String command);
    void clearBrowsingData();
    interface ClearCallback { void onResult(boolean completed); }
    default void clearBrowsingDataWithResult(ClearCallback callback) {
        clearBrowsingData();
        callback.onResult(false);
    }
    default void exitFullscreen() {}
    default boolean showSitePermissions() { return false; }
    interface FindCallback {
        void onMatches(int current, int total);
    }
    /** Searches the owned renderer without DOM JavaScript injection. */
    default boolean findInPage(String text, boolean backwards, FindCallback callback) {
        return false;
    }
    default void clearFindInPage() {}
    /** User-invoked scrolling; return false if this renderer cannot scroll. */
    default boolean scrollPage(boolean down) { return false; }
    /** Whitelisted native media controls; never run arbitrary website scripts. */
    default boolean executeMediaCommand(String command) { return false; }
    /** Null means the current renderer can start PDF export. */
    default String pdfUnavailableReason() { return "PDF unsupported by this engine"; }
    default boolean savePagePdf() { return false; }
    default boolean onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        return false;
    }
    default boolean onAndroidPermissionsResult(int requestCode, String[] permissions,
                                               int[] grantResults) { return false; }
    void onResume();
    void onPause();
    void destroy();
}
