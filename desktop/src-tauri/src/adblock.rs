//! Automatic ad and tracker blocking for content webviews.
//!
//! Two layers share one host list:
//!
//! * The native layer (Windows only, see `adblock_windows`) refuses a matching
//!   request inside WebView2 before it leaves the renderer.
//! * The in-page layer installs document-start hooks that cancel matching
//!   requests in JavaScript and hides common ad containers. It runs on every
//!   platform, and it is the only layer on Linux and macOS.
//!
//! Neither layer is a proxy or a filter-list engine. A page that fetches an
//! advertisement from a host outside the list, or that the webview loads before
//! the hooks exist, is not blocked.

/// Host suffixes treated as advertising or tracking endpoints. A suffix matches
/// the host itself and every subdomain of it.
///
/// The list is curated by hand for this browser. It is not EasyList and it is
/// deliberately short, because a wrong entry breaks a page instead of blocking
/// an advertisement.
pub const BLOCKED_HOST_SUFFIXES: &[&str] = &[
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
    "chartboost.com",
];

/// Number of blocked hosts the settings screen reports back to the user.
pub fn host_count() -> usize {
    BLOCKED_HOST_SUFFIXES.len()
}

/// Canonical lowercase host for an HTTP(S) URL, or `None` for any other scheme.
/// Only the Windows native request hook and the tests call this on any platform.
#[cfg(any(windows, test))]
pub fn host_of(url: &str) -> Option<String> {
    let parsed = url::Url::parse(url).ok()?;
    if !matches!(parsed.scheme(), "http" | "https") {
        return None;
    }
    normalize_host(parsed.host_str()?)
}

/// Canonical lowercase host, with a trailing root dot removed.
#[cfg(any(windows, test))]
pub fn normalize_host(raw: &str) -> Option<String> {
    let host = raw.trim().to_ascii_lowercase();
    let host = host.trim_end_matches('.');
    if host.is_empty() || host.len() > 253 {
        return None;
    }
    if !host
        .chars()
        .all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '.')
    {
        return None;
    }
    Some(host.to_string())
}

/// True when `host` is `suffix` or a subdomain of it.
///
/// The label boundary check keeps `notdoubleclick.net` and
/// `doubleclick.net.example.com` out of the match.
#[cfg(any(windows, test))]
pub fn host_matches(host: &str, suffix: &str) -> bool {
    if host.is_empty() || suffix.is_empty() || host.len() < suffix.len() {
        return false;
    }
    if host == suffix {
        return true;
    }
    if !host.ends_with(suffix) {
        return false;
    }
    host.as_bytes()[host.len() - suffix.len() - 1] == b'.'
}

#[cfg(any(windows, test))]
pub fn is_blocked_host(host: &str) -> bool {
    BLOCKED_HOST_SUFFIXES
        .iter()
        .any(|suffix| host_matches(host, suffix))
}

/// Decide whether a subresource request should be refused.
///
/// Top-level navigations are never blocked, and first-party resources served
/// from the document's own host are never blocked.
#[cfg(any(windows, test))]
pub fn should_block_request(page_url: &str, request_url: &str, main_frame: bool) -> bool {
    if main_frame {
        return false;
    }
    let Some(target) = host_of(request_url) else {
        return false;
    };
    if !is_blocked_host(&target) {
        return false;
    }
    if let Some(page) = host_of(page_url) {
        if host_matches(&target, &page) {
            return false;
        }
    }
    true
}

/// Document-start script installed in every content frame.
///
/// `enabled` is the setting that was current when the webview was created. The
/// toolbar updates it afterwards with [`policy_script`], so the baked value only
/// covers the first moments of a page load.
pub fn init_script(enabled: bool) -> String {
    let hosts = serde_json::to_string(BLOCKED_HOST_SUFFIXES).unwrap_or_else(|_| "[]".to_string());
    let cosmetic = serde_json::to_string(COSMETIC_CSS).unwrap_or_else(|_| "\"\"".to_string());
    INIT_SCRIPT_TEMPLATE
        .replace("__RUDY_HOSTS__", &hosts)
        .replace("__RUDY_COSMETIC__", &cosmetic)
        .replace("__RUDY_ENABLED__", if enabled { "true" } else { "false" })
}

/// Update the in-page policy of an already loaded document.
pub fn policy_script(enabled: bool) -> String {
    format!(
        "(function(){{try{{var a=window.__rudyAdBlock;if(a)a.set({});}}catch(e){{}}}})()",
        if enabled { "true" } else { "false" }
    )
}

/// Read the number of requests the in-page layer refused in the current document.
pub fn count_script() -> &'static str {
    "(function(){try{var a=window.__rudyAdBlock;return String(a?a.count():0);}catch(e){return \"0\";}})()"
}

/// Cosmetic selectors. Only unambiguous advertising containers are listed, so a
/// page that names an unrelated container `.ad` is left alone.
const COSMETIC_CSS: &str = concat!(
    "ins.adsbygoogle,",
    "[id^=\"google_ads\"],[id^=\"div-gpt-ad\"],[id^=\"aswift_\"],",
    "[data-ad-client],[data-ad-slot],[data-google-query-id],",
    "iframe[src*=\"doubleclick.net\"],iframe[src*=\"googlesyndication.com\"],",
    "iframe[src*=\"amazon-adsystem.com\"],iframe[src*=\"googletagservices.com\"],",
    "[id^=\"taboola-\"],[class^=\"trc_related_container\"],[data-taboola-widget],",
    "[id^=\"outbrain_widget\"],[class^=\"ob-widget\"],",
    ".ad-slot,.ad-banner,.adsbox,amp-ad",
    "{display:none!important}"
);

const INIT_SCRIPT_TEMPLATE: &str = r#"(function () {
  if (window.__rudyAdBlock) return;
  "use strict";
  var HOSTS = __RUDY_HOSTS__;
  var state = { enabled: __RUDY_ENABLED__, blocked: 0 };
  var BLANK_IMAGE = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";
  var OWN = "";
  try { OWN = String(location.hostname || "").toLowerCase().replace(/\.$/, ""); } catch (e) {}

  function hostOf(value) {
    if (value === null || value === undefined) return "";
    var raw = String(value);
    if (!raw || raw.length > 2048) return "";
    try {
      var parsed = new URL(raw, document.baseURI || location.href);
      var protocol = parsed.protocol;
      if (protocol !== "http:" && protocol !== "https:") return "";
      return String(parsed.hostname || "").toLowerCase().replace(/\.$/, "");
    } catch (e) { return ""; }
  }

  function matches(host, suffix) {
    if (!host || !suffix || host.length < suffix.length) return false;
    if (host === suffix) return true;
    return host.lastIndexOf("." + suffix) === host.length - suffix.length - 1;
  }

  function isBlocked(value) {
    if (!state.enabled) return false;
    var host = hostOf(value);
    if (!host) return false;
    if (OWN && matches(host, OWN)) return false;
    for (var i = 0; i < HOSTS.length; i += 1) {
      if (matches(host, HOSTS[i])) return true;
    }
    return false;
  }

  function hit() { state.blocked += 1; }

  try {
    var originalFetch = window.fetch;
    if (typeof originalFetch === "function") {
      window.fetch = function (input) {
        var target = typeof input === "string" ? input : (input && input.url);
        if (target && isBlocked(target)) {
          hit();
          return Promise.reject(new TypeError("Failed to fetch"));
        }
        return originalFetch.apply(this, arguments);
      };
    }
  } catch (e) {}

  try {
    var xhr = window.XMLHttpRequest && window.XMLHttpRequest.prototype;
    if (xhr && xhr.open && xhr.send) {
      var originalOpen = xhr.open;
      var originalSend = xhr.send;
      xhr.open = function (method, url) {
        try { this.__rudyBlocked = !!(url && isBlocked(url)); } catch (e) {}
        return originalOpen.apply(this, arguments);
      };
      xhr.send = function () {
        if (this.__rudyBlocked) {
          hit();
          var self = this;
          setTimeout(function () {
            try {
              self.dispatchEvent(new Event("error"));
              self.dispatchEvent(new Event("loadend"));
            } catch (e) {}
          }, 0);
          return undefined;
        }
        return originalSend.apply(this, arguments);
      };
    }
  } catch (e) {}

  try {
    var navigatorRef = window.navigator;
    if (navigatorRef && typeof navigatorRef.sendBeacon === "function") {
      var originalBeacon = navigatorRef.sendBeacon;
      navigatorRef.sendBeacon = function (url) {
        if (isBlocked(url)) { hit(); return true; }
        return originalBeacon.apply(navigatorRef, arguments);
      };
    }
  } catch (e) {}

  function replaceSource(constructorName, replacement) {
    try {
      var proto = window[constructorName] && window[constructorName].prototype;
      if (!proto) return;
      var descriptor = Object.getOwnPropertyDescriptor(proto, "src");
      if (!descriptor || typeof descriptor.set !== "function") return;
      Object.defineProperty(proto, "src", {
        configurable: true,
        enumerable: descriptor.enumerable,
        get: descriptor.get,
        set: function (value) {
          if (isBlocked(value)) { hit(); return descriptor.set.call(this, replacement); }
          return descriptor.set.call(this, value);
        }
      });
    } catch (e) {}
  }

  replaceSource("HTMLImageElement", BLANK_IMAGE);
  replaceSource("HTMLIFrameElement", "about:blank");
  replaceSource("HTMLScriptElement", "data:text/javascript,");

  try {
    var elementProto = window.Element && window.Element.prototype;
    if (elementProto && elementProto.setAttribute) {
      var originalSetAttribute = elementProto.setAttribute;
      elementProto.setAttribute = function (name, value) {
        try {
          var key = String(name).toLowerCase();
          if ((key === "src" || key === "href") && typeof value === "string" && isBlocked(value)) {
            hit();
            var tag = this && this.tagName;
            if (key === "src" && tag === "IMG") return originalSetAttribute.call(this, key, BLANK_IMAGE);
            if (key === "src" && tag === "IFRAME") return originalSetAttribute.call(this, key, "about:blank");
            return undefined;
          }
        } catch (e) {}
        return originalSetAttribute.apply(this, arguments);
      };
    }
  } catch (e) {}

  function installCosmetic() {
    try {
      var parent = document.head || document.documentElement;
      if (!parent) return false;
      var style = document.createElement("style");
      style.setAttribute("data-rudy-adblock", "cosmetic");
      style.textContent = __RUDY_COSMETIC__;
      parent.appendChild(style);
      return true;
    } catch (e) { return false; }
  }

  if (!installCosmetic()) {
    try {
      var observer = new MutationObserver(function () {
        if (installCosmetic()) observer.disconnect();
      });
      observer.observe(document, { childList: true, subtree: true });
    } catch (e) {}
  }

  try {
    Object.defineProperty(window, "__rudyAdBlock", {
      configurable: false,
      enumerable: false,
      writable: false,
      value: {
        set: function (enabled) { state.enabled = !!enabled; },
        enabled: function () { return state.enabled; },
        count: function () { return state.blocked; }
      }
    });
  } catch (e) {}
})();"#;

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exact_and_subdomain_hosts_match() {
        assert!(host_matches("doubleclick.net", "doubleclick.net"));
        assert!(host_matches("ad.doubleclick.net", "doubleclick.net"));
        assert!(host_matches("a.b.doubleclick.net", "doubleclick.net"));
    }

    #[test]
    fn lookalike_hosts_do_not_match() {
        assert!(!host_matches("notdoubleclick.net", "doubleclick.net"));
        assert!(!host_matches(
            "doubleclick.net.example.com",
            "doubleclick.net"
        ));
        assert!(!host_matches("doubleclick.network", "doubleclick.net"));
        assert!(!host_matches("", "doubleclick.net"));
        assert!(!host_matches("doubleclick.net", ""));
    }

    #[test]
    fn hosts_are_normalized_to_lowercase_without_root_dot() {
        assert_eq!(
            normalize_host("  Ads.Example.ORG. "),
            Some("ads.example.org".to_string())
        );
        assert_eq!(normalize_host(""), None);
        assert_eq!(normalize_host("bad host"), None);
        assert_eq!(normalize_host("::1"), None);
    }

    #[test]
    fn non_web_schemes_have_no_host() {
        assert_eq!(host_of("about:blank"), None);
        assert_eq!(host_of("data:text/html,x"), None);
        assert_eq!(host_of("file:///c:/x"), None);
        assert_eq!(host_of("not a url"), None);
        assert_eq!(
            host_of("https://ads.example.com/x"),
            Some("ads.example.com".to_string())
        );
    }

    #[test]
    fn list_covers_the_documented_networks() {
        assert!(is_blocked_host("doubleclick.net"));
        assert!(is_blocked_host("pagead2.googlesyndication.com"));
        assert!(is_blocked_host("stats.g.doubleclick.net"));
        assert!(!is_blocked_host("example.com"));
        assert!(!is_blocked_host("googlevideo.com"));
        assert!(host_count() >= 60);
    }

    #[test]
    fn main_frame_requests_are_never_blocked() {
        assert!(!should_block_request(
            "https://example.com/",
            "https://doubleclick.net/",
            true
        ));
        assert!(should_block_request(
            "https://example.com/",
            "https://doubleclick.net/",
            false
        ));
    }

    #[test]
    fn first_party_resources_are_never_blocked() {
        assert!(!should_block_request(
            "https://doubleclick.net/page",
            "https://doubleclick.net/app.js",
            false
        ));
        assert!(!should_block_request(
            "https://site.example/",
            "https://site.example/tracker.gif",
            false
        ));
    }

    #[test]
    fn unknown_hosts_and_schemes_pass_through() {
        assert!(!should_block_request(
            "https://site.example/",
            "https://cdn.example/x.js",
            false
        ));
        assert!(!should_block_request(
            "https://site.example/",
            "data:image/gif;base64,AA",
            false
        ));
        assert!(!should_block_request(
            "https://site.example/",
            "wss://site.example/socket",
            false
        ));
    }

    #[test]
    fn init_script_embeds_every_host_and_the_policy() {
        let enabled = init_script(true);
        for host in BLOCKED_HOST_SUFFIXES {
            assert!(enabled.contains(host), "missing host {host}");
        }
        assert!(enabled.contains("enabled: true"));
        assert!(enabled.contains("display:none!important"));
        assert!(!enabled.contains("__RUDY_HOSTS__"));
        assert!(!enabled.contains("__RUDY_ENABLED__"));
        assert!(!enabled.contains("__RUDY_COSMETIC__"));

        let disabled = init_script(false);
        assert!(disabled.contains("enabled: false"));
    }

    #[test]
    fn policy_and_count_scripts_are_self_contained() {
        assert!(policy_script(true).contains("set(true)"));
        assert!(policy_script(false).contains("set(false)"));
        assert!(policy_script(true).starts_with("(function(){"));
        assert!(count_script().contains("__rudyAdBlock"));
    }
}
