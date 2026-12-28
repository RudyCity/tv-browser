package io.rudycity.tvbrowser;

/** Trusted built-in page styling. Userscript text is stored separately and opt-in. */
public final class ExtensionScripts {
    private ExtensionScripts() {}

    // A page can restyle itself later; this is intentionally a best-effort document-end feature.
    public static final String DARK_MODE =
            "(function(){" +
            "var id='__tvbrowser_dark_mode';" +
            "if(document.getElementById(id))return;" +
            "var style=document.createElement('style');style.id=id;" +
            "style.textContent='html{background:#0e1118!important;" +
            "filter:invert(1) hue-rotate(180deg)!important;}" +
            "img,video,picture,canvas,svg,iframe{filter:invert(1) hue-rotate(180deg)!important;}';" +
            "(document.head||document.documentElement).appendChild(style);" +
            "})();";

    /**
     * Cosmetic half of the ad blocker: hides advertising containers that the
     * request filter cannot remove, because their markup was already parsed.
     *
     * Only unambiguous advertising containers are listed, so a page that happens
     * to name an unrelated container ".ad" is left alone.
     */
    public static final String TRACKER_COSMETIC =
            "(function(){" +
            "var id='__tvbrowser_adblock_cosmetic';" +
            "if(document.getElementById(id))return;" +
            "var css='ins.adsbygoogle,'+" +
            "'[id^=\"google_ads\"],[id^=\"div-gpt-ad\"],[id^=\"aswift_\"],'+" +
            "'[data-ad-client],[data-ad-slot],[data-google-query-id],'+" +
            "'iframe[src*=\"doubleclick.net\"],iframe[src*=\"googlesyndication.com\"],'+" +
            "'iframe[src*=\"amazon-adsystem.com\"],iframe[src*=\"googletagservices.com\"],'+" +
            "'[id^=\"taboola-\"],[class^=\"trc_related_container\"],[data-taboola-widget],'+" +
            "'[id^=\"outbrain_widget\"],[class^=\"ob-widget\"],'+" +
            "'.ad-slot,.ad-banner,.adsbox,amp-ad'+" +
            "'{display:none!important}';" +
            "var style=document.createElement('style');style.id=id;style.textContent=css;" +
            "(document.head||document.documentElement).appendChild(style);" +
            "})();";
}
