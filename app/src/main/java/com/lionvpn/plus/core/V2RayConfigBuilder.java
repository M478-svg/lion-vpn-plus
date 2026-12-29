package com.lionvpn.plus.core;

import android.net.Uri;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

/**
 * Converts VLESS, VMess, Trojan, and Shadowsocks URIs into Xray-core JSON configuration.
 */
public class V2RayConfigBuilder {

    public static String buildJsonFromUri(String rawUri) throws Exception {
        String uri = rawUri.trim();
        JSONObject outbound;
        if (uri.startsWith("vless://")) {
            outbound = buildVless(uri);
        } else if (uri.startsWith("vmess://")) {
            outbound = buildVmess(uri);
        } else if (uri.startsWith("trojan://")) {
            outbound = buildTrojan(uri);
        } else if (uri.startsWith("ss://")) {
            outbound = buildShadowsocks(uri);
        } else {
            throw new IllegalArgumentException("Unsupported URI scheme");
        }

        JSONObject config = new JSONObject();
        config.put("log", new JSONObject().put("loglevel", "warning"));

        // Local SOCKS5 & HTTP inbounds for Android VpnService / tun2socks
        JSONArray inbounds = new JSONArray();
        inbounds.put(new JSONObject()
                .put("tag", "socks")
                .put("port", 10808)
                .put("listen", "127.0.0.1")
                .put("protocol", "socks")
                .put("settings", new JSONObject().put("auth", "noauth").put("udp", true)));
        config.put("inbounds", inbounds);

        JSONArray outbounds = new JSONArray();
        outbounds.put(outbound);
        outbounds.put(new JSONObject().put("tag", "direct").put("protocol", "freedom"));
        config.put("outbounds", outbounds);

        config.put("dns", new JSONObject().put("servers", new JSONArray().put("1.1.1.1").put("8.8.8.8")));
        return config.toString(2);
    }

    private static JSONObject buildVless(String raw) throws Exception {
        Uri u = Uri.parse(raw);
        String uuid = u.getUserInfo();
        String host = u.getHost();
        int port = u.getPort() > 0 ? u.getPort() : 443;
        String net = param(u, "type", "tcp");
        String security = param(u, "security", "tls");
        String sni = param(u, "sni", host);
        String path = param(u, "path", "/");

        JSONObject user = new JSONObject()
                .put("id", uuid)
                .put("encryption", param(u, "encryption", "none"));
        JSONObject vnext = new JSONObject()
                .put("address", host)
                .put("port", port)
                .put("users", new JSONArray().put(user));

        JSONObject stream = buildStreamSettings(net, security, sni, path);
        return new JSONObject()
                .put("tag", "proxy")
                .put("protocol", "vless")
                .put("settings", new JSONObject().put("vnext", new JSONArray().put(vnext)))
                .put("streamSettings", stream);
    }

    private static JSONObject buildVmess(String raw) throws Exception {
        String b64 = raw.substring("vmess://".length()).trim();
        String decoded = new String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8);
        JSONObject j = new JSONObject(decoded);

        JSONObject user = new JSONObject()
                .put("id", j.getString("id"))
                .put("alterId", j.optInt("aid", 0))
                .put("security", j.optString("scy", "auto"));
        JSONObject vnext = new JSONObject()
                .put("address", j.getString("add"))
                .put("port", j.optInt("port", 443))
                .put("users", new JSONArray().put(user));

        String net = j.optString("net", "tcp");
        String tls = j.optString("tls", "none");
        String sni = j.optString("sni", j.optString("host", j.getString("add")));
        String path = j.optString("path", "/");

        return new JSONObject()
                .put("tag", "proxy")
                .put("protocol", "vmess")
                .put("settings", new JSONObject().put("vnext", new JSONArray().put(vnext)))
                .put("streamSettings", buildStreamSettings(net, tls, sni, path));
    }

    private static JSONObject buildTrojan(String raw) throws Exception {
        Uri u = Uri.parse(raw);
        String host = u.getHost();
        int port = u.getPort() > 0 ? u.getPort() : 443;
        JSONObject server = new JSONObject()
                .put("address", host)
                .put("port", port)
                .put("password", u.getUserInfo());

        JSONObject stream = buildStreamSettings(
                param(u, "type", "tcp"),
                param(u, "security", "tls"),
                param(u, "sni", host),
                param(u, "path", "/")
        );
        return new JSONObject()
                .put("tag", "proxy")
                .put("protocol", "trojan")
                .put("settings", new JSONObject().put("servers", new JSONArray().put(server)))
                .put("streamSettings", stream);
    }

    private static JSONObject buildShadowsocks(String raw) throws Exception {
        Uri u = Uri.parse(raw);
        String host = u.getHost();
        int port = u.getPort() > 0 ? u.getPort() : 8388;
        String userInfo = u.getUserInfo() != null ? u.getUserInfo() : "";
        String[] parts = userInfo.contains(":")
                ? userInfo.split(":", 2)
                : new String(Base64.decode(userInfo, Base64.URL_SAFE), StandardCharsets.UTF_8).split(":", 2);

        JSONObject server = new JSONObject()
                .put("address", host)
                .put("port", port)
                .put("method", parts[0])
                .put("password", parts.length > 1 ? parts[1] : "");

        return new JSONObject()
                .put("tag", "proxy")
                .put("protocol", "shadowsocks")
                .put("settings", new JSONObject().put("servers", new JSONArray().put(server)));
    }

    private static JSONObject buildStreamSettings(String net, String security, String sni, String path) throws Exception {
        JSONObject stream = new JSONObject()
                .put("network", net)
                .put("security", security);
        if ("tls".equalsIgnoreCase(security)) {
            stream.put("tlsSettings", new JSONObject().put("serverName", sni).put("allowInsecure", false));
        }
        if ("ws".equalsIgnoreCase(net)) {
            stream.put("wsSettings", new JSONObject()
                    .put("path", path)
                    .put("headers", new JSONObject().put("Host", sni)));
        }
        return stream;
    }

    private static String param(Uri u, String key, String fallback) {
        String v = u.getQueryParameter(key);
        return (v != null && !v.isEmpty()) ? v : fallback;
    }
}
