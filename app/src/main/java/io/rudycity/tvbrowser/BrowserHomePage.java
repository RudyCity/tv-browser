package io.rudycity.tvbrowser;

/** Only the local start page; external sites retain their own content and styling. */
final class BrowserHomePage {
    private BrowserHomePage() {}

    static String render(boolean tv, boolean indonesian, String title, String subtitle,
                         String quickAccess, String hint) {
        String mode = tv ? "tv" : "touch";
        return "<!doctype html><html lang='" + (indonesian ? "id" : "en")
                + "'><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>"
                + "*{box-sizing:border-box}body{font-family:Roboto,Arial,sans-serif;background:#0C131E;"
                + "color:#F1F5FB;margin:0;padding:24px}main{max-width:1040px;margin:0 auto}"
                + "header{padding:12px 0 28px;border-bottom:1px solid #394B63;margin-bottom:24px}"
                + ".brand{font-size:12px;letter-spacing:.12em;font-weight:600;color:#9DC6FC;margin:0 0 12px}"
                + "h1{font-size:32px;font-size:clamp(30px,4vw,48px);font-weight:600;line-height:1.15;"
                + "letter-spacing:-.02em;margin:0 0 10px}.sub{color:#B5C3D4;font-size:16px;line-height:1.5;"
                + "margin:0;max-width:58ch}h2{font-size:17px;font-weight:600;margin:0 0 14px}"
                + "nav{display:flex;flex-wrap:wrap;gap:12px;display:grid;grid-template-columns:"
                + "repeat(4,minmax(0,1fr));margin:0 0 24px}"
                + "a{flex:1 1 180px;display:flex;align-items:center;gap:14px;color:#F1F5FB;text-decoration:none;"
                + "background:#1B2536;border:1px solid #6E89AA;border-radius:14px;padding:16px;min-height:76px}"
                + "a:focus,a:focus-visible{outline:3px solid #9DC6FC;outline-offset:2px;background:#244C82;"
                + "border-color:#9DC6FC}a:active{background:#293850}"
                + ".mark{width:44px;height:44px;border-radius:10px;background:#222E42;border:1px solid #394B63;"
                + "color:#9DC6FC;font-weight:600;font-size:20px;display:flex;align-items:center;"
                + "justify-content:center;flex-shrink:0}.meta{min-width:0}.name{display:block;font-size:17px;"
                + "font-weight:600;overflow-wrap:anywhere}.host{display:block;font-family:monospace;"
                + "font-size:13px;color:#B5C3D4;margin-top:4px;overflow-wrap:anywhere}"
                + ".hint{color:#B5C3D4;font-size:14px;line-height:1.5;margin:0;max-width:64ch}"
                + ".tv h1{font-size:48px;font-size:clamp(32px,4.5vw,52px)}.tv .sub{font-size:20px}"
                + ".tv h2{font-size:20px}.tv a{min-height:84px}.tv .name{font-size:19px}.tv .host{font-size:14px}"
                + ".tv .hint{font-size:16px}@media(min-width:900px){body{padding:40px 48px}}"
                + "@media(max-width:760px){nav{grid-template-columns:repeat(2,minmax(0,1fr))}}"
                + "@media(max-width:360px){body{padding:16px}nav{grid-template-columns:1fr}}"
                + "</style></head><body class='" + mode + "'><main>"
                + "<header><p class='brand'>RUDY BROWSER</p><h1>" + escape(title)
                + "</h1><p class='sub'>" + escape(subtitle) + "</p></header>"
                + "<section aria-label='" + escape(quickAccess) + "'><h2>" + escape(quickAccess)
                + "</h2><nav>"
                + link("https://www.google.com/", "G", "Google", "google.com")
                + link("https://www.youtube.com/", "Y", "YouTube", "youtube.com")
                + link("https://www.wikipedia.org/", "W", "Wikipedia", "wikipedia.org")
                + link("https://www.bing.com/", "B", "Bing", "bing.com")
                + "</nav></section><p class='hint'>" + escape(hint) + "</p></main></body></html>";
    }

    private static String link(String url, String mark, String name, String host) {
        return "<a href='" + url + "'><span class='mark' aria-hidden='true'>" + mark
                + "</span><span class='meta'><span class='name'>" + name
                + "</span><span class='host'>" + host + "</span></span></a>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
