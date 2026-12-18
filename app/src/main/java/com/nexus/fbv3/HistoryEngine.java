package com.nexus.fbv3;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;

public class HistoryEngine {
    private static File file(Context c) { return new File(ProfileDatabase.getDbRoot(c), "history_v3.json"); }
    public static synchronized JSONArray loadAll(Context c) { return ProfileDatabase.loadArray(file(c)); }

    public static synchronized JSONArray loadForProfile(Context c, String profileId) {
        JSONArray all = loadAll(c);
        if (profileId == null || profileId.isEmpty()) return all;
        JSONArray out = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o != null && profileId.equals(o.optString("pid"))) out.put(o);
        }
        return out;
    }

    public static synchronized void clearForProfile(Context c, String profileId) {
        if (profileId == null || profileId.isEmpty()) { ProfileDatabase.saveArray(file(c), new JSONArray()); return; }
        JSONArray all = loadAll(c); JSONArray keep = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o != null && !profileId.equals(o.optString("pid"))) keep.put(o);
        }
        ProfileDatabase.saveArray(file(c), keep);
    }

    public static synchronized void record(Context c, String profileId, String profileName, String url, String title) {
        if (url == null || !url.startsWith("http") || ConfigStore.isNoHistoryOn(c)) return;
        try {
            JSONArray old = loadAll(c); JSONArray nxt = new JSONArray();
            nxt.put(new JSONObject()
                .put("pid", profileId == null ? "" : profileId)
                .put("pname", profileName == null ? "FB-V3" : profileName)
                .put("url", url)
                .put("title", (title == null || title.trim().isEmpty()) ? url : title.trim())
                .put("time", ProfileDatabase.bdTime()));
            for (int i = 0; i < Math.min(old.length(), 499); i++) {
                JSONObject o = old.optJSONObject(i);
                if (o != null && !(url.equalsIgnoreCase(o.optString("url")) && (profileId == null || profileId.equals(o.optString("pid"))))) {
                    nxt.put(o);
                }
            }
            ProfileDatabase.saveArray(file(c), nxt);
        } catch (Exception ignored) {}
    }
}
