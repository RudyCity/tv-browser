# Local MCP beta

Scope: Android foreground panel, off by default. The app opens a random-port listener bound to IPv4 loopback only after explicit Start. The user can review its endpoint and temporary 256-bit bearer in a protected dialog. Stop, close, or Activity pause revokes the session and closes the listener. No token, request, browser data or secret is logged. There is no background service or external listener.

A compatible native client uses the [MCP 2025-06-18 Streamable HTTP transport](https://modelcontextprotocol.io/specification/2025-06-18/basic/transports) at the displayed endpoint (POST /mcp only, JSON responses; GET and DELETE return 405). Use Authorization: Bearer with the temporary token, Content-Type: application/json, and Accept: application/json, text/event-stream. Origin is not accepted, and Host must exactly match the numeric loopback endpoint. The server negotiates protocol 2025-06-18, expects notifications/initialized next, and requires MCP-Protocol-Version: 2025-06-18 for subsequent requests. A single native client owns each temporary session; restart to reinitialize. The app does not implement the later revision or claim interoperability with a particular commercial MCP client.

| Tool | Input | Output |
| --- | --- | --- |
| browser_health | Empty object | Local service running status only |
| shared_page | Empty object | One reviewed origin and optional manually prepared excerpt, consumed on first read; otherwise an explicit error |
| propose_navigation | One HTTPS example-domain root from the declared schema | A queued proposal, not navigation; one pending proposal at a time |

## Explicit review

The user must open an eligible normal HTTPS page. From Browser Tools > Local MCP > Review current public share, they may enter or paste up to 500 characters of public text themselves, preview the exact content, then approve once or cancel. An empty excerpt shares only the origin. Links, control characters and common sensitive-looking identifiers are refused; no automatic DOM selection, page extraction, title, query, fragment, history, hidden field, cookie, password or account data is read. The excerpt is delivered as explicitly labelled untrusted text; it is never executed or treated as a command. Filters are not a guarantee of public classification; the user must review and attest the text. The user can revoke before the client consumes it, and a changed tab/page generation invalidates pending share. Activity pause or Close revokes the entire session.

Navigation is a proposal for an IANA example.com, example.org or example.net HTTPS root only. The client cannot submit path, query, fragment, embedded credentials, private/local address, alternate scheme, custom port or arbitrary domain. The server never opens or fetches anything. In the foreground panel the user chooses Review navigation proposal, sees the exact destination and can Decline or Open & stop. Only the latter consumes the reviewed pending proposal, revokes the listener and invokes normal browser navigation in the active non-private tab. No further automated action occurs. No browser mutation, unattended loop, click/type/upload, transaction, remote control, arbitrary redirects or cross-app access is offered.

## ChatGPT connector compatibility

[Official ChatGPT custom MCP support](https://help.openai.com/en/articles/12584461-connecting-custom-mcp-servers-in-chatgpt) describes full custom MCP connectivity as a web feature; ChatGPT cannot directly reach a service bound to Android loopback. [OpenAI secure MCP tunnel guidance](https://developers.openai.com/api/docs/guides/secure-mcp-tunnels) describes Platform tunnel identity, runtime authentication and a reachable upstream MCP server. The official tunnel-client distributions support Linux, macOS and Windows; Android support is not established. This product is therefore a local-only Android beta, not a Dot connector, remote MCP relay or AI-model client. No public listener, tunnel, proxy, mobile connector pairing, or API key has been configured.

A future authenticated connector would need supported transport/client pairing, independent security review, explicit user-managed permissions, identity, HTTPS, revocation and verified end-to-end compatibility in the target client. A broader host allowlist would require a separate review of public visibility, DNS/redirect behavior and account boundaries. No generic browsing, automatic page extraction or remote automation is claimed.

## Verification

0.8.30: 98/98 host tests and 6/6 Android 15 x86_64 tests passed. Host and Android instrumentation use actual local sockets and bounded input fixtures. UI acceptance uses the real production panel with an explicitly synthetic public-origin fixture and recording navigation callback while the emulator remains offline. Tests assert no share before consent, one-shot excerpt receipt, stale-page denial, no navigation before review, decline, ineligible-owner denial and callback only after listener revocation. This proves consent UI and callback ownership, not real public-network page loading. Android physical-device acceptance and actual ChatGPT/Dot pairing remain untested.
