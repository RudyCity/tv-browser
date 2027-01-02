package io.rudycity.tvbrowser;

import android.app.Activity;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.view.WindowInsets;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Responsive Android phone, tablet, and TV shell with explicit engine fallback. */
public final class MainActivity extends ComponentActivity {
    private final EngineDelivery engineDelivery = new EngineDelivery();

    private static final String BOOKMARKS = "bookmarks";
    private static final String HISTORY = "history";
    private static final String DESKTOP = "desktop_mode";
    private static final String DARK_THEME = "dark_mode";
    private static final String APP_THEME_MODE = "app_theme_mode"; // "system", "dark", "light"
    private static final String ENGINE = "render_engine";
    private static final String RESTORE_TABS = "restorable_tab_urls";
    private static final String RESTORE_SELECTED = "restorable_tab_selected";
    // Restrained browser chrome: pages keep their own styling and full viewport.
    private static final int TOOLBAR_BG = RudyDialogUi.TOOLBAR;
    private static final int OMNIBOX_BG = RudyDialogUi.OMNIBOX;
    private static final int HIGHLIGHT = RudyDialogUi.HIGHLIGHT;

    private FrameLayout root;
    private LinearLayout browserLayout;
    private LinearLayout primaryRow;
    private LinearLayout secondaryRow;
    private Button backButton;
    private Button forwardButton;
    private Button homeButton;
    private Button reloadButton;
    private Button goButton;
    private Button extensionsButton;
    private Button pointerButton;
    private Button tabsButton;
    private Button menuButton;
    private boolean tvDevice;
    private BrowserEngine engine;
    // Each real tab owns its own GeckoSession or WebView engine. Background tabs are
    // paused/hidden, never replaced by a synthetic tab counter.
    private static final class BrowserTab {
        BrowserEngine browser;
        String reason;
        String title;
        String url;
        boolean home = true;
        boolean loading;
        boolean crashed;
        int progress;
        long navigationSequence;
        boolean privateMode;
    }
    private final List<BrowserTab> tabs = new ArrayList<>();
    private BrowserTab activeTab;
    /** Tab used before the current one; closing the active tab returns there. */
    private BrowserTab previousActiveTab;
    private FrameLayout engineSlot;
    private BrowserEdgeSwipeView backEdge;
    private BrowserEdgeSwipeView forwardEdge;
    private String engineReason;
    private EditText address;
    private TextView status;
    private ProgressBar loadingProgress;
    private BrowserChrome composeChrome;
    private BrowserHome composeHome;
    /** Explicitly requested local landing; stale WebView callbacks must not reopen it. */
    private boolean homeRequested;
    private boolean pageLoading;
    private int pageProgress;
    private Button bookmarkButton;
    private SharedPreferences prefs;
    private BrowserProfileManager profiles;
    private final FullscreenSession<View> customFullscreen = new FullscreenSession<>();
    private FullscreenWindowState fullscreenWindow;
    private boolean activityPaused;
    private McpSettingsStore mcpSettings;
    private final LocalMcpPanel localMcp = new LocalMcpPanel();
    private int recoveryAttempts;
    private AlertDialog popupDialog;
    private AlertDialog downloadDialog;
    private TvCursorOverlay cursorOverlay;
    private boolean cursorMode;
    private View toolbarStack;
    private boolean geckoFullscreen;
    private boolean restoringSession = true;
    private boolean clearingBrowserData;


    @Override protected void attachBaseContext(android.content.Context context) {
        super.attachBaseContext(context);
        EngineDelivery.attach(this);
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setCallback(new BrowserWindowCallback(getWindow().getCallback(),
                this::handleBrowserKey));
        tvDevice = detectTvDevice();
        updateSystemBars();
        profiles = new BrowserProfileManager(this);
        prefs = profiles.preferences(profiles.active().id);
        mcpSettings = new McpSettingsStore(this);
        localMcp.attachSettings(mcpSettings);
        setUpUi();
        setUpBrowser();
        String launch = getIntent() == null ? null : getIntent().getDataString();
        if (savedInstanceState != null &&
                !profiles.active().id.equals(savedInstanceState.getString("profile_id", BrowserProfile.DEFAULT)))
            savedInstanceState = null;
        String restored = savedInstanceState == null ? null :
                savedInstanceState.getString("current_url");
        if (UrlTools.isWebUrl(launch)) open(launch);
        else if (savedInstanceState != null &&
                savedInstanceState.containsKey("restorable_tabs")) {
            ArrayList<String> urls =
                    savedInstanceState.getStringArrayList("restorable_tabs");
            restoreTabs(urls, savedInstanceState.getInt("selected_tab", 0));
        } else if (UrlTools.isWebUrl(restored)) open(restored);
        else if (savedInstanceState == null) restorePersistedTabs();
        restoringSession = false;
        persistTabs();
        installBackCallback();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && UrlTools.isWebUrl(intent.getDataString())) open(intent.getDataString());
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        TabRestorePolicy.Snapshot snapshot = restorableTabs();
        if (activeTab != null && !activeTab.privateMode) {
            String url = snapshot.urlAtSelection();
            if (UrlTools.isWebUrl(url)) outState.putString("current_url", url);
        }
        outState.putStringArrayList("restorable_tabs", new ArrayList<>(snapshot.urls()));
        outState.putInt("selected_tab", snapshot.selected());
        outState.putString("profile_id", profiles.active().id);
        super.onSaveInstanceState(outState);
    }

    private TabRestorePolicy.Snapshot restorableTabs() {
        List<TabRestorePolicy.Tab> state = new ArrayList<>();
        for (BrowserTab tab : tabs) {
            state.add(new TabRestorePolicy.Tab(tab.privateMode, tab.home,
                    tab.privateMode ? null : tab.url, tab == activeTab));
        }
        return TabRestorePolicy.snapshot(state);
    }

    /** Persists only eligible URLs; never form inputs, cookies or engine state. */
    private void persistTabs() {
        if (restoringSession || clearingBrowserData || tabs.isEmpty()) return;
        TabRestorePolicy.Snapshot snapshot = restorableTabs();
        JSONArray urls = new JSONArray();
        for (String url : snapshot.urls()) urls.put(url);
        prefs.edit().putString(RESTORE_TABS, urls.toString())
                .putInt(RESTORE_SELECTED, snapshot.selected()).apply();
    }

    private void restorePersistedTabs() {
        try {
            JSONArray saved = new JSONArray(prefs.getString(RESTORE_TABS, "[]"));
            ArrayList<String> urls = new ArrayList<>();
            for (int i = 0; i < Math.min(saved.length(), maxTabs()); i++) {
                urls.add(saved.optString(i, ""));
            }
            restoreTabs(urls, prefs.getInt(RESTORE_SELECTED, 0));
        } catch (JSONException corrupt) {
            prefs.edit().remove(RESTORE_TABS).remove(RESTORE_SELECTED).apply();
        }
    }

    private void restoreTabs(List<String> urls, int selected) {
        if (urls == null || urls.isEmpty()) return;
        int count = Math.min(urls.size(), maxTabs());
        for (int i = 0; i < count; i++) {
            String url = UrlTools.isWebUrl(urls.get(i)) ? urls.get(i) : null;
            if (i == 0 && activeTab != null) {
                if (url != null) open(url);
                else home();
            } else if (!createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), url)) {
                break;
            }
        }
        switchBrowserTab(TabRestorePolicy.selectedIndex(selected, tabs.size()));
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        tvDevice = detectTvDevice();
        updateSystemBars();
        arrangeToolbar();
        updateEdgeGestures();
        if ("system".equalsIgnoreCase(prefs.getString(APP_THEME_MODE, "system"))) {
            boolean dark = isDarkThemeEffective();
            if (composeChrome != null) composeChrome.setDarkTheme(dark);
            if (composeHome != null) composeHome.setDarkTheme(dark);
        }
    }

    private boolean isDarkThemeEffective() {
        String themeMode = prefs.getString(APP_THEME_MODE, "system");
        if ("dark".equalsIgnoreCase(themeMode)) return true;
        if ("light".equalsIgnoreCase(themeMode)) return false;
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private boolean detectTvDevice() {
        Configuration config = getResources().getConfiguration();
        boolean televisionUi = (config.uiMode & Configuration.UI_MODE_TYPE_MASK)
                == Configuration.UI_MODE_TYPE_TELEVISION;
        return BrowserLayoutPolicy.isTelevision(
                televisionUi,
                getPackageManager().hasSystemFeature("android.software.leanback"),
                getPackageManager().hasSystemFeature("android.hardware.type.television"),
                getPackageManager().hasSystemFeature("android.hardware.touchscreen"));
    }

    private void updateSystemBars() {
        if (fullscreenWindow != null) {
            fullscreenWindow.apply();
            return;
        }
        if (tvDevice) getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (root != null && Build.VERSION.SDK_INT >= 35) root.requestApplyInsets();
    }

    /** Android 15+ edge-to-edge is mandatory for target SDK 35+; protect the
     * omnibox and TV controls while retaining full-bleed video when requested. */
    private void installSystemInsets() {
        if (Build.VERSION.SDK_INT < 35 ||
                getApplicationInfo().targetSdkVersion < 35 || root == null) return;
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (fullscreenWindow != null) {
                view.setPadding(0, 0, 0, 0);
            } else if ("preview".equals(BuildConfig.FLAVOR)) {
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else if (tvDevice || geckoFullscreen) {
                view.setPadding(0, 0, 0, 0);
            } else {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            return insets;
        });
        root.requestApplyInsets();
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable buttonBackground(boolean selected) {
        return RudyDialogUi.toolbarButtonDrawable(this, tvDevice, selected);
    }

    private GradientDrawable omniboxBackground(boolean selected) {
        return RudyDialogUi.omniboxDrawable(this, tvDevice, selected);
    }

    private Button addButton(LinearLayout toolbar, BrowserLayoutPolicy.Control control,
                             int label, View.OnClickListener action) {
        BrowserToolbarButton button = new BrowserToolbarButton(this, control, tvDevice);
        button.setId(View.generateViewId());
        button.setContentDescription(control == BrowserLayoutPolicy.Control.TABS
                ? getString(R.string.chrome_tabs, tabs.size()) : getString(label));
        if (control == BrowserLayoutPolicy.Control.GO) button.setText(getString(R.string.chrome_go));
        if (control == BrowserLayoutPolicy.Control.TABS) button.setText(String.valueOf(tabs.size()));
        toolbar.addView(button);
        button.setOnClickListener(action);
        return button;
    }

    private void setUpUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(RudyDialogUi.BG);
        LinearLayout layout = new LinearLayout(this);
        browserLayout = layout;
        layout.setOrientation(LinearLayout.VERTICAL);
        root.addView(layout, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout toolbarStack = new LinearLayout(this);
        this.toolbarStack = toolbarStack;
        toolbarStack.setOrientation(LinearLayout.VERTICAL);
        toolbarStack.setClipChildren(false);
        toolbarStack.setClipToPadding(false);
        toolbarStack.setBackgroundColor(TOOLBAR_BG);
        toolbarStack.setPadding(dp(tvDevice ? 6 : 8), dp(tvDevice ? 5 : 3),
                dp(tvDevice ? 6 : 8), dp(tvDevice ? 5 : 3));
        layout.addView(toolbarStack, new LinearLayout.LayoutParams(-1, -2));
        primaryRow = new LinearLayout(this);
        primaryRow.setGravity(Gravity.CENTER_VERTICAL);
        primaryRow.setClipChildren(false);
        primaryRow.setClipToPadding(false);
        secondaryRow = new LinearLayout(this);
        secondaryRow.setGravity(Gravity.CENTER_VERTICAL);
        secondaryRow.setClipChildren(false);
        secondaryRow.setClipToPadding(false);
        toolbarStack.addView(primaryRow,
                new LinearLayout.LayoutParams(-1, dp(tvDevice ? 58 : 52)));
        toolbarStack.addView(secondaryRow, new LinearLayout.LayoutParams(-1, dp(58)));

        backButton = addButton(primaryRow, BrowserLayoutPolicy.Control.BACK, R.string.chrome_back, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (engine != null && engine.canGoBack()) engine.goBack();
            }
        });
        forwardButton = addButton(primaryRow, BrowserLayoutPolicy.Control.FORWARD, R.string.chrome_forward, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (engine != null && engine.canGoForward()) engine.goForward();
            }
        });
        homeButton = addButton(primaryRow, BrowserLayoutPolicy.Control.HOME, R.string.chrome_home, new View.OnClickListener() {
            @Override public void onClick(View v) { home(); }
        });
        reloadButton = addButton(primaryRow, BrowserLayoutPolicy.Control.RELOAD, R.string.chrome_reload, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (engine != null) engine.reload();
            }
        });

        address = new EditText(this);
        address.setId(View.generateViewId());
        address.setContentDescription(getString(R.string.chrome_address));
        address.setSingleLine(true);
        address.setHint(R.string.chrome_address);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setTextSize(tvDevice ? 19 : 16);
        address.setTextColor(RudyDialogUi.TEXT);
        address.setHintTextColor(RudyDialogUi.MUTED);
        address.setSelectAllOnFocus(true);
        address.setPadding(dp(16), 0, dp(14), 0);
        address.setBackgroundDrawable(omniboxBackground(false));
        primaryRow.addView(address);
        address.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                address.setBackgroundDrawable(omniboxBackground(hasFocus));
                if (hasFocus) {
                    String current = engine == null ? null : engine.currentUrl();
                    if (UrlTools.isWebUrl(current)) address.setText(current);
                    address.selectAll();
                } else {
                    showCompactAddress();
                }
            }
        });
        address.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                submitAddress();
                return true;
            }
        });
        goButton = addButton(primaryRow, BrowserLayoutPolicy.Control.GO, R.string.chrome_go_desc,
                new View.OnClickListener() {
            @Override public void onClick(View v) { submitAddress(); }
        });
        bookmarkButton = addButton(primaryRow, BrowserLayoutPolicy.Control.BOOKMARK, R.string.chrome_bookmark,
                new View.OnClickListener() {
            @Override public void onClick(View v) { toggleBookmark(); }
        });
        extensionsButton = addButton(primaryRow, BrowserLayoutPolicy.Control.EXTENSIONS, R.string.chrome_extensions,
                new View.OnClickListener() {
            @Override public void onClick(View v) { showExtensions(); }
        });
        pointerButton = addButton(primaryRow, BrowserLayoutPolicy.Control.POINTER, R.string.chrome_pointer,
                new View.OnClickListener() {
            @Override public void onClick(View v) { toggleCursorMode(); }
        });
        tabsButton = addButton(primaryRow, BrowserLayoutPolicy.Control.TABS, R.string.chrome_tabs, new View.OnClickListener() {
            @Override public void onClick(View v) { showBrowserTabs(); }
        });
        tabsButton.setTextSize(tvDevice ? 15 : 14);
        menuButton = addButton(primaryRow, BrowserLayoutPolicy.Control.MENU, R.string.chrome_menu, new View.OnClickListener() {
            @Override public void onClick(View v) { showMenu(); }
        });
        arrangeToolbar();
        attachComposeChrome(toolbarStack, layout);

        engineSlot = new FrameLayout(this);
        engineSlot.setBackgroundColor(RudyDialogUi.BG);
        cursorOverlay = new TvCursorOverlay(this);
        engineSlot.addView(cursorOverlay, new FrameLayout.LayoutParams(-1, -1));
        loadingProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loadingProgress.setMax(100);
        loadingProgress.setVisibility(View.GONE);
        if (Build.VERSION.SDK_INT >= 21) {
            loadingProgress.setProgressTintList(ColorStateList.valueOf(RudyDialogUi.ACCENT));
            loadingProgress.setProgressBackgroundTintList(ColorStateList.valueOf(TOOLBAR_BG));
        }
        layout.addView(loadingProgress, new LinearLayout.LayoutParams(-1, dp(2)));
        LinearLayout browserPageRow = new LinearLayout(this);
        browserPageRow.setOrientation(LinearLayout.HORIZONTAL);
        // A zero-width weighted child must not receive LinearLayout's unbounded
        // baseline probe: Compose's vertically scrollable home needs a finite height.
        browserPageRow.setBaselineAligned(false);
        backEdge = new BrowserEdgeSwipeView(this, true, () -> navigateFromEdge(true));
        forwardEdge = new BrowserEdgeSwipeView(this, false, () -> navigateFromEdge(false));
        browserPageRow.addView(backEdge, new LinearLayout.LayoutParams(backEdge.initialWidth(), -1));
        browserPageRow.addView(engineSlot, new LinearLayout.LayoutParams(0, -1, 1));
        browserPageRow.addView(forwardEdge, new LinearLayout.LayoutParams(forwardEdge.initialWidth(), -1));
        layout.addView(browserPageRow, new LinearLayout.LayoutParams(-1, 0, 1));
        if (Build.VERSION.SDK_INT >= 29) {
            browserPageRow.setOnApplyWindowInsetsListener((view, insets) -> {
                if (Build.VERSION.SDK_INT >= 29) updateGestureInsets(insets);
                return insets;
            });
        }
        updateEdgeGestures();
        attachComposeHome();

        status = new TextView(this);
        status.setTextColor(RudyDialogUi.MUTED);
        status.setBackgroundColor(TOOLBAR_BG);
        status.setPadding(dp(12), dp(4), dp(12), dp(4));
        status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        status.setTextSize(tvDevice ? 15 : 12);
        status.setText(tvDevice ? R.string.chrome_tv_hint : R.string.chrome_touch_hint);
        status.setVisibility(tvDevice ? View.VISIBLE : View.GONE);
        layout.addView(status, new LinearLayout.LayoutParams(-1, dp(32)));
        setContentView(root);
        installSystemInsets();
        syncComposeChrome();
    }

    /** Modern variants load the Kotlin/Compose module; legacy API 19 never loads it. */
    private void attachComposeChrome(LinearLayout legacyToolbar, LinearLayout parent) {
        if (!BrowserPresentationPolicy.shouldTryCompose(tvDevice,
                Build.VERSION.SDK_INT, !"legacy".equals(BuildConfig.FLAVOR))) return;
        View candidateView = null;
        try {
            Class<?> implementation = Class.forName(
                    "io.rudycity.tvbrowser.compose.ComposeBrowserToolbar");
            BrowserChrome chrome = (BrowserChrome) implementation
                    .getConstructor(Activity.class, BrowserChrome.Actions.class)
                    .newInstance(this, new BrowserChrome.Actions() {
                        @Override public void navigate(String input) { navigateFromCompose(input); }
                        @Override public void back() {
                            if (!homeRequested) {
                                if (engine != null && engine.canGoBack()) {
                                    engine.goBack();
                                } else {
                                    MainActivity.this.home();
                                }
                            }
                        }
                        @Override public void forward() {
                            if (engine != null && engine.canGoForward()) engine.goForward();
                        }
                        @Override public void home() { MainActivity.this.home(); }
                        @Override public void reload() {
                            if (engine != null) engine.reload();
                        }
                        @Override public void bookmark() { toggleBookmark(); }
                        @Override public void extensions() { showExtensions(); }
                        @Override public void menu() { showToolsManager(); }
                        @Override public void tabs() { showBrowserTabs(); }
                        @Override public void about() { showAboutDialog(); }
                        @Override public void selectTab(int index) { switchBrowserTab(index); }
                        @Override public void closeTab(int index) {
                            if (index >= 0 && index < tabs.size()) confirmNativeTabClose(tabs.get(index), null);
                        }
                        @Override public void newTab() {
                            createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
                        }
                        @Override public void newPrivateTab() {
                            if (!createBrowserTab(EnginePolicy.GECKO, null, true))
                                toast("Private GeckoView requires Android 8+ and the Gecko APK");
                        }
                        @Override public void closeAllTabs() { confirmCloseAllTabs(); }
                        @Override public void history() { showHistoryManager(); }
                        @Override public void bookmarks() { showBookmarkManager(); }
                        @Override public void settings() { showSettingsDialog(); }
                    });
            candidateView = chrome.view();
            parent.addView(candidateView, 1, new LinearLayout.LayoutParams(-1, -2));
            composeChrome = chrome;
            composeChrome.setDarkTheme(isDarkThemeEffective());
            legacyToolbar.setVisibility(View.GONE);
            updateJavaProgress();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            // A partial Compose view must never obscure the working Java fallback.
            if (candidateView != null && candidateView.getParent() == parent) {
                parent.removeView(candidateView);
            }
            android.util.Log.w("RudyBrowser", "Compose presentation unavailable; legacy UI used", failure);
            composeChrome = null;
            legacyToolbar.setVisibility(View.VISIBLE);
            root.post(new Runnable() {
                @Override public void run() {
                    toast("Modern UI unavailable. Using classic browser controls.");
                }
            });
        }
    }

    /** Never show the legacy progress strip underneath Compose's own loading line. */
    private void updateJavaProgress() {
        if (loadingProgress == null) return;
        boolean visible = !geckoFullscreen && BrowserPresentationPolicy.showJavaProgress(
                composeChrome != null, pageLoading);
        loadingProgress.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) loadingProgress.setProgress(Math.max(1, pageProgress));
    }

    /** Draw the homepage with Material 3 instead of relying on flaky old WebView glyphs. */
    private void attachComposeHome() {
        if (composeChrome == null || tvDevice || Build.VERSION.SDK_INT < 21) return;
        if (composeHome != null) return;
        try {
            Class<?> implementation = Class.forName(
                    "io.rudycity.tvbrowser.compose.ComposeBrowserHome");
            BrowserHome home = (BrowserHome) implementation
                    .getConstructor(Activity.class, BrowserHome.Actions.class)
                    .newInstance(this, new BrowserHome.Actions() {
                        @Override public void openWebsite(String httpsUrl) {
                            if (UrlTools.isWebUrl(httpsUrl)) open(httpsUrl);
                        }
                        @Override public void focusAddress() {
                            MainActivity.this.focusAddress();
                        }
                        @Override public void openTabs() { showBrowserTabs(); }
                        @Override public void openBookmarks() { showBookmarkManager(); }
                        @Override public void openHistory() { showHistoryManager(); }
                        @Override public void openSettings() { showSettingsDialog(); }
                        @Override public void openTools() { showToolsManager(); }
                        @Override public void openExtensions() { showExtensions(); }
                        @Override public void newTab() {
                            createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
                        }
                        @Override public void newPrivateTab() {
                            if (!createBrowserTab(EnginePolicy.GECKO, null, true))
                                toast("Private GeckoView requires Android 8+ and the Gecko APK");
                        }
                    });
            home.setProfilePreferences(prefs);
            home.setDarkTheme(isDarkThemeEffective());
            View landing = home.view();
            landing.setVisibility(View.GONE);
            engineSlot.addView(landing, new FrameLayout.LayoutParams(-1, -1));
            composeHome = home;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException problem) {
            android.util.Log.w("RudyBrowser", "Native Compose landing unavailable", problem);
            composeHome = null; // WebView home remains usable as a fallback.
        }
    }

    private void showComposeHome(boolean visible) {
        if (composeHome != null) {
            View v = composeHome.view();
            v.setVisibility(visible ? View.VISIBLE : View.GONE);
            if (visible) {
                v.bringToFront();
                composeHome.refreshData();
                if (composeChrome != null) {
                    composeChrome.update("", false, 0, false, false, false, tabs.size());
                }
            }
        }
    }

    private void navigateFromCompose(String input) {
        try {
            String url = UrlTools.navigate(input);
            if (url != null) open(url);
        } catch (IllegalArgumentException invalid) {
            toast(invalid.getMessage());
        }
    }

    @androidx.annotation.RequiresApi(29)
    private void updateGestureInsets(WindowInsets insets) {
        Insets system = insets.getSystemGestureInsets();
        Insets mandatory = insets.getMandatorySystemGestureInsets();
        backEdge.setSystemGutter(Math.max(system.left, mandatory.left) - root.getPaddingLeft());
        forwardEdge.setSystemGutter(Math.max(system.right, mandatory.right) - root.getPaddingRight());
    }

    private boolean edgeNavigationAllowed() {
        return !tvDevice && !activityPaused && !homeRequested && engine != null
                && !customFullscreen.active() && !geckoFullscreen;
    }

    private void updateEdgeGestures() {
        if (backEdge == null || forwardEdge == null) return;
        boolean enabled = edgeNavigationAllowed();
        backEdge.setVisibility(enabled && engine.canGoBack() ? View.VISIBLE : View.GONE);
        forwardEdge.setVisibility(enabled && engine.canGoForward() ? View.VISIBLE : View.GONE);
    }

    private void navigateFromEdge(boolean backwards) {
        if (!edgeNavigationAllowed()) return;
        if (backwards && engine.canGoBack()) engine.goBack();
        else if (!backwards && engine.canGoForward()) engine.goForward();
    }

    private void syncComposeChrome() {
        updateEdgeGestures();
        updateNativeToolbarState();
        if (composeChrome == null) return;
        String url = engine == null ? null : engine.currentUrl();
        boolean onHome = homeRequested || (activeTab != null && activeTab.home) || "about:blank".equalsIgnoreCase(url);
        if (onHome) {
            url = "";
        }
        boolean canBack = !onHome;
        boolean canForward = !onHome && engine != null && engine.canGoForward();
        composeChrome.update(url, pageLoading, pageProgress,
                canBack,
                canForward,
                UrlTools.isWebUrl(url) && isBookmarked(url),
                tabs.size());
        syncTabsToChrome();
    }

    private void syncTabsToChrome() {
        if (tabsButton != null) {
            tabsButton.setText(String.valueOf(tabs.size()));
            tabsButton.setContentDescription(getString(R.string.chrome_tabs, tabs.size()));
        }
        if (composeChrome != null) {
            composeChrome.updateTabs(buildTabItems(), maxTabs());
        }
    }

    private void addToolbarButton(LinearLayout row, Button button, int sizeDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        params.setMargins(dp(tvDevice ? 2 : 1), dp(2),
                dp(tvDevice ? 2 : 1), dp(2));
        row.addView(button, params);
    }

    private void addAddressBar(LinearLayout row, int heightDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(heightDp), 1);
        params.setMargins(dp(tvDevice ? 5 : 3), dp(2),
                dp(tvDevice ? 5 : 3), dp(2));
        row.addView(address, params);
    }

    /** Responsive layout without recreating WebView, history, cookies or the address field. */
    private void arrangeToolbar() {
        if (primaryRow == null || secondaryRow == null) return;
        int widthDp = getResources().getConfiguration().screenWidthDp;
        if (widthDp <= 0) widthDp = (int) (getResources().getDisplayMetrics().widthPixels /
                getResources().getDisplayMetrics().density);
        int mode = BrowserLayoutPolicy.toolbarMode(widthDp, tvDevice);

        primaryRow.removeAllViews();
        secondaryRow.removeAllViews();
        primaryRow.getLayoutParams().height = dp(56);
        secondaryRow.getLayoutParams().height = dp(56);

        if (mode == BrowserLayoutPolicy.MOBILE) {
            // Chrome-inspired compact phone: Back, Omnibox, live Tabs counter, Menu.
            addToolbarButton(primaryRow, backButton, 48);
            addAddressBar(primaryRow, 48);
            if (tabsButton != null) addToolbarButton(primaryRow, tabsButton, 48);
            addToolbarButton(primaryRow, menuButton, 48);
        } else if (mode == BrowserLayoutPolicy.TABLET) {
            addToolbarButton(primaryRow, backButton, 48);
            addToolbarButton(primaryRow, forwardButton, 48);
            if (widthDp >= 720) addToolbarButton(primaryRow, homeButton, 48);
            addAddressBar(primaryRow, 48);
            addToolbarButton(primaryRow, reloadButton, 48);
            addToolbarButton(primaryRow, bookmarkButton, 48);
            if (widthDp >= 840) addToolbarButton(primaryRow, extensionsButton, 48);
            if (tabsButton != null) addToolbarButton(primaryRow, tabsButton, 48);
            addToolbarButton(primaryRow, menuButton, 48);
        } else {
            int controlSize = BrowserLayoutPolicy.tvControlSize(widthDp);
            primaryRow.getLayoutParams().height = dp(controlSize + 8);
            secondaryRow.getLayoutParams().height = dp(controlSize + 8);
            for (BrowserLayoutPolicy.Control control : BrowserLayoutPolicy.tvPrimaryControls(widthDp)) {
                addTvControl(primaryRow, control, controlSize);
            }
            for (BrowserLayoutPolicy.Control control : BrowserLayoutPolicy.tvSecondaryControls(widthDp)) {
                addTvControl(secondaryRow, control, controlSize);
            }
        }

        secondaryRow.setVisibility(BrowserLayoutPolicy.hasSecondRow(mode)
                ? View.VISIBLE : View.GONE);
        if (status != null) status.setVisibility(BrowserLayoutPolicy.hasStatusFooter(mode)
                ? View.VISIBLE : View.GONE);
        primaryRow.requestLayout();
        secondaryRow.requestLayout();
        if (goButton != null) goButton.setTextSize(16);
        if (tabsButton != null) {
            tabsButton.setText(String.valueOf(tabs.size()));
            tabsButton.setTextSize(tvDevice ? 15 : 14);
            tabsButton.setContentDescription(getString(R.string.chrome_tabs, tabs.size()));
        }
        updateNativeToolbarState();
    }

    private void addTvControl(LinearLayout row, BrowserLayoutPolicy.Control role, int size) {
        switch (role) {
            case ADDRESS: addAddressBar(row, size); break;
            case BACK: addToolbarButton(row, backButton, size); break;
            case FORWARD: addToolbarButton(row, forwardButton, size); break;
            case HOME: addToolbarButton(row, homeButton, size); break;
            case RELOAD: addToolbarButton(row, reloadButton, size); break;
            case GO: addToolbarButton(row, goButton, size); break;
            case BOOKMARK: addToolbarButton(row, bookmarkButton, size); break;
            case EXTENSIONS: addToolbarButton(row, extensionsButton, size); break;
            case TABS: addToolbarButton(row, tabsButton, size); break;
            case POINTER: addToolbarButton(row, pointerButton, size); break;
            case MENU: addToolbarButton(row, menuButton, size); break;
        }
    }

    private void updateNativeToolbarState() {
        if (backButton == null || forwardButton == null) return;
        boolean browsing = engine != null && !homeRequested;
        backButton.setEnabled(browsing && engine.canGoBack());
        forwardButton.setEnabled(browsing && engine.canGoForward());
        if (pointerButton != null) {
            pointerButton.setSelected(cursorMode);
            pointerButton.setContentDescription(getString(cursorMode
                    ? R.string.chrome_pointer_active : R.string.chrome_pointer));
        }
        if (tvDevice) {
            wireRemoteRow(primaryRow);
            wireRemoteRow(secondaryRow);
        }
    }

    /** Horizontal actions follow visible, enabled controls; vertical movement remains spatial. */
    private void wireRemoteRow(LinearLayout row) {
        if (row == null) return;
        View previous = null;
        for (int i = 0; i < row.getChildCount(); i++) {
            View view = row.getChildAt(i);
            view.setNextFocusLeftId(View.NO_ID);
            view.setNextFocusRightId(View.NO_ID);
            view.setNextFocusForwardId(View.NO_ID);
        }
        for (int i = 0; i < row.getChildCount(); i++) {
            View view = row.getChildAt(i);
            if (view.getVisibility() != View.VISIBLE || !view.isEnabled() || !view.isFocusable()) continue;
            if (previous != null) {
                previous.setNextFocusRightId(view.getId());
                previous.setNextFocusForwardId(view.getId());
                view.setNextFocusLeftId(previous.getId());
            }
            previous = view;
        }
    }

    private final BrowserEngine.Listener rendererEvents = new BrowserEngine.Listener() {
        @Override public void onPageStarted(String url) {
            if (UrlTools.isWebUrl(url)) {
                homeRequested = false;
                showComposeHome(false);
            } else if (composeHome != null) {
                homeRequested = true;
                if (activeTab != null) {
                    activeTab.home = true;
                    activeTab.url = null;
                }
                showComposeHome(true);
            }
            pageLoading = true;
            pageProgress = 5;
            updateJavaProgress();
            status.setText(R.string.chrome_loading_simple);
            syncComposeChrome();
        }
        @Override public void onPageFinished(String url, String title) {
            // A late data:/about: callback from the previous home document
            // must not cover the website after a user opens an HTTPS link.
            if (UrlTools.isWebUrl(url)) {
                homeRequested = false;
                showComposeHome(false);
                if (!address.hasFocus()) {
                    address.setText(url);
                    showCompactAddress();
                }
                if (activeTab == null || !activeTab.privateMode) saveHistory(url, title);
            } else {
                if (composeHome != null) {
                    homeRequested = true;
                    if (activeTab != null) {
                        activeTab.home = true;
                        activeTab.url = null;
                    }
                    showComposeHome(true);
                }
                if (!address.hasFocus()) {
                    address.setText("");
                    showCompactAddress();
                }
            }
            pageLoading = false;
            pageProgress = 100;
            updateJavaProgress();
            refreshBookmarkButton();
            status.setText(cursorMode ? getString(R.string.chrome_remote_hint)
                    : engine.name() + "  •  " + getString(tvDevice
                    ? R.string.chrome_tv_hint : R.string.chrome_touch_hint));
        }
        @Override public void onProgress(int progress) {
            pageProgress = progress;
            pageLoading = progress < 100;
            if (progress < 100) {
                if (engine != null) status.setText(getString(R.string.chrome_loading, progress, engine.name()));
            }
            updateJavaProgress();
            syncComposeChrome();
        }
        @Override public void onError(String message) {
            pageLoading = false;
            updateJavaProgress();
            syncComposeChrome();
            status.setText(message);
            toast(message);
        }
        @Override public void onFullscreenRequested(View view, Runnable closeAction) {
            if (activityPaused || geckoFullscreen || view == null || view.getParent() != null) {
                if (closeAction != null) closeAction.run();
                return;
            }
            if (!customFullscreen.begin(view, closeAction)) return;
            try {
                enterFullscreenWindow();
                browserLayout.setVisibility(View.INVISIBLE);
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                        Gravity.FILL));
                view.requestFocus();
            } catch (RuntimeException attachFailure) {
                android.util.Log.w("RudyBrowser", "Fullscreen view unavailable", attachFailure);
                hideFullscreen();
            }
        }
        @Override public void onFullscreenEnded() { hideFullscreen(); }
        @Override public void onFullscreenChanged(boolean fullscreen) {
            setGeckoFullscreen(fullscreen);
        }
        @Override public void onDownloadRequested(String url, String agent, String disposition, String mimeType) {
            download(url, agent, disposition, mimeType);
        }
        @Override public void onPopupRequested(String openerUrl, String destinationUrl) {
            confirmPopup(openerUrl, destinationUrl);
        }
        @Override public void onEngineCrashed(String reason) {
            final BrowserTab crashedTab = activeTab;
            if (crashedTab == null || crashedTab.browser != engine) return;
            hideFullscreen();
            if (!BrowserSessionPolicy.canAutoFallback(crashedTab.privateMode, 1)) {
                // A private Gecko process must NEVER silently reopen in WebView,
                // where it could disclose the page to shared cookies or history.
                status.setText("Private tab crashed: it cannot be recovered in shared WebView");
                RudyDialogUi.showStyled(
                        RudyDialogUi.builder(MainActivity.this)
                                .setTitle("Private tab unavailable")
                                .setMessage("This private renderer crashed. The private page will not " +
                                        "be opened in another browser engine. Close this tab to continue.")
                                .setNegativeButton("Keep closed renderer", null)
                                .setPositiveButton("Close private tab", (dialog, which) -> {
                                    int index = tabs.indexOf(crashedTab);
                                    if (index >= 0) closeBrowserTab(index);
                                }).create());
                return;
            }
            if (!BrowserSessionPolicy.canAutoFallback(false, ++recoveryAttempts)) {
                status.setText(reason + ": recovery stopped to avoid a crash loop");
                return;
            }
            String remembered = null;
            try { if (engine != null) remembered = engine.currentUrl(); }
            catch (RuntimeException ignored) { /* the user chooses whether to reopen */ }
            final String url = remembered;
            status.setText(reason + ": renderer crashed");
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(MainActivity.this)
                            .setTitle("Renderer crashed")
                            .setMessage(reason + ". Reopen this page in System WebView? " +
                                    "WebView uses separate cookies and history; the crashed " +
                                    "renderer session is not transferred.")
                            .setNegativeButton("Stay on crashed tab", null)
                            .setPositiveButton("Reopen in WebView", (dialog, which) -> {
                                // A delayed choice from a closed/switched session may not steal focus.
                                if (activeTab == crashedTab && engine == crashedTab.browser)
                                    selectEngine(EnginePolicy.WEBVIEW, url);
                            }).create());
        }
    };

    private void setUpBrowser() {
        selectEngine(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
    }

    private int maxTabs() {
        // TV and old devices: smaller memory budget. Compatible touch: capped at 6.
        return tvDevice || Build.VERSION.SDK_INT < 26 ? 3 : 6;
    }

    /** Ignore callbacks for background sessions: no inactive tab can open a dialog. */
    private BrowserEngine.Listener guardedEvents(final BrowserTab tab) {
        return new BrowserEngine.Listener() {
            private boolean active() {
                return activeTab == tab && engine == tab.browser;
            }
            @Override public void onPageStarted(String url) {
                if (!tabs.contains(tab)) return;
                // Invalidates any open popup approval when this tab navigates,
                // including redirects back to the same URL.
                tab.navigationSequence++;
                boolean web = UrlTools.isWebUrl(url);
                tab.url = web ? url : null;
                tab.home = !web;
                if (!web) {
                    tab.title = tab.home ? "Home" : "New Tab";
                }
                tab.loading = true;
                tab.progress = 5;
                persistTabs();
                if (active()) {
                    localMcp.clearContext();
                    rendererEvents.onPageStarted(url);
                }
            }
            @Override public void onPageFinished(String url, String title) {
                if (!tabs.contains(tab)) return;
                boolean web = UrlTools.isWebUrl(url);
                tab.url = web ? url : null;
                if (title == null || title.trim().isEmpty() || "about:blank".equalsIgnoreCase(title.trim())) {
                    tab.title = web && tab.url != null ? Uri.parse(tab.url).getHost() : (tab.home ? "Home" : "New Tab");
                } else {
                    tab.title = title;
                }
                tab.loading = false;
                tab.progress = 100;
                persistTabs();
                if (active()) rendererEvents.onPageFinished(url, tab.title);
            }
            @Override public void onProgress(int progress) {
                tab.progress = progress;
                tab.loading = progress < 100;
                if (active()) rendererEvents.onProgress(progress);
            }
            @Override public void onError(String message) {
                tab.loading = false;
                if (active()) rendererEvents.onError(message);
            }
            @Override public void onFullscreenRequested(View view, Runnable closeAction) {
                if (active()) rendererEvents.onFullscreenRequested(view, closeAction);
                else closeAction.run();
            }
            @Override public void onFullscreenEnded() {
                if (active()) rendererEvents.onFullscreenEnded();
            }
            @Override public void onFullscreenChanged(boolean fullscreen) {
                if (active()) rendererEvents.onFullscreenChanged(fullscreen);
                else if (fullscreen) tab.browser.exitFullscreen();
            }
            @Override public void onDownloadRequested(
                    String url, String agent, String disposition, String mimeType) {
                // Background tabs may not spawn unattended download prompts.
                if (active()) rendererEvents.onDownloadRequested(
                        url, agent, disposition, mimeType);
            }
            @Override public void onPopupRequested(String opener, String destination) {
                if (active()) rendererEvents.onPopupRequested(opener, destination);
            }
            @Override public void onEngineCrashed(String reason) {
                tab.crashed = true;
                if (active()) rendererEvents.onEngineCrashed(reason);
            }
        };
    }

    private void clearAllTabSessions() {
        if (activeTab != null) hideFullscreen();
        activeTab = null;
        previousActiveTab = null;
        engine = null;
        for (BrowserTab tab : new ArrayList<>(tabs)) {
            if (tab.browser == null) continue;
            engineSlot.removeView(tab.browser.view());
            tab.browser.destroy();
        }
        tabs.clear();
        homeRequested = false;
        showComposeHome(false);
    }

    private boolean createBrowserTab(String preference, String restoreUrl) {
        return createBrowserTab(preference, restoreUrl, false);
    }

    private boolean createBrowserTab(String preference, String restoreUrl,
                                     boolean privateMode) {
        if (clearingBrowserData) return false;
        if (privateMode && !profiles.active().isDefault()) {
            toast(getString(R.string.profile_private_unavailable));
            return false;
        }
        if (tabs.size() >= maxTabs()) {
            toast("Tab limit reached; close a background tab to free memory");
            return false;
        }
        BrowserTab tab = prepareBrowserTab(preference, privateMode, false);
        if (tab == null) return false;
        attachPreparedTab(tab, restoreUrl);
        return true;
    }

    private BrowserTab prepareBrowserTab(String preference, boolean privateMode, boolean strict) {
        BrowserTab tab = new BrowserTab();
        final EngineFactory.Selection selected;
        try {
            selected = !profiles.active().isDefault()
                    ? EngineFactory.createProfile(this, profiles.active().id,
                            prefs.getBoolean(DESKTOP, false), guardedEvents(tab))
                    : privateMode
                    ? EngineFactory.createPrivate(this, prefs.getBoolean(DESKTOP, false),
                            guardedEvents(tab))
                    : strict
                    ? EngineFactory.createStrict(this, preference,
                            prefs.getBoolean(DESKTOP, false), guardedEvents(tab))
                    : EngineFactory.create(this, preference,
                            prefs.getBoolean(DESKTOP, false), guardedEvents(tab));
        } catch (RuntimeException | LinkageError problem) {
            String safePreference = EnginePolicy.sanitize(preference);
            status.setText(privateMode ? "Private Gecko tab unavailable on this device"
                    : EnginePolicy.GECKO.equals(safePreference)
                    ? "Firefox GeckoView failed to start; choose another engine in Browser Tools"
                    : EnginePolicy.CHROMIUM.equals(safePreference)
                    ? "Embedded Chromium failed to start; choose another engine in Browser Tools"
                    : "Unable to start a new browser tab");
            return null;
        }
        tab.browser = selected.engine;
        tab.privateMode = privateMode;
        tab.reason = selected.reason;
        return tab;
    }

    private void attachPreparedTab(BrowserTab tab, String restoreUrl) {
        BrowserTab previous = activeTab;
        previousActiveTab = previous;
        if (previous != null) {
            previous.home = homeRequested;
            previous.loading = pageLoading;
            previous.progress = pageProgress;
            localMcp.clearContext();
            previous.browser.onPause();
            previous.browser.view().setVisibility(View.GONE);
        }
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        hideFullscreen();
        activeTab = tab;
        engine = tab.browser;
        engineReason = tab.reason;
        tabs.add(tab);
        engineSlot.addView(engine.view(), 0, new FrameLayout.LayoutParams(-1, -1));
        engine.view().setVisibility(View.VISIBLE);
        engine.view().requestFocus();
        homeRequested = true;
        pageLoading = false;
        pageProgress = 0;
        if (restoreUrl != null && UrlTools.isWebUrl(restoreUrl)) open(restoreUrl);
        else home();
        updateJavaProgress();
        syncComposeChrome();
        status.setText((tab.privateMode ? "Private • " : "") + engine.name() +
                " • tab " + tabs.size() + "/" + maxTabs());
        engine.onResume();
        persistTabs();
        syncTabsToChrome();
    }

    private void switchBrowserTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        BrowserTab selected = tabs.get(index);
        if (selected == activeTab) return;
        if (selected.crashed) {
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this)
                            .setTitle("Tab renderer unavailable")
                            .setMessage("This tab's rendering process crashed. Close the tab or " +
                                    "switch to another tab; it will not reload silently.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Close crashed tab",
                                    (dialog, which) -> closeBrowserTab(index)).create());
            return;
        }
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        hideFullscreen();
        cursorMode = false;
        if (cursorOverlay != null) cursorOverlay.setVisibility(View.GONE);
        if (activeTab != null) {
            activeTab.home = homeRequested;
            activeTab.loading = pageLoading;
            activeTab.progress = pageProgress;
            localMcp.clearContext();
            activeTab.browser.onPause();
            activeTab.browser.view().setVisibility(View.GONE);
        }
        previousActiveTab = activeTab;
        activeTab = selected;
        engine = selected.browser;
        engineReason = selected.reason;
        engine.view().setVisibility(View.VISIBLE);
        engine.onResume();
        homeRequested = selected.home;
        pageLoading = selected.loading;
        pageProgress = selected.progress;
        showComposeHome(homeRequested);
        String url = engine.currentUrl();
        address.setText(UrlTools.isWebUrl(url) ? url : "");
        showCompactAddress();
        refreshBookmarkButton();
        updateJavaProgress();
        syncComposeChrome();
        status.setText((selected.privateMode ? "Private • " : "") + engine.name() +
                " • tab " + (index + 1) + "/" + tabs.size());
        engine.view().requestFocus();
        persistTabs();
        syncTabsToChrome();
    }

    private void closeBrowserTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        BrowserTab tab = tabs.remove(index);
        BrowserTab previous = previousActiveTab;
        if (previous == tab) previousActiveTab = null;
        boolean wasActive = tab == activeTab;
        if (wasActive) {
            hideFullscreen();
            activeTab = null;
            engine = null;
        }
        engineSlot.removeView(tab.browser.view());
        tab.browser.destroy();
        if (tabs.isEmpty()) {
            // Closing the last tab opens one clean home, not a fictitious tab 0.
            createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
        } else if (wasActive) {
            int previousIndex = previous == null ? -1 : tabs.indexOf(previous);
            switchBrowserTab(TabClosePolicy.targetIndex(index, tabs.size(), previousIndex));
        }
        persistTabs();
        syncTabsToChrome();
    }

    private void confirmNativeTabClose(BrowserTab target, AlertDialog manager) {
        RudyDialogUi.showStyled(RudyDialogUi.builder(this)
                .setTitle(R.string.gesture_close_tab)
                .setMessage(R.string.gesture_close_tab_message)
                .setNegativeButton(R.string.gesture_cancel, null)
                .setPositiveButton(R.string.gesture_close_tab, (ignored, which) -> {
                    int index = tabs.indexOf(target);
                    if (index < 0) return;
                    if (manager != null) manager.dismiss();
                    closeBrowserTab(index);
                    if (manager != null) showBrowserTabs();
                }).create());
    }

    private void confirmCloseAllTabs() {
        Runnable closeAll = () -> {
            clearAllTabSessions();
            createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
        };
        if (composeChrome != null) {
            composeChrome.showConfirmation(
                    "Close all browser tabs?",
                    "All current tab sessions, including private tabs, will be closed. A clean home tab will remain.",
                    "Close all",
                    closeAll);
            return;
        }
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(MainActivity.this)
                        .setTitle("Close all browser tabs?")
                        .setMessage("All current tab sessions, including private tabs, " +
                                "will be closed. A clean home tab will remain.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Close all", (x, y) -> closeAll.run()).create());
    }

    private List<BrowserChrome.TabItem> buildTabItems() {
        List<BrowserChrome.TabItem> items = new ArrayList<>();
        for (BrowserTab tab : tabs) {
            String label = tab.title;
            String host = UrlTools.isWebUrl(tab.url) ? Uri.parse(tab.url).getHost() : "";
            if (label == null || label.trim().isEmpty() || "about:blank".equalsIgnoreCase(label.trim())) {
                label = (host == null || host.isEmpty()) ? (tab.home ? "Home" : "New Tab") : host;
            }
            items.add(new BrowserChrome.TabItem(
                    label,
                    host == null ? "" : host,
                    tab == activeTab,
                    tab.privateMode,
                    tab.loading,
                    tab.progress,
                    tab.crashed));
        }
        return items;
    }

    private void duplicateBrowserTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        BrowserTab target = tabs.get(index);
        String url = target.browser != null ? target.browser.currentUrl() : target.url;
        String pref = target.privateMode ? EnginePolicy.GECKO : prefs.getString(ENGINE, EngineDelivery.defaultPreference());
        createBrowserTab(pref, url, target.privateMode);
    }

    /** Visual tab manager: real renderer sessions, not a synthetic counter. */
    private void showBrowserTabs() {
        if (tabs.isEmpty()) return;
        if (composeChrome != null) {
            final List<BrowserTab> displayedTabs = new ArrayList<>(tabs);
            List<BrowserChrome.TabItem> items = buildTabItems();
            if (composeChrome.showTabManager(items, maxTabs(), new BrowserChrome.TabSheetHandler() {
                @Override public void onSelect(int index) { switchBrowserTab(index); }
                @Override public void onClose(int index) {
                    if (index < 0 || index >= displayedTabs.size()) return;
                    int current = tabs.indexOf(displayedTabs.get(index));
                    if (current < 0) return;
                    closeBrowserTab(current);
                    showBrowserTabs();
                }
                @Override public void onNewTab() {
                    createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
                }
                @Override public void onNewPrivateTab() {
                    if (!createBrowserTab(EnginePolicy.GECKO, null, true))
                        toast("Private GeckoView requires Android 8+ and the Gecko APK");
                }
                @Override public void onCloseAll() { confirmCloseAllTabs(); }
                @Override public void onDuplicate(int index) {
                    duplicateBrowserTab(index);
                    showBrowserTabs();
                }
            })) {
                return;
            }
        }
        final int widthDp = Math.max(320,
                getResources().getConfiguration().screenWidthDp);
        final int columns = BrowserLayoutPolicy.tabGridColumns(widthDp);
        final int cardWidth = dp(Math.min(tvDevice ? 240 : 210,
                Math.max(112, (widthDp - (tvDevice ? 110 : 72)) / columns - 8)));
        final ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(false);
        scroller.setBackgroundColor(RudyDialogUi.SURFACE_ELEVATED);
        final GridLayout grid = new GridLayout(this);
        grid.setColumnCount(columns);
        grid.setPadding(dp(8), dp(8), dp(8), dp(8));
        scroller.addView(grid);
        final AlertDialog[] visible = new AlertDialog[1];

        for (int i = 0; i < tabs.size(); i++) {
            final int tabIndex = i;
            final BrowserTab tab = tabs.get(i);
            final boolean isActive = tab == activeTab;
            String label = tab.title;
            if (label == null || label.trim().isEmpty()) {
                String url = tab.url;
                String host = UrlTools.isWebUrl(url) ? Uri.parse(url).getHost() : null;
                label = host == null ? "New tab" : host;
            }
            if (label.length() > 48) label = label.substring(0, 48) + "...";
            String subtitle = tab.crashed ? "Renderer crashed" :
                    tab.loading ? "Loading " + tab.progress + "%" :
                    tab.privateMode ? "Private Gecko" : "Browser tab";
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setPadding(dp(6), dp(6), dp(6), dp(6));
            tile.setBackgroundDrawable(RudyDialogUi.cardDrawable(this, isActive, false));

            if (isActive || tab.privateMode) {
                LinearLayout badges = new LinearLayout(this);
                badges.setOrientation(LinearLayout.HORIZONTAL);
                badges.setPadding(dp(4), dp(2), dp(4), dp(4));
                if (isActive) {
                    badges.addView(RudyDialogUi.badge(
                            this, "ACTIVE", RudyDialogUi.ACCENT, RudyDialogUi.ON_ACCENT));
                }
                if (tab.privateMode) {
                    TextView privateBadge = RudyDialogUi.badge(
                            this, "PRIVATE", RudyDialogUi.HIGHLIGHT, RudyDialogUi.TEXT);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                    if (isActive) lp.setMargins(dp(4), 0, 0, 0);
                    badges.addView(privateBadge, lp);
                }
                tile.addView(badges);
            }

            Button select = new Button(this);
            select.setAllCaps(false);
            select.setText(label + "\n" + subtitle);
            select.setTextColor(RudyDialogUi.TEXT);
            select.setTextSize(tvDevice ? 15 : 13);
            select.setMaxLines(3);
            select.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            select.setPadding(dp(10), dp(6), dp(10), dp(6));
            select.setContentDescription("Switch to " +
                    (tab.privateMode ? "private" : "normal") + " tab " + (i + 1) + ": " + label);
            select.setBackgroundDrawable(RudyDialogUi.toolbarButtonDrawable(this, tvDevice, false));
            select.setOnFocusChangeListener((v, hasFocus) ->
                    select.setBackgroundDrawable(
                            RudyDialogUi.toolbarButtonDrawable(this, tvDevice, hasFocus)));
            select.setOnClickListener(v -> {
                if (visible[0] != null) visible[0].dismiss();
                switchBrowserTab(tabIndex);
            });
            tile.addView(select, new LinearLayout.LayoutParams(
                    -1, dp(tvDevice ? 84 : 74)));

            LinearLayout actionsRow = new LinearLayout(this);
            actionsRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(tvDevice ? 44 : 40));
            rowParams.setMargins(0, dp(4), 0, 0);

            Button duplicate = new Button(this);
            duplicate.setAllCaps(false);
            duplicate.setText("Duplicate");
            duplicate.setTextColor(RudyDialogUi.TEXT);
            duplicate.setTextSize(tvDevice ? 13 : 11);
            duplicate.setContentDescription("Duplicate tab " + (i + 1));
            duplicate.setBackgroundDrawable(RudyDialogUi.toolbarButtonDrawable(this, tvDevice, false));
            duplicate.setOnFocusChangeListener((v, hasFocus) ->
                    duplicate.setBackgroundDrawable(
                            RudyDialogUi.toolbarButtonDrawable(this, tvDevice, hasFocus)));
            duplicate.setOnClickListener(v -> {
                if (visible[0] != null) visible[0].dismiss();
                duplicateBrowserTab(tabIndex);
                showBrowserTabs();
            });
            LinearLayout.LayoutParams dupParams = new LinearLayout.LayoutParams(0, -1, 1);
            dupParams.setMargins(0, 0, dp(2), 0);
            actionsRow.addView(duplicate, dupParams);

            Button close = new Button(this);
            close.setAllCaps(false);
            close.setText("Close");
            close.setTextColor(RudyDialogUi.MUTED);
            close.setTextSize(tvDevice ? 13 : 11);
            close.setContentDescription("Close tab " + (i + 1));
            close.setBackgroundDrawable(RudyDialogUi.toolbarButtonDrawable(this, tvDevice, false));
            close.setOnFocusChangeListener((v, hasFocus) ->
                    close.setBackgroundDrawable(
                            RudyDialogUi.toolbarButtonDrawable(this, tvDevice, hasFocus)));
            Runnable confirmClose = () -> confirmNativeTabClose(tab, visible[0]);
            close.setOnClickListener(v -> confirmClose.run());
            if (!tvDevice) BrowserDialogGestures.revealOnSwipe(select, confirmClose);
            LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(0, -1, 1);
            closeParams.setMargins(dp(2), 0, 0, 0);
            actionsRow.addView(close, closeParams);
            tile.addView(actionsRow);

            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            cell.width = cardWidth;
            cell.height = -2;
            cell.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(tile, cell);
        }

        final Button newTab = new Button(this);
        newTab.setAllCaps(false);
        newTab.setText("+ New tab");
        newTab.setTextColor(RudyDialogUi.TEXT);
        newTab.setContentDescription("Create new independent browser tab");
        newTab.setBackgroundDrawable(RudyDialogUi.cardDrawable(this, false, false));
        newTab.setOnFocusChangeListener((v, hasFocus) ->
                newTab.setBackgroundDrawable(RudyDialogUi.cardDrawable(this, false, hasFocus)));
        newTab.setOnClickListener(v -> {
            if (visible[0] != null) visible[0].dismiss();
            createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
        });
        GridLayout.LayoutParams newParams = new GridLayout.LayoutParams();
        newParams.width = cardWidth;
        newParams.height = dp(tvDevice ? 112 : 95);
        newParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        grid.addView(newTab, newParams);

        final Button privateTab = new Button(this);
        privateTab.setAllCaps(false);
        privateTab.setText("+ Private Gecko");
        privateTab.setTextColor(RudyDialogUi.TEXT);
        privateTab.setContentDescription("Create a GeckoView private tab");
        privateTab.setBackgroundDrawable(RudyDialogUi.cardDrawable(this, false, false));
        privateTab.setOnFocusChangeListener((v, hasFocus) ->
                privateTab.setBackgroundDrawable(RudyDialogUi.cardDrawable(this, false, hasFocus)));
        privateTab.setOnClickListener(v -> {
            if (visible[0] != null) visible[0].dismiss();
            if (!createBrowserTab(EnginePolicy.GECKO, null, true))
                toast("Private GeckoView requires Android 8+ and the Gecko APK");
        });
        GridLayout.LayoutParams privateParams = new GridLayout.LayoutParams();
        privateParams.width = cardWidth;
        privateParams.height = dp(tvDevice ? 112 : 95);
        privateParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        grid.addView(privateTab, privateParams);

        String dialogTitle = "Browser tabs (" + tabs.size() + " / " + maxTabs() + ")";
        AlertDialog.Builder tabDialogBuilder = RudyDialogUi.builder(this);
        if (tvDevice) tabDialogBuilder.setTitle(dialogTitle);
        else tabDialogBuilder.setCustomTitle(BrowserDialogGestures.dismissHeader(this,
                dialogTitle, () -> { if (visible[0] != null) visible[0].dismiss(); }));
        AlertDialog dialog = tabDialogBuilder
                .setView(scroller)
                .setNegativeButton("Done", null)
                .setNeutralButton("Close all", (ignored, which) -> confirmCloseAllTabs())
                .create();
        visible[0] = dialog;
        RudyDialogUi.showStyled(dialog);
        // TV starts on a safe tab selection, never the destructive Close all action.
        if (tvDevice && grid.getChildCount() > 0)
            grid.getChildAt(Math.min(Math.max(0, tabs.indexOf(activeTab)),
                    grid.getChildCount() - 1)).requestFocus();
    }

    /** Engine selection applies to all tabs, never implies cookie/session migration. */
    private void selectEngine(String preference, String restoreUrl) {
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        cursorMode = false;
        pageLoading = false;
        pageProgress = 0;
        if (cursorOverlay != null) cursorOverlay.setVisibility(View.GONE);
        clearAllTabSessions();
        if (!createBrowserTab(preference, restoreUrl)) {
            engineReason = "No working rendering engine available";
            status.setText(engineReason);
            syncComposeChrome();
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this).setTitle("Browser unavailable")
                            .setMessage("Neither GeckoView, embedded Chromium, nor System WebView " +
                                    "could start. Check the device firmware and installed WebView.")
                            .setPositiveButton("OK", null).create());
        }
    }

    /** Readable omnibox: show the complete URL while editing, hostname otherwise. */
    private void showCompactAddress() {
        if (address == null || address.hasFocus() || engine == null) return;
        String current = engine.currentUrl();
        if (!UrlTools.isWebUrl(current)) return;
        String host = Uri.parse(current).getHost();
        if (host != null && !host.isEmpty()) address.setText(host);
    }

    private void submitAddress() {
        String value = address.getText().toString();
        try {
            String url = UrlTools.navigate(value);
            if (url == null) return;
            open(url);
            InputMethodManager input = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (input != null) input.hideSoftInputFromWindow(address.getWindowToken(), 0);
            if (engine != null) engine.view().requestFocus();
        } catch (IllegalArgumentException invalid) {
            toast(invalid.getMessage());
        }
    }

    private void open(String url) {
        if (!UrlTools.isWebUrl(url)) {
            toast("Only valid HTTP/HTTPS websites can be opened");
            return;
        }
        if (BrowserNetworkPolicy.blocksCleartext(url,
                BrowserNetworkPolicy.allowHttpForFlavor(BuildConfig.FLAVOR))) {
            toast("Unencrypted HTTP is blocked in the modern browser. Use HTTPS.");
            return;
        }
        if (BrowserNetworkPolicy.isPlainHttp(url)
                && BrowserNetworkPolicy.allowHttpForFlavor(BuildConfig.FLAVOR)) {
            toast("Unencrypted HTTP (legacy build): an HTTPS version is safer when available");
        }
        if (engine == null) { toast("Browser engine unavailable"); return; }
        homeRequested = false;
        if (activeTab != null) {
            activeTab.home = false;
            activeTab.url = url;
            if (activeTab.title == null || activeTab.title.trim().isEmpty() || "about:blank".equalsIgnoreCase(activeTab.title.trim())) {
                try {
                    String host = new java.net.URI(url).getHost();
                    activeTab.title = (host != null && !host.isEmpty()) ? host : url;
                } catch (Exception ignored) {
                    activeTab.title = url;
                }
            }
        }
        persistTabs();
        showComposeHome(false);
        engine.loadUrl(url);
        address.setText(url);
        if (engine != null) engine.view().requestFocus();
        showCompactAddress();
        syncComposeChrome();
    }

    private void home() {
        homeRequested = true;
        if (activeTab != null) {
            activeTab.home = true;
            activeTab.url = null;
        }
        persistTabs();
        address.setText("");
        setBookmarkState(false);
        if (composeHome != null) {
            showComposeHome(true);
            if (engine != null) {
                engine.loadUrl("about:blank");
            }
            if (composeChrome != null) {
                composeChrome.update("", false, 0, false, false, false, tabs.size());
            }
            return;
        }
        String language = getResources().getConfiguration().locale.getLanguage();
        String html = BrowserHomePage.render(tvDevice, "id".equals(language) || "in".equals(language),
                getString(R.string.chrome_home_title), getString(R.string.chrome_home_sub),
                getString(R.string.chrome_quick_access), getString(tvDevice
                        ? R.string.chrome_home_hint : R.string.chrome_home_hint_touch));
        if (engine != null) engine.loadHomeHtml(html);
        showComposeHome(true);
        if (engine != null && composeHome == null) engine.view().requestFocus();
    }

    private JSONArray loadList(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (JSONException invalid) { return new JSONArray(); }
    }

    private void persistList(String key, JSONArray list) {
        prefs.edit().putString(key, list.toString()).apply();
    }

    private JSONObject entry(String url, String title) {
        JSONObject entry = new JSONObject();
        try {
            entry.put("url", url);
            entry.put("title", title == null || title.trim().isEmpty() ? url : title);
        } catch (JSONException ignored) { }
        return entry;
    }

    private boolean isBookmarked(String url) {
        JSONArray bookmarks = loadList(BOOKMARKS);
        for (int i = 0; i < bookmarks.length(); i++) {
            if (url.equals(bookmarks.optJSONObject(i) == null ? "" : bookmarks.optJSONObject(i).optString("url")))
                return true;
        }
        return false;
    }

    private void refreshBookmarkButton() {
        String url = engine == null ? null : engine.currentUrl();
        setBookmarkState(UrlTools.isWebUrl(url) && isBookmarked(url));
        syncComposeChrome();
    }

    private void setBookmarkState(boolean saved) {
        if (bookmarkButton instanceof BrowserToolbarButton) {
            ((BrowserToolbarButton) bookmarkButton).showSaved(saved);
            bookmarkButton.setContentDescription(getString(saved
                    ? R.string.chrome_bookmark_saved : R.string.chrome_bookmark));
        }
    }

    private void toggleBookmark() {
        String url = engine == null ? null : engine.currentUrl();
        if (!UrlTools.isWebUrl(url)) {
            toast("Open a website before bookmarking");
            return;
        }
        JSONArray old = loadList(BOOKMARKS);
        JSONArray next = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item == null) continue;
            if (url.equals(item.optString("url"))) { removed = true; continue; }
            next.put(item);
        }
        if (!removed) next.put(entry(url, engine.title()));
        persistList(BOOKMARKS, next);
        refreshBookmarkButton();
        toast(removed ? "Bookmark removed" : "Bookmarked");
    }

    private void saveHistory(String url, String title) {
        if (!UrlTools.isWebUrl(url)) return;
        JSONArray old = loadList(HISTORY);
        JSONArray next = new JSONArray();
        next.put(entry(url, title));
        for (int i = 0; i < old.length() && next.length() < 40; i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !url.equals(item.optString("url"))) next.put(item);
        }
        persistList(HISTORY, next);
    }

    private List<BrowserChrome.HistoryItem> buildHistoryItems() {
        JSONArray data = loadList(HISTORY);
        List<BrowserChrome.HistoryItem> list = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null) continue;
            String url = item.optString("url");
            if (!UrlTools.isWebUrl(url)) continue;
            String title = item.optString("title", url);
            String host = Uri.parse(url).getHost();
            list.add(new BrowserChrome.HistoryItem(title, url, host == null ? "" : host));
        }
        return list;
    }

    private List<BrowserChrome.BookmarkItem> buildBookmarkItems() {
        JSONArray data = loadList(BOOKMARKS);
        List<BrowserChrome.BookmarkItem> list = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null) continue;
            String url = item.optString("url");
            if (!UrlTools.isWebUrl(url)) continue;
            String title = item.optString("title", url);
            String host = Uri.parse(url).getHost();
            list.add(new BrowserChrome.BookmarkItem(title, url, host == null ? "" : host));
        }
        return list;
    }

    private BrowserChrome.SettingsState buildSettingsState() {
        String themeMode = prefs.getString(APP_THEME_MODE, "system");
        boolean isDark = isDarkThemeEffective();
        return new BrowserChrome.SettingsState(
                isDark,
                themeMode,
                prefs.getBoolean(DESKTOP, false),
                profiles.active().isDefault() ? prefs.getString(ENGINE, EngineDelivery.defaultPreference()) : EnginePolicy.WEBVIEW,
                engine == null ? "unavailable" : engine.name(),
                tvDevice,
                cursorMode,
                tabs.size(),
                new ExtensionSettings(prefs).enabledCount(),
                mcpSettings != null && mcpSettings.hasCustomToken(),
                mcpSettings == null || mcpSettings.keepAliveOnPause(),
                mcpSettings != null && mcpSettings.autoStartTunnel(),
                localMcp.isTunnelAvailable(this)
        );
    }

    private void addBookmarkManual(String title, String url) {
        if (!UrlTools.isWebUrl(url)) {
            toast("Please enter a valid web URL");
            return;
        }
        JSONArray old = loadList(BOOKMARKS);
        JSONArray next = new JSONArray();
        next.put(entry(url, title == null || title.trim().isEmpty() ? url : title));
        for (int i = 0; i < old.length() && next.length() < 100; i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !url.equals(item.optString("url"))) next.put(item);
        }
        persistList(BOOKMARKS, next);
        refreshBookmarkButton();
        toast("Bookmark added");
    }

    private void removeBookmark(String url) {
        if (url == null) return;
        JSONArray old = loadList(BOOKMARKS);
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !url.equals(item.optString("url"))) next.put(item);
        }
        persistList(BOOKMARKS, next);
        refreshBookmarkButton();
        toast("Bookmark removed");
    }

    private void removeHistoryItem(String url) {
        if (url == null) return;
        JSONArray old = loadList(HISTORY);
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !url.equals(item.optString("url"))) next.put(item);
        }
        persistList(HISTORY, next);
        toast("History item removed");
    }

    private void clearAllHistory() {
        persistList(HISTORY, new JSONArray());
        toast("Browsing history cleared");
    }

    private void confirmClearHistory() {
        Runnable clear = () -> {
            clearAllHistory();
            showHistoryManager();
        };
        if (composeChrome != null) {
            composeChrome.showConfirmation(
                    "Clear browsing history?",
                    "This will remove all recorded web page visits from history. Bookmarks and open tabs will not be affected.",
                    "Clear history",
                    clear);
            return;
        }
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(this)
                        .setTitle("Clear browsing history?")
                        .setMessage("This will remove all recorded web page visits.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear", (x, y) -> clear.run()).create());
    }

    private void showHistoryManager() {
        if (composeChrome != null) {
            List<BrowserChrome.HistoryItem> items = buildHistoryItems();
            if (composeChrome.showHistoryManager(items, new BrowserChrome.HistoryHandler() {
                @Override public void onOpen(String url) { open(url); }
                @Override public void onOpenInNewTab(String url) {
                    createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), url);
                }
                @Override public void onRemove(String url) {
                    removeHistoryItem(url);
                    showHistoryManager();
                }
                @Override public void onClearAll() {
                    confirmClearHistory();
                }
            })) {
                return;
            }
        }
        showSavedList(HISTORY, false);
    }

    private void showBookmarkManager() {
        if (composeChrome != null) {
            List<BrowserChrome.BookmarkItem> items = buildBookmarkItems();
            if (composeChrome.showBookmarkManager(items, new BrowserChrome.BookmarkHandler() {
                @Override public void onOpen(String url) { open(url); }
                @Override public void onOpenInNewTab(String url) {
                    createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), url);
                }
                @Override public void onAdd(String title, String url) {
                    addBookmarkManual(title, url);
                    showBookmarkManager();
                }
                @Override public void onRemove(String url) {
                    removeBookmark(url);
                    showBookmarkManager();
                }
            })) {
                return;
            }
        }
        showSavedList(BOOKMARKS, false);
    }

    private void showSettingsDialog() {
        if (composeChrome != null) {
            BrowserChrome.SettingsState state = buildSettingsState();
            if (composeChrome.showSettings(state, new BrowserChrome.SettingsHandler() {
                @Override public void onToggleDarkMode(boolean enabled) {
                    onSetThemeMode(enabled ? "dark" : "light");
                }
                @Override public void onSetThemeMode(String mode) {
                    prefs.edit().putString(APP_THEME_MODE, mode)
                                .putBoolean(DARK_THEME, "dark".equalsIgnoreCase(mode) || ("system".equalsIgnoreCase(mode) && isDarkThemeEffective()))
                                .apply();
                    boolean dark = isDarkThemeEffective();
                    if (composeChrome != null) composeChrome.setDarkTheme(dark);
                    if (composeHome != null) composeHome.setDarkTheme(dark);
                    toast("Theme: " + mode.toUpperCase(java.util.Locale.US));
                    showSettingsDialog();
                }
                @Override public void onToggleDesktopMode(boolean enabled) {
                    prefs.edit().putBoolean(DESKTOP, enabled).apply();
                    updateUserAgent();
                    if (engine != null) engine.reload();
                    toast(enabled ? "Desktop mode enabled" : "Desktop mode disabled");
                    showSettingsDialog();
                }
                @Override public void onChangeEngine() {
                    chooseEngine();
                }
                @Override public void onClearBrowsingData() {
                    confirmClear();
                }
                @Override public void onOpenExtensions() {
                    showExtensions();
                }
                @Override public void onTogglePointerMode() {
                    if (tvDevice) {
                        toggleCursorMode();
                        showSettingsDialog();
                    } else {
                        toast("Remote pointer is only for Android TV");
                    }
                }
                @Override public void onShowAbout() {
                    showAboutDialog();
                }
                @Override public void onConfigureMcpSecrets() {
                    localMcp.showSecretSettings(MainActivity.this, MainActivity.this::showSettingsDialog);
                }
                @Override public void onToggleMcpKeepAlive(boolean enabled) {
                    if (mcpSettings != null) mcpSettings.setKeepAliveOnPause(enabled);
                    toast(enabled ? "MCP stays alive in background" : "MCP stops on app pause");
                    showSettingsDialog();
                }
                @Override public void onToggleMcpAutoTunnel(boolean enabled) {
                    if (mcpSettings != null) mcpSettings.setAutoStartTunnel(enabled);
                    toast(enabled ? "Cloudflare tunnel will auto-start" : "Cloudflare tunnel manual only");
                    showSettingsDialog();
                }
            })) {
                return;
            }
        }
        showToolsMenu();
    }

    private void showSavedList(String key, boolean remove) {
        JSONArray data = loadList(key);
        final List<JSONObject> entries = new ArrayList<JSONObject>();
        final List<String> labels = new ArrayList<String>();
        final List<BrowserChrome.ActionItem> richItems = new ArrayList<BrowserChrome.ActionItem>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null || !UrlTools.isWebUrl(item.optString("url"))) continue;
            String url = item.optString("url");
            String label = item.optString("title", url);
            String host = Uri.parse(url).getHost();
            entries.add(item);
            labels.add(label);
            richItems.add(new BrowserChrome.ActionItem(label, host == null ? url : host, false));
        }
        final String title = remove ? getString(R.string.gesture_remove_item)
                : key.equals(BOOKMARKS) ? "Bookmarks" : "Recently visited";
        final DialogInterface.OnClickListener selection = new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        if (which < 0 || which >= entries.size()) return;
                        String selected = entries.get(which).optString("url");
                        if (remove) confirmNativeSavedRemoval(key, selected, null);
                        else open(selected);
                    }
                };
        if (composeChrome != null) {
            String emptyTitle = key.equals(BOOKMARKS) ? "No bookmarks saved" : "No browsing history yet";
            String emptyDetail = key.equals(BOOKMARKS)
                    ? "Use the bookmark button in the toolbar or menu while viewing a page to save it here."
                    : "Pages you visit in normal tabs appear here so you can reopen them quickly.";
            if (composeChrome.showRichActions(title, richItems, emptyTitle, emptyDetail,
                    new BrowserChrome.ChoiceHandler() {
                        @Override public void onChoice(int index) { selection.onClick(null, index); }
                    })) {
                return;
            }
        }
        if (entries.isEmpty()) { toast("No saved pages yet"); return; }
        final String[] options = labels.toArray(new String[0]);
        if (composeChrome != null) {
            composeChrome.showActions(title, options, new BrowserChrome.ChoiceHandler() {
                @Override public void onChoice(int index) { selection.onClick(null, index); }
            });
        } else {
            final AlertDialog[] manager = new AlertDialog[1];
            AlertDialog.Builder builder = RudyDialogUi.builder(this);
            if (tvDevice) builder.setTitle(title);
            else builder.setCustomTitle(BrowserDialogGestures.dismissHeader(this, title,
                    () -> { if (manager[0] != null) manager[0].dismiss(); }));
            if (!remove) builder.setNeutralButton(R.string.gesture_remove_item,
                    (ignored, which) -> showSavedList(key, true));
            manager[0] = builder.setItems(options, selection)
                    .setNegativeButton(R.string.gesture_cancel, null).create();
            RudyDialogUi.showStyled(manager[0]);
            if (!tvDevice && !remove && manager[0].getListView() != null) {
                BrowserDialogGestures.revealListSwipe(manager[0].getListView(), index -> {
                    if (index >= 0 && index < entries.size())
                        confirmNativeSavedRemoval(key, entries.get(index).optString("url"), manager[0]);
                });
            }
        }
    }

    private void confirmNativeSavedRemoval(String key, String url, AlertDialog manager) {
        boolean bookmark = BOOKMARKS.equals(key);
        RudyDialogUi.showStyled(RudyDialogUi.builder(this)
                .setTitle(R.string.gesture_remove_item)
                .setMessage(bookmark ? R.string.gesture_remove_bookmark_message : R.string.gesture_remove_history_message)
                .setNegativeButton(R.string.gesture_cancel, null)
                .setPositiveButton(R.string.gesture_remove_item, (ignored, which) -> {
                    if (manager != null) manager.dismiss();
                    if (bookmark) { removeBookmark(url); showBookmarkManager(); }
                    else { removeHistoryItem(url); showHistoryManager(); }
                }).create());
    }

    private void updateUserAgent() {
        if (engine != null) engine.setDesktopMode(prefs.getBoolean(DESKTOP, false));
    }

    private void focusAddress() {
        if (composeChrome != null) {
            composeChrome.focusAddress();
            return;
        }
        address.requestFocus();
        String current = address.getText().toString().trim();
        if ("about:blank".equalsIgnoreCase(current) || current.isEmpty()) {
            address.setText("");
        } else {
            address.selectAll();
        }
        InputMethodManager input = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (input != null) input.showSoftInput(address, InputMethodManager.SHOW_IMPLICIT);
    }

    private List<BrowserChrome.ExtensionItem> buildExtensionItems(String host) {
        ExtensionSettings extSettings = new ExtensionSettings(prefs);
        List<BrowserChrome.ExtensionItem> list = new ArrayList<>();
        for (int i = 0; i < ExtensionPolicy.IDS.length; i++) {
            String id = ExtensionPolicy.IDS[i];
            String name = ExtensionPolicy.NAMES[i];
            String desc = ExtensionPolicy.DESCRIPTIONS[i];
            boolean enabled = extSettings.enabled(id);
            String rule = host == null ? "inherit" : extSettings.siteRule(id, host);
            list.add(new BrowserChrome.ExtensionItem(id, name, desc, enabled, true, rule));
        }
        return list;
    }

    private void showExtensions() {
        // Renderer capability must win over presentation. Compose is a UI shell,
        // not a WebExtension provider.
        if (engine instanceof BrowserExtensions) {
            if (activeTab == null || activeTab.privateMode) {
                toast("Manage Firefox extensions from a normal Firefox tab");
                return;
            }
            showRealFirefoxExtensions((BrowserExtensions) engine);
            return;
        }
        if (composeChrome != null) {
            String currentUrl = engine == null ? null : engine.currentUrl();
            final String host = ExtensionPolicy.host(currentUrl);
            List<BrowserChrome.ExtensionItem> items = buildExtensionItems(host);
            final ExtensionSettings extSettings = new ExtensionSettings(prefs);
            if (composeChrome.showExtensionManager(items, host, new BrowserChrome.ExtensionManagerHandler() {
                @Override public void onToggleExtension(String id, boolean enabled) {
                    extSettings.setEnabled(id, enabled);
                    if (engine != null) {
                        try { engine.reload(); } catch (RuntimeException ignored) {}
                    }
                    showExtensions();
                }
                @Override public void onSetSiteRule(String id, String rule) {
                    if (host != null) {
                        try {
                            extSettings.setSiteRule(id, host, rule);
                            if (engine != null) {
                                try { engine.reload(); } catch (RuntimeException ignored) {}
                            }
                            showExtensions();
                        } catch (IllegalArgumentException e) {
                            toast("Cannot apply rule to this host");
                        }
                    }
                }
                @Override public void onOpenUserscriptEditor() {
                    new ExtensionUi(MainActivity.this, prefs, engine).confirmUserscriptEditor();
                }
                @Override public void onOpenVideoControls() {
                    new ExtensionUi(MainActivity.this, prefs, engine).showVideoControls();
                }
                @Override public void onResetAllExtensions() {
                    composeChrome.showConfirmation(
                        "Reset extensions & scripts?",
                        "This will reset all built-in add-ons to default settings and delete all custom userscripts.",
                        "Reset",
                        new Runnable() {
                            @Override public void run() {
                                extSettings.resetAll();
                                if (engine != null) {
                                    try { engine.reload(); } catch (RuntimeException ignored) {}
                                }
                                toast("Extensions and scripts reset");
                                showExtensions();
                            }
                        }
                    );
                }
            })) {
                return;
            }
        }
        new ExtensionUi(this, prefs, engine).show();
    }

    /** Firefox's add-on store is runtime-wide, not a toggle on a private tab. */
    private boolean activeFirefoxProvider(BrowserExtensions provider) {
        return engine == provider && activeTab != null && !activeTab.privateMode
                && !activityPaused && !isFinishing() && !isDestroyed();
    }

    /** Actual Mozilla-installed addons, never the WebView add-on/scriptlet UI. */
    private void showRealFirefoxExtensions(final BrowserExtensions provider) {
        if (!activeFirefoxProvider(provider)) return;
        provider.listAddons((addons, error) -> {
            if (!activeFirefoxProvider(provider)) return;
            if (error != null) { toast(error); return; }
            final boolean staticQa = provider.hasStaticPopupQa();
            final String[] choices = new String[addons.size() + (staticQa ? 4 : 3)];
            for (int i = 0; i < addons.size(); i++) {
                BrowserExtensions.AddonInfo addon = addons.get(i);
                choices[i] = (addon.enabled ? "[ON] " : "[OFF] ") + addon.name +
                        " · " + addon.version + (addon.builtIn ? " (bundled)" : "");
            }
            choices[addons.size()] = "Install bundled Firefox test extension";
            choices[addons.size() + 1] = "Install Mozilla-signed HTTPS .xpi";
            choices[addons.size() + 2] = "Run extension action";
            if (staticQa) choices[addons.size() + 3] = "Install static popup QA (debug only)";
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this)
                            .setTitle("Firefox WebExtensions")
                            .setItems(choices, (dialog, choice) -> {
                                if (!activeFirefoxProvider(provider)) return;
                                if (choice < addons.size()) {
                                    showFirefoxAddonDetail(provider, addons.get(choice));
                                } else if (choice == addons.size()) {
                                    RudyDialogUi.showStyled(
                                            RudyDialogUi.builder(this)
                                                    .setTitle("Install bundled extension?")
                                                    .setMessage("Rudy Page Marker is an original, local Firefox " +
                                                            "WebExtension. It only marks https://example.com " +
                                                            "for testing and requests no privileged APIs.")
                                                    .setNegativeButton("Cancel", null)
                                                    .setPositiveButton("Install", (ignored, which) -> {
                                                        if (!activeFirefoxProvider(provider)) return;
                                                        provider.installBundledTestAddon((ok, msg) -> {
                                                            if (!activeFirefoxProvider(provider)) return;
                                                            toast(msg);
                                                            showRealFirefoxExtensions(provider);
                                                        });
                                                    }).create());
                                } else if (choice == addons.size() + 1) {
                                    promptSignedFirefoxXpi(provider);
                                } else if (choice == addons.size() + 2) {
                                    if (!provider.showAddonActions()) toast("No enabled action for this page. Open an HTTPS webpage first.");
                                } else if (staticQa && provider.hasStaticPopupQa()) {
                                    RudyDialogUi.showStyled(RudyDialogUi.builder(this)
                                            .setTitle("Install local static popup QA?")
                                            .setMessage("Debug-only first-party fixture. No permissions, scripts or network.")
                                            .setNegativeButton("Cancel", null)
                                            .setPositiveButton("Install", (ignored, which) -> {
                                                if (!activeFirefoxProvider(provider)) return;
                                                provider.installStaticPopupQa((ok, msg) -> {
                                                    if (!activeFirefoxProvider(provider)) return;
                                                    toast(msg); showRealFirefoxExtensions(provider);
                                                });
                                            }).create());
                                }
                            })
                            .setNegativeButton("Close", null).create());
        });
    }

    private void showFirefoxAddonDetail(final BrowserExtensions provider,
                                         final BrowserExtensions.AddonInfo addon) {
        if (!activeFirefoxProvider(provider)) return;
        String detail = "ID: " + addon.id + "\nVersion: " + addon.version +
                "\nStatus: " + (addon.enabled ? "Enabled" : "Disabled") +
                "\nAPI permissions: " + addon.requiredPermissions +
                "\nWebsite access: " + addon.requiredOrigins +
                "\nBundled: " + addon.builtIn;
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(this).setTitle(addon.name)
                        .setMessage(detail)
                        .setNegativeButton("Back", (ignored, which) -> showRealFirefoxExtensions(provider))
                        .setNeutralButton("Uninstall", (ignored, which) -> {
                            if (!activeFirefoxProvider(provider)) return;
                            RudyDialogUi.showStyled(
                                        RudyDialogUi.builder(this)
                                                .setTitle("Uninstall Firefox extension?")
                                                .setMessage(addon.name + "\n" + addon.id +
                                                        "\nThis also deletes extension-specific data.")
                                                .setNegativeButton("Cancel", null)
                                                .setPositiveButton("Uninstall", (x, y) -> {
                                                    if (!activeFirefoxProvider(provider)) return;
                                                    provider.uninstallAddon(addon.id, (ok, msg) -> {
                                                        if (!activeFirefoxProvider(provider)) return;
                                                        toast(msg);
                                                        showRealFirefoxExtensions(provider);
                                                    });
                                                }).create());
                        })
                        .setPositiveButton(addon.enabled ? "Disable" : "Enable", (ignored, which) -> {
                            if (!activeFirefoxProvider(provider)) return;
                            provider.setAddonEnabled(addon.id, !addon.enabled, (ok, msg) -> {
                                if (!activeFirefoxProvider(provider)) return;
                                toast(msg);
                                showRealFirefoxExtensions(provider);
                            });
                        }).create());
    }

    private void promptSignedFirefoxXpi(final BrowserExtensions provider) {
        if (!activeFirefoxProvider(provider)) return;
        final EditText url = new EditText(this);
        int pad = dp(12);
        url.setPadding(pad, pad, pad, pad);
        url.setSingleLine(true);
        url.setTextColor(RudyDialogUi.TEXT);
        url.setHintTextColor(RudyDialogUi.MUTED);
        url.setBackgroundDrawable(RudyDialogUi.omniboxDrawable(this, tvDevice, true));
        url.setHint("https://trusted.example/addon.xpi");
        url.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_URI);
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(this)
                        .setTitle("Install signed Firefox XPI")
                        .setMessage("Enter a trusted HTTPS .xpi URL. Mozilla will validate the " +
                                "add-on signature and its requested permissions will require " +
                                "separate approval. Chrome .crx files are not supported.")
                        .setView(url)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Review source", (ignored, which) -> {
                            if (!activeFirefoxProvider(provider)) return;
                            final String value = url.getText().toString().trim();
                            if (value.length() > 2048) { toast("Extension URL is too long"); return; }
                            final String host;
                            try {
                                java.net.URI uri = new java.net.URI(value);
                                host = uri.getHost();
                                if (!"https".equalsIgnoreCase(uri.getScheme()) ||
                                        host == null || host.isEmpty() || uri.getRawUserInfo() != null ||
                                        uri.getFragment() != null || uri.getPath() == null ||
                                        !uri.getPath().toLowerCase(java.util.Locale.ROOT).endsWith(".xpi")) {
                                    toast("Direct HTTPS .xpi URL required");
                                    return;
                                }
                            } catch (java.net.URISyntaxException invalid) {
                                toast("Direct HTTPS .xpi URL required");
                                return;
                            }
                            RudyDialogUi.showStyled(
                                    RudyDialogUi.builder(this)
                                            .setTitle("Trust this extension source?")
                                            .setMessage("Domain: " + host + "\nFull URL: " + value +
                                                    "\n\nOnly install from a publisher you trust.")
                                            .setNegativeButton("Cancel", null)
                                            .setPositiveButton("Continue", (x, y) -> {
                                                if (!activeFirefoxProvider(provider)) return;
                                                provider.installSignedXpi(value, (ok, msg) -> {
                                                    if (!activeFirefoxProvider(provider)) return;
                                                    toast(msg);
                                                    showRealFirefoxExtensions(provider);
                                                });
                                            }).create());
                        }).create());
    }

    private void toggleCursorMode() {
        if (!tvDevice) {
            toast("Remote pointer is only needed on TV devices");
            return;
        }
        if (engine == null) return;
        cursorMode = !cursorMode;
        updateNativeToolbarState();
        cursorOverlay.setVisibility(cursorMode ? View.VISIBLE : View.GONE);
        if (cursorMode) {
            cursorOverlay.post(new Runnable() {
                @Override public void run() { cursorOverlay.recenter(); }
            });
            status.setText(R.string.chrome_remote_hint);
        } else {
            status.setText(engine.name() + "  •  " + getString(R.string.chrome_tv_hint));
        }
        engine.view().requestFocus();
    }

    private void moveCursor(int dx, int dy) {
        int px = dp(44);
        int margin = dp(12);
        cursorOverlay.place(
                CursorPolicy.move(cursorOverlay.cursorX(), dx, px,
                        cursorOverlay.getWidth(), margin),
                CursorPolicy.move(cursorOverlay.cursorY(), dy, px,
                        cursorOverlay.getHeight(), margin));
    }

    private void tapCursor() {
        if (engine == null || cursorOverlay.getWidth() == 0) return;
        View target = engine.view();
        long now = SystemClock.uptimeMillis();
        int x = cursorOverlay.cursorX();
        int y = cursorOverlay.cursorY();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 50, MotionEvent.ACTION_UP, x, y, 0);
        try {
            target.dispatchTouchEvent(down);
            target.dispatchTouchEvent(up);
        } finally {
            down.recycle();
            up.recycle();
        }
    }

    /** Frequent page actions first; advanced settings stay out of the main browser UI. */
    private void showProfileManager() {
        if (clearingBrowserData) return;
        new BrowserProfileUi(this, profiles, this::switchProfile).show();
    }

    private void switchProfile(BrowserProfile target) {
        if (clearingBrowserData || target.id.equals(profiles.active().id)) return;
        if (!target.isDefault() && !WebProfileApi.supported()) {
            toast(getString(R.string.profile_unavailable));
            return;
        }
        SharedPreferences targetPrefs = profiles.preferences(target.id);
        BrowserTab candidate = new BrowserTab();
        try {
            EngineFactory.Selection prepared = target.isDefault()
                    ? EngineFactory.create(this, targetPrefs.getString(ENGINE, EngineDelivery.defaultPreference()),
                            targetPrefs.getBoolean(DESKTOP, false), guardedEvents(candidate))
                    : EngineFactory.createProfile(this, target.id,
                            targetPrefs.getBoolean(DESKTOP, false), guardedEvents(candidate));
            candidate.browser = prepared.engine;
            candidate.reason = prepared.reason;
        } catch (RuntimeException | LinkageError failure) {
            toast(getString(R.string.profile_switch_failed));
            return;
        }
        persistTabs();
        try { profiles.select(target.id); }
        catch (IllegalStateException failure) {
            candidate.browser.destroy();
            toast(getString(R.string.profile_save_failed));
            return;
        }
        restoringSession = true;
        try {
            if (popupDialog != null) popupDialog.dismiss();
            if (downloadDialog != null) downloadDialog.dismiss();
            clearAllTabSessions();
            prefs = targetPrefs;
            if (composeChrome != null) composeChrome.setDarkTheme(isDarkThemeEffective());
            if (composeHome != null) {
                composeHome.setProfilePreferences(prefs);
                composeHome.setDarkTheme(isDarkThemeEffective());
            }
            attachPreparedTab(candidate, null);
            restorePersistedTabs();
        } finally {
            restoringSession = false;
        }
        persistTabs();
        toast(getString(R.string.profile_active, target.name));
    }

    private void showMenu() {
        final String url = engine == null ? null : engine.currentUrl();
        final boolean bookmarked = UrlTools.isWebUrl(url) && isBookmarked(url);
        final String[] options = {
                getString(R.string.chrome_reload),
                getString(R.string.chrome_home),
                getString(R.string.chrome_forward),
                getString(R.string.chrome_tabs, tabs.size()),
                getString(bookmarked ? R.string.chrome_bookmark_saved : R.string.chrome_bookmark),
                (engine instanceof BrowserExtensions ? "Firefox WebExtensions" :
                        getString(R.string.chrome_webview_ext, new ExtensionSettings(prefs).enabledCount())),
                getString(R.string.chrome_bookmarks),
                getString(R.string.chrome_history),
                getString(R.string.chrome_downloads),
                getString(R.string.chrome_find),
                getString(R.string.chrome_about),
                getString(R.string.chrome_settings),
                getString(R.string.profile_menu, profiles.active().name),
                "Local MCP"
        };
        final DialogInterface.OnClickListener selection = new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0: if (engine != null) engine.reload(); break;
                            case 1: home(); break;
                            case 2: if (engine != null && engine.canGoForward())
                                        engine.goForward(); break;
                            case 3: showBrowserTabs(); break;
                            case 4: toggleBookmark(); break;
                            case 5: showExtensions(); break;
                            case 6: showBookmarkManager(); break;
                            case 7: showHistoryManager(); break;
                            case 8: showSystemDownloads(); break;
                            case 9: showFindInPage(); break;
                            case 10: showAboutDialog(); break;
                            case 11: showSettingsDialog(); break;
                            case 12: showProfileManager(); break;
                            case 13: showLocalMcp(); break;
                        }
                    }
                };
        if (composeChrome != null) {
            composeChrome.showActions("Rudy Browser", options, new BrowserChrome.ChoiceHandler() {
                @Override public void onChoice(int index) { selection.onClick(null, index); }
            });
        } else {
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this).setTitle("Rudy Browser")
                            .setItems(options, selection).setNegativeButton(R.string.chrome_close, null).create());
        }
    }

    private void showSystemDownloads() {
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(this)
                        .setTitle("Saved downloads")
                        .setMessage("System WebView downloads appear in Android Downloads. " +
                                "GeckoView files are saved to the folder you chose in the " +
                                "Android document picker. Rudy Browser does not silently " +
                                "collect files or open downloaded installers.")
                        .setNegativeButton("Close", null)
                        .setPositiveButton("Open Android Downloads", (ignored, which) -> {
                            try {
                                startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
                            } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
                                toast("No downloads app is available on this device");
                            }
                        }).create());
    }

    private void showFindInPage() {
        if (engine == null || !UrlTools.isWebUrl(engine.currentUrl())) {
            toast("Open a website before finding page text");
            return;
        }
        final BrowserEngine target = engine;
        final EditText search = new EditText(this);
        int pad = dp(12);
        search.setPadding(pad, pad, pad, pad);
        search.setSingleLine(true);
        search.setTextColor(RudyDialogUi.TEXT);
        search.setHintTextColor(RudyDialogUi.MUTED);
        search.setBackgroundDrawable(RudyDialogUi.omniboxDrawable(this, tvDevice, true));
        search.setHint("Text to find");
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        search.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(256)});
        final AlertDialog dialog = RudyDialogUi.builder(this)
                .setTitle("Find in page")
                .setView(search)
                .setNegativeButton("Done", (ignored, which) -> target.clearFindInPage())
                .setNeutralButton("Previous", null)
                .setPositiveButton("Find / Next", null).create();
        // A local action class avoids java.util.function.Consumer, absent
        // from Android 4.4's boot classpath without core-library desugaring.
        final class FindAction {
            void run(boolean backwards) {
                if (engine != target || !UrlTools.isWebUrl(target.currentUrl())) {
                    dialog.dismiss();
                    return;
                }
                String query = search.getText().toString();
                if (query.trim().isEmpty()) {
                    search.setError("Enter text");
                    return;
                }
                if (!target.findInPage(query, backwards, (current, total) ->
                        dialog.setTitle(total == 0 ? "No matches" :
                                "Find in page • " + current + "/" + total)))
                    search.setError("Search not supported by this engine");
            }
        }
        final FindAction find = new FindAction();
        dialog.setOnShowListener(ignored -> {
            RudyDialogUi.styleShownDialog(dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v ->
                    find.run(false));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                    find.run(true));
            search.requestFocus();
        });
        dialog.setOnDismissListener(ignored -> target.clearFindInPage());
        dialog.show();
    }

    private String pdfUnavailableReason() {
        String pageReason = PdfAvailability.pageReason(
                homeRequested || (activeTab != null && activeTab.home),
                engine == null ? null : engine.currentUrl());
        if (pageReason != null) return pageReason;
        return engine.pdfUnavailableReason();
    }

    private void saveCurrentPagePdf() {
        String reason = pdfUnavailableReason();
        if (reason != null) { toast(reason); return; }
        if (!engine.savePagePdf()) toast("Could not open PDF export. Try again.");
    }

    private BrowserChrome.ToolsState buildToolsState() {
        String currentUrl = engine == null ? "" : engine.currentUrl();
        String currentHost = ExtensionPolicy.host(currentUrl);
        String engineName = engine == null ? "System WebView" : engine.name();
        boolean desktop = prefs.getBoolean(DESKTOP, false);
        boolean darkTheme = prefs.getBoolean(DARK_THEME, true);
        String pdfReason = pdfUnavailableReason();
        boolean canSavePdf = pdfReason == null;
        boolean hasSitePermissions = engine != null && "Firefox GeckoView".equals(engine.name());
        return new BrowserChrome.ToolsState(
                currentUrl,
                currentHost,
                engineName,
                desktop,
                darkTheme,
                tvDevice,
                cursorMode,
                canSavePdf,
                hasSitePermissions,
                profiles.active().name,
                pdfReason
        );
    }

    private void showToolsManager() {
        if (composeChrome != null) {
            BrowserChrome.ToolsState state = buildToolsState();
            if (composeChrome.showToolsManager(state, new BrowserChrome.ToolsHandler() {
                @Override public void onManageProfiles() { showProfileManager(); }
                @Override public void onLocalMcp() { showLocalMcp(); }
                @Override public void onZoomIn() {
                    if (engine != null) engine.zoomIn();
                }
                @Override public void onZoomOut() {
                    if (engine != null) engine.zoomOut();
                }
                @Override public void onScrollDown() {
                    if (engine == null || !engine.scrollPage(true)) toast("Scrolling unavailable");
                }
                @Override public void onScrollUp() {
                    if (engine == null || !engine.scrollPage(false)) toast("Scrolling unavailable");
                }
                @Override public void onSavePdf() {
                    saveCurrentPagePdf();
                }
                @Override public void onFindInPage() {
                    showFindInPage();
                }
                @Override public void onSitePermissions() {
                    if (engine == null || !engine.showSitePermissions())
                        toast("Site permissions are available for Gecko HTTPS pages");
                }
                @Override public void onVideoControls() {
                    new ExtensionUi(MainActivity.this, prefs, engine).showVideoControls();
                }
                @Override public void onChangeEngine() {
                    chooseEngine();
                }
                @Override public void onToggleDesktop(boolean enabled) {
                    prefs.edit().putBoolean(DESKTOP, enabled).apply();
                    updateUserAgent();
                    if (engine != null) engine.reload();
                    toast(enabled ? "Desktop mode enabled" : "Desktop mode disabled");
                    showToolsManager();
                }
                @Override public void onToggleDarkMode(boolean enabled) {
                    prefs.edit().putBoolean(DARK_THEME, enabled).apply();
                    if (composeChrome != null) composeChrome.setDarkTheme(enabled);
                    if (composeHome != null) composeHome.setDarkTheme(enabled);
                    toast(enabled ? "Dark browser chrome enabled" : "Light browser chrome enabled");
                    showToolsManager();
                }
                @Override public void onTogglePointerMode() {
                    if (tvDevice) {
                        toggleCursorMode();
                        showToolsManager();
                    } else {
                        toast("Remote pointer is only for Android TV");
                    }
                }
                @Override public void onClearBrowsingData() {
                    confirmClear();
                }
                @Override public void onShowMemoryAndTabs() {
                    showMemoryAndTabs();
                }
                @Override public void onFocusAddress() {
                    focusAddress();
                }
            })) {
                return;
            }
        }
        showToolsMenu();
    }

    private void showToolsMenu() {
        final boolean desktop = prefs.getBoolean(DESKTOP, false);
        final String mode = prefs.getString(ENGINE, EngineDelivery.defaultPreference());
        final boolean hiddenRequest = EnginePolicy.CHROMIUM.equals(mode) &&
                !EngineFactory.available(this, EnginePolicy.CHROMIUM);
        final String[] options = {
                "Enter address or search",
                (hiddenRequest ? "Browser engine: " : "Browser engine request: " + mode + " (actual: ") +
                        (engine == null ? "unavailable" : engine.name()) + (hiddenRequest ? "" : ")"),
                desktop ? "Desktop mode: ON" : "Desktop mode: OFF",
                "Zoom in",
                "Zoom out",
                "Remove a saved bookmark",
                "HTML5 video playback controls",
                tvDevice ? (cursorMode ? "Remote pointer: ON" : "Remote pointer: OFF")
                        : "Remote pointer (Android TV only)",
                "Clear browsing data",
                "About Rudy Browser",
                "Site permissions for current page",
                "Save page as PDF",
                "Scroll page down",
                "Scroll page up",
                "Memory and inactive tabs",
                prefs.getBoolean(DARK_THEME, true) ?
                        "Modern touch theme: DARK" : "Modern touch theme: LIGHT",
                getString(R.string.profile_menu, profiles.active().name),
                "Local MCP"
        };
        final DialogInterface.OnClickListener selection = new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0: focusAddress(); break;
                            case 1: chooseEngine(); break;
                            case 2:
                                prefs.edit().putBoolean(DESKTOP, !desktop).apply();
                                updateUserAgent();
                                if (engine != null) engine.reload();
                                toast(desktop ? "Desktop mode disabled" : "Desktop mode enabled");
                                break;
                            case 3: if (engine != null) engine.zoomIn(); break;
                            case 4: if (engine != null) engine.zoomOut(); break;
                            case 5: showSavedList(BOOKMARKS, true); break;
                            case 6: new ExtensionUi(MainActivity.this, prefs, engine)
                                    .showVideoControls(); break;
                            case 7: if (tvDevice) toggleCursorMode();
                                    else toast("Remote pointer is only for Android TV");
                                    break;
                            case 8: confirmClear(); break;
                            case 12:
                                if (engine == null || !engine.scrollPage(true))
                                    toast("Scrolling unavailable");
                                break;
                            case 13:
                                if (engine == null || !engine.scrollPage(false))
                                    toast("Scrolling unavailable");
                                break;
                            case 14: showMemoryAndTabs(); break;
                            case 16: showProfileManager(); break;
                            case 17: showLocalMcp(); break;
                            case 15:
                                boolean dark = !prefs.getBoolean(DARK_THEME, true);
                                prefs.edit().putBoolean(DARK_THEME, dark).apply();
                                if (composeChrome != null) composeChrome.setDarkTheme(dark);
                                if (composeHome != null) composeHome.setDarkTheme(dark);
                                toast(dark ? "Dark browser chrome enabled" :
                                        "Light browser chrome enabled");
                                break;
                            case 11:
                                saveCurrentPagePdf();
                                break;
                            case 10:
                                if (engine == null || !engine.showSitePermissions())
                                    toast("Site permissions are available for Gecko HTTPS pages");
                                break;
                            case 9: showAboutDialog(); break;
                        }
                    }
                };
        if (composeChrome != null) {
            composeChrome.showActions("Browser tools", options, new BrowserChrome.ChoiceHandler() {
                @Override public void onChoice(int index) { selection.onClick(null, index); }
            });
        } else {
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this).setTitle("Browser tools")
                            .setItems(options, selection)
                            .setNegativeButton("Back", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface dialog, int which) {
                                    showMenu();
                                }
                            }).create());
        }
    }

    private void showLocalMcp() {
        if (activityPaused) return;
        final BrowserTab owner = activeTab;
        localMcp.show(this, new LocalMcpPanel.BrowserContext() {
            @Override public LocalMcpPanel.Page candidate() {
                if (!canOpenNavigation() || homeRequested) return null;
                String origin = LocalMcpProtocol.reviewableOrigin(engine.currentUrl());
                return origin == null ? null : new LocalMcpPanel.Page(origin, owner, owner.navigationSequence);
            }
            @Override public boolean canOpenNavigation() {
                return !activityPaused && owner != null && activeTab == owner && !owner.privateMode
                        && engine != null && !pageLoading;
            }
            @Override public void openNavigation(String reviewedUrl) {
                if (canOpenNavigation() && reviewedUrl != null
                        && reviewedUrl.equals(LocalMcpProtocol.reviewableNavigation(reviewedUrl))) {
                    open(reviewedUrl);
                }
            }
        });
    }

    private void showAboutDialog() {
        String activeEngine = engine == null ? "Unavailable" : engine.name();
        String detail = (engineReason == null ? "Active renderer verified at startup." : engineReason) +
                " Modern embedded Chromium requires Android 10+ and a bundled Chromium provider. " +
                "This build uses its configured renderer unless that independent engine is provided.";
        boolean allowHttp = BrowserNetworkPolicy.allowHttpForFlavor(BuildConfig.FLAVOR);
        if (composeChrome != null && composeChrome.showAbout(
                "Rudy Browser",
                BuildConfig.VERSION_NAME,
                BuildConfig.APPLICATION_ID,
                BuildConfig.FLAVOR,
                Build.VERSION.SDK_INT,
                activeEngine,
                detail,
                allowHttp,
                tabs.size())) {
            return;
        }
        RudyDialogUi.showStyled(
                RudyDialogUi.builder(MainActivity.this)
                        .setTitle("About Rudy Browser")
                        .setMessage("Version: " + BuildConfig.VERSION_NAME +
                                "\nPackage: " + BuildConfig.APPLICATION_ID +
                                "\nFlavor: " + BuildConfig.FLAVOR +
                                "\nAndroid API: " + Build.VERSION.SDK_INT +
                                "\nActive engine: " + activeEngine +
                                "\nOpen tabs: " + tabs.size() +
                                "\nHTTP policy: " + (allowHttp ? "HTTP allowed (legacy)" : "HTTPS-only") +
                                "\n\n" + detail)
                        .setPositiveButton("OK", null).create());
    }

    /** Explicit resource reclamation: never discard unsaved forms silently. */
    private void showMemoryAndTabs() {
        final int inactive = Math.max(0, tabs.size() - (activeTab == null ? 0 : 1));
        String memory = "Unavailable";
        try {
            android.app.ActivityManager manager = (android.app.ActivityManager)
                    getSystemService(Context.ACTIVITY_SERVICE);
            if (manager != null) {
                android.os.Debug.MemoryInfo[] process =
                        manager.getProcessMemoryInfo(new int[]{android.os.Process.myPid()});
                if (process != null && process.length == 1)
                    memory = process[0].getTotalPss() / 1024 + " MiB";
            }
        } catch (RuntimeException unsupported) {
            // No private URLs, process IDs, or crash diagnostics in UI errors.
        }
        String details = "Open tabs: " + tabs.size() +
                "\nInactive tabs: " + inactive +
                "\nApp main-process memory (PSS): " + memory +
                "\n\nFirefox Gecko content subprocesses are not included " +
                "in this single-process figure. Inactive tab renderers stay " +
                "paused to preserve unsaved form state. You may explicitly " +
                "close them to reclaim their memory.";
        final AlertDialog.Builder dialog = RudyDialogUi.builder(this)
                .setTitle("Memory and browser tabs")
                .setMessage(details)
                .setNegativeButton("Back", null);
        if (inactive > 0) dialog.setPositiveButton("Close inactive tabs",
                (ignored, which) -> RudyDialogUi.showStyled(
                        RudyDialogUi.builder(MainActivity.this)
                                .setTitle("Close " + inactive + " inactive tabs?")
                                .setMessage("Inactive pages and unsaved form input will be lost. " +
                                        "The current page and its session remain open.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Close inactive tabs", (d, button) -> {
                                    final BrowserTab keep = activeTab;
                                    for (int i = tabs.size() - 1; i >= 0; i--) {
                                        if (tabs.get(i) != keep) closeBrowserTab(i);
                                    }
                                    toast("Inactive browser tabs closed");
                                }).create()));
        RudyDialogUi.showStyled(dialog.create());
    }

    private boolean switchEngineExplicit(String preference, String restoreUrl) {
        if (!profiles.active().isDefault() || clearingBrowserData ||
                !EngineFactory.available(this, preference)) return false;
        // Prove the requested renderer can initialize before replacing the old one.
        BrowserTab candidate = prepareBrowserTab(preference, false, true);
        if (candidate == null) return false;
        if (!prefs.edit().putString(ENGINE, preference).commit()) {
            candidate.browser.destroy();
            return false;
        }
        if (engine != null && activeTab != null && !activeTab.privateMode &&
                !activeTab.crashed && engine.name().equals(candidate.browser.name())) {
            candidate.browser.destroy();
            engineReason = candidate.reason;
            return true; // Same available engine: retain all live tabs and forms.
        }
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        cursorMode = false;
        pageLoading = false;
        pageProgress = 0;
        if (cursorOverlay != null) cursorOverlay.setVisibility(View.GONE);
        clearAllTabSessions();
        attachPreparedTab(candidate, restoreUrl);
        recoveryAttempts = 0;
        return true;
    }

    private void chooseEngine() {
        if (!profiles.active().isDefault()) {
            toast(getString(R.string.profile_engine_locked));
            return;
        }
        final boolean chromiumAvailable = EngineFactory.available(this, EnginePolicy.CHROMIUM);
        final String[] values = EnginePolicy.visibleChoices(chromiumAvailable);
        final String[] labels = new String[values.length];
        final String[] notes = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            switch (values[i]) {
                case EnginePolicy.AUTO:
                    labels[i] = chromiumAvailable ? "Automatic (GeckoView / Chromium / WebView)"
                            : "Automatic (GeckoView / WebView)";
                    notes[i] = "Selects the best available engine on this device";
                    break;
                case EnginePolicy.GECKO:
                    labels[i] = "Firefox GeckoView";
                    notes[i] = "Mozilla Gecko engine with Firefox WebExtensions (Gecko build)";
                    break;
                case EnginePolicy.CHROMIUM:
                    labels[i] = "Standalone Chromium";
                    notes[i] = "Independent packaged Chromium engine";
                    break;
                default:
                    labels[i] = "System WebView";
                    notes[i] = "Built-in Android System WebView";
                    break;
            }
        }
        final String current = prefs.getString(ENGINE, EngineDelivery.defaultPreference());
        final String actual = engine == null ? "unavailable" : engine.name();
        final boolean[] available = new boolean[values.length];
        for (int i = 0; i < values.length; i++) {
            available[i] = EngineFactory.available(this, values[i]);
            if (!available[i] && EnginePolicy.GECKO.equals(values[i]) && EngineDelivery.canOffer(this)) {
                labels[i] += " (install optional engine)";
                notes[i] = "Install through Android feature delivery; current engine stays active.";
            } else if (!available[i]) {
                labels[i] += " (not installed in this build)";
                notes[i] += ". Not available in this APK/device.";
            }
        }
        final DialogInterface.OnClickListener selection = new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int index) {
                        if (index < 0 || index >= values.length) return;
                        if (!available[index]) {
                            if (EnginePolicy.GECKO.equals(values[index]) && EngineDelivery.canOffer(MainActivity.this)) {
                                engineDelivery.offer(MainActivity.this);
                                return;
                            }
                            toast(getString(R.string.engine_unavailable, labels[index]));
                            return;
                        }
                        final String next = values[index];
                        // A user may switch engines, but private URLs are never
                        // transferred into a normal, persistent renderer.
                        final String url = !BrowserSessionPolicy.canTransferUrl(activeTab != null && activeTab.privateMode)
                                ? null : engine == null ? null : engine.currentUrl();
                        final Runnable apply = () -> {
                            if (switchEngineExplicit(next, url)) {
                                toast(getString(R.string.engine_active, engine.name()));
                            } else {
                                toast(getString(R.string.engine_switch_failed));
                            }
                        };
                        if (tabs.size() > 1 && (EnginePolicy.AUTO.equals(next) || !EnginePolicy.matchesActual(next, actual))) {
                            String msg = "This closes the other " + (tabs.size() - 1) +
                                    " tab sessions. Cookies, history and site permissions " +
                                    "are not transferred between GeckoView and WebView.";
                            if (composeChrome != null) {
                                composeChrome.showConfirmation(
                                        "Switch rendering engine for all tabs?",
                                        msg,
                                        "Switch and close other tabs",
                                        apply);
                            } else {
                                RudyDialogUi.showStyled(
                                        RudyDialogUi.builder(MainActivity.this)
                                                .setTitle("Switch rendering engine for all tabs?")
                                                .setMessage(msg)
                                                .setNegativeButton("Cancel", null)
                                                .setPositiveButton("Switch and close other tabs",
                                                        (ignored, which) -> apply.run()).create());
                            }
                        } else {
                            apply.run();
                        }
                    }
                };
        if (composeChrome != null) {
            List<BrowserChrome.ActionItem> items = new ArrayList<>();
            for (int i = 0; i < labels.length; i++) {
                items.add(new BrowserChrome.ActionItem(labels[i], notes[i], available[i] && values[i].equals(current) && EnginePolicy.matchesActual(values[i], actual)));
            }
            if (composeChrome.showRichActions(getString(R.string.engine_active, actual), items,
                    "No rendering engines available", "Check device WebView installation.",
                    new BrowserChrome.ChoiceHandler() {
                        @Override public void onChoice(int index) { selection.onClick(null, index); }
                    })) {
                return;
            }
            composeChrome.showActions(getString(R.string.engine_active, actual), labels, new BrowserChrome.ChoiceHandler() {
                @Override public void onChoice(int index) { selection.onClick(null, index); }
            });
        } else {
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this).setTitle(getString(R.string.engine_active, actual))
                            .setItems(labels, selection).setNegativeButton("Cancel", null).create());
        }
    }

    private void clearBrowsingDataNow() {
        if (clearingBrowserData || profiles.list().size() > 1 || !profiles.healthy()) return;
        clearingBrowserData = true;
        // A Gecko runtime owns shared storage; other Gecko tabs will be closed.
        List<BrowserEngine> clearing = new ArrayList<>();
        boolean geckoAdded = false;
        for (BrowserTab tab : tabs) {
            if (tab.browser == null) continue;
            if ("Firefox GeckoView".equals(tab.browser.name())) {
                if (geckoAdded) continue;
                geckoAdded = true;
            }
            clearing.add(tab.browser);
        }
        if (clearing.isEmpty()) { finishClearBrowsingData(false); return; }
        final int[] pending = {clearing.size()};
        final boolean[] completed = {true};
        // Close every other GeckoSession before the Gecko runtime clears storage.
        BrowserEngine geckoOwner = null;
        for (BrowserEngine browser : clearing)
            if ("Firefox GeckoView".equals(browser.name())) geckoOwner = browser;
        if (geckoOwner != null) for (BrowserTab tab : tabs) {
            if (tab.browser != geckoOwner && tab.browser != null &&
                    "Firefox GeckoView".equals(tab.browser.name()))
                tab.browser.destroy();
        }
        status.setText("Clearing browser storage…");
        for (BrowserEngine browser : clearing) {
            browser.clearBrowsingDataWithResult(ok -> runOnUiThread(() -> {
                completed[0] &= ok;
                if (--pending[0] == 0) finishClearBrowsingData(completed[0]);
            }));
        }
    }

    private void finishClearBrowsingData(boolean completed) {
        if (!clearingBrowserData || isFinishing() || isDestroyed()) return;
        prefs.edit().remove(HISTORY).remove(RESTORE_TABS).remove(RESTORE_SELECTED).apply();
        clearAllTabSessions();
        clearingBrowserData = false;
        createBrowserTab(prefs.getString(ENGINE, EngineDelivery.defaultPreference()), null);
        toast(completed ? "Browser clear APIs completed; old tabs closed"
                : "Some browser data could not be cleared; check storage and retry");
    }

    private void confirmClear() {
        // Existing all-engine cache clear APIs include shared resources. With profiles
        // present, use history manager or confirmed profile deletion instead.
        if (profiles.list().size() > 1 || !profiles.healthy()) {
            toast(getString(R.string.profile_clear_restricted));
            return;
        }
        final String title = "Clear browsing data?";
        final String detail = "Closes all tabs and requests deletion of browser cache, " +
                "history, cookies and web storage. Waits for renderer callbacks; " +
                "storage erasure cannot be independently guaranteed. Bookmarks stay saved.";
        if (composeChrome != null) {
            composeChrome.showConfirmation(title, detail, "Clear data", new Runnable() {
                @Override public void run() { clearBrowsingDataNow(); }
            });
        } else {
            RudyDialogUi.showStyled(
                    RudyDialogUi.builder(this).setTitle(title).setMessage(detail)
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Clear", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface dialog, int which) {
                                    clearBrowsingDataNow();
                                }
                            }).create());
        }
    }

    /** All user-triggered new-window links require an explicit human choice. */
    private void confirmPopup(String openerUrl, final String destinationUrl) {
        if (BrowserNetworkPolicy.blocksCleartext(destinationUrl,
                BrowserNetworkPolicy.allowHttpForFlavor(BuildConfig.FLAVOR))) {
            toast("Blocked an unencrypted HTTP popup");
            return;
        }
        if (!PopupPolicy.isPreviewable(destinationUrl)) {
            toast("Unsafe popup destination blocked");
            return;
        }
        if (popupDialog != null && popupDialog.isShowing()) {
            toast("Another popup was blocked while a decision is pending");
            return;
        }
        final BrowserEngine requestingEngine = engine;
        final BrowserTab requestingTab = activeTab;
        final String requestingUrl = requestingEngine == null ? null : requestingEngine.currentUrl();
        final long requestingSequence = requestingTab == null ? -1
                : requestingTab.navigationSequence;
        final boolean privatePopup = BrowserSessionPolicy.popupMustStayPrivate(
                activeTab != null && activeTab.privateMode);
        if (privatePopup && PopupPolicy.usesPlainHttp(destinationUrl)) {
            toast("Private tabs only open HTTPS popups");
            return;
        }
        // Show the actual engine URL, not a website-supplied opener string.
        String opener = PopupPolicy.isPreviewable(requestingUrl) ? requestingUrl : "Browser home";
        final Runnable approvePopup = () -> {
            if (!BrowserSessionPolicy.popupApprovalCurrent(
                    activeTab == requestingTab && engine == requestingEngine,
                    requestingSequence,
                    requestingTab == null ? -1 : requestingTab.navigationSequence,
                    requestingUrl,
                    requestingEngine == null ? null : requestingEngine.currentUrl())) {
                toast("Popup expired because the originating page changed");
                return;
            }
            createBrowserTab(privatePopup ? EnginePolicy.GECKO :
                    profiles.active().isDefault() ? prefs.getString(ENGINE, EngineDelivery.defaultPreference()) : EnginePolicy.WEBVIEW,
                    destinationUrl, privatePopup);
        };
        StringBuilder warningBuilder = new StringBuilder();
        if (PopupPolicy.mightInstallSoftware(destinationUrl))
            warningBuilder.append("The link looks like an installer or executable.");
        if (PopupPolicy.usesPlainHttp(destinationUrl)) {
            if (warningBuilder.length() > 0) warningBuilder.append(" ");
            warningBuilder.append("The destination does not use HTTPS.");
        }
        String warning = warningBuilder.length() > 0 ? warningBuilder.toString() : null;
        if (composeChrome != null && composeChrome.showSecurityConfirmation(
                "Open this new-tab link?",
                "Approved popup links open in a separate tab after human consent. Block this popup unless you trust the link.",
                opener,
                PopupPolicy.host(destinationUrl) + "\n" + destinationUrl,
                warning,
                "Block",
                "Open link",
                warning != null,
                approvePopup)) {
            return;
        }
        StringBuilder details = new StringBuilder("Opened from:\n").append(opener)
                .append("\n\nDestination domain:\n").append(PopupPolicy.host(destinationUrl))
                .append("\n\nFull destination link:\n").append(destinationUrl)
                .append("\n\nApproved popup links open in a separate tab after human consent.");
        if (PopupPolicy.mightInstallSoftware(destinationUrl))
            details.append("\n\nWARNING: The link looks like an installer/executable.");
        if (PopupPolicy.usesPlainHttp(destinationUrl))
            details.append("\n\nWARNING: The destination does not use HTTPS.");
        details.append("\n\nBlock this popup unless you trust the link.");
        final AlertDialog dialog = RudyDialogUi.builder(this)
                .setTitle("Open this new-tab link?")
                .setMessage(details.toString())
                .setNegativeButton("Block", null)
                .setPositiveButton("Open link", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface ignored, int which) {
                        approvePopup.run();
                    }
                }).create();
        popupDialog = dialog;
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface ignored) {
                if (popupDialog == dialog) popupDialog = null;
            }
        });
        RudyDialogUi.showStyled(dialog);
        // On a TV remote, the initial focus is always the safe choice.
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }

    /** Prevent drive-by APK and other automatic downloads even after a popup approval. */
    private void download(final String url, final String userAgent,
                          final String contentDisposition, final String mimeType) {
        if (BrowserNetworkPolicy.blocksCleartextDownload(url)) {
            toast("Downloads over unencrypted HTTP are blocked in all builds");
            return;
        }
        if (!PopupPolicy.isPreviewable(url)) {
            toast("Unsafe download URL blocked");
            return;
        }
        if (downloadDialog != null && downloadDialog.isShowing()) {
            toast("Another download was blocked while a decision is pending");
            return;
        }
        // Bind approval to the original active tab and navigation. Website
        // redirects or tab switches invalidate a pending download consent.
        final BrowserTab requestingTab = activeTab;
        final BrowserEngine requestingEngine = engine;
        final String requestingUrl = requestingEngine == null ? null : requestingEngine.currentUrl();
        final long requestingSequence = requestingTab == null ? -1 : requestingTab.navigationSequence;
        if (!PopupPolicy.isPreviewable(requestingUrl)) {
            toast("Download blocked: originating page unavailable");
            return;
        }
        String guessed = URLUtil.guessFileName(url, contentDisposition, mimeType);
        // Content-Disposition is untrusted. Limit its filename before displaying
        // a TV consent dialog or passing the name to Android DownloadManager.
        final String filename = BrowserDownloadPolicy.safeFilename(guessed);
        final Runnable approveDownload = () -> {
            if (!BrowserSessionPolicy.downloadApprovalCurrent(
                    activeTab == requestingTab && engine == requestingEngine,
                    requestingSequence,
                    requestingTab == null ? -1 : requestingTab.navigationSequence,
                    requestingUrl,
                    requestingEngine == null ? null : requestingEngine.currentUrl())) {
                toast("Download expired because the originating page changed");
                return;
            }
            enqueueDownload(url, userAgent, mimeType, filename);
        };
        boolean installerRisk = PopupPolicy.mightInstallSoftware(url) ||
                PopupPolicy.mightInstallSoftware("https://example.invalid/" + filename) ||
                (mimeType != null && mimeType.toLowerCase(java.util.Locale.US)
                        .contains("android.package-archive"));
        StringBuilder warningBuilder = new StringBuilder();
        if (installerRisk) warningBuilder.append("Possible installer. Never install untrusted APKs.");
        if (PopupPolicy.usesPlainHttp(url)) {
            if (warningBuilder.length() > 0) warningBuilder.append(" ");
            warningBuilder.append("Download source is not HTTPS.");
        }
        String warning = warningBuilder.length() > 0 ? warningBuilder.toString() : null;
        if (composeChrome != null && composeChrome.showSecurityConfirmation(
                "Allow file download?",
                "Nothing downloads without your approval.",
                filename,
                url,
                warning,
                "Block",
                "Download",
                warning != null,
                approveDownload)) {
            return;
        }
        StringBuilder details = new StringBuilder("File:\n").append(filename)
                .append("\n\nSource link:\n").append(url);
        if (installerRisk)
            details.append("\n\nWARNING: Possible installer. Never install untrusted APKs.");
        if (PopupPolicy.usesPlainHttp(url))
            details.append("\n\nWARNING: Download source is not HTTPS.");
        details.append("\n\nNothing downloads without your approval.");
        final AlertDialog dialog = RudyDialogUi.builder(this)
                .setTitle("Allow file download?")
                .setMessage(details.toString())
                .setNegativeButton("Block", null)
                .setPositiveButton("Download", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface ignored, int which) {
                        approveDownload.run();
                    }
                }).create();
        downloadDialog = dialog;
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface ignored) {
                if (downloadDialog == dialog) downloadDialog = null;
            }
        });
        RudyDialogUi.showStyled(dialog);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }

    private void enqueueDownload(String url, String userAgent, String mimeType, String name) {
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle(name);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (mimeType != null) request.setMimeType(mimeType);
            if (userAgent != null) request.addRequestHeader("User-Agent", userAgent);
            String cookie = engine == null ? null : engine.cookieHeader(url);
            if (cookie != null && !cookie.isEmpty()) request.addRequestHeader("Cookie", cookie);
            request.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, name);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) { toast("Download service not available"); return; }
            manager.enqueue(request);
            toast("Download started: " + name);
        } catch (Exception error) {
            toast("Download failed: " + error.getClass().getSimpleName());
        }
    }

    private void enterFullscreenWindow() {
        if (fullscreenWindow == null) fullscreenWindow = new FullscreenWindowState(getWindow(), root);
        fullscreenWindow.apply();
    }

    private void leaveFullscreenWindow() {
        FullscreenWindowState old = fullscreenWindow;
        fullscreenWindow = null;
        if (old != null) old.restore();
        updateSystemBars();
    }

    private void setGeckoFullscreen(boolean fullscreen) {
        if (geckoFullscreen == fullscreen) return;
        if (fullscreen && (activityPaused || customFullscreen.active())) {
            if (engine != null) engine.exitFullscreen();
            return;
        }
        geckoFullscreen = fullscreen;
        updateEdgeGestures();
        if (fullscreen) enterFullscreenWindow();
        if (toolbarStack != null) toolbarStack.setVisibility(
                fullscreen || composeChrome != null ? View.GONE : View.VISIBLE);
        if (composeChrome != null) composeChrome.view().setVisibility(fullscreen ? View.GONE : View.VISIBLE);
        if (status != null) status.setVisibility(fullscreen ? View.GONE
                : (tvDevice ? View.VISIBLE : View.GONE));
        if (cursorOverlay != null) cursorOverlay.setVisibility(
                !fullscreen && cursorMode ? View.VISIBLE : View.GONE);
        updateJavaProgress();
        if (!fullscreen) leaveFullscreenWindow();
    }

    private void hideFullscreen() {
        if (geckoFullscreen) {
            // Clear our state before calling the engine; its callback may be synchronous.
            setGeckoFullscreen(false);
            if (engine != null) engine.exitFullscreen();
        }
        FullscreenSession.Entry<View> old = customFullscreen.take();
        if (old == null) return;
        root.removeView(old.view);
        browserLayout.setVisibility(View.VISIBLE);
        updateEdgeGestures();
        leaveFullscreenWindow();
        if (engine != null) engine.view().requestFocus();
        old.finish();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private boolean handleBrowserKey(KeyEvent event) {
        if (customFullscreen.active() || geckoFullscreen) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && engine != null) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_MENU) { showMenu(); return true; }
            if (key == KeyEvent.KEYCODE_SEARCH) { focusAddress(); return true; }
            // PageUp/PageDown are explicit remote/keyboard navigation commands;
            // never steal arrow keys from web forms, video or the system keyboard.
            if (tvDevice && !customFullscreen.active() && !geckoFullscreen &&
                    !cursorMode && engine.view().hasFocus() &&
                    (key == KeyEvent.KEYCODE_PAGE_DOWN || key == KeyEvent.KEYCODE_PAGE_UP)) {
                if (engine.scrollPage(key == KeyEvent.KEYCODE_PAGE_DOWN)) return true;
            }
            if (tvDevice && cursorMode && !customFullscreen.active() && !geckoFullscreen
                    && engine.view().hasFocus()) {
                switch (key) {
                    case KeyEvent.KEYCODE_DPAD_LEFT: moveCursor(-1, 0); return true;
                    case KeyEvent.KEYCODE_DPAD_RIGHT: moveCursor(1, 0); return true;
                    case KeyEvent.KEYCODE_DPAD_UP: moveCursor(0, -1); return true;
                    case KeyEvent.KEYCODE_DPAD_DOWN: moveCursor(0, 1); return true;
                    case KeyEvent.KEYCODE_DPAD_CENTER:
                    case KeyEvent.KEYCODE_ENTER: tapCursor(); return true;
                }
            }
            // Disabled helper leaves WebView to handle its own D-pad events.
            boolean tvHelperAllowed = engine instanceof WebViewEngine
                    && new ExtensionSettings(prefs).enabledForUrl(
                            ExtensionPolicy.TV_NAVIGATION, engine.currentUrl());
            if (tvDevice && !customFullscreen.active() && engine.view().hasFocus() && tvHelperAllowed) {
                String command = null;
                switch (key) {
                    case KeyEvent.KEYCODE_DPAD_LEFT: command = "move(-1,0)"; break;
                    case KeyEvent.KEYCODE_DPAD_RIGHT: command = "move(1,0)"; break;
                    case KeyEvent.KEYCODE_DPAD_UP: command = "move(0,-1)"; break;
                    case KeyEvent.KEYCODE_DPAD_DOWN: command = "move(0,1)"; break;
                    case KeyEvent.KEYCODE_DPAD_CENTER:
                    case KeyEvent.KEYCODE_ENTER: command = "select()"; break;
                }
                if (command != null) {
                    engine.executeDpadCommand(command);
                    return true;
                }
            }
        }
        return false;
    }

    private void installBackCallback() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (handleBrowserBack()) return;
                setEnabled(false);
                try {
                    getOnBackPressedDispatcher().onBackPressed();
                } finally {
                    setEnabled(true);
                }
            }
        });
    }

    private boolean handleBrowserBack() {
        if (customFullscreen.active() || geckoFullscreen) hideFullscreen();
        else if (cursorMode) toggleCursorMode();
        else if (!homeRequested) {
            if (engine != null && engine.canGoBack()) engine.goBack();
            else home();
        } else return false;
        return true;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (engineDelivery.handleResult(requestCode, resultCode)) return;
        for (BrowserTab tab : new ArrayList<>(tabs)) {
            if (tab.browser != null &&
                    tab.browser.onActivityResult(requestCode, resultCode, data))
                return;
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                     int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // Results belong to the original tab/session, never to the current tab by assumption.
        for (BrowserTab tab : new ArrayList<>(tabs)) {
            if (tab.browser != null &&
                    tab.browser.onAndroidPermissionsResult(requestCode, permissions, grantResults))
                return;
        }
    }

    @Override protected void onPause() {
        activityPaused = true;
        if (!localMcp.shouldKeepAliveOnPause()) localMcp.stop();
        updateEdgeGestures();
        hideFullscreen();
        if (engine != null) engine.onPause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        activityPaused = false;
        updateEdgeGestures();
        if (engine != null) engine.onResume();
    }
    @Override protected void onDestroy() {
        localMcp.stop();
        engineDelivery.dispose();
        if (popupDialog != null) popupDialog.dismiss();
        if (downloadDialog != null) downloadDialog.dismiss();
        hideFullscreen();
        clearAllTabSessions();
        super.onDestroy();
    }
}
