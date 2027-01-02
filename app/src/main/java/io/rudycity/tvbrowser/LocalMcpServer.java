package io.rudycity.tvbrowser;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/** Strict local-only HTTP POST transport; never connects to a remote host. */
final class LocalMcpServer {
    private static final int MAX_LINE = 2048, MAX_HEADERS = 8192, MAX_BODY = 8192;
    private final LocalMcpProtocol protocol = new LocalMcpProtocol();
    private final String token;
    private final ServerSocket listener;
    private volatile boolean running = true;
    private volatile String allowedTunnelHost;
    private volatile Socket peer;
    private final Thread thread;

    LocalMcpServer() throws IOException { this(null); }

    LocalMcpServer(String configuredToken) throws IOException {
        String normalized = McpConfigPolicy.normalizeToken(configuredToken);
        if (normalized == null) throw new IllegalArgumentException("Invalid MCP bearer secret");
        token = normalized.isEmpty() ? McpConfigPolicy.generateHexToken() : normalized;
        listener = new ServerSocket();
        listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 2);
        thread = new Thread(this::serve, "rudy-local-mcp");
        thread.setDaemon(true);
        thread.start();
    }

    String endpoint() { return "http://127.0.0.1:" + listener.getLocalPort() + "/mcp"; }
    int port() { return listener.getLocalPort(); }
    void setAllowedTunnelHost(String host) {
        allowedTunnelHost = running ? McpTunnelPolicy.sanitizeTunnelHost(host) : null;
    }
    String allowedTunnelHost() { return allowedTunnelHost; }
    String token() { return token; }
    boolean share(String origin) { return running && protocol.share(origin); }
    boolean share(String origin, String excerpt) { return running && protocol.share(origin, excerpt); }
    String pendingNavigation() { return running ? protocol.pendingNavigation() : null; }
    boolean resolveNavigation(String reviewedUrl) { return running && protocol.resolveNavigation(reviewedUrl); }
    void clearContext() { protocol.clearContext(); }
    boolean hasShare() { return running && protocol.hasShare(); }
    void clearShare() { protocol.clearShare(); }
    boolean isRunning() { return running; }

    void stop() {
        running = false;
        allowedTunnelHost = null;
        protocol.revoke();
        try { listener.close(); } catch (IOException ignored) {}
        Socket active = peer;
        if (active != null) try { active.close(); } catch (IOException ignored) {}
        // Closing the listener does not by itself prove the serve loop has
        // exited; on some platforms a connect can still complete against the
        // dying backlog until the loop actually terminates.
        if (thread != Thread.currentThread()) {
            try { thread.join(1000); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        }
    }

    private void serve() {
        while (running) {
            try (Socket socket = listener.accept()) {
                peer = socket;
                if (!running || !socket.getInetAddress().isLoopbackAddress()) continue;
                socket.setSoTimeout(2000);
                handle(socket);
            } catch (IOException ignored) { /* Never log request, token or page data. */ }
            finally { peer = null; }
        }
    }

    private static String line(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; i < MAX_LINE; i++) {
            int b = in.read();
            if (b < 0) throw new EOFException();
            if (b == '\r') {
                if (in.read() != '\n') throw new IOException("Malformed line");
                return bytes.toString("US-ASCII");
            }
            if (b < 32 || b > 126) throw new IOException("Malformed line");
            bytes.write(b);
        }
        throw new IOException("Line limit");
    }

    private void handle(Socket socket) throws IOException {
        InputStream in = new BufferedInputStream(socket.getInputStream());
        OutputStream out = socket.getOutputStream();
        String request = line(in);
        Map<String, String> headers = new HashMap<>();
        int total = 0;
        while (true) {
            String value = line(in);
            if (value.isEmpty()) break;
            total += value.length() + 2;
            int split = value.indexOf(':');
            if (total > MAX_HEADERS || split < 1) { reply(out, 400, null); return; }
            String name = value.substring(0, split).toLowerCase(Locale.ROOT);
            if (!name.matches("[a-z0-9-]+") || headers.containsKey(name)) { reply(out, 400, null); return; }
            headers.put(name, value.substring(split + 1).trim());
        }
        // Native MCP clients have no Origin. All browser origins (even localhost)
        // are refused. Host must match loopback or the active ephemeral tunnel host.
        if (headers.containsKey("origin")
                || !McpTunnelPolicy.isAllowedHost(headers.get("host"), listener.getLocalPort(), allowedTunnelHost)) {
            reject(in, out, headers, 403); return;
        }
        String bearer = headers.get("authorization");
        if (bearer == null || !MessageDigest.isEqual(("Bearer " + token).getBytes(StandardCharsets.UTF_8),
                bearer.getBytes(StandardCharsets.UTF_8))) { reject(in, out, headers, 401); return; }
        if ("GET /mcp HTTP/1.1".equals(request) || "DELETE /mcp HTTP/1.1".equals(request)) {
            reply(out, 405, null); return;
        }
        if (!"POST /mcp HTTP/1.1".equals(request)) { reply(out, 404, null); return; }
        if (headers.containsKey("transfer-encoding") || headers.containsKey("expect")
                || !"application/json".equals(headers.get("content-type"))) {
            reply(out, 400, null); return;
        }
        String accept = headers.get("accept");
        if (accept == null || !accept.contains("application/json") || !accept.contains("text/event-stream")) {
            reply(out, 406, null); return;
        }
        int length;
        try {
            String contentLength = headers.get("content-length");
            if (contentLength == null || !contentLength.matches("[0-9]{1,5}")) throw new NumberFormatException();
            length = Integer.parseInt(contentLength);
            if (length < 1 || length > MAX_BODY) throw new NumberFormatException();
        } catch (NumberFormatException invalid) { reply(out, 400, null); return; }
        byte[] body = new byte[length];
        new DataInputStream(in).readFully(body);
        if (!running) { reply(out, 403, null); return; }
        try {
            JSONObject json = protocol.handle(new String(body, StandardCharsets.UTF_8),
                    headers.get("mcp-protocol-version"));
            if (running) reply(out, json == null ? 202 : 200, json == null ? null : json.toString());
        } catch (Exception invalid) { reply(out, 400, null); }
    }

    private static void reject(InputStream in, OutputStream out, Map<String, String> headers,
                               int status) throws IOException {
        // Never parse denied requests. Drain only a small declared body before
        // closing so normal HTTP clients see the rejection, not TCP reset
        // from unread bytes. Invalid framing is closed without draining.
        String length = headers.get("content-length");
        if (!headers.containsKey("transfer-encoding") && length != null && length.matches("[0-9]{1,5}")) {
            int n = Integer.parseInt(length);
            if (n >= 0 && n <= MAX_BODY) {
                try { new DataInputStream(in).readFully(new byte[n]); }
                catch (IOException ignored) { /* Socket timeout remains bounded. */ }
            }
        }
        reply(out, status, null);
    }

    private static void reply(OutputStream out, int status, String json) throws IOException {
        String reason;
        switch (status) {
            case 200: reason = "OK"; break;
            case 202: reason = "Accepted"; break;
            case 401: reason = "Unauthorized"; break;
            case 403: reason = "Forbidden"; break;
            case 404: reason = "Not Found"; break;
            case 405: reason = "Method Not Allowed"; break;
            case 406: reason = "Not Acceptable"; break;
            default: reason = "Bad Request";
        }
        byte[] body = json == null ? new byte[0] : json.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 " + status + " " + reason + "\r\nConnection: close\r\n"
                + "Cache-Control: no-store\r\n"
                + (status == 401 ? "WWW-Authenticate: Bearer\r\n" : "")
                + (status == 405 ? "Allow: POST\r\n" : "")
                + (json == null ? "" : "Content-Type: application/json\r\n")
                + "Content-Length: " + body.length + "\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }
}
