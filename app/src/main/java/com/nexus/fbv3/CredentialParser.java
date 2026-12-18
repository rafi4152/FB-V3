package com.nexus.fbv3;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CredentialParser {
    public static class Parsed {
        public String name = "", folder = "", uid = "", username = "", pass = "", totp2fa = "", email = "", emailPass = "", emailNote = "", cookie = "", proxy = "", note = "";
    }
    private static final Pattern C_USER = Pattern.compile("c_user=(\\d{5,25})");
    private static final Pattern UID_NUM = Pattern.compile("^\\d{6,25}$");

    public static List<String> splitCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQ = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQ && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else inQ = !inQ;
            } else if (ch == ',' && !inQ) { out.add(cur.toString().trim()); cur.setLength(0); }
            else cur.append(ch);
        }
        out.add(cur.toString().trim());
        return out;
    }

    public static Parsed parseLine(String raw) {
        Parsed out = new Parsed();
        if (raw == null || raw.trim().isEmpty()) return out;
        String s = raw.trim();

        if (s.startsWith("[")) {
            out.cookie = s;
            Matcher m = Pattern.compile("\"name\"\\s*:\\s*\"c_user\"[^}]*\"value\"\\s*:\\s*\"(\\d{5,25})\"").matcher(s);
            if (m.find()) out.uid = m.group(1);
            return out;
        }

        // CSV Sheet Row (Name,Folder,Status,UID,Username,Pass,2FA,Email,EmailPass,EmailNote,Cookie,Proxy,Note)
        if (s.contains(",") && !s.contains("|")) {
            List<String> cols = splitCsvLine(s);
            if (cols.size() >= 4 && !"Name".equalsIgnoreCase(cols.get(0))) {
                out.name = cols.get(0);
                out.folder = cols.size() > 1 ? cols.get(1) : "";
                out.uid = cols.size() > 3 ? cols.get(3) : "";
                if (cols.size() >= 12) {
                    out.username = cols.get(4);
                    out.pass = cols.get(5);
                    out.totp2fa = cols.get(6);
                    out.email = cols.get(7);
                    out.emailPass = cols.get(8);
                    out.emailNote = cols.get(9);
                    out.cookie = cols.get(10);
                    out.proxy = cols.get(11);
                    out.note = cols.size() > 12 ? cols.get(12) : "";
                } else {
                    out.pass = cols.size() > 4 ? cols.get(4) : "";
                    out.totp2fa = cols.size() > 5 ? cols.get(5) : "";
                    out.cookie = cols.size() > 6 ? cols.get(6) : "";
                    out.proxy = cols.size() > 7 ? cols.get(7) : "";
                    out.note = cols.size() > 8 ? cols.get(8) : "";
                }
                if (out.uid.isEmpty() && !out.cookie.isEmpty()) {
                    Matcher m = C_USER.matcher(out.cookie); if (m.find()) out.uid = m.group(1);
                }
                return out;
            }
        }

        Matcher mc = C_USER.matcher(s);
        if (mc.find()) {
            out.uid = mc.group(1);
            if (!s.contains("|")) { out.cookie = s.endsWith(";") ? s : (s + ";"); return out; }
        }

        if (s.contains("|") || s.contains("\t") || (s.contains(":") && !s.contains("c_user="))) {
            String delim = s.contains("|") ? "\\|" : (s.contains("\t") ? "\t" : ":");
            String[] parts = s.split(delim, -1);
            for (int i = 0; i < parts.length; i++) {
                String p = parts[i].trim(); if (p.isEmpty()) continue;
                if (p.contains("c_user=") || p.contains("xs=")) {
                    out.cookie = p;
                    Matcher m2 = C_USER.matcher(p); if (m2.find() && out.uid.isEmpty()) out.uid = m2.group(1);
                } else if (p.contains("@") && p.contains(".") && out.email.isEmpty()) {
                    out.email = p;
                } else if ((p.matches("^[0-9.]+:\\d{2,5}.*$") || p.toLowerCase().startsWith("socks") || p.toLowerCase().startsWith("http")) && out.proxy.isEmpty()) {
                    out.proxy = p;
                } else if (i == 0 && UID_NUM.matcher(p).matches()) {
                    out.uid = p;
                } else if (out.uid.isEmpty() && i == 0) {
                    out.username = p.replace("@", "");
                } else if (out.pass.isEmpty()) {
                    out.pass = p;
                } else if (out.totp2fa.isEmpty() && p.replace(" ", "").matches("^[A-Za-z2-7]{12,64}$")) {
                    out.totp2fa = p.replace(" ", "").toUpperCase();
                } else if (!out.email.isEmpty() && out.emailPass.isEmpty()) {
                    out.emailPass = p;
                }
            }
            return out;
        }
        if (UID_NUM.matcher(s).matches()) out.uid = s;
        return out;
    }

    public static void apply(JSONObject profile, Parsed p) {
        if (profile == null || p == null) return;
        try {
            if (!p.name.isEmpty()) profile.put("name", p.name);
            if (!p.folder.isEmpty() && !"All".equals(p.folder)) profile.put("folder", p.folder);
            if (!p.uid.isEmpty()) {
                profile.put("fb_uid", p.uid);
                if (profile.optString("name", "").startsWith("FB-V3")) profile.put("name", "FB-" + (p.uid.length() > 6 ? p.uid.substring(p.uid.length() - 6) : p.uid));
            }
            if (!p.username.isEmpty()) profile.put("fb_username", p.username);
            if (!p.pass.isEmpty()) profile.put("fb_pass", p.pass);
            if (!p.totp2fa.isEmpty()) profile.put("fb_2fa", p.totp2fa);
            if (!p.email.isEmpty()) profile.put("fb_email", p.email);
            if (!p.emailPass.isEmpty()) profile.put("fb_email_pass", p.emailPass);
            if (!p.emailNote.isEmpty()) profile.put("fb_email_note", p.emailNote);
            if (!p.cookie.isEmpty()) profile.put("fb_cookie", p.cookie);
            if (!p.proxy.isEmpty()) {
                profile.put("fb_proxy", p.proxy);
                profile.put("proxy_type", p.proxy.toLowerCase().startsWith("socks") ? "SOCKS5" : "HTTP");
            }
            if (!p.note.isEmpty()) profile.put("note", p.note);
        } catch (Exception ignored) {}
    }
}
