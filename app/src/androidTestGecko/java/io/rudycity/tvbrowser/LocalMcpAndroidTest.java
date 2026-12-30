package io.rudycity.tvbrowser;

import static org.junit.Assert.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.junit.Test;

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4.class)
public class LocalMcpAndroidTest {
    private static final String INIT = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},\"clientInfo\":{\"name\":\"qa\",\"version\":\"1\"}}}";
    private static final String READY = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
    private static final String LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}";
    private static final String READ = "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"shared_page\",\"arguments\":{}}}";
    private static String post(LocalMcpServer s, String token, String host, String origin,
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
    private static String post(LocalMcpServer s, String body) throws Exception {
        return post(s, s.token(), URI.create(s.endpoint()).getAuthority(), null,
                LocalMcpProtocol.VERSION, body);
    }
    private static JSONObject data(String response) throws Exception {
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
            assertEquals(2, data(post(s, LIST)).getJSONObject("result").getJSONArray("tools").length());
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
        try { post(s, LIST); fail("Server stopped"); }
        catch (IOException expected) { /* Closed listener. */ }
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
}
