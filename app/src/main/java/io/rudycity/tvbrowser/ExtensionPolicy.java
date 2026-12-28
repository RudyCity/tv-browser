package io.rudycity.tvbrowser;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Pure, conservative policy for the built-in WebView add-ons. No Chrome extension API. */
public final class ExtensionPolicy {
    public static final String AD_BLOCKER = "ad_blocker";
    public static final String DARK_MODE = "dark_mode";
    public static final String TV_NAVIGATION = "tv_navigation";
    public static final String USER_SCRIPT = "user_script";
    public static final String VIDEO_TOOLS = "video_tools";

    public static final String[] IDS = {
            AD_BLOCKER, DARK_MODE, TV_NAVIGATION, USER_SCRIPT, VIDEO_TOOLS
    };
    public static final String[] NAMES = {
            "Ad & tracker blocker", "Dark mode", "TV navigation helper",
            "Userscript manager", "HTML5 video controls"
    };
    public static final String[] DESCRIPTIONS = {
            "Blocks requests to a built-in set of advertising and tracking hosts, "
                    + "and hides common ad containers after the page loads. "
                    + "This is not a complete filter list or uBlock Origin replacement.",
            "Applies a reversible dark appearance after pages finish loading. "
                    + "Some sites may not render perfectly.",
            "Adds remote-control D-pad navigation to supported HTML pages. "
                    + "The website itself can still handle remote keys.",
            "Runs only the JavaScript you write, after loading an HTTPS page at its exact hostname. "
                    + "Scripts can read and alter site content.",
            "Controls play/pause, seek, mute and playback speed for accessible HTML5 videos. "
                    + "Embedded players in third-party frames may not work."
    };

    /**
     * Host suffixes treated as advertising or tracking endpoints. A suffix matches
     * the host itself and every subdomain of it.
     *
     * The list is curated by hand and deliberately short, because a wrong entry
     * breaks a page instead of blocking an advertisement. It mirrors the desktop
     * list in {@code desktop/src-tauri/src/adblock.rs}; the two are kept in step
     * because a JVM module and a Rust module cannot share one source.
     */
    private static final String[] TRACKER_HOSTS = {
            // Google advertising, analytics and tag management
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "googletagservices.com",
            "google-analytics.com",
            "googletagmanager.com",
            "adservice.google.com",
            "2mdn.net",
            "serving-sys.com",
            // Amazon, Microsoft and social advertising
            "amazon-adsystem.com",
            "assoc-amazon.com",
            "bat.bing.com",
            "ads-twitter.com",
            "ads.linkedin.com",
            "ads.pinterest.com",
            "connect.facebook.net",
            "graph.facebook.com",
            // Ad exchanges, networks and demand-side platforms
            "adnxs.com",
            "adnxs-simple.com",
            "adsrvr.org",
            "adform.net",
            "bidswitch.net",
            "casalemedia.com",
            "criteo.com",
            "criteo.net",
            "gumgum.com",
            "indexww.com",
            "media.net",
            "mgid.com",
            "moatads.com",
            "openx.net",
            "pubmatic.com",
            "revcontent.com",
            "rubiconproject.com",
            "sharethrough.com",
            "sizmek.com",
            "smartadserver.com",
            "sovrn.com",
            "taboola.com",
            "taboolanews.com",
            "teads.tv",
            "triplelift.com",
            "yieldmo.com",
            "zergnet.com",
            "33across.com",
            "outbrain.com",
            "outbrainimg.com",
            // Measurement, verification and audience data
            "scorecardresearch.com",
            "quantserve.com",
            "comscore.com",
            "imrworldwide.com",
            "doubleverify.com",
            "adsafeprotected.com",
            "hotjar.com",
            "mouseflow.com",
            "crazyegg.com",
            "fullstory.com",
            "chartbeat.com",
            "segment.io",
            "segment.com",
            "mixpanel.com",
            "amplitude.com",
            "heap.io",
            "optimizely.com",
            "visualwebsiteoptimizer.com",
            "omtrdc.net",
            "demdex.net",
            "everesttech.net",
            "krxd.net",
            "bluekai.com",
            "exelator.com",
            "tapad.com",
            "lotame.com",
            "liveramp.com",
            "rlcdn.com",
            "agkn.com",
            "addthis.com",
            "clarity.ms",
            "adobedtm.com",
            // Mobile advertisement SDKs that also serve web inventory
            "applovin.com",
            "unityads.unity3d.com",
            "vungle.com",
            "chartboost.com"
    };

    private ExtensionPolicy() {}

    /** How many host suffixes the built-in filter carries. */
    public static int trackerHostCount() {
        return TRACKER_HOSTS.length;
    }

    public static boolean knownId(String id) {
        for (String allowed : IDS) if (allowed.equals(id)) return true;
        return false;
    }

    /** Canonical hostname of an HTTP(S) URL, or null for unsafe/non-web origins. */
    public static String host(String url) {
        if (url == null) return null;
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))
                return null;
            // Never grant an add-on to credential-bearing or opaque URLs.
            if (uri.isOpaque() || uri.getRawUserInfo() != null) return null;
            String host = uri.getHost();
            if (host == null || host.isEmpty()) return null;
            String canonical = host.toLowerCase(Locale.US);
            // example.org. is the same DNS host as example.org.
            if (canonical.endsWith(".")) canonical = canonical.substring(0, canonical.length() - 1);
            return canonical.isEmpty() ? null : canonical;
        } catch (URISyntaxException | IllegalArgumentException invalid) {
            return null;
        }
    }

    /** Userscripts are only eligible on HTTPS pages (never home, data, file, HTTP). */
    public static boolean userscriptOrigin(String url) {
        if (host(url) == null) return false;
        try { return "https".equalsIgnoreCase(new URI(url).getScheme()); }
        catch (URISyntaxException invalid) { return false; }
    }

    private static boolean matchesDomain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }

    /** Do not touch main-frame requests or same-site resource hosts. */
    public static boolean shouldBlockResource(String documentUrl, String requestUrl,
                                               boolean mainFrame) {
        if (mainFrame) return false;
        String pageHost = host(documentUrl);
        String target = host(requestUrl);
        if (pageHost == null || target == null || matchesDomain(target, pageHost)) return false;
        for (String blocked : TRACKER_HOSTS) {
            if (matchesDomain(target, blocked)) return true;
        }
        return false;
    }
}
