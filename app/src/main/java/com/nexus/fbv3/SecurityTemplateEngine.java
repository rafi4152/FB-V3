package com.nexus.fbv3;

import android.content.Context;
import android.webkit.WebSettings;
import androidx.webkit.UserAgentMetadata;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;
import org.json.JSONObject;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SecurityTemplateEngine {
    public static final String MODE_SMART = "GOLOGIN_SMART";
    public static final String MODE_REAL = "REAL_NATIVE";
    public static final String MODE_STRICT_PC = "STRICT_PC";

    public static final String[] MODES = {MODE_SMART, MODE_REAL, MODE_STRICT_PC};
    public static final String[] MODE_LABELS = {
        "GoLogin Smart Coherent (Matching Client Hints — FB Safe)",
        "Real Native Chrome (Zero JS Touch — PixelScan Cleanest)",
        "Strict Windows PC Mode (Win32 + Client Hints + 1280px PC)"
    };

    private static final String[][] ANDROID_MODELS = {
        {"SM-S928B", "14"}, {"SM-S918B", "14"}, {"SM-A556B", "14"}, {"SM-A356E", "14"},
        {"Pixel 9 Pro", "15"}, {"Pixel 8 Pro", "14"}, {"Pixel 8a", "14"}, {"Pixel 7a", "14"},
        {"23127PN0CG", "14"}, {"2311DRK48G", "14"}, {"CPH2581", "14"}, {"CPH2609", "14"},
        {"V2324A", "14"}, {"M2102J20SG", "13"}, {"NE2215", "14"}, {"Nothing A065", "14"}
    };
    private static final String[][] PC_GPUS = {
        {"Google Inc. (Intel)", "ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0)"},
        {"Google Inc. (NVIDIA)", "ANGLE (NVIDIA, NVIDIA GeForce GTX 1660 SUPER Direct3D11 vs_5_0 ps_5_0)"},
        {"Google Inc. (NVIDIA)", "ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0)"},
        {"Google Inc. (AMD)", "ANGLE (AMD, AMD Radeon RX 6600 Direct3D11 vs_5_0 ps_5_0)"}
    };
    private static final Pattern CHROME_VER = Pattern.compile("Chrome/([0-9.]+)");

    public static String extractRealChromeVer(String systemUa) {
        if (systemUa != null) {
            Matcher m = CHROME_VER.matcher(systemUa);
            if (m.find()) return m.group(1);
        }
        return "134.0.6998.135";
    }

    public static String extractMajorVer(String fullVer) {
        if (fullVer == null || fullVer.isEmpty()) return "134";
        int dot = fullVer.indexOf('.');
        return dot > 0 ? fullVer.substring(0, dot) : fullVer;
    }

    public static JSONObject buildIdentity(String profileId, String defaultMode) {
        long seed = 1L;
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest((profileId == null ? "fbv3" : profileId).getBytes("UTF-8"));
            long v = 0; for (int i = 0; i < 8; i++) v = (v << 8) | (d[i] & 0xFFL);
            seed = Math.abs(v) % 300000000L;
        } catch (Exception ignored) {}
        String[] dev = ANDROID_MODELS[(int) (seed % ANDROID_MODELS.length)];
        String[] gpu = PC_GPUS[(int) ((seed / 7L) % PC_GPUS.length)];
        JSONObject o = new JSONObject();
        try {
            String m = normalizeMode((defaultMode == null || defaultMode.isEmpty() || "BALANCED".equals(defaultMode)) ? MODE_SMART : defaultMode);
            o.put("sec_mode", m);
            o.put("fp_code", String.format("GL3-%09d", seed + 1L));
            o.put("fp_seed", (int) (seed % 999983L) + 17);
            o.put("fp_model", dev[0]);
            o.put("fp_android", dev[1]);
            o.put("fp_webgl_vendor", gpu[0]);
            o.put("fp_webgl_renderer", gpu[1]);
            o.put("fp_cpu", (seed % 2 == 0) ? 8 : 6);
            o.put("fp_ram", (seed % 2 == 0) ? 8 : 12);
        } catch (Exception ignored) {}
        return o;
    }

    public static String normalizeMode(String m) {
        if ("REAL".equalsIgnoreCase(m) || MODE_REAL.equalsIgnoreCase(m)) return MODE_REAL;
        if ("STRICT".equalsIgnoreCase(m) || MODE_STRICT_PC.equalsIgnoreCase(m)) return MODE_STRICT_PC;
        return MODE_SMART;
    }

    public static String mobileUaForProfile(JSONObject profile, String systemDefaultUa) {
        String custom = profile != null ? profile.optString("custom_ua", "").trim() : "";
        if (!custom.isEmpty()) return custom;
        String realVer = extractRealChromeVer(systemDefaultUa);
        String mode = normalizeMode(profile != null ? profile.optString("sec_mode", MODE_SMART) : MODE_SMART);
        if (MODE_REAL.equals(mode)) {
            return (systemDefaultUa != null ? systemDefaultUa : ("Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + realVer + " Mobile Safari/537.36")).replace("; wv)", ")");
        }
        String model = profile != null ? profile.optString("fp_model", "SM-S928B") : "SM-S928B";
        String andV = profile != null ? profile.optString("fp_android", "14") : "14";
        return "Mozilla/5.0 (Linux; Android " + andV + "; " + model + ") AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + realVer + " Mobile Safari/537.36";
    }

    public static String desktopUaForProfile(JSONObject profile, String systemDefaultUa) {
        String custom = profile != null ? profile.optString("custom_ua", "").trim() : "";
        if (!custom.isEmpty()) return custom;
        String realVer = extractRealChromeVer(systemDefaultUa);
        String mode = normalizeMode(profile != null ? profile.optString("sec_mode", MODE_SMART) : MODE_SMART);
        if (MODE_STRICT_PC.equals(mode)) {
            return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + realVer + " Safari/537.36";
        }
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + realVer + " Safari/537.36";
    }

    // CORE FIX: Synchronizes User-Agent string + Chromium C++ Sec-CH-UA / UserAgentMetadata!
    // Fixes BOTH: (1) Sites refusing Desktop Mode, (2) PixelScan Browser/Client-Hints mismatch!
    public static void applyToWebSettings(WebSettings ws, JSONObject profile, boolean desktopMode, String systemDefaultUa) {
        if (ws == null) return;
        String ua = desktopMode ? desktopUaForProfile(profile, systemDefaultUa) : mobileUaForProfile(profile, systemDefaultUa);
        ws.setUserAgentString(ua);

        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return;
            String fullVer = extractRealChromeVer(systemDefaultUa);
            String major = extractMajorVer(fullVer);
            String mode = normalizeMode(profile != null ? profile.optString("sec_mode", MODE_SMART) : MODE_SMART);

            List<UserAgentMetadata.BrandVersion> brands = Arrays.asList(
                new UserAgentMetadata.BrandVersion.Builder().setBrand("Not(A:Brand").setMajorVersion("99").setFullVersion("99.0.0.0").build(),
                new UserAgentMetadata.BrandVersion.Builder().setBrand("Chromium").setMajorVersion(major).setFullVersion(fullVer).build(),
                new UserAgentMetadata.BrandVersion.Builder().setBrand("Google Chrome").setMajorVersion(major).setFullVersion(fullVer).build()
            );

            UserAgentMetadata.Builder mb = new UserAgentMetadata.Builder()
                .setBrandVersionList(brands)
                .setFullVersion(fullVer)
                .setBitness(64);

            if (desktopMode) {
                mb.setMobile(false).setModel("");
                if (MODE_STRICT_PC.equals(mode)) {
                    mb.setPlatform("Windows").setPlatformVersion("15.0.0").setArchitecture("x86");
                } else {
                    mb.setPlatform("Linux").setPlatformVersion("6.6.0").setArchitecture("x86");
                }
            } else {
                String model = MODE_REAL.equals(mode) ? "" : (profile != null ? profile.optString("fp_model", "SM-S928B") : "SM-S928B");
                String andV = profile != null ? profile.optString("fp_android", "14") : "14";
                mb.setMobile(true).setPlatform("Android").setPlatformVersion(andV + ".0.0").setArchitecture("arm").setModel(model);
            }
            WebSettingsCompat.setUserAgentMetadata(ws, mb.build());
        } catch (Throwable ignored) {}
    }

    // ZERO JS tampering in REAL_NATIVE (and in GOLOGIN_SMART unless user explicitly turns ON Hash Noise!)
    public static String buildInjectionJs(Context ctx, JSONObject profile, boolean desktopMode) {
        if (profile == null) return "";
        String mode = normalizeMode(profile.optString("sec_mode", MODE_SMART));
        if (MODE_REAL.equals(mode)) return "";

        boolean hashNoise = ctx != null && ConfigStore.isHashNoiseOn(ctx);
        boolean strictWin = MODE_STRICT_PC.equals(mode) && desktopMode;
        if (!hashNoise && !strictWin) return "";

        int seed = profile.optInt("fp_seed", 17);
        int cpu = profile.optInt("fp_cpu", 8);
        int ram = profile.optInt("fp_ram", 8);
        String ven = JSONObject.quote(profile.optString("fp_webgl_vendor", "Google Inc. (Intel)"));
        String ren = JSONObject.quote(profile.optString("fp_webgl_renderer", "ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11)"));

        StringBuilder js = new StringBuilder();
        js.append("(function(){if(window.__f3p)return;window.__f3p=1;try{");

        if (hashNoise) {
            int shift = (seed % 3) + 1;
            int pxIdx = (seed % 7) * 4;
            js.append("const _oTD=HTMLCanvasElement.prototype.toDataURL;")
              .append("HTMLCanvasElement.prototype.toDataURL=function(){try{if(!this.__c3&&this.width>16&&this.height>16){const c=this.getContext('2d');if(c){const d=c.getImageData(0,0,4,4);d.data[").append(pxIdx).append("]=(d.data[").append(pxIdx).append("]^").append(shift).append(")&255;c.putImageData(d,0,0);this.__c3=1;}}}catch(e){}return _oTD.apply(this,arguments);};");
            js.append("if(window.AudioBuffer&&AudioBuffer.prototype.getChannelData){const _oAC=AudioBuffer.prototype.getChannelData;const _eps=((").append(seed).append("%9)+1)*1e-7;")
              .append("AudioBuffer.prototype.getChannelData=function(){const a=_oAC.apply(this,arguments);if(a&&a.length>4&&!this.__a3){a[2]=a[2]+_eps;this.__a3=1;}return a;};}");
        }

        if (strictWin) {
            js.append("Object.defineProperty(Navigator.prototype,'platform',{get:()=>'Win32',configurable:true});")
              .append("Object.defineProperty(Navigator.prototype,'maxTouchPoints',{get:()=>0,configurable:true});")
              .append("Object.defineProperty(Navigator.prototype,'hardwareConcurrency',{get:()=>").append(cpu).append(",configurable:true});")
              .append("Object.defineProperty(Navigator.prototype,'deviceMemory',{get:()=>").append(ram).append(",configurable:true});")
              .append("const _pGl=function(p){if(!p||!p.getParameter)return;const o=p.getParameter;p.getParameter=function(k){if(k===37445)return ").append(ven).append(";if(k===37446)return ").append(ren).append(";return o.call(this,k);};};")
              .append("if(window.WebGLRenderingContext)_pGl(WebGLRenderingContext.prototype);")
              .append("if(window.WebGL2RenderingContext)_pGl(WebGL2RenderingContext.prototype);");
        }
        js.append("}catch(e){}})();");
        return js.toString();
    }
}
