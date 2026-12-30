package io.rudycity.tvbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.Toast;
import com.google.android.play.core.splitcompat.SplitCompat;
import com.google.android.play.core.splitinstall.SplitInstallManager;
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory;
import com.google.android.play.core.splitinstall.SplitInstallRequest;
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener;
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus;

/** Requests only the signed, bundled feature; never changes the active engine. */
final class EngineDelivery {
    static String defaultPreference() { return EnginePolicy.WEBVIEW; }
    private static final String MODULE = "gecko_feature";
    private static final int CONFIRMATION = 7801;
    private Runnable cleanup;
    private Runnable cancelPending;
    private boolean showingConsent;

    static void attach(Context context) { SplitCompat.installActivity(context); }
    static boolean readyForGecko(Activity a) {
        try {
            boolean installed = SplitInstallManagerFactory.create(a).getInstalledModules().contains(MODULE);
            String[] splits = a.getApplicationInfo().splitNames;
            if (!NativeDeliveryPolicy.mounted(splits, MODULE)) return false;
            ClassLoader loader = a.getClassLoader();
            if (!(loader instanceof dalvik.system.BaseDexClassLoader)) return false;
            dalvik.system.BaseDexClassLoader dex = (dalvik.system.BaseDexClassLoader) loader;
            return NativeDeliveryPolicy.ready(installed, splits, MODULE,
                    dex.findLibrary("mozglue") != null, dex.findLibrary("xul") != null);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }
    static boolean canOffer(Activity a) {
        return !EngineFactory.available(a, EnginePolicy.GECKO);
    }
    void dispose() {
        if (cleanup != null) cleanup.run();
        cleanup = null;
        cancelPending = null;
    }

    boolean handleResult(int request, int result) {
        if (request != CONFIRMATION) return false;
        if (result != Activity.RESULT_OK && cancelPending != null) cancelPending.run();
        return true;
    }

    void offer(Activity a) {
        if (cleanup != null || showingConsent || a.isFinishing() || a.isDestroyed()) return;
        SplitInstallManager manager = SplitInstallManagerFactory.create(a);
        if (manager.getInstalledModules().contains(MODULE)) {
            message(a, NativeDeliveryPolicy.mounted(a.getApplicationInfo().splitNames, MODULE)
                    ? "Firefox engine module installed; reopen the browser to check availability."
                    : "Module not mounted by Android. Firefox stays unavailable; restart after platform installation.");
            return;
        }
        showingConsent = true;
        AlertDialog consent = new AlertDialog.Builder(a).setTitle("Install Firefox engine?")
                .setMessage("Downloads a signed optional engine through Android feature delivery. Size depends on your device. Your current engine and tabs stay open.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Install", (d, n) -> start(a, manager)).create();
        consent.setOnDismissListener(d -> showingConsent = false);
        consent.show();
    }

    private void start(Activity a, SplitInstallManager manager) {
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Firefox engine")
                .setMessage("Preparing optional module...")
                .setCancelable(false)
                .setNegativeButton("Cancel", null).create();
        final int[] session = {-1};
        final boolean[] canceled = {false};
        final boolean[] confirmationShown = {false};
        final SplitInstallStateUpdatedListener[] listener = new SplitInstallStateUpdatedListener[1];
        Runnable finish = () -> {
            manager.unregisterListener(listener[0]);
            cleanup = null;
            cancelPending = null;
            if (dialog.isShowing()) dialog.dismiss();
        };
        listener[0] = state -> {
            if (!state.moduleNames().contains(MODULE) || (session[0] >= 0 && session[0] != state.sessionId())) return;
            session[0] = state.sessionId();
            if (canceled[0] && state.status() != SplitInstallSessionStatus.CANCELED &&
                    state.status() != SplitInstallSessionStatus.FAILED &&
                    state.status() != SplitInstallSessionStatus.INSTALLED) {
                manager.cancelInstall(session[0]);
                return;
            }
            if (a.isFinishing() || a.isDestroyed()) { finish.run(); return; }
            switch (state.status()) {
                case SplitInstallSessionStatus.REQUIRES_USER_CONFIRMATION:
                    if (confirmationShown[0]) break;
                    confirmationShown[0] = true;
                    try {
                        if (!manager.startConfirmationDialogForResult(state, a, CONFIRMATION)) {
                            finish.run(); message(a, "Feature delivery confirmation unavailable.");
                        }
                    }
                    catch (Exception e) { finish.run(); message(a, "Feature delivery confirmation unavailable."); }
                    break;
                case SplitInstallSessionStatus.DOWNLOADING:
                    long total = state.totalBytesToDownload();
                    long done = state.bytesDownloaded();
                    dialog.setMessage(total > 0 ? "Downloading " + (done * 100 / total) + "%" : "Downloading module...");
                    break;
                case SplitInstallSessionStatus.INSTALLING:
                    dialog.setMessage("Installing signed module...");
                    break;
                case SplitInstallSessionStatus.INSTALLED:
                    finish.run();
                    message(a, "Module delivered. Reopen browser only after Android mounts the signed native split; current engine unchanged.");
                    break;
                case SplitInstallSessionStatus.CANCELED:
                    finish.run(); message(a, "Installation canceled. Current engine unchanged."); break;
                case SplitInstallSessionStatus.FAILED:
                    finish.run(); message(a, "Installation failed (" + state.errorCode() + "). Current engine unchanged."); break;
                default: break;
            }
        };
        cleanup = finish;
        manager.registerListener(listener[0]);
        dialog.show();
        cancelPending = () -> {
            canceled[0] = true;
            dialog.setMessage("Canceling...");
            if (session[0] >= 0) manager.cancelInstall(session[0]).addOnFailureListener(e -> {
                finish.run(); message(a, "Cancellation unavailable. Current engine unchanged.");
            });
        };
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
            if (cancelPending != null) cancelPending.run();
        });
        manager.startInstall(SplitInstallRequest.newBuilder().addModule(MODULE).build())
                .addOnSuccessListener(id -> {
                    session[0] = id;
                    if (canceled[0]) manager.cancelInstall(id).addOnFailureListener(e -> {
                        finish.run(); message(a, "Cancellation unavailable. Current engine unchanged.");
                    });
                })
                .addOnFailureListener(e -> {
                    finish.run(); message(a, "Feature delivery unavailable. Current engine unchanged.");
                });
    }

    private static void message(Activity a, String message) {
        if (!a.isFinishing() && !a.isDestroyed())
            Toast.makeText(a, message, Toast.LENGTH_LONG).show();
    }
}
