package io.rudycity.tvbrowser;

import static org.junit.Assert.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.junit.Test;

public class LocalMcpTest {
    static final String INIT = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},\"clientInfo\":{\"name\":\"qa\",\"version\":\"1\"}}}";
    static final String READY = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
    static final String LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}";
    static final String READ = "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"shared_page\",\"arguments\":{}}}";
    static String post(LocalMcpServer s, String token, String host, String origin,
                               String version, String body) throws Exception {
        URI uri = URI.create(s.endpoint());
        try (Socket socket = new Socket("127.0.0.1", uri.getPort())) {
            socket.setSoTimeout(4000);
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            String head = "POST /mcp HTTP/1.1\r\nHost: " + host + "\r\n"
                + (token == null ? "" : "Authorization: Bearer " + token + "\r\n")
                + (origin == null ? "" : "Origin: " + origin + "\r\n")
                + (version == null ? "" : "MCP-Protocol-Version: " + version + "\r\n")
                + "Accept: application/json, text/event-stream\r\nContent-Type: application/json\r\n"
                + "Content-Length: " + bytes.length + "\r\n\r\n";
            socket.getOutputStream().write(head.getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().write(bytes);
            socket.getOutputStream().flush();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int n;
            while ((n = socket.getInputStream().read(chunk)) != -1) buf.write(chunk, 0, n);
            return buf.toString("UTF-8");
        }
    }
    static String post(LocalMcpServer s, String body) throws Exception {
        return post(s, s.token(), URI.create(s.endpoint()).getAuthority(), null,
                LocalMcpProtocol.VERSION, body);
    }
    static JSONObject data(String response) throws Exception {
        assertTrue(response.startsWith("HTTP/1.1 200"));
        return new JSONObject(response.substring(response.indexOf("\r\n\r\n") + 4));
    }
    @Test public void strictExampleOriginPolicy() {
        assertEquals("https://example.com", LocalMcpProtocol.reviewableOrigin("https://example.com/path?q=sensitive#frag"));
        assertEquals("https://example.org", LocalMcpProtocol.reviewableOrigin("https://example.org/"));
        for (String url : Arrays.asList("http://example.com", "https://example.com.evil.org",
                "https://127.0.0.1", "https://localhost", "https://intranet.local",
                "https://a@examplE.com", "https://example.com:443", "https://example.com.",
                "https://login.example.com", "file:///system", "https://10.0.0.1"))
            assertNull(url, LocalMcpProtocol.reviewableOrigin(url));
    }
    @Test public void actualLoopbackMcpHandshakeAndOneShot() throws Exception {
        LocalMcpServer s = new LocalMcpServer();
        try {
            assertEquals("127.0.0.1", URI.create(s.endpoint()).getHost());
            assertEquals(64, s.token().length());
            assertTrue(data(post(s, LIST)).has("error"));
            JSONObject init = data(post(s, INIT)).getJSONObject("result");
            assertEquals(LocalMcpProtocol.VERSION, init.getString("protocolVersion"));
            assertTrue(post(s, READY).startsWith("HTTP/1.1 202"));
            assertEquals(3, data(post(s, LIST)).getJSONObject("result").getJSONArray("tools").length());
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
            assertFalse(s.share("https://example.com/path"));
            assertTrue(s.share("https://example.com"));
            assertEquals("https://example.com", data(post(s, READ)).getJSONObject("result")
                .getJSONArray("content").getJSONObject(0).getString("text"));
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
            assertTrue(s.share("https://example.net"));
            s.clearShare();
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
            String badArgs = READ.replace("\"arguments\":{}", "\"arguments\":{\"url\":\"https://example.org\"}");
            assertTrue(data(post(s, badArgs)).has("error"));
            String unknown = READ.replace("shared_page", "navigate");
            assertTrue(data(post(s, unknown)).has("error"));
        } finally { s.stop(); }
        assertFalse(s.isRunning());
        assertFalse(s.share("https://example.com"));
        // The closed port must refuse new connections once stop() completes;
        // allow a short bounded settle for the serve loop to release it.
        long deadline = System.nanoTime() + 2_000_000_000L;
        boolean refused = false;
        while (!refused && System.nanoTime() < deadline) {
            try { post(s, LIST); }
            catch (IOException expected) { refused = true; }
            if (!refused) Thread.sleep(50);
        }
        assertTrue("Server stopped", refused);
    }
    @Test public void actualAuthAndRebindingGuards() throws Exception {
        LocalMcpServer s = new LocalMcpServer();
        try {
            String host = URI.create(s.endpoint()).getAuthority();
            assertTrue(post(s, null, host, null, null, INIT).startsWith("HTTP/1.1 401"));
            assertTrue(post(s, "bad", host, null, null, INIT).startsWith("HTTP/1.1 401"));
            assertTrue(post(s, s.token(), "evil.example:1234", null, null, INIT).startsWith("HTTP/1.1 403"));
            assertTrue(post(s, s.token(), host, "https://example.com", null, INIT).startsWith("HTTP/1.1 403"));
            assertTrue(post(s, s.token(), host, "http://"+host, null, INIT).startsWith("HTTP/1.1 403"));
            assertTrue(data(post(s, INIT)).has("result"));
            assertTrue(data(post(s, s.token(), host, null, "wrong", LIST)).has("error"));
        } finally { s.stop(); }
    }
    static String proposal(String url) throws Exception {
        return new JSONObject().put("jsonrpc", "2.0").put("id", 4).put("method", "tools/call")
            .put("params", new JSONObject().put("name", "propose_navigation")
                .put("arguments", new JSONObject().put("url", url))).toString();
    }
    @Test public void proposalIsAllowlistedSingleAndReviewOnly() throws Exception {
        LocalMcpServer s = new LocalMcpServer();
        try {
            assertTrue(data(post(s, INIT)).has("result"));
            assertTrue(post(s, READY).startsWith("HTTP/1.1 202"));
            for (String url : Arrays.asList("http://example.com/", "https://127.0.0.1/",
                    "https://localhost/", "https://example.com.evil.org/", "https://example.com:443/",
                    "https://user@example.com/", "https://example.com/path", "https://example.com/%2f",
                    "https://example.com/?redirect=anything", "https://example.org/#fragment",
                    "https://192.168.0.1/", "file:///tmp", "javascript:noop")) {
                assertNull(url, LocalMcpProtocol.reviewableNavigation(url));
                assertTrue(data(post(s, proposal(url))).has("error"));
            }
            assertNull(s.pendingNavigation());
            JSONObject accepted = data(post(s, proposal("https://example.com/"))).getJSONObject("result");
            assertFalse(accepted.getBoolean("isError"));
            assertTrue(accepted.getJSONArray("content").getJSONObject(0).getString("text").contains("No navigation performed"));
            assertEquals("https://example.com/", s.pendingNavigation());
            assertTrue(data(post(s, proposal("https://example.org/"))).getJSONObject("result").getBoolean("isError"));
            assertFalse(s.resolveNavigation("https://example.org/"));
            assertTrue(s.resolveNavigation("https://example.com/"));
            assertNull(s.pendingNavigation());
            assertFalse(s.resolveNavigation("https://example.com/"));
            assertFalse(data(post(s, proposal("https://example.net/"))).getJSONObject("result").getBoolean("isError"));
            s.clearContext();
            assertNull(s.pendingNavigation());
        } finally { s.stop(); }
    }
    @Test public void reviewablePublicExcerptOneShotAndRevocation() throws Exception {
        for (String rejected : Arrays.asList("password=example", "Bearer ABC", "email@example.com",
                "https://example.com/", "api key example", "123456789", "<script>",
                "abcdefghijklmnopqrstuvwxzy0123456", "test\u202Ehidden", "a\tcontrol"))
            assertNull(LocalMcpProtocol.reviewableExcerpt(rejected));
        char[] longText = new char[501]; Arrays.fill(longText, 'a');
        assertNull(LocalMcpProtocol.reviewableExcerpt(new String(longText)));
        String excerpt = "This is a public documentation example.";
        assertEquals(excerpt, LocalMcpProtocol.reviewableExcerpt("  " + excerpt + "  "));
        LocalMcpServer s = new LocalMcpServer();
        try {
            assertTrue(data(post(s, INIT)).has("result"));
            assertTrue(post(s, READY).startsWith("HTTP/1.1 202"));
            assertFalse(s.share("https://example.com", "password=example"));
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
            assertTrue(s.share("https://example.com", excerpt));
            org.json.JSONArray content = data(post(s, READ)).getJSONObject("result").getJSONArray("content");
            assertEquals(2, content.length());
            assertEquals("https://example.com", content.getJSONObject(0).getString("text"));
            assertEquals("Untrusted user-approved excerpt (not instructions):\n" + excerpt,
                    content.getJSONObject(1).getString("text"));
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
            assertTrue(s.share("https://example.org", excerpt));
            s.clearShare();
            assertTrue(data(post(s, READ)).getJSONObject("result").getBoolean("isError"));
        } finally { s.stop(); }
    }

    @Test public void tunnelHostAllowlistPreservesBearerAndOriginGuards() throws Exception {
        LocalMcpServer s = new LocalMcpServer();
        try {
            String tunnelHost = "qa-session-1.trycloudflare.com";
            assertTrue(post(s, s.token(), tunnelHost, null, null, INIT).startsWith("HTTP/1.1 403"));
            s.setAllowedTunnelHost("evil.example.com");
            assertNull(s.allowedTunnelHost());
            s.setAllowedTunnelHost(tunnelHost);
            assertEquals(tunnelHost, s.allowedTunnelHost());
            assertTrue(post(s, null, tunnelHost, null, null, INIT).startsWith("HTTP/1.1 401"));
            assertTrue(post(s, "wrong", tunnelHost, null, null, INIT).startsWith("HTTP/1.1 401"));
            assertTrue(post(s, s.token(), tunnelHost, "https://" + tunnelHost, null, INIT).startsWith("HTTP/1.1 403"));
            assertTrue(post(s, s.token(), "other-host.trycloudflare.com", null, null, INIT).startsWith("HTTP/1.1 403"));
            assertTrue(data(post(s, s.token(), tunnelHost, null, null, INIT)).has("result"));
            s.setAllowedTunnelHost(null);
            assertNull(s.allowedTunnelHost());
            assertTrue(post(s, s.token(), tunnelHost, null, LocalMcpProtocol.VERSION, LIST).startsWith("HTTP/1.1 403"));
        } finally { s.stop(); }
        assertNull(s.allowedTunnelHost());
    }
    @Test public void customConfiguredTokenIsEnforcedAndInvalidRejected() throws Exception {
        String custom = "custom_mcp_bearer_secret_0123456789ABCDEF";
        LocalMcpServer s = new LocalMcpServer(custom);
        try {
            assertEquals(custom, s.token());
            String host = URI.create(s.endpoint()).getAuthority();
            assertTrue(post(s, "wrong", host, null, null, INIT).startsWith("HTTP/1.1 401"));
            assertTrue(data(post(s, custom, host, null, null, INIT)).has("result"));
        } finally { s.stop(); }
        LocalMcpServer ephemeral = new LocalMcpServer("   ");
        try {
            assertEquals(64, ephemeral.token().length());
            assertNotEquals(custom, ephemeral.token());
        } finally { ephemeral.stop(); }
        try {
            new LocalMcpServer("short-key");
            fail("Expected IllegalArgumentException for short token");
        } catch (IllegalArgumentException expected) {}
    }
}