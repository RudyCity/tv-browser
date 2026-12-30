package io.rudycity.tvbrowser;

/** App-owned page eligibility; never export a stale renderer behind Home. */
final class PdfAvailability {
    private PdfAvailability() {}
    static String pageReason(boolean home, String url) {
        return home || !UrlTools.isWebUrl(url) ? "Open a webpage first" : null;
    }
}
