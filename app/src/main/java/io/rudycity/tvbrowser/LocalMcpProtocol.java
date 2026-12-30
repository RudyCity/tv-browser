package io.rudycity.tvbrowser;

import java.net.URI;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One local client; only explicitly copied, synthetic public origins are exposed. */
final class LocalMcpProtocol {
    static final String VERSION = "2025-06-18";
    private boolean initializing, ready, revoked;
    private String sharedOrigin;

    static String reviewableOrigin(String url) {
        if (url == null || url.length() > 2048) return null;
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null
                    || uri.getRawUserInfo() != null || uri.getPort() != -1) return null;
            host = host.toLowerCase(Locale.ROOT);
            // This prototype deliberately permits only IANA documentation domains;
            // it cannot infer public visibility or account state from a hostname.
            if (!host.equals("example.com") && !host.equals("example.org")
                    && !host.equals("example.net")) return null;
            return "https://" + host;
        } catch (Exception invalid) { return null; }
    }

    synchronized boolean share(String origin) {
        if (revoked || origin == null || !origin.equals(reviewableOrigin(origin))) return false;
        sharedOrigin = origin;
        return true;
    }
    synchronized void clearShare() { sharedOrigin = null; }
    synchronized boolean hasShare() { return sharedOrigin != null; }
    synchronized void revoke() { revoked = true; ready = false; sharedOrigin = null; }

    private static JSONObject object(Object... entries) throws JSONException {
        JSONObject obj = new JSONObject();
        for (int i = 0; i < entries.length; i += 2)
            obj.put((String) entries[i], entries[i + 1]);
        return obj;
    }
    private static JSONObject ok(Object id, Object result) throws JSONException {
        return object("jsonrpc", "2.0", "id", id, "result", result);
    }
    private static JSONObject error(Object id, int code, String message) throws JSONException {
        return object("jsonrpc", "2.0", "id", id, "error", object("code", code, "message", message));
    }
    private static JSONObject tool(String name, String description) throws JSONException {
        return object("name", name, "description", description,
            "inputSchema", object("type", "object", "properties", new JSONObject(),
                "additionalProperties", false),
            "annotations", object("readOnlyHint", true, "openWorldHint", false));
    }
    private static JSONObject text(String value, boolean failed) throws JSONException {
        return object("content", new JSONArray().put(object("type", "text", "text", value)),
                "isError", failed);
    }

    /** Returns null for valid notifications. No data from the web page is accessed here. */
    synchronized JSONObject handle(String body, String version) throws JSONException {
        JSONObject req;
        try { req = new JSONObject(body); }
        catch (JSONException malformed) { return error(JSONObject.NULL, -32700, "Parse error"); }
        Object id = req.opt("id");
        boolean notification = id == null;
        if (id == null) id = JSONObject.NULL;
        if (!"2.0".equals(req.optString("jsonrpc")) || !(req.opt("method") instanceof String)
                || !(id == JSONObject.NULL || id instanceof String || id instanceof Number)
                || (req.has("params") && !(req.opt("params") instanceof JSONObject))) {
            return error(JSONObject.NULL, -32600, "Invalid request");
        }
        String method = req.getString("method");
        JSONObject params = req.optJSONObject("params");
        if (params == null) params = new JSONObject();
        if (revoked) return error(id, -32000, "Stopped");
        if ("initialize".equals(method) && !notification) {
            if (initializing || ready || params.optString("protocolVersion").isEmpty()
                    || params.optJSONObject("capabilities") == null
                    || params.optJSONObject("clientInfo") == null)
                return error(id, -32602, "Use protocol " + VERSION);
            initializing = true;
            return ok(id, object("protocolVersion", VERSION,
                "capabilities", object("tools", object("listChanged", false)),
                "serverInfo", object("name", "Rudy Browser Local MCP", "version", "0.8.29")));
        }
        if (!VERSION.equals(version)) return error(id, -32602, "Protocol version header required");
        if ("notifications/initialized".equals(method) && notification && initializing && !ready) {
            ready = true;
            return null;
        }
        if (notification) return null;
        if (!ready) return error(id, -32000, "Initialize first");
        if ("ping".equals(method)) return ok(id, new JSONObject());
        if ("tools/list".equals(method)) {
            if (params.length() != 0) return error(id, -32602, "No parameters supported");
            return ok(id, object("tools", new JSONArray()
                .put(tool("browser_health", "Local service status only; no browser data."))
                .put(tool("shared_page", "One-shot origin approved explicitly in the browser UI."))));
        }
        if ("tools/call".equals(method)) {
            String name = params.optString("name");
            JSONObject args = params.optJSONObject("arguments");
            if (params.length() != (params.has("arguments") ? 2 : 1)
                    || (params.has("arguments") && (args == null || args.length() != 0)))
                return error(id, -32602, "Tool takes no arguments");
            if ("browser_health".equals(name)) return ok(id, text("Running: local, foreground, read-only", false));
            if ("shared_page".equals(name)) {
                if (sharedOrigin == null) return ok(id, text("No approved origin is available.", true));
                String oneShot = sharedOrigin;
                sharedOrigin = null;
                return ok(id, text(oneShot, false));
            }
            return error(id, -32602, "Unknown tool");
        }
        return error(id, -32601, "Method not found");
    }
}
