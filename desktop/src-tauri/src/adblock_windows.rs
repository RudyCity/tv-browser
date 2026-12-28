//! Native request blocking for WebView2 content webviews on Windows.
//!
//! Tauri's portable `on_web_resource_request` hook is never invoked for HTTP(S)
//! requests by the current `tauri-runtime-wry`, so this module reaches the
//! WebView2 COM API directly through `Webview::with_webview`.
//!
//! The filter is registered for every resource context except `DOCUMENT`, which
//! is what keeps a top-level navigation and an iframe document load out of the
//! block list by construction. `adblock::should_block_request` still applies the
//! first-party exemption, using the document URL the sender reports.

use std::sync::atomic::{AtomicBool, AtomicUsize, Ordering};
use std::sync::Arc;

use tauri::webview::PlatformWebview;
use webview2_com::Microsoft::Web::WebView2::Win32::{
    ICoreWebView2, COREWEBVIEW2_WEB_RESOURCE_CONTEXT,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_CSP_VIOLATION_REPORT,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_EVENT_SOURCE, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_FETCH,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_FONT, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_IMAGE,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_MANIFEST, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_MEDIA,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_OTHER, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_PING,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_SCRIPT, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_SIGNED_EXCHANGE,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_STYLESHEET, COREWEBVIEW2_WEB_RESOURCE_CONTEXT_TEXT_TRACK,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_WEBSOCKET,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_XML_HTTP_REQUEST,
};
use webview2_com::WebResourceRequestedEventHandler;
use windows::core::{HSTRING, PWSTR};
use windows::Win32::System::Com::{CoTaskMemFree, IStream};

use crate::adblock;

/// Report type for a filter that could not be attached.
pub type Reporter = Arc<dyn Fn(String) + Send + Sync>;

/// Status a refused request receives. An empty 403 is what a request refused by
/// the network looks like to the page.
const BLOCK_STATUS: i32 = 403;
const BLOCK_REASON: &str = "Blocked";
const BLOCK_HEADERS: &str = "Content-Type: text/plain";

/// Resource contexts that are filtered. `DOCUMENT` is intentionally absent.
const FILTERED_CONTEXTS: &[COREWEBVIEW2_WEB_RESOURCE_CONTEXT] = &[
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_STYLESHEET,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_IMAGE,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_MEDIA,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_FONT,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_SCRIPT,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_XML_HTTP_REQUEST,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_FETCH,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_TEXT_TRACK,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_EVENT_SOURCE,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_WEBSOCKET,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_MANIFEST,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_SIGNED_EXCHANGE,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_PING,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_CSP_VIOLATION_REPORT,
    COREWEBVIEW2_WEB_RESOURCE_CONTEXT_OTHER,
];

/// Take ownership of a COM-allocated UTF-16 string and free the buffer.
///
/// WebView2 returns `PWSTR` values from `CoTaskMemAlloc`, so releasing them is
/// the caller's job. This runs for every subresource request, which is why the
/// buffer is freed immediately instead of being leaked.
unsafe fn take_pwstr(pointer: PWSTR) -> String {
    if pointer.is_null() {
        return String::new();
    }
    let mut length = 0usize;
    while length < 8192 && unsafe { *pointer.0.add(length) } != 0 {
        length += 1;
    }
    let text = unsafe { String::from_utf16_lossy(std::slice::from_raw_parts(pointer.0, length)) };
    unsafe { CoTaskMemFree(Some(pointer.0 as *const std::ffi::c_void)) };
    text
}

/// Attach the filter to a content webview.
///
/// Failures are reported to `report` instead of unwinding, because a missing
/// native filter must not stop a tab from opening. The in-page layer stays active
/// either way.
pub fn install(
    webview: &tauri::Webview,
    enabled: Arc<AtomicBool>,
    blocked: Arc<AtomicUsize>,
    report: Reporter,
) {
    let inner_report = Arc::clone(&report);
    let attached = webview.with_webview(move |platform: PlatformWebview| {
        match unsafe { attach(&platform, enabled, blocked) } {
            Ok(()) => {}
            Err(error) => inner_report(format!("ad block filter unavailable: {error}")),
        }
    });
    if let Err(error) = attached {
        report(format!("ad block filter unavailable: {error}"));
    }
}

unsafe fn attach(
    platform: &PlatformWebview,
    enabled: Arc<AtomicBool>,
    blocked: Arc<AtomicUsize>,
) -> windows::core::Result<()> {
    let core: ICoreWebView2 = platform.controller().CoreWebView2()?;
    let environment = platform.environment();
    let wildcard = HSTRING::from("*");

    for context in FILTERED_CONTEXTS {
        unsafe { core.AddWebResourceRequestedFilter(&wildcard, *context)? };
    }

    let handler = WebResourceRequestedEventHandler::create(Box::new(move |sender, args| {
        let Some(args) = args else {
            return Ok(());
        };
        if !enabled.load(Ordering::Relaxed) {
            return Ok(());
        }

        let request = unsafe { args.Request()? };
        let mut raw = PWSTR::null();
        if unsafe { request.Uri(&mut raw) }.is_err() {
            return Ok(());
        }
        let target = unsafe { take_pwstr(raw) };
        if target.is_empty() {
            return Ok(());
        }

        let document = sender
            .and_then(|sender| {
                let mut source = PWSTR::null();
                if unsafe { sender.Source(&mut source) }.is_err() {
                    return None;
                }
                Some(unsafe { take_pwstr(source) })
            })
            .unwrap_or_default();

        if !adblock::should_block_request(&document, &target, false) {
            return Ok(());
        }

        let response = unsafe {
            environment.CreateWebResourceResponse(
                None::<&IStream>,
                BLOCK_STATUS,
                &HSTRING::from(BLOCK_REASON),
                &HSTRING::from(BLOCK_HEADERS),
            )?
        };
        unsafe { args.SetResponse(&response)? };
        blocked.fetch_add(1, Ordering::Relaxed);
        Ok(())
    }));

    let mut token = 0i64;
    unsafe { core.add_WebResourceRequested(&handler, &mut token)? };
    Ok(())
}
