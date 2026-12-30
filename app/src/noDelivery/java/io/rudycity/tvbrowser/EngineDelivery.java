package io.rudycity.tvbrowser;

import android.app.Activity;
import android.content.Context;

/** Packaged engine builds have no Play delivery capability. */
final class EngineDelivery {
    static String defaultPreference() { return EnginePolicy.AUTO; }
    static void attach(Context context) {}
    static boolean readyForGecko(Activity activity) { return true; }
    static boolean canOffer(Activity activity) { return false; }
    void offer(Activity activity) {
        throw new IllegalStateException("Not a feature-delivery build");
    }
    void dispose() {}
    boolean handleResult(int request, int result) { return false; }
}
