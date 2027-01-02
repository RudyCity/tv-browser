package io.rudycity.tvbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.util.Objects;

/** Explicit foreground session with reviewed, user-controlled local requests. */
final class LocalMcpPanel {
    static final class Page {
        final String origin;
        final Object owner;
        final long generation;
        Page(String origin, Object owner, long generation) {
            this.origin = origin; this.owner = owner; this.generation = generation;
        }
        boolean matches(Page other) {
            return other != null && owner == other.owner && generation == other.generation
                && Objects.equals(origin, other.origin);
        }
    }
    interface BrowserContext {
        Page candidate();
        boolean canOpenNavigation();
        void openNavigation(String reviewedUrl);
    }
    interface SessionFactory { LocalMcpServer open() throws IOException; }
    private final SessionFactory sessionFactory;
    private final McpTunnelBridge tunnelBridge;
    private McpSettingsStore settings;
    private Context appContext;
    private LocalMcpServer server;
    private AlertDialog dialog;
    private long generation;
    private long tunnelSerial;

    LocalMcpPanel() { this(null, McpTunnelBridgeFactory.create()); }
    LocalMcpPanel(SessionFactory factory) { this(factory, McpTunnelBridgeFactory.create()); }
    LocalMcpPanel(SessionFactory factory, McpTunnelBridge bridge) {
        sessionFactory = factory;
        tunnelBridge = bridge;
    }

    void attachSettings(McpSettingsStore store) { settings = store; }
    boolean isTunnelAvailable(Context context) { return tunnelBridge.isAvailable(context); }

    boolean shouldKeepAliveOnPause() {
        boolean keep = settings == null || settings.keepAliveOnPause();
        return keep && McpTunnelPolicy.shouldKeepAliveOnPause(
                server != null && server.isRunning(), tunnelBridge.isActive());
    }

    void show(Activity activity, BrowserContext context) {
        if (activity.isFinishing()) return;
        appContext = activity.getApplicationContext();
        syncTunnelHost();
        if (server == null || !server.isRunning()) {
            dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle("Local MCP")
                .setMessage("Stopped. Start a temporary session (loopback-only by default, with optional RTunnel Cloudflare quick tunnel on supported Gecko/WebView builds). Review public example origins and manually entered excerpts, or review one example-navigation proposal. No automatic browsing or sign-in data.")
                .setNegativeButton("Close", null)
                .setPositiveButton("Start local session", (d, w) -> start(activity, context)).create());
            return;
        }
        boolean tunnelActive = tunnelBridge.isActive();
        String tunnelLabel = tunnelActive ? "Stop Cloudflare tunnel" : "Start Cloudflare tunnel";
        String[] options = {"Show connection details", "Review current public share",
            "Review navigation proposal", "Revoke shared page", tunnelLabel, "Stop local session"};
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Local MCP - Running")
            .setItems(options, (d, which) -> {
                if (server == null || !server.isRunning()) return;
                switch (which) {
                    case 0: showConnection(activity, context); break;
                    case 1: reviewShare(activity, context); break;
                    case 2: reviewNavigation(activity, context); break;
                    case 3: server.clearShare(); show(activity, context); break;
                    case 4:
                        if (tunnelBridge.isActive()) stopTunnel(activity, context);
                        else startTunnel(activity, context);
                        break;
                    case 5: stop(); show(activity, context); break;
                    default: break;
                }
            }).setCancelable(false)
            .setNegativeButton("Stop & close", (d, w) -> stop())
            .setPositiveButton("Keep running", null).create());
    }

    private void start(Activity activity, BrowserContext context) {
        final long serial = ++generation;
        final String configuredToken = settings == null ? null : settings.customToken();
        final boolean autoTunnel = settings != null && settings.autoStartTunnel();
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Starting local MCP")
            .setMessage("Opening a loopback-only connection.")
            .setCancelable(false).setNegativeButton("Cancel", (d,w) -> stop()).create());
        Thread worker = new Thread(() -> {
            LocalMcpServer opened = null;
            try {
                opened = sessionFactory != null ? sessionFactory.open() : new LocalMcpServer(configuredToken);
            } catch (IOException | IllegalArgumentException ignored) {}
            final LocalMcpServer result = opened;
            activity.runOnUiThread(() -> {
                if (serial != generation || activity.isFinishing()) {
                    if (result != null) result.stop();
                    return;
                }
                if (dialog != null) dialog.dismiss();
                if (result == null) {
                    dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                        .setTitle("Local MCP unavailable").setMessage("Could not start the loopback listener.")
                        .setPositiveButton("Close", null).create());
                    return;
                }
                server = result;
                if (autoTunnel && tunnelBridge.isAvailable(activity.getApplicationContext())
                        && !tunnelBridge.isActive()) {
                    startTunnel(activity, context);
                    return;
                }
                show(activity, context);
            });
        }, "rudy-local-mcp-start");
        worker.setDaemon(true);
        worker.start();
    }

    private void protect(AlertDialog protectedDialog) {
        if (protectedDialog.getWindow() != null)
            protectedDialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void showConnection(Activity activity, BrowserContext context) {
        final LocalMcpServer session = server;
        if (session == null || !session.isRunning()) return;
        syncTunnelHost();
        String tunnelStatus = tunnelBridge.status();
        String tunnelUrl = McpTunnelPolicy.extractTunnelUrl(tunnelStatus);
        StringBuilder msg = new StringBuilder();
        msg.append("Local: ").append(session.endpoint());
        if (tunnelUrl != null) {
            msg.append("\nTunnel: ").append(tunnelUrl).append("/mcp");
        }
        msg.append("\nTunnel status: ").append(tunnelStatus);
        String err = tunnelBridge.lastError();
        if (err != null && !err.isEmpty() && "FAIL".equals(tunnelStatus)) {
            msg.append("\nError: ").append(err);
        }
        msg.append("\nMCP protocol: ").append(LocalMcpProtocol.VERSION)
           .append("\nAuthorization: Bearer\n").append(session.token())
           .append("\n\nOnly share this temporary token with your trusted MCP client. The session stays active in the background until you stop it.");
        dialog = RudyDialogUi.builder(activity)
            .setTitle("Connection details")
            .setMessage(msg.toString())
            .setCancelable(false)
            .setNegativeButton("Stop", (d, w) -> stop())
            .setPositiveButton("Back", (d, w) -> show(activity, context)).create();
        protect(dialog);
        RudyDialogUi.showStyled(dialog);
    }

    private void syncTunnelHost() {
        LocalMcpServer session = server;
        if (session == null || !session.isRunning()) return;
        session.setAllowedTunnelHost(McpTunnelPolicy.extractTunnelHost(tunnelBridge.status()));
    }

    private void startTunnel(Activity activity, BrowserContext context) {
        final LocalMcpServer session = server;
        if (session == null || !session.isRunning()) return;
        Context ctx = activity.getApplicationContext();
        if (!tunnelBridge.isAvailable(ctx)) {
            explain(activity, context, "Cloudflare tunnel unavailable",
                "RTunnel is only available on Android 8.0+ Gecko and WebView Preview builds with a bundled arm64-v8a or x86_64 cloudflared binary.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9021);
        }
        try {
            tunnelBridge.start(ctx, session.port());
        } catch (RuntimeException ex) {
            explain(activity, context, "Could not start tunnel",
                ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
            return;
        }
        final long serial = ++tunnelSerial;
        Thread watcher = new Thread(() -> {
            boolean seenActive = false;
            int waitStart = 0;
            while (serial == tunnelSerial && server == session && session.isRunning()) {
                String status = tunnelBridge.status();
                session.setAllowedTunnelHost(McpTunnelPolicy.extractTunnelHost(status));
                if (tunnelBridge.isActive()) {
                    seenActive = true;
                } else if (seenActive || ++waitStart > 20) {
                    session.setAllowedTunnelHost(null);
                    break;
                }
                try { Thread.sleep(500); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); break; }
            }
        }, "rudy-mcp-tunnel-sync");
        watcher.setDaemon(true);
        watcher.start();
        explain(activity, context, "Cloudflare tunnel starting",
            "Opening an unofficial trycloudflare.com quick tunnel to port " + session.port()
            + ". Open Connection details in a few seconds to copy the public URL.");
    }

    private void stopTunnel(Activity activity, BrowserContext context) {
        tunnelSerial++;
        LocalMcpServer session = server;
        if (session != null) session.setAllowedTunnelHost(null);
        if (appContext != null) tunnelBridge.stop(appContext);
        show(activity, context);
    }

    private void explain(Activity activity, BrowserContext context, String title, String text) {
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity).setTitle(title)
            .setMessage(text).setCancelable(false)
            .setNegativeButton("Stop", (d, w) -> stop())
            .setPositiveButton("Back", (d, w) -> show(activity, context)).create());
    }

    private void reviewShare(Activity activity, BrowserContext context) {
        final LocalMcpServer session = server;
        final Page page = context.candidate();
        if (page == null || page.origin == null || !Objects.equals(page.origin, LocalMcpProtocol.reviewableOrigin(page.origin))) {
            explain(activity, context, "No eligible example origin",
                "Open a normal HTTPS example.com, example.org or example.net page first. Private tabs and other domains are excluded.");
            return;
        }
        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = RudyDialogUi.dp(activity, 24);
        form.setPadding(pad, RudyDialogUi.dp(activity, 6), pad, RudyDialogUi.dp(activity, 8));
        TextView intro = new TextView(activity);
        intro.setText(page.origin + "\nPaste or type only a short public excerpt yourself. No account, sign-in, personal, or secret information. Leave blank to share just the origin.");
        intro.setTextColor(RudyDialogUi.TEXT);
        form.addView(intro);
        EditText excerpt = new EditText(activity);
        excerpt.setHint("Optional public excerpt (500 characters)");
        excerpt.setContentDescription("Public excerpt");
        excerpt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        excerpt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(LocalMcpProtocol.MAX_EXCERPT)});
        excerpt.setMinLines(3);
        excerpt.setMaxLines(5);
        excerpt.setTextColor(RudyDialogUi.TEXT);
        excerpt.setHintTextColor(RudyDialogUi.MUTED);
        excerpt.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) {
            excerpt.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            excerpt.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        }
        form.addView(excerpt);
        final AlertDialog editor = RudyDialogUi.builder(activity).setTitle("Prepare public share")
            .setView(form).setCancelable(false)
            .setNeutralButton("Stop", (d,w)->stop())
            .setNegativeButton("Cancel", (d,w)->show(activity,context))
            .setPositiveButton("Review", null).create();
        dialog = editor;
        protect(editor);
        RudyDialogUi.showStyled(editor);
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = LocalMcpProtocol.reviewableExcerpt(excerpt.getText().toString());
            if (text == null) {
                excerpt.setError("Use only short public text; remove links, sensitive-looking values or controls.");
                return;
            }
            if (server != session || !session.isRunning() || !page.matches(context.candidate())) {
                editor.dismiss(); show(activity, context); return;
            }
            editor.dismiss();
            confirmShare(activity, context, session, page, text);
        });
    }

    private void confirmShare(Activity activity, BrowserContext context, LocalMcpServer session,
                              Page page, String excerpt) {
        dialog = RudyDialogUi.builder(activity)
            .setTitle("Approve one-time public share?")
            .setMessage(page.origin + "\n\n" + (excerpt.isEmpty() ? "Origin only." : excerpt)
                + "\n\nThe next authenticated local shared_page call receives this reviewed data once. No path, query, title or other browser data is included.")
            .setCancelable(false)
            .setNeutralButton("Stop", (d,w)->stop())
            .setNegativeButton("Cancel", (d,w)->show(activity,context))
            .setPositiveButton("Approve once", (d,w)->{
                if (server == session && session.isRunning() && page.matches(context.candidate())
                        && session.share(page.origin, excerpt))
                    explain(activity, context, "One-time public share approved",
                        "The local client can read the reviewed data once. Revoke it from the running panel.");
                else show(activity, context);
            }).create();
        protect(dialog);
        RudyDialogUi.showStyled(dialog);
    }

    private void reviewNavigation(Activity activity, BrowserContext context) {
        final LocalMcpServer session = server;
        final String proposal = session == null ? null : session.pendingNavigation();
        if (proposal == null) {
            explain(activity, context, "No navigation proposal", "No local client request is waiting.");
            return;
        }
        if (!context.canOpenNavigation() || !proposal.equals(LocalMcpProtocol.reviewableNavigation(proposal))) {
            session.resolveNavigation(proposal);
            explain(activity, context, "Navigation proposal unavailable", "Only a normal foreground tab may open an approved example HTTPS root.");
            return;
        }
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Review navigation proposal")
            .setMessage(proposal + "\n\nThe local client requested this example destination. Nothing has been opened. Open it only if you choose; approval stops the local session before normal browser navigation.")
            .setCancelable(false)
            .setNeutralButton("Stop", (d,w)->stop())
            .setNegativeButton("Decline", (d,w)->{
                session.resolveNavigation(proposal);
                show(activity,context);
            })
            .setPositiveButton("Open & stop", (d,w)->{
                if (server == session && session.isRunning() && context.canOpenNavigation()
                        && proposal.equals(LocalMcpProtocol.reviewableNavigation(proposal))
                        && session.resolveNavigation(proposal)) {
                    stop();
                    context.openNavigation(proposal);
                } else show(activity,context);
            }).create());
    }

    void showSecretSettings(Activity activity, Runnable onChanged) {
        if (activity.isFinishing()) return;
        final McpSettingsStore store = settings != null ? settings : new McpSettingsStore(activity);
        if (!store.supportsEncryptedSecrets()) {
            dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle("MCP secret key")
                .setMessage("Persistent encrypted secrets require Android 6.0+ (API 23). This device uses an ephemeral 256-bit key per session.")
                .setPositiveButton("Close", (d, w) -> { if (onChanged != null) onChanged.run(); }).create());
            return;
        }
        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = RudyDialogUi.dp(activity, 24);
        form.setPadding(pad, RudyDialogUi.dp(activity, 6), pad, RudyDialogUi.dp(activity, 8));
        TextView info = new TextView(activity);
        String runningNote = (server != null && server.isRunning())
                ? "\nA session is currently running; changes apply on next start."
                : "";
        info.setText(McpConfigPolicy.tokenSummary(store.hasCustomToken())
                + "\nStored with Android Keystore AES-256-GCM. Leave blank and save to revert to an ephemeral 256-bit key.\nRTunnel 0.2.1 uses credential-free trycloudflare.com quick tunnels (no Cloudflare token needed)."
                + runningNote);
        info.setTextColor(RudyDialogUi.TEXT);
        form.addView(info);
        EditText input = new EditText(activity);
        input.setHint("Secret key (32-256 ASCII chars, blank = ephemeral)");
        input.setContentDescription("MCP secret key");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(McpConfigPolicy.MAX_TOKEN_LENGTH)});
        input.setSingleLine(true);
        input.setTextColor(RudyDialogUi.TEXT);
        input.setHintTextColor(RudyDialogUi.MUTED);
        input.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        }
        form.addView(input);
        final AlertDialog secretDialog = RudyDialogUi.builder(activity)
            .setTitle("MCP secret key")
            .setView(form)
            .setNeutralButton("Generate & save", null)
            .setNegativeButton("Cancel", (d, w) -> { if (onChanged != null) onChanged.run(); })
            .setPositiveButton("Save", null)
            .create();
        dialog = secretDialog;
        protect(secretDialog);
        RudyDialogUi.showStyled(secretDialog);
        secretDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = input.getText().toString();
            String normalized = McpConfigPolicy.normalizeToken(raw);
            if (normalized == null) {
                input.setError("Use 32-256 printable ASCII characters with no spaces, or leave blank.");
                return;
            }
            if (!store.saveCustomToken(normalized)) {
                input.setError("Could not store encrypted secret on this device.");
                return;
            }
            secretDialog.dismiss();
            if (onChanged != null) onChanged.run();
        });
        secretDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            String generated = McpConfigPolicy.generateHexToken();
            if (!store.saveCustomToken(generated)) {
                input.setError("Could not store encrypted secret on this device.");
                return;
            }
            secretDialog.dismiss();
            if (onChanged != null) onChanged.run();
        });
    }

    void clearContext() { if (server != null) server.clearContext(); }
    void stop() {
        generation++;
        tunnelSerial++;
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (server != null) { server.stop(); server = null; }
        if (appContext != null) tunnelBridge.stop(appContext);
    }
}
