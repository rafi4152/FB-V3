package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.widget.EditText;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class BrowserToolsSheet {

    public interface Host {
        Context ctx();
        String url();
        String title();
        String profileName();
        JSONObject profile();
        boolean isDesktop();
        boolean isNight();
        int autoRefreshSec();
        void toggleDesktop();
        void toggleNight();
        void runJs(String js);
        void navigate(String url);
        void reload();
        void openCookies();
        void openShield();
        void openScripts();
        void openHistory();
        void setAutoRefresh(int sec);
        void cycleZoom();
        void cycleDimmer();
        void toggleFullscreen();
        void setOrientation(int mode);
        void copy(String lbl, String txt);
        void cleanUrlReload();
        void openDownloads();
        void clearCacheNow();
    }

    public static void showMaster(final Host h) {
        List<GlassSheetHelper.Item> cats = new ArrayList<>();
        cats.add(new GlassSheetHelper.Item("Facebook Growth & Automation (12 Tools)", "Human Warm-Up, Reels MP4 Grabber, Autofill, English en_US, Biz Suite, Page Creator, 2FA & Spintax", "12 FB", () -> showFbTools(h)));
        cats.add(new GlassSheetHelper.Item("Display, Reading & Navigation (12 Tools)", "Zero-Cookie Desktop/Mobile, Night Mode, Reader Mode, Zoom, Dimmer, Fullscreen, Auto-Scroll & Orientation", "12 UI", () -> showDisplayTools(h)));
        cats.add(new GlassSheetHelper.Item("Privacy, Ad-Shield & Anti-Detect (10 Tools)", "1-Click Security Template (Real/Balanced/Strict), Element Ad-Hider, Copy Unlock, fbclid Stripper & Data Saver", "10 SEC", () -> showPrivacyTools(h)));
        cats.add(new GlassSheetHelper.Item("Media, Links, DevTools & Scripts (12 Tools)", "Find in Page, Bangla/EN Translate, Extract Images, Video Speed (0.5x-2x), Mute, Save HTML, JS Console & Source", "12 PRO", () -> showDevMediaTools(h)));
        GlassSheetHelper.showList(h.ctx(), "Extra Optional Browser Tools (50+)", "Profile: " + h.profileName() + " • Zero Clutter Modular Suite", cats);
    }

    private static void showFbTools(final Host h) {
        List<GlassSheetHelper.Item> c = new ArrayList<>();
        c.add(new GlassSheetHelper.Item("FB Human Warm-Up & Smart Automator", "Safe 2-5s human delay scroll / like / follow overlay", "AUTO", () -> h.runJs(JS_AUTOMATOR)));
        c.add(new GlassSheetHelper.Item("FB Reels & Video Direct MP4 Grabber", "Extract & download direct MP4 from current reel/video", "MP4", () -> h.runJs(JS_GRABBER)));
        c.add(new GlassSheetHelper.Item("Smart FB Registration & Bio Autofill", "256M+ persona auto-fill (Name, Password, Bio)", "FILL", () -> {
            JSONObject p = MotivationStudioEngine.generatePersona(h.ctx());
            h.runJs("(function(p){const sv=(e,v)=>{try{e.focus();e.value=v;e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));}catch(_){}};document.querySelectorAll('input,textarea').forEach(e=>{const n=((e.name||'')+' '+(e.placeholder||'')).toLowerCase();if(e.type==='password'||n.includes('pass'))sv(e,p.password);else if(n.includes('first'))sv(e,p.first_name);else if(n.includes('last')||n.includes('sur'))sv(e,p.last_name);else if(e.tagName==='TEXTAREA'||n.includes('bio'))sv(e,p.bio);});})(" + p.toString() + ");");
            Toast.makeText(h.ctx(), "Persona Autofilled ✓", Toast.LENGTH_SHORT).show();
        }));
        c.add(new GlassSheetHelper.Item("1-Tap Copy Live 2FA OTP", "Copy 6-digit TOTP code for this profile", "2FA", () -> {
            String k = h.profile().optString("fb_2fa", "");
            if (k.isEmpty()) Toast.makeText(h.ctx(), "No 2FA Key saved!", Toast.LENGTH_SHORT).show();
            else h.copy("2FA OTP", TotpEngine.generate(k));
        }));
        c.add(new GlassSheetHelper.Item("Switch Facebook to English (en_US)", "1-click locale fix for foreign accounts", "EN", () -> h.navigate("https://m.facebook.com/intl/save_locale/?loc=en_US")));
        c.add(new GlassSheetHelper.Item("Open Meta Business Suite", "Bulk video upload & schedule studio", "BIZ", () -> h.navigate("https://business.facebook.com/")));
        c.add(new GlassSheetHelper.Item("Create New Facebook Page", "Direct page creation screen", "PAGE", () -> h.navigate("https://www.facebook.com/pages/creation/")));
        c.add(new GlassSheetHelper.Item("Cycle m.facebook / www / mbasic", "Switch Facebook interface speed tier", "VIEW", () -> {
            String u = h.url();
            if (u.contains("m.facebook.com")) h.navigate(u.replace("m.facebook.com", "mbasic.facebook.com"));
            else if (u.contains("mbasic.facebook.com")) h.navigate(u.replace("mbasic.facebook.com", "www.facebook.com"));
            else h.navigate("https://m.facebook.com/");
        }));
        c.add(new GlassSheetHelper.Item("Viral Hook & Caption Spintax", "Generate & copy high-CTR reel hook", "HOOK", () -> h.copy("Viral Hook", MotivationStudioEngine.viralHook(h.ctx()))));
        c.add(new GlassSheetHelper.Item("Live Avatar & Cover Studio", "Preview & save 1024px HD FB avatar/cover", "ART", () -> AvatarStudioDialog.show(h.ctx())));
        c.add(new GlassSheetHelper.Item("Copy Visible Post / Page Text", "Grab caption text from current page", "TXT", () -> h.runJs("prompt('__fbv3_ipc__:'+JSON.stringify({op:'copy',a:'Page Text',b:(document.body?document.body.innerText:'').trim().slice(0,900)}));")));
        c.add(new GlassSheetHelper.Item("Cookie Manager (Manual Safe)", "Export live cookies or manually inject", "CK", h::openCookies));
        GlassSheetHelper.showList(h.ctx(), "Facebook Growth & Automation", "12 Safe Facebook Power Tools", c);
    }

    private static void showDisplayTools(final Host h) {
        List<GlassSheetHelper.Item> c = new ArrayList<>();
        c.add(new GlassSheetHelper.Item(h.isDesktop() ? "Switch to Mobile Site" : "Switch to Desktop Site", "Zero-cookie-loss switch (never logs out!)", h.isDesktop() ? "PC" : "MOB", h::toggleDesktop));
        c.add(new GlassSheetHelper.Item(h.isNight() ? "Night Mode: ON (Tap OFF)" : "Night Mode: OFF (Tap ON)", "Clean dark reader filter", h.isNight() ? "ON" : "OFF", h::toggleNight));
        c.add(new GlassSheetHelper.Item("Distraction-Free Reader Mode", "Read clean article text without ads", "READ", () -> h.runJs(JS_READER)));
        c.add(new GlassSheetHelper.Item("Cycle Text Zoom (" + ConfigStore.getZoomPct(h.ctx()) + "%)", "Adjust text readability instantly", ConfigStore.getZoomPct(h.ctx()) + "%", h::cycleZoom));
        c.add(new GlassSheetHelper.Item("Eye-Care Screen Dimmer", "Reduce brightness for night sessions", "DIM", h::cycleDimmer));
        c.add(new GlassSheetHelper.Item("Toggle Fullscreen", "Maximize screen space", ConfigStore.isFullscreenOn(h.ctx()) ? "ON" : "OFF", h::toggleFullscreen));
        c.add(new GlassSheetHelper.Item("Auto-Scroll Reader (OFF/Slow/Med/Fast)", "Hands-free smooth scrolling", "AUTO", () -> h.runJs(JS_AUTOSCROLL)));
        c.add(new GlassSheetHelper.Item("Force Pinch-to-Zoom Unlock", "Enable zoom on locked pages", "ZOOM", () -> h.runJs("let m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}m.content='width=device-width,initial-scale=1,maximum-scale=5,user-scalable=yes';prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Pinch-Zoom Unlocked!'}));")));
        c.add(new GlassSheetHelper.Item("Orientation: Auto / Portrait / Landscape", "Lock wide landscape for PC mode", "ROT", () -> {
            List<GlassSheetHelper.Item> o = new ArrayList<>();
            o.add(new GlassSheetHelper.Item("Auto Rotate", "Default sensor rotation", "AUTO", () -> h.setOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)));
            o.add(new GlassSheetHelper.Item("Lock Portrait", "Vertical phone view", "PORT", () -> h.setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)));
            o.add(new GlassSheetHelper.Item("Lock Landscape", "Wide desktop view", "LAND", () -> h.setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)));
            GlassSheetHelper.showList(h.ctx(), "Screen Orientation", "Select orientation lock", o);
        }));
        c.add(new GlassSheetHelper.Item("Scroll to Top", "Jump to top of page", "TOP", () -> h.runJs("window.scrollTo({top:0,behavior:'smooth'});")));
        c.add(new GlassSheetHelper.Item("Scroll to Bottom", "Jump to bottom of page", "BOT", () -> h.runJs("window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'});")));
        c.add(new GlassSheetHelper.Item("Clear Browser Cache (Keep Cookies)", "Free up space without logging out!", "TRIM", h::clearCacheNow));
        GlassSheetHelper.showList(h.ctx(), "Display & Reading Tools", "12 Via-Grade Display Controls", c);
    }

    private static void showPrivacyTools(final Host h) {
        List<GlassSheetHelper.Item> c = new ArrayList<>();
        c.add(new GlassSheetHelper.Item("Security Template (Real / Balanced / Strict)", "Current: " + h.profile().optString("sec_mode", "REAL") + " — Switch anytime!", "SHIELD", h::openShield));
        c.add(new GlassSheetHelper.Item("Open PixelScan.net Stealth Audit", "Verify green native fingerprint live", "SCAN", () -> h.navigate("https://pixelscan.net/")));
        c.add(new GlassSheetHelper.Item("Tap-to-Hide Element Ad-Hider", "Tap any annoying banner to remove it", "HIDE", () -> h.runJs(JS_HIDER)));
        c.add(new GlassSheetHelper.Item("Force Unlock Copy & Text Selection", "Copy text from restricted sites", "COPY", () -> h.runJs("const s=document.createElement('style');s.textContent='*{user-select:text!important;-webkit-user-select:text!important;}';document.head.appendChild(s);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Copy Unlocked ✓'}));")));
        c.add(new GlassSheetHelper.Item("Strip Tracking Params (fbclid / utm_*)", "Reload clean tracking-free URL", "CLEAN", h::cleanUrlReload));
        c.add(new GlassSheetHelper.Item("Data-Saver No-Image: " + (ConfigStore.isMediaLoadOn(h.ctx()) ? "Media ON" : "Media OFF"), "Save mobile/proxy data", ConfigStore.isMediaLoadOn(h.ctx()) ? "ON" : "SAVE", () -> {
            ConfigStore.setMediaLoadOn(h.ctx(), !ConfigStore.isMediaLoadOn(h.ctx())); h.reload();
            Toast.makeText(h.ctx(), "Media Load: " + (ConfigStore.isMediaLoadOn(h.ctx()) ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        }));
        c.add(new GlassSheetHelper.Item("No-History Incognito: " + (ConfigStore.isNoHistoryOn(h.ctx()) ? "ON" : "OFF"), "Pause visit history logging", ConfigStore.isNoHistoryOn(h.ctx()) ? "ON" : "OFF", () -> {
            ConfigStore.setNoHistoryOn(h.ctx(), !ConfigStore.isNoHistoryOn(h.ctx()));
            Toast.makeText(h.ctx(), "No-History: " + (ConfigStore.isNoHistoryOn(h.ctx()) ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        }));
        c.add(new GlassSheetHelper.Item("Clear Site LocalStorage & SessionStorage", "Reset site storage without touching cookies", "CLR", () -> h.runJs("try{localStorage.clear();sessionStorage.clear();prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Site Storage Cleared'}));}catch(e){}")));
        GlassSheetHelper.showList(h.ctx(), "Privacy, Ad-Shield & Security", "All toggles work cleanly ON/OFF", c);
    }

    private static void showDevMediaTools(final Host h) {
        List<GlassSheetHelper.Item> c = new ArrayList<>();
        c.add(new GlassSheetHelper.Item("Find in Page", "Search any keyword on current page", "FIND", () -> h.runJs(JS_FIND)));
        c.add(new GlassSheetHelper.Item("Translate Page -> বাংলা (Bangla)", "1-tap Google Translate to Bengali", "BN", () -> { try { h.navigate("https://translate.google.com/translate?sl=auto&tl=bn&u=" + URLEncoder.encode(h.url(), "UTF-8")); } catch (Exception ignored) {} }));
        c.add(new GlassSheetHelper.Item("Translate Page -> English", "1-tap Google Translate to English", "EN", () -> { try { h.navigate("https://translate.google.com/translate?sl=auto&tl=en&u=" + URLEncoder.encode(h.url(), "UTF-8")); } catch (Exception ignored) {} }));
        c.add(new GlassSheetHelper.Item("Extract & Save Page Images", "Grid viewer of all images on page", "IMG", () -> h.runJs(JS_IMAGES)));
        c.add(new GlassSheetHelper.Item("Cycle Video Speed (0.5x / 1x / 1.5x / 2x)", "Adjust video playback speed", "SPD", () -> h.runJs("window.__vs=(window.__vs||1);const a=[0.5,1,1.5,2];window.__vs=a[(a.indexOf(window.__vs)+1)%a.length];document.querySelectorAll('video,audio').forEach(v=>v.playbackRate=window.__vs);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Speed: '+window.__vs+'x'}));")));
        c.add(new GlassSheetHelper.Item("Mute / Unmute All Media", "Toggle audio mute on current tab", "MUTE", () -> h.runJs("window.__vm=!window.__vm;document.querySelectorAll('video,audio').forEach(v=>v.muted=window.__vm);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:window.__vm?'Muted':'Unmuted'}));")));
        c.add(new GlassSheetHelper.Item("Save Page HTML Offline", "Save to Download/FB_V3_Pages", "HTML", () -> h.runJs("prompt('__fbv3_ipc__:'+JSON.stringify({op:'html',a:document.title||'page',b:(document.documentElement.outerHTML||'').slice(0,450000)}));")));
        c.add(new GlassSheetHelper.Item("Copy Current URL / Share", h.url(), "URL", () -> h.copy("URL", h.url())));
        c.add(new GlassSheetHelper.Item("Copy ALL Links on Page", "Extract up to 80 HTTP links", "LINKS", () -> h.runJs("const l=[...new Set([...document.querySelectorAll('a[href^=http]')].map(a=>a.href))].slice(0,80);prompt('__fbv3_ipc__:'+JSON.stringify({op:'copy',a:l.length+' Links',b:l.join('\\n')}));")));
        c.add(new GlassSheetHelper.Item("Live JS Console & View Source", "Debug JavaScript or inspect HTML source", "DEV", () -> h.runJs(JS_CONSOLE)));
        c.add(new GlassSheetHelper.Item("Auto-Refresh Timer: " + (h.autoRefreshSec() == 0 ? "OFF" : h.autoRefreshSec() + "s"), "Cycle OFF / 10s / 30s / 60s / 120s", "TIME", () -> {
            int cur = h.autoRefreshSec();
            h.setAutoRefresh(cur == 0 ? 10 : (cur == 10 ? 30 : (cur == 30 ? 60 : (cur == 60 ? 120 : 0))));
        }));
        c.add(new GlassSheetHelper.Item("Persistent Scripts Vault & History", "Run scripts, browse history or open Downloads", "VAULT", () -> {
            List<GlassSheetHelper.Item> sub = new ArrayList<>();
            sub.add(new GlassSheetHelper.Item("Persistent Scripts & Extensions", "Auto-run on every refresh", "JS", h::openScripts));
            sub.add(new GlassSheetHelper.Item("Browsing History", "Recent visited pages", "HIST", h::openHistory));
            sub.add(new GlassSheetHelper.Item("Open Downloads Folder", "Saved videos & images", "DL", h::openDownloads));
            GlassSheetHelper.showList(h.ctx(), "Scripts, History & Downloads", "Quick tools", sub);
        }));
        GlassSheetHelper.showList(h.ctx(), "Media, Links & DevTools", "12 Advanced Browser Utilities", c);
    }

    public static final String JS_FIND = "(function(){const o=document.getElementById('_f3f');if(o){o.remove();return;}const b=document.createElement('div');b.id='_f3f';b.style.cssText='position:fixed;top:8px;left:10px;right:10px;z-index:2147483647;display:flex;gap:6px;background:#0D1322;border:1.5px solid #38BDF8;border-radius:12px;padding:8px;';b.innerHTML='<input id=\"_f3q\" placeholder=\"Find...\" style=\"flex:1;background:#182032;color:#fff;border:0;border-radius:8px;padding:7px;\"><button id=\"_f3n\" style=\"background:#38BDF8;color:#04131C;border:0;border-radius:8px;padding:7px 12px;font-weight:700;\">Next</button><button id=\"_f3x\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:8px;padding:7px 10px;\">X</button>';document.body.appendChild(b);const i=document.getElementById('_f3q');i.focus();document.getElementById('_f3n').onclick=()=>{if(i.value)window.find(i.value,false,false,true);};document.getElementById('_f3x').onclick=()=>b.remove();})();";
    public static final String JS_READER = "(function(){const o=document.getElementById('_f3r');if(o){o.remove();return;}const d=document.createElement('div');d.id='_f3r';d.style.cssText='position:fixed;inset:0;z-index:2147483647;background:#0B101B;color:#F8FAFC;overflow:auto;padding:18px;font:16px/1.7 Georgia,serif;';d.innerHTML='<div style=\"display:flex;justify-content:space-between;margin-bottom:12px;font-family:sans-serif;\"><b style=\"color:#38BDF8;\">Reader Mode</b><button id=\"_f3rx\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:8px;padding:5px 12px;\">Close</button></div><div style=\"white-space:pre-wrap;\"></div>';d.querySelector('div:last-child').textContent=(document.body?document.body.innerText:'').slice(0,45000);document.body.appendChild(d);document.getElementById('_f3rx').onclick=()=>d.remove();})();";
    public static final String JS_AUTOSCROLL = "(function(){window.__as=(window.__as||0)+1;if(window.__as>3)window.__as=0;if(window.__ast)clearInterval(window.__ast);const sp=[0,1.5,3.5,7],nm=['OFF','Slow','Medium','Fast'];if(window.__as>0)window.__ast=setInterval(()=>window.scrollBy(0,sp[window.__as]),35);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Auto-Scroll: '+nm[window.__as]}));})();";
    public static final String JS_HIDER = "(function(){window.__fh=!window.__fh;if(!window.__fhl){window.__fhl=1;document.addEventListener('click',e=>{if(!window.__fh)return;e.preventDefault();e.stopPropagation();e.target.style.display='none';window.__fh=false;prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Element Hidden ✓'}));},true);}prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:window.__fh?'Tap any banner to hide it':'Ad-Hider OFF'}));})();";
    public static final String JS_GRABBER = "(function(){const s=new Set();document.querySelectorAll('video').forEach(v=>{if(v.currentSrc&&v.currentSrc.startsWith('http'))s.add(v.currentSrc);if(v.src&&v.src.startsWith('http'))s.add(v.src);});const m=(document.documentElement.innerHTML||'').match(/https?:\\\\\\/\\\\\\/[^\"'\\s]+?fbcdn\\.net[^\"'\\s]+?\\.mp4[^\"'\\s]*/gi)||[];m.slice(0,5).forEach(u=>s.add(u.replace(/\\\\\\//g,'/').replace(/\\\\u0026/g,'&').replace(/&amp;/g,'&')));const list=[...s].slice(0,4);if(!list.length){prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Play the video once then tap Grabber again!'}));return;}const o=document.getElementById('_f3g');if(o)o.remove();const b=document.createElement('div');b.id='_f3g';b.style.cssText='position:fixed;left:16px;right:16px;bottom:20px;z-index:2147483647;background:#0D1322;color:#fff;border:1.5px solid #38BDF8;border-radius:16px;padding:12px;font-family:sans-serif;font-size:12px;';b.innerHTML='<div style=\"display:flex;justify-content:space-between;margin-bottom:8px;\"><b>Reels MP4 Grabber</b><span id=\"_f3gx\" style=\"color:#FB7185;font-weight:700;\">Close</span></div><div id=\"_f3gb\"></div>';document.body.appendChild(b);document.getElementById('_f3gx').onclick=()=>b.remove();const gb=document.getElementById('_f3gb');list.forEach((u,i)=>{const r=document.createElement('div');r.style.cssText='display:flex;gap:6px;margin-bottom:6px;align-items:center;';r.innerHTML='<span style=\"flex:1;\">Video #'+(i+1)+'</span><button style=\"background:#38BDF8;color:#04131C;border:0;border-radius:7px;padding:5px 10px;font-weight:700;\">Copy</button><button style=\"background:#00C48C;color:#04131C;border:0;border-radius:7px;padding:5px 10px;font-weight:700;\">Save</button>';const bs=r.querySelectorAll('button');bs[0].onclick=()=>{prompt('__fbv3_ipc__:'+JSON.stringify({op:'copy',a:'Video URL',b:u}));b.remove();};bs[1].onclick=()=>{prompt('__fbv3_ipc__:'+JSON.stringify({op:'dl',a:u,b:'video/mp4'}));b.remove();};gb.appendChild(r);});})();";
    public static final String JS_IMAGES = "(function(){const imgs=[...new Set([...document.querySelectorAll('img[src^=http]')].filter(i=>i.naturalWidth>=120).map(i=>i.src))].slice(0,10);const o=document.getElementById('_f3i');if(o){o.remove();return;}const b=document.createElement('div');b.id='_f3i';b.style.cssText='position:fixed;inset:16px;z-index:2147483647;background:#0D1322;color:#fff;border:1.5px solid #38BDF8;border-radius:16px;padding:12px;overflow:auto;font-family:sans-serif;';b.innerHTML='<div style=\"display:flex;justify-content:space-between;margin-bottom:8px;\"><b>Images ('+imgs.length+')</b><button id=\"_f3ix\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:7px;padding:4px 10px;\">Close</button></div><div id=\"_f3ig\" style=\"display:grid;grid-template-columns:1fr 1fr;gap:8px;\"></div>';document.body.appendChild(b);document.getElementById('_f3ix').onclick=()=>b.remove();const g=document.getElementById('_f3ig');imgs.forEach(u=>{const c=document.createElement('div');c.innerHTML='<img src=\"'+u+'\" style=\"width:100%;height:105px;object-fit:cover;border-radius:8px;margin-bottom:4px;\"><button style=\"width:100%;background:#00C48C;color:#04131C;border:0;border-radius:7px;padding:5px;font-weight:700;font-size:11px;\">Save</button>';c.querySelector('button').onclick=()=>{prompt('__fbv3_ipc__:'+JSON.stringify({op:'dl',a:u,b:'image/jpeg'}));};g.appendChild(c);});})();";
    public static final String JS_CONSOLE = "(function(){const o=document.getElementById('_f3c');if(o){o.remove();return;}const b=document.createElement('div');b.id='_f3c';b.style.cssText='position:fixed;left:8px;right:8px;bottom:10px;height:44vh;z-index:2147483647;background:#0D1322;color:#F8FAFC;border:1.5px solid #38BDF8;border-radius:14px;padding:10px;display:flex;flex-direction:column;font:11px monospace;';b.innerHTML='<div style=\"display:flex;justify-content:space-between;margin-bottom:6px;\"><b>JS Console</b><button id=\"_f3cx\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:6px;padding:3px 9px;\">Close</button></div><div id=\"_f3co\" style=\"flex:1;overflow:auto;background:#182032;border-radius:8px;padding:7px;color:#34D399;white-space:pre-wrap;margin-bottom:6px;\">UA: '+navigator.userAgent+'\\nWebDriver: '+navigator.webdriver+'</div><div style=\"display:flex;gap:6px;\"><input id=\"_f3ci\" placeholder=\"JS...\" style=\"flex:1;background:#182032;color:#fff;border:0;border-radius:8px;padding:7px;\"><button id=\"_f3cr\" style=\"background:#38BDF8;color:#04131C;border:0;border-radius:8px;padding:7px 14px;font-weight:700;\">Run</button></div>';document.body.appendChild(b);document.getElementById('_f3cx').onclick=()=>b.remove();document.getElementById('_f3cr').onclick=()=>{const cd=document.getElementById('_f3ci').value,out=document.getElementById('_f3co');try{out.textContent+='\\n> '+cd+'\\n'+String((new Function('return ('+cd+')'))());}catch(e){out.textContent+='\\nERR: '+e.message;}out.scrollTop=out.scrollHeight;};})();";
    public static final String JS_AUTOMATOR = "(function(){const o=document.getElementById('_f3a');if(o){o.remove();return;}const b=document.createElement('div');b.id='_f3a';b.style.cssText='position:fixed;top:56px;left:50%;transform:translateX(-50%);width:280px;z-index:2147483647;background:#0D1322;color:#fff;border:1.5px solid #38BDF8;border-radius:16px;padding:12px;font:12px sans-serif;';b.innerHTML='<div style=\"display:flex;justify-content:space-between;margin-bottom:8px;\"><b>FB Human Warm-Up</b><span id=\"_f3ax\" style=\"color:#FB7185;font-weight:700;\">Close</span></div><div style=\"display:flex;gap:6px;margin-bottom:6px;\"><input id=\"_f3an\" type=\"number\" value=\"15\" style=\"width:70px;background:#182032;color:#fff;border:0;border-radius:8px;padding:7px;\"><button id=\"_f3ago\" style=\"flex:1;background:#00C48C;color:#04131C;border:0;border-radius:8px;font-weight:700;\">Start</button><button id=\"_f3astp\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:8px;padding:0 12px;font-weight:700;\">Stop</button></div><div id=\"_f3ast\" style=\"color:#38BDF8;font-size:11px;text-align:center;\">Safe 2.5-5s Human Delay Ready</div>';document.body.appendChild(b);let run=false,tm=null,done=0,tgt=15;const stop=(m)=>{run=false;if(tm)clearTimeout(tm);document.getElementById('_f3ast').textContent=m;};document.getElementById('_f3ax').onclick=()=>{stop('');b.remove();};document.getElementById('_f3astp').onclick=()=>stop('Stopped');const step=()=>{if(!run)return;if(done>=tgt){stop('Done '+done+'/'+tgt);return;}window.scrollBy({top:360+Math.floor(Math.random()*300),behavior:'smooth'});done++;document.getElementById('_f3ast').textContent='Warm-Up '+done+'/'+tgt;tm=setTimeout(step,2500+Math.floor(Math.random()*2500));};document.getElementById('_f3ago').onclick=()=>{tgt=Math.max(1,parseInt(document.getElementById('_f3an').value,10)||15);done=0;run=true;step();};})();";
}
