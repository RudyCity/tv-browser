package io.rudycity.tvbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.WindowManager;
import java.io.IOException;

/** Explicit local session controls, with the running session always visible. */
final class LocalMcpPanel {
    interface OriginProvider { String approvedCandidate(); }
    private LocalMcpServer server;
    private AlertDialog dialog;
    private long generation;

    void show(Activity activity, OriginProvider candidate) {
        if (activity.isFinishing()) return;
        if (server == null || !server.isRunning()) {
            dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle("Local MCP")
                .setMessage("Stopped. Start a temporary local session. It offers health and an explicitly approved, one-shot example-domain origin. No page text, sign-in data, history or remote access. Closing this panel or leaving the browser stops it.")
                .setNegativeButton("Close", null)
                .setPositiveButton("Start local session", (d, w) -> start(activity, candidate)).create());
            return;
        }
        String[] options = {"Show connection details", "Review current example origin", "Revoke shared origin", "Stop local session"};
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Local MCP - Running")
            .setItems(options, (d, which) -> {
                if (server == null || !server.isRunning()) return;
                switch (which) {
                    case 0: showConnection(activity, candidate); break;
                    case 1: review(activity, candidate); break;
                    case 2: server.clearShare(); show(activity, candidate); break;
                    case 3: stop(); show(activity, candidate); break;
                    default: break;
                }
            }).setCancelable(false)
            .setNegativeButton("Stop & close", (d, w) -> stop()).create());
    }

    private void start(Activity activity, OriginProvider candidate) {
        final long serial = ++generation;
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Starting local MCP")
            .setMessage("Opening a loopback-only connection.")
            .setCancelable(false).setNegativeButton("Cancel", (d,w) -> stop()).create());
        Thread worker = new Thread(() -> {
            LocalMcpServer opened = null;
            try { opened = new LocalMcpServer(); } catch (IOException ignored) {}
            final LocalMcpServer result = opened;
            activity.runOnUiThread(() -> {
                if (serial != generation || activity.isFinishing()) {
                    if (result != null) result.stop();
                    return;
                }
                if (dialog != null) dialog.dismiss();
                if (result == null) {
                    dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                        .setTitle("Local MCP unavailable")
                        .setMessage("Could not start the loopback listener.")
                        .setPositiveButton("Close", null).create());
                    return;
                }
                server = result;
                show(activity, candidate);
            });
        }, "rudy-local-mcp-start");
        worker.setDaemon(true);
        worker.start();
    }

    private void showConnection(Activity activity, OriginProvider candidate) {
        final LocalMcpServer session = server;
        if (session == null || !session.isRunning()) return;
        dialog = RudyDialogUi.builder(activity)
            .setTitle("Local connection details")
            .setMessage(session.endpoint() + "\nMCP protocol: " + LocalMcpProtocol.VERSION +
                "\nAuthorization: Bearer\n" + session.token() +
                "\n\nOnly give this temporary token to your trusted local native client. Do not expose or forward the port. Stopping the session revokes it.")
            .setCancelable(false)
            .setNegativeButton("Stop", (d, w) -> stop())
            .setPositiveButton("Back", (d, w) -> show(activity, candidate)).create();
        if (dialog.getWindow() != null)
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        RudyDialogUi.showStyled(dialog);
    }

    private void review(Activity activity, OriginProvider candidate) {
        final LocalMcpServer session = server;
        String origin = candidate.approvedCandidate();
        if (origin == null) {
            dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                .setTitle("No eligible example origin")
                .setMessage("Open a normal HTTPS example.com, example.org or example.net page first. Private tabs and all other domains are excluded in this prototype.")
                .setCancelable(false)
                .setNegativeButton("Stop", (d, w) -> stop())
                .setPositiveButton("Back", (d, w) -> show(activity, candidate)).create());
            return;
        }
        dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
            .setTitle("Approve one-time share?")
            .setMessage(origin + "\n\nThe next authenticated local shared_page call may read only this origin. No path, query, title, body, or account data. It will then be cleared.")
            .setCancelable(false)
            .setNeutralButton("Stop", (d,w) -> stop())
            .setNegativeButton("Cancel", (d, w) -> show(activity, candidate))
            .setPositiveButton("Approve once", (d, w) -> {
                if (server == session && server.isRunning() && origin.equals(candidate.approvedCandidate())
                        && server.share(origin)) {
                    dialog = RudyDialogUi.showStyled(RudyDialogUi.builder(activity)
                        .setTitle("One-time origin approved")
                        .setMessage("The local client can read this origin once. You can revoke it immediately from the running panel.")
                        .setCancelable(false)
                        .setNegativeButton("Stop", (d2,w2)->stop())
                        .setPositiveButton("Back", (d2,w2)->show(activity,candidate)).create());
                } else show(activity, candidate);
            }).create());
    }

    void clearShare() { if (server != null) server.clearShare(); }
    void stop() {
        generation++;
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (server != null) { server.stop(); server = null; }
    }
}
