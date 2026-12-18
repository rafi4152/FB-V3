package com.nexus.fbv3;

import android.app.ActivityManager;
import android.content.Context;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class SlotManager {
    private static JSONObject MEM = null;
    private static long MEM_TS = 0L;

    private static File file(Context c) { return new File(ProfileDatabase.getDbRoot(c), "slots_v3.json"); }

    private static synchronized JSONObject load(Context c) {
        long now = System.currentTimeMillis();
        if (MEM != null && (now - MEM_TS) < 350L) return MEM;
        try {
            File f = file(c); if (!f.exists()) { MEM = new JSONObject(); MEM_TS = now; return MEM; }
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); MEM = new JSONObject(sb.toString()); MEM_TS = now; return MEM;
        } catch (Exception e) { return new JSONObject(); }
    }

    private static synchronized void save(Context c, JSONObject o) {
        MEM = o; MEM_TS = System.currentTimeMillis();
        try {
            File f = file(c); File tmp = new File(f.getParentFile(), "slots_v3.tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(o.toString().getBytes("UTF-8")); fos.flush(); fos.close();
            tmp.renameTo(f);
        } catch (Exception ignored) {}
    }

    public static synchronized void pruneDeadSlots(Context c) {
        try {
            MEM = null; JSONObject map = load(c); if (map.length() == 0) return;
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return;
            List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
            if (procs == null) return;
            String pkg = c.getPackageName();
            Set<Integer> alive = new HashSet<>();
            for (ActivityManager.RunningAppProcessInfo p : procs) {
                if (p != null && p.processName != null && p.processName.startsWith(pkg + ":slot")) {
                    try { alive.add(Integer.parseInt(p.processName.substring((pkg + ":slot").length()))); } catch (Exception ignored) {}
                }
            }
            List<String> dead = new ArrayList<>();
            Iterator<String> it = map.keys();
            while (it.hasNext()) { String pid = it.next(); if (!alive.contains(map.optInt(pid, -1))) dead.add(pid); }
            if (!dead.isEmpty()) { for (String d : dead) map.remove(d); save(c, map); }
        } catch (Throwable ignored) {}
    }

    public static Class<?> slotClass(int s) {
        switch (s) {
            case 1: return BrowserSlot1Activity.class; case 2: return BrowserSlot2Activity.class;
            case 3: return BrowserSlot3Activity.class; case 4: return BrowserSlot4Activity.class;
            case 5: return BrowserSlot5Activity.class; case 6: return BrowserSlot6Activity.class;
            case 7: return BrowserSlot7Activity.class; case 8: return BrowserSlot8Activity.class;
            case 9: return BrowserSlot9Activity.class; case 10: return BrowserSlot10Activity.class;
            default: return BrowserSlot1Activity.class;
        }
    }

    public static synchronized boolean isRunning(Context c, String pid) { return pid != null && !pid.isEmpty() && load(c).has(pid); }
    public static synchronized int count(Context c) { return load(c).length(); }

    public static synchronized int allocate(Context c, String pid) {
        if (pid == null || pid.isEmpty()) return -1;
        pruneDeadSlots(c);
        JSONObject m = load(c);
        if (m.has(pid)) return m.optInt(pid, 1);
        boolean[] used = new boolean[11];
        Iterator<String> it = m.keys();
        while (it.hasNext()) { int s = m.optInt(it.next(), -1); if (s >= 1 && s <= 10) used[s] = true; }
        for (int s = 1; s <= 10; s++) {
            if (!used[s]) { try { m.put(pid, s); save(c, m); } catch (Exception ignored) {} return s; }
        }
        return -1;
    }

    public static synchronized int stop(Context c, String pid) {
        MEM = null; JSONObject m = load(c);
        int s = m.optInt(pid, -1);
        if (s > 0) { m.remove(pid); save(c, m); }
        return s;
    }

    public static synchronized void stopAll(Context c) { save(c, new JSONObject()); }

    public static synchronized List<String> runningPids(Context c) {
        List<String> out = new ArrayList<>();
        Iterator<String> it = load(c).keys();
        while (it.hasNext()) out.add(it.next());
        return out;
    }
}
