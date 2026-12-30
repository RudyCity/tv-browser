# Local MCP prototype

Scope: Android foreground panel, off by default. The app opens a random-port listener bound to IPv4 loopback only after an explicit Start. The user can review its endpoint and temporary 256-bit bearer in a protected dialog. Stop, close, or Activity pause revokes the session and closes the listener. No token, request, browser data or secret is logged. There is no background service or external listener.

The compatible native client uses the [MCP 2025-06-18 Streamable HTTP transport](https://modelcontextprotocol.io/specification/2025-06-18/basic/transports) at the displayed endpoint (POST /mcp only, JSON responses; GET and DELETE return 405). Use Authorization: Bearer with the temporary token, Content-Type: application/json, and Accept: application/json, text/event-stream. Origin is not accepted, and Host must exactly match the numeric loopback endpoint. The server negotiates protocol 2025-06-18, expects notifications/initialized next, and requires MCP-Protocol-Version: 2025-06-18 for subsequent requests. A single native client owns each temporary session; restart to reinitialize. The app does not implement the later revision or claim interoperability with a particular commercial MCP client.

| Tool | Input | Output |
| --- | --- | --- |
| browser_health | Empty object | Local service running status only |
| shared_page | Empty object | One reviewed origin, consumed on first read; otherwise an explicit error |

The user must open an eligible normal HTTPS page and approve the exact origin through the local panel. The prototype deliberately permits only IANA example.com, example.org and example.net; it cannot infer whether arbitrary sites are public or signed in. Paths, query strings, fragments, titles, DOM, cookies, credentials and browsing history are never sent. An authenticated client cannot request URLs, crawl, click, type, upload, run JavaScript, perform transactions or control other apps. Navigation proposals and text excerpts are not implemented.

There is no AI model or key, no remote service, no automatic tunnel, and no ChatGPT/Dot pairing. A later authenticated connector would require an independent security review, explicit user-controlled permissions, HTTPS and identity, revocation, restricted tool schemas and an integration test in the actual client's supported MCP transport. No production tunnel or external port exposure is part of this prototype.

Host tests use actual local sockets and exercise handshake, auth, DNS rebinding protection, one-shot share, revoke, argument rejection and listener stop. The Android UI and physical-device acceptance are separate gates.

QA 0.8.29: 96/96 host tests and 3/3 Android 15 x86_64 instrumentation tests passed using real loopback sockets. Android Tools menu, default disabled/start, protected details, Home share denial, explicit stop and Activity pause-to-Home revocation were verified. Positive share through UI was not run because QA remained offline; the one-shot approval consumption was tested using an isolated example-origin fixture. Physical Android device and actual Dot connection were not tested.
