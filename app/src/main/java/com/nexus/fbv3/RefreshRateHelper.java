package com.nexus.fbv3;

import android.app.Activity;
import android.view.Display;
import android.view.WindowManager;

public class RefreshRateHelper {
    public static int forceMaxHz(Activity a) {
        int bestHz = 60;
        try {
            Display d = a.getWindowManager().getDefaultDisplay();
            Display.Mode best = null;
            for (Display.Mode m : d.getSupportedModes()) {
                if (best == null || m.getRefreshRate() > best.getRefreshRate()) best = m;
            }
            if (best != null) {
                WindowManager.LayoutParams lp = a.getWindow().getAttributes();
                lp.preferredDisplayModeId = best.getModeId();
                a.getWindow().setAttributes(lp);
                bestHz = Math.round(best.getRefreshRate());
            }
        } catch (Throwable ignored) {}
        return bestHz;
    }
}
