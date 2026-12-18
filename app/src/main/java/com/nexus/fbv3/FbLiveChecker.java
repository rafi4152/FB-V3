package com.nexus.fbv3;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.util.Base64;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.Authenticator;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.URL;

public class FbLiveChecker {
    public static boolean isVpnActive(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network active = cm.getActiveNetwork(); if (active == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(active);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        } catch (Exception e) { return false; }
    }

    public static boolean isBlockedBySimGuard(Context ctx, JSONObject profile) {
        if (!ConfigStore.isBlockRealSimIp(ctx)) return false;
        if (isVpnActive(ctx)) return false;
        if (ConfigStore.isUseGlobalProxy(ctx) && !ConfigStore.getGlobalProxy(ctx).trim().isEmpty()) return false;
        if (profile != null && !profile.optString("fb_proxy", "").trim().isEmpty()) return false;
        return true;
    }

    public static String checkUidLive(String uid) {
        String clean = uid == null ? "" : uid.trim();
        if (!clean.matches("^\\d{5,25}$")) return "CHECK";
        try {
            URL url = new URL("https://graph.facebook.com/" + clean + "/picture?type=normal");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(4000); conn.setReadTimeout(4000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36");
            int code = conn.getResponseCode();
            String loc = conn.getHeaderField("Location");
            if ((code == 301 || code == 302) && loc != null) {
                if (loc.contains("C5yt7C_3z") || loc.contains("static.xx.fbcdn.net/rsrc.php")) return "SUSPENDED";
                return "LIVE";
            }
            return code == 200 ? "LIVE" : "CHECK";
        } catch (Exception e) { return "CHECK"; }
    }

    // REAL LIVE PROXY TESTER (Tests HTTP/HTTPS/SOCKS5 proxy live & shows IP, Country, ISP & Latency ms!)
    public static String testProxyOrDirectLive(Context ctx, String proxyType, String hostPort, final String user, final String pass) {
        long t0 = System.currentTimeMillis();
        try {
            Proxy proxy = Proxy.NO_PROXY;
            boolean usingProxy = hostPort != null && !hostPort.trim().isEmpty() && !"None".equalsIgnoreCase(proxyType);
            if (usingProxy) {
                String clean = hostPort.trim().replaceFirst("(?i)^(https?|socks5?|socks4)://", "");
                String[] parts = clean.split(":");
                if (parts.length < 2) return "❌ Invalid Proxy format! Use host:port";
                String host = parts[0].trim();
                int port = Integer.parseInt(parts[1].trim());
                Proxy.Type pt = ("SOCKS5".equalsIgnoreCase(proxyType) || hostPort.toLowerCase().startsWith("socks")) ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
                proxy = new Proxy(pt, new InetSocketAddress(host, port));
                if (user != null && !user.trim().isEmpty()) {
                    Authenticator.setDefault(new Authenticator() {
                        @Override protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(user.trim(), (pass == null ? "" : pass.trim()).toCharArray());
                        }
                    });
                }
            }
            HttpURLConnection c = (HttpURLConnection) new URL("http://ip-api.com/json/?fields=status,country,city,query,isp").openConnection(proxy);
            if (usingProxy && user != null && !user.trim().isEmpty()) {
                String cred = Base64.encodeToString((user.trim() + ":" + (pass == null ? "" : pass.trim())).getBytes("UTF-8"), Base64.NO_WRAP);
                c.setRequestProperty("Proxy-Authorization", "Basic " + cred);
            }
            c.setConnectTimeout(6500); c.setReadTimeout(6500);
            int code = c.getResponseCode();
            long ms = System.currentTimeMillis() - t0;
            if (code != 200) return "❌ Proxy Failed (HTTP " + code + ") • " + ms + "ms";
            JSONObject j = new JSONObject(read(c.getInputStream()));
            if ("success".equalsIgnoreCase(j.optString("status"))) {
                String ip = j.optString("query");
                ConfigStore.appendIpHistory(ctx, "[" + ProfileDatabase.bdTime() + "] " + ip + " (" + j.optString("country") + ")");
                return (usingProxy ? "✅ PROXY WORKING LIVE!\n" : "📡 DIRECT CONNECTION:\n")
                    + "IP: " + ip + " (" + ms + " ms)\n"
                    + "Location: " + j.optString("city") + ", " + j.optString("country") + "\n"
                    + "ISP: " + j.optString("isp") + "\n"
                    + "VPN: " + (isVpnActive(ctx) ? "ACTIVE" : "OFF");
            }
            return "❌ IP API returned failure (" + ms + "ms)";
        } catch (Exception e) {
            return "❌ Proxy/IP Dead or Unreachable (" + (System.currentTimeMillis() - t0) + "ms):\n" + e.getMessage();
        }
    }

    public static String fetchLiveIp(Context ctx) { return testProxyOrDirectLive(ctx, "None", "", "", ""); }

    private static String read(InputStream is) {
        if (is == null) return "";
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); return sb.toString();
        } catch (Exception e) { return ""; }
    }
}
