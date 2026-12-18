package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class BookmarkManager {
    private static File file(Context c) { return new File(ProfileDatabase.getDbRoot(c), "global_bookmarks_v3.json"); }

    public static synchronized JSONArray load(Context c) {
        JSONArray a = ProfileDatabase.loadArray(file(c));
        if (a.length() > 0) return a;
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getAssets().open("fb_bookmarks.json"), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close();
            JSONArray def = new JSONObject(sb.toString()).optJSONArray("sites");
            if (def != null && def.length() > 0) { save(c, def); return def; }
        } catch (Exception ignored) {}
        return new JSONArray();
    }

    public static synchronized void save(Context c, JSONArray a) { ProfileDatabase.saveArray(file(c), a); }

    public static synchronized void resetDefaults(Context c) {
        file(c).delete();
        load(c);
    }

    public static void showEditorSheet(final Context ctx, final Runnable onChanged) {
        final JSONArray arr = load(ctx);
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("+ Add New Global Bookmark", "যেকোনো সাইট বা ফেসবুক লিংক যোগ করো", "ADD", () -> editOne(ctx, -1, onChanged)));
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i; JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            items.add(new GlassSheetHelper.Item(o.optString("title"), o.optString("url"), "EDIT", () -> editOne(ctx, idx, onChanged)));
        }
        items.add(new GlassSheetHelper.Item("Reset Default Bookmarks", "FB Mobile, Web PC, Biz Suite, Limited, Secure, PixelScan FP", "RESET", () -> {
            resetDefaults(ctx); Toast.makeText(ctx, "↺ Default Bookmarks Restored!", Toast.LENGTH_SHORT).show();
            if (onChanged != null) onChanged.run();
        }));
        GlassSheetHelper.showList(ctx, "Global Bookmarks Manager", "Via Start Page & Top Ribbon-এ সব বুকমার্ক দেখাবে", items);
    }

    private static void editOne(final Context ctx, final int idx, final Runnable onChanged) {
        final JSONArray arr = load(ctx);
        JSONObject old = (idx >= 0 && idx < arr.length()) ? arr.optJSONObject(idx) : null;
        int pad = Math.round(16 * ctx.getResources().getDisplayMetrics().density);
        LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(pad, pad/2, pad, pad/2);
        final EditText eT = new EditText(ctx); eT.setHint("Bookmark Title (e.g. PixelScan FP)"); eT.setText(old != null ? old.optString("title") : "");
        final EditText eU = new EditText(ctx); eU.setHint("URL (https://...)"); eU.setText(old != null ? old.optString("url") : "https://");
        final EditText eC = new EditText(ctx); eC.setHint("Card Color Hex (e.g. #1877F2)"); eC.setText(old != null ? old.optString("color", "#1877F2") : "#1877F2");
        lay.addView(eT); lay.addView(eU); lay.addView(eC);

        AlertDialog.Builder b = new AlertDialog.Builder(ctx).setTitle(old == null ? "Add Bookmark" : "Edit Bookmark").setView(lay)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    String t = eT.getText().toString().trim(), u = eU.getText().toString().trim(), col = eC.getText().toString().trim();
                    if (t.isEmpty() || u.isEmpty()) return;
                    if (!u.startsWith("http")) u = "https://" + u;
                    if (!col.matches("^#[0-9A-Fa-f]{6}$")) col = "#1877F2";
                    JSONObject it = new JSONObject().put("title", t).put("url", u).put("color", col);
                    if (idx >= 0 && idx < arr.length()) arr.put(idx, it); else arr.put(it);
                    save(ctx, arr); if (onChanged != null) onChanged.run();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null);
        if (old != null) {
            b.setNeutralButton("Delete", (d, w) -> {
                JSONArray nxt = new JSONArray();
                for (int k = 0; k < arr.length(); k++) if (k != idx) nxt.put(arr.optJSONObject(k));
                save(ctx, nxt); if (onChanged != null) onChanged.run();
            });
        }
        b.show();
    }
}
