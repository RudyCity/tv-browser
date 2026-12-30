package io.rudycity.tvbrowser.gecko;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.Objects;
import java.util.List;
import java.util.Map;
import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebExtension;

/** Explicit user clicks on Gecko-owned actions; one popup for the active normal tab. */
final class GeckoExtensionActions implements WebExtension.ActionDelegate {
    private final Activity activity;
    private final GeckoRuntime runtime;
    private final GeckoSession owner;
    private final Map<String, WebExtension> registered = new HashMap<>();
    private final Map<String, WebExtension.Action> defaults = new HashMap<>();
    private final Map<String, WebExtension.Action> overrides = new HashMap<>();
    private boolean active;
    private String page;
    private String pendingId;
    private WebExtension.Action pendingAction;
    private long requestSerial;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Event, Integer> counts = new EnumMap<>(Event.class);
    private enum Event {
        ACTION_UPDATE_RUNTIME, ACTION_UPDATE_SESSION, PICK_RUNTIME, PICK_SESSION, PICK_SESSION_MERGED,
        PICKER_SHOWN, CLICK_REJECTED, CLICK_DISPATCH, CLICK_ERROR,
        CALLBACK_TIMEOUT, TOGGLE_CALLBACK, UNSOLICITED_OPEN, GUARD_PAGE,
        GUARD_REQUEST, GUARD_EXPIRED, GUARD_ORIGIN, POPUP_SESSION_RETURNED,
        POPUP_FIRST_PAINT, POPUP_NAVIGATION_DENIED, POPUP_CLOSED
    }
    /** Debug builds only: no IDs, URLs, content, permission lists, or payloads. */
    private void event(Event event) {
        if ((activity.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0) return;
        int count = counts.getOrDefault(event, 0) + 1;
        counts.put(event, count);
        Log.d("RudyExtensionAction", event.name() + " count=" + count);
    }
    private long pendingUntil;
    private AlertDialog popup;
    private AlertDialog actionPicker;
    private long pageGeneration;
    private GeckoSession popupSession;

    GeckoExtensionActions(Activity activity, GeckoRuntime runtime, GeckoSession owner) {
        this.activity = activity;
        this.runtime = runtime;
        this.owner = owner;
    }

    void activate() { active = true; }
    void deactivate() {
        active = false;
        dismissPopup();
        for (WebExtension ext : registered.values()) {
            ext.setActionDelegate(null);
            if (owner.getWebExtensionController().getActionDelegate(ext) == this)
                owner.getWebExtensionController().setActionDelegate(ext, null);
        }
        registered.clear(); defaults.clear(); overrides.clear();
    }

    void pageChanged(String url) {
        page = url;
        pageGeneration++;
        overrides.clear();
        dismissPopup();
    }

    private static boolean sameInstalled(WebExtension previous, WebExtension next) {
        return previous != null && next != null && previous.metaData != null && next.metaData != null
                && next.metaData.enabled && previous.id.equals(next.id)
                && Objects.equals(previous.metaData.version, next.metaData.version)
                && Objects.equals(previous.metaData.baseUrl, next.metaData.baseUrl);
    }

    void refresh(List<WebExtension> installed) {
        if (!active) return;
        Map<String, WebExtension> next = new HashMap<>();
        for (WebExtension ext : installed) {
            if (ext.metaData != null && ext.metaData.enabled) next.put(ext.id, ext);
        }
        for (WebExtension ext : new ArrayList<>(registered.values())) {
            if (!sameInstalled(ext, next.get(ext.id))) {
                ext.setActionDelegate(null);
                owner.getWebExtensionController().setActionDelegate(ext, null);
                defaults.remove(ext.id + ":browser"); defaults.remove(ext.id + ":page");
                overrides.remove(ext.id + ":browser"); overrides.remove(ext.id + ":page");
                if (ext.id.equals(pendingId) || popupSession != null) dismissPopup();
            }
        }
        registered.clear(); registered.putAll(next);
        for (WebExtension ext : registered.values()) {
            ext.setActionDelegate(this);
            owner.getWebExtensionController().setActionDelegate(ext, this);
        }
    }

    private void remember(WebExtension ext, GeckoSession session, WebExtension.Action action, String type) {
        if (!active || !sameInstalled(ext, registered.get(ext.id)) || (session != null && session != owner)) return;
        event(session == null ? Event.ACTION_UPDATE_RUNTIME : Event.ACTION_UPDATE_SESSION);
        (session == null ? defaults : overrides).put(ext.id + type, action);
    }
    @Override public void onBrowserAction(WebExtension ext, GeckoSession session, WebExtension.Action action) {
        remember(ext, session, action, ":browser");
    }
    @Override public void onPageAction(WebExtension ext, GeckoSession session, WebExtension.Action action) {
        remember(ext, session, action, ":page");
    }

    private WebExtension.Action current(String id, String type) {
        WebExtension.Action base = defaults.get(id + type);
        WebExtension.Action local = overrides.get(id + type);
        WebExtension.Action action = local == null ? base : (base == null ? local : local.withDefault(base));
        return action != null && Boolean.TRUE.equals(action.enabled) ? action : null;
    }

    private boolean pageReady() {
        try {
            URI uri = URI.create(page == null ? "" : page);
            return active && !activity.isFinishing() && !activity.isDestroyed()
                    && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        } catch (IllegalArgumentException invalid) { return false; }
    }

    boolean showActions() {
        if (!pageReady()) return false;
        List<String> labels = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        List<String> types = new ArrayList<>();
        for (WebExtension ext : registered.values()) for (String type : new String[]{":browser", ":page"}) {
            WebExtension.Action action = current(ext.id, type);
            if (action == null) continue;
            labels.add((ext.metaData.name == null ? ext.id : ext.metaData.name)
                    + (":page".equals(type) ? " (page action)" : ""));
            ids.add(ext.id); types.add(type);
        }
        if (labels.isEmpty()) return false;
        final long requestedGeneration = pageGeneration;
        final Map<String, WebExtension> requested = new HashMap<>(registered);
        AlertDialog picker = new AlertDialog.Builder(activity).setTitle("Run Firefox extension")
                .setItems(labels.toArray(new String[0]), (dialog, index) -> {
                    if (!pageReady() || requestedGeneration != pageGeneration
                            || !sameInstalled(requested.get(ids.get(index)), registered.get(ids.get(index)))) {
                        event(Event.CLICK_REJECTED); return;
                    }
                    WebExtension.Action action = current(ids.get(index), types.get(index));
                    if (action == null) { event(Event.CLICK_REJECTED); return; }
                    dismissPopup();
                    pendingId = ids.get(index);
                    pendingUntil = SystemClock.elapsedRealtime() + 5000;
                    pendingAction = action;
                    long serial = ++requestSerial;
                    String key = ids.get(index) + types.get(index);
                    event(overrides.containsKey(key) ? (defaults.containsKey(key)
                            ? Event.PICK_SESSION_MERGED : Event.PICK_SESSION) : Event.PICK_RUNTIME);
                    event(Event.CLICK_DISPATCH);
                    handler.postDelayed(() -> {
                        if (serial == requestSerial && pendingId != null) {
                            event(Event.CALLBACK_TIMEOUT);
                            pendingId = null; pendingAction = null;
                        }
                    }, 5000);
                    try { action.click(); } // Gecko owns activeTab grant and popup URI.
                    catch (RuntimeException failure) {
                        pendingId = null; pendingAction = null;
                        event(Event.CLICK_ERROR);
                    }
                }).setNegativeButton("Close", null).create();
        actionPicker = picker;
        picker.setOnDismissListener(ignored -> { if (actionPicker == picker) actionPicker = null; });
        picker.show();
        event(Event.PICKER_SHOWN);
        return true;
    }

    @Override public GeckoResult<GeckoSession> onOpenPopup(WebExtension ext, WebExtension.Action action) {
        event(Event.UNSOLICITED_OPEN);
        return GeckoResult.fromValue(null); // no unattended popup opening
    }

    @Override public GeckoResult<GeckoSession> onTogglePopup(WebExtension ext, WebExtension.Action action) {
        event(Event.TOGGLE_CALLBACK);
        if (!pageReady()) { event(Event.GUARD_PAGE); return GeckoResult.fromValue(null); }
        if (!ext.id.equals(pendingId) || action != pendingAction
                || !sameInstalled(ext, registered.get(ext.id)) || popup != null) {
            event(Event.GUARD_REQUEST); return GeckoResult.fromValue(null);
        }
        if (SystemClock.elapsedRealtime() > pendingUntil) {
            event(Event.GUARD_EXPIRED); return GeckoResult.fromValue(null);
        }
        pendingId = null; pendingAction = null;
        final String base = ext.metaData.baseUrl;
        if (!io.rudycity.tvbrowser.ExtensionPopupPolicy.sameExtensionOrigin(base, base)) {
            event(Event.GUARD_ORIGIN); return GeckoResult.fromValue(null);
        }
        GeckoSession child = new GeckoSession(new GeckoSessionSettings.Builder()
                .usePrivateMode(false).useTrackingProtection(true).build());
        GeckoView childView = new GeckoView(activity);
        child.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession from, LoadRequest request) {
                boolean allowed = request.target != TARGET_WINDOW_NEW
                        && (io.rudycity.tvbrowser.ExtensionPopupPolicy.sameExtensionOrigin(base, request.uri)
                            || "about:blank".equals(request.uri));
                if (!allowed) event(Event.POPUP_NAVIGATION_DENIED);
                return GeckoResult.fromValue(allowed ? AllowOrDeny.ALLOW : AllowOrDeny.DENY);
            }
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession from, String uri) {
                return GeckoResult.fromValue(null);
            }
        });
        child.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onFirstContentfulPaint(GeckoSession from) { event(Event.POPUP_FIRST_PAINT); }
            @Override public void onCloseRequest(GeckoSession from) { dismissPopup(); }
            @Override public void onCrash(GeckoSession from) { dismissPopup(); }
        });
        child.open(runtime);
        childView.setSession(child);
        FrameLayout panel = new FrameLayout(activity);
        int height = Math.round(440 * activity.getResources().getDisplayMetrics().density);
        panel.addView(childView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(ext.metaData.name == null ? ext.id : ext.metaData.name)
                .setView(panel).setPositiveButton("Close", null).create();
        popup = dialog; popupSession = child;
        dialog.setOnDismissListener(ignored -> {
            if (popup == dialog) { popup = null; popupSession = null; }
            childView.releaseSession();
            child.close();
            event(Event.POPUP_CLOSED);
        });
        dialog.show();
        event(Event.POPUP_SESSION_RETURNED);
        return GeckoResult.fromValue(child); // Gecko sets extension-popup flag and loads the actual popup.
    }

    void dismissPopup() {
        pendingId = null; pendingAction = null; pendingUntil = 0;
        requestSerial++;
        if (actionPicker != null) actionPicker.dismiss();
        if (popup != null) popup.dismiss();
    }
}
