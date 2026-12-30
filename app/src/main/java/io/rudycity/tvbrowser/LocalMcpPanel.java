package io.rudycity.tvbrowser;

import android.app.Activity;
import android.app.AlertDialog;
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
    private LocalMcpServer server;
    private AlertDialog dialog;
    private long generation;

    LocalMcpPanel() { this(LocalMcpServer::new); }
    LocalMcpPanel(SessionFactory factory) { sessionFactory = factory; }

    void show(Activity activity, BrowserContext context) {
        if (activity.isFinishing()) return;
        if (server == null || !server.isRunning()) {
            dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle("Local MCP")
                .setMessage("Stopped. Start a temporary, local-only session. Review public example origins and manually entered excerpts, or review one example-navigation proposal. No automatic browsing, sign-in data or remote access. Closing or leaving the browser stops it.")
                .setNegativeButton("Close", null)
                .setPositiveButton("Start local session", (d, w) -> start(activity, context)).create());
            return;
        }
        String[] options = {"Show connection details", "Review current public share",
            "Review navigation proposal", "Revoke shared page", "Stop local session"};
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Local MCP - Running")
            .setItems(options, (d, which) -> {
                if (server == null || !server.isRunning()) return;
                switch (which) {
                    case 0: showConnection(activity, context); break;
                    case 1: reviewShare(activity, context); break;
                    case 2: reviewNavigation(activity, context); break;
                    case 3: server.clearShare(); show(activity, context); break;
                    case 4: stop(); show(activity, context); break;
                    default: break;
                }
            }).setCancelable(false)
            .setNegativeButton("Stop & close", (d, w) -> stop()).create());
    }

    private void start(Activity activity, BrowserContext context) {
        final long serial = ++generation;
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Starting local MCP")
            .setMessage("Opening a loopback-only connection.")
            .setCancelable(false).setNegativeButton("Cancel", (d,w) -> stop()).create());
        Thread worker = new Thread(() -> {
            LocalMcpServer opened = null;
            try { opened = sessionFactory.open(); } catch (IOException ignored) {}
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
        dialog = RudyDialogUi.builder(activity)
            .setTitle("Local connection details")
            .setMessage(session.endpoint() + "\nMCP protocol: " + LocalMcpProtocol.VERSION +
                "\nAuthorization: Bearer\n" + session.token() +
                "\n\nOnly give this temporary token to your trusted local native client. Do not expose or forward the port. Stopping revokes it.")
            .setCancelable(false)
            .setNegativeButton("Stop", (d, w) -> stop())
            .setPositiveButton("Back", (d, w) -> show(activity, context)).create();
        protect(dialog);
        RudyDialogUi.showStyled(dialog);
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

    void clearContext() { if (server != null) server.clearContext(); }
    void stop() {
        generation++;
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (server != null) { server.stop(); server = null; }
    }
}
