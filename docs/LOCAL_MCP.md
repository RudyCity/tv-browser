# Local MCP & RTunnel beta

Scope: Android `Local MCP` panel, off by default. After explicit Start, the app opens a random-port listener bound to IPv4 loopback (`127.0.0.1:<port>`). On `gecko` and `preview` (WebView, API 26+, `arm64-v8a`/`x86_64`) builds packaged with `:rtunnel`, the user can also explicitly start an opt-in Cloudflare quick tunnel (`https://<sub>.trycloudflare.com`) backed by `TunnelService` from the private `github.com/RudyCity/rtunnel` repository (`0.2.1`, commit `586f1091edf6138b63c05ec5a226531bcd0380dc`). The session stays alive across `Activity` pause/backgrounding so the user can switch apps to connect an MCP client; explicit Stop or `Activity` destroy closes the listener and stops the tunnel. No token, request, browser data or secret is logged.

A compatible native client uses the [MCP 2025-06-18 Streamable HTTP transport](https://modelcontextprotocol.io/specification/2025-06-18/basic/transports) at the displayed endpoint (POST /mcp only, JSON responses; GET and DELETE return 405). Use Authorization: Bearer with the temporary token, Content-Type: application/json, and Accept: application/json, text/event-stream. Origin is not accepted. Host must exactly match the numeric loopback endpoint or — only while the RTunnel session reports `RUNNING` — the exact active `<sub>.trycloudflare.com` hostname (optional `:443`). The server negotiates protocol 2025-06-18, expects notifications/initialized next, and requires MCP-Protocol-Version: 2025-06-18 for subsequent requests. A single native client owns each temporary session; restart to reinitialize. The app does not implement the later revision or claim interoperability with a particular commercial MCP client.

| Tool | Input | Output |
| --- | --- | --- |
| browser_health | Empty object | Local service running status only |
| shared_page | Empty object | One reviewed origin and optional manually prepared excerpt, consumed on first read; otherwise an explicit error |
| propose_navigation | One HTTPS example-domain root from the declared schema | A queued proposal, not navigation; one pending proposal at a time |

## Settings & secret storage

Settings > **MCP & TUNNEL** owns persistent MCP configuration in a dedicated `mcp_settings` preferences file (separate from browser profiles):

- **MCP Secret Key:** optional custom bearer secret (32–256 printable ASCII characters, no whitespace). Saved encrypted with an Android Keystore `AES/GCM/NoPadding` 256-bit key on API 23+ (`FLAG_SECURE` dialog, autofill disabled, no personalized learning). Leaving it blank reverts to an auto-generated ephemeral 256-bit key per session. Unreadable ciphertext fails closed and falls back to ephemeral mode. Changes take effect on the next session start.
- **Keep MCP Alive in Background:** default on; when off, `MainActivity.onPause()` stops the listener and tunnel.
- **Auto-Start Cloudflare Tunnel:** default off; shown only on `gecko`/`preview` builds with `:rtunnel` and a compatible `libcloudflared.so`. Note: `:rtunnel` `0.2.1` supports credential-free `trycloudflare.com` quick tunnels only, so there is no Cloudflare account/named-tunnel token field.

## Explicit review

The user must open an eligible normal HTTPS page. From Browser Tools > Local MCP > Review current public share, they may enter or paste up to 500 characters of public text themselves, preview the exact content, then approve once or cancel. An empty excerpt shares only the origin. Links, control characters and common sensitive-looking identifiers are refused; no automatic DOM selection, page extraction, title, query, fragment, history, hidden field, cookie, password or account data is read. The excerpt is delivered as explicitly labelled untrusted text; it is never executed or treated as a command. Filters are not a guarantee of public classification; the user must review and attest the text. The user can revoke before the client consumes it, and a changed tab/page generation invalidates pending share. Activity pause or Close revokes the entire session.

Navigation is a proposal for an IANA example.com, example.org or example.net HTTPS root only. The client cannot submit path, query, fragment, embedded credentials, private/local address, alternate scheme, custom port or arbitrary domain. The server never opens or fetches anything. In the foreground panel the user chooses Review navigation proposal, sees the exact destination and can Decline or Open & stop. Only the latter consumes the reviewed pending proposal, revokes the listener and invokes normal browser navigation in the active non-private tab. No further automated action occurs. No browser mutation, unattended loop, click/type/upload, transaction, remote control, arbitrary redirects or cross-app access is offered.

## ChatGPT connector compatibility

[Official ChatGPT custom MCP support](https://help.openai.com/en/articles/12584461-connecting-custom-mcp-servers-in-chatgpt) describes full custom MCP connectivity as a web feature; ChatGPT cannot directly reach a service bound to Android loopback. [OpenAI secure MCP tunnel guidance](https://developers.openai.com/api/docs/guides/secure-mcp-tunnels) describes Platform tunnel identity, runtime authentication and a reachable upstream MCP server. The official tunnel-client distributions support Linux, macOS and Windows; Android support is not established. This product is therefore a local-only Android beta, not a Dot connector, remote MCP relay or AI-model client. No public listener, tunnel, proxy, mobile connector pairing, or API key has been configured.

A future authenticated connector would need supported transport/client pairing, independent security review, explicit user-managed permissions, identity, HTTPS, revocation and verified end-to-end compatibility in the target client. A broader host allowlist would require a separate review of public visibility, DNS/redirect behavior and account boundaries. No generic browsing, automatic page extraction or remote automation is claimed.

## Verification

0.8.30: 98/98 host tests and 6/6 Android 15 x86_64 tests passed. Host and Android instrumentation use actual local sockets and bounded input fixtures. UI acceptance uses the real production panel with an explicitly synthetic public-origin fixture and recording navigation callback while the emulator remains offline. Tests assert no share before consent, one-shot excerpt receipt, stale-page denial, no navigation before review, decline, ineligible-owner denial and callback only after listener revocation. This proves consent UI and callback ownership, not real public-network page loading. Android physical-device acceptance and actual ChatGPT/Dot pairing remain untested.
