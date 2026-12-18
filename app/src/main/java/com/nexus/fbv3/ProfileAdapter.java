package com.nexus.fbv3;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ProfileAdapter extends RecyclerView.Adapter<ProfileAdapter.VH> {
    public interface Listener {
        void onOpen(JSONObject p);
        void onStop(JSONObject p);
        void onCookies(JSONObject p);
        void onShield(JSONObject p);
        void onMenu(JSONObject p);
        void onSelect(String pid, boolean checked);
        void onLongPress(String pid);
    }

    private final Context ctx;
    private final Listener listener;
    private final List<JSONObject> items = new ArrayList<>();
    private Set<String> selected;
    private boolean selectMode = false;
    private String highlightPid = "";

    public ProfileAdapter(Context ctx, Listener l) { this.ctx = ctx; this.listener = l; setHasStableIds(true); }
    @Override public long getItemId(int pos) { return items.get(pos).optString("id", String.valueOf(pos)).hashCode(); }
    public void setHighlight(String pid) { this.highlightPid = pid == null ? "" : pid; }
    public int indexOf(String pid) { for (int i = 0; i < items.size(); i++) if (pid.equals(items.get(i).optString("id"))) return i; return -1; }
    public void submit(List<JSONObject> list, boolean sel, Set<String> selIds) { items.clear(); items.addAll(list); selectMode = sel; selected = selIds; notifyDataSetChanged(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(ctx).inflate(R.layout.item_profile_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        final JSONObject p = items.get(pos);
        final String pid = p.optString("id", "");
        final String name = p.optString("name", "FB-V3");
        final String uid = p.optString("fb_uid", "").trim();
        final String tfa = p.optString("fb_2fa", "").trim();
        final String st = p.optString("fb_status", "READY");
        final boolean running = SlotManager.isRunning(ctx, pid);
        final boolean banned = "SUSPENDED".equals(st);
        final boolean hi = !highlightPid.isEmpty() && highlightPid.equals(pid);

        ThemeStudio.Spec th = ThemeStudio.active(ctx);
        Typeface tf = ThemeStudio.font(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;
        float fs = ConfigStore.getFontScaleFactor(ctx);
        int rad = ConfigStore.getCardRadiusDp(ctx);
        boolean multi = ConfigStore.isMultiColorCardsOn(ctx) && !th.isLight;

        int pH = Math.round(10f * d), pV = Math.round(4.5f * d);
        h.tvStatus.setPadding(pH, pV, pH, pV);
        SpringFxEngine.stopLivePulse(h.tvStatus);

        if (hi) {
            h.cardRoot.setBackground(ThemeStudio.card(Color.parseColor("#163B6B"), Color.parseColor("#0C1E3B"), th.accent, rad, d));
            h.tvStatus.setText("● BACK"); h.tvStatus.setTextColor(Color.parseColor("#04131C"));
            h.tvStatus.setBackground(ThemeStudio.pill(th.accent, Color.WHITE, d));
            highlightPid = "";
        } else if (banned) {
            h.cardRoot.setBackground(ThemeStudio.card(Color.parseColor("#5C1224"), Color.parseColor("#2E0812"), Color.parseColor("#FB7185"), rad, d));
            h.tvStatus.setText("● BANNED"); h.tvStatus.setTextColor(Color.WHITE);
            h.tvStatus.setBackground(ThemeStudio.pill(Color.parseColor("#E11D48"), Color.parseColor("#FDA4AF"), d));
        } else if (running) {
            h.cardRoot.setBackground(ThemeStudio.card(Color.parseColor("#0D4A3B"), Color.parseColor("#07261F"), Color.parseColor("#00E5A3"), rad, d));
            h.tvStatus.setText("● RUNNING"); h.tvStatus.setTextColor(Color.parseColor("#04131C"));
            h.tvStatus.setBackground(ThemeStudio.pill(Color.parseColor("#00E5A3"), Color.parseColor("#A7F3D0"), d));
            SpringFxEngine.attachLivePulse(ctx, h.tvStatus);
        } else {
            String[] pal = ThemeStudio.MULTI_CARDS[pos % ThemeStudio.MULTI_CARDS.length];
            int cTop = multi ? Color.parseColor(pal[0]) : th.cardTop;
            int cBot = multi ? Color.parseColor(pal[1]) : th.cardBot;
            int cBrd = multi ? Color.parseColor(pal[2]) : th.border;
            h.cardRoot.setBackground(ThemeStudio.card(cTop, cBot, cBrd, rad, d));
            if ("LIVE".equals(st)) {
                h.tvStatus.setText("● LIVE"); h.tvStatus.setTextColor(Color.parseColor("#04131C"));
                h.tvStatus.setBackground(ThemeStudio.pill(Color.parseColor("#10B981"), Color.parseColor("#6EE7B7"), d));
                SpringFxEngine.attachLivePulse(ctx, h.tvStatus);
            } else {
                h.tvStatus.setText("● READY"); h.tvStatus.setTextColor(Color.WHITE);
                h.tvStatus.setBackground(ThemeStudio.pill(Color.argb(95, 56, 189, 248), Color.parseColor("#38BDF8"), d));
            }
        }

        int txtC = (running || banned || hi || multi) ? Color.WHITE : th.txtMain;
        int mutC = (running || banned || hi || multi) ? Color.parseColor("#CBD5E1") : th.txtMuted;

        String initials = name.replaceAll("[^A-Za-z0-9]", "");
        h.tvAvatar.setText(initials.length() >= 2 ? initials.substring(0, 2).toUpperCase() : "FB");
        h.tvAvatar.setTextColor(th.accent); h.tvAvatar.setTypeface(tf, Typeface.BOLD);

        h.tvTitle.setText(p.optInt("serial", pos + 1) + ". " + name);
        h.tvTitle.setTextColor(txtC); h.tvTitle.setTypeface(tf, Typeface.BOLD); h.tvTitle.setTextSize(13.8f * fs);
        h.tvStatus.setTypeface(tf, Typeface.BOLD); h.tvStatus.setTextSize(11.0f * fs);

        String pxy = ConfigStore.isUseGlobalProxy(ctx) ? "GlobalProxy" : (p.optString("fb_proxy", "").isEmpty() ? "Direct" : p.optString("proxy_type", "Proxy"));
        String modeTag = p.optBoolean("desktop_mode", false) ? "PC" : "MOB";
        h.tvMeta.setText(p.optString("sec_mode", "BALANCED") + " • " + modeTag + " • " + pxy + " • " + p.optString("folder", "FB Pages") + (uid.isEmpty() ? "" : (" • " + uid)));
        h.tvMeta.setTextColor(mutC); h.tvMeta.setTypeface(tf); h.tvMeta.setTextSize(10.8f * fs);

        String lastOpen = p.optString("last_opened", "Never");
        int runs = p.optInt("run_count", 0);
        String emailTag = p.optString("fb_email", "").isEmpty() ? "" : (" • " + p.optString("fb_email"));
        h.tvLastUsed.setText("Opened: " + lastOpen + " • Runs: " + runs + emailTag);
        h.tvLastUsed.setTextColor(mutC); h.tvLastUsed.setAlpha(0.85f); h.tvLastUsed.setTypeface(tf); h.tvLastUsed.setTextSize(9.8f * fs);

        h.cbSelect.setOnCheckedChangeListener(null);
        h.cbSelect.setVisibility(selectMode ? View.VISIBLE : View.GONE);
        if (selectMode) {
            h.cbSelect.setChecked(selected != null && selected.contains(pid));
            h.cbSelect.setOnCheckedChangeListener((b, ch) -> listener.onSelect(pid, ch));
        }

        h.btnCookies.setTypeface(tf, Typeface.BOLD); h.btnCookies.setOnClickListener(v -> { HapticEngine.tap(ctx, v); listener.onCookies(p); });
        h.btnShield.setTypeface(tf, Typeface.BOLD); h.btnShield.setOnClickListener(v -> { HapticEngine.tap(ctx, v); listener.onShield(p); });
        h.btn2fa.setTypeface(tf, Typeface.BOLD);
        h.btn2fa.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            if (tfa.isEmpty()) Toast.makeText(ctx, "No 2FA Key saved!", Toast.LENGTH_SHORT).show();
            else { ((ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("2FA", TotpEngine.generate(tfa))); Toast.makeText(ctx, "2FA OTP Copied ✓", Toast.LENGTH_SHORT).show(); }
        });
        h.btnMore.setOnClickListener(v -> { HapticEngine.tap(ctx, v); listener.onMenu(p); });

        h.btnOpen.setTypeface(tf, Typeface.BOLD);
        if (running) {
            h.btnOpen.setText("Open"); h.btnOpen.setBackgroundResource(R.drawable.bg_btn_run); h.btnOpen.setTextColor(Color.parseColor("#04131C"));
            h.btnStop.setVisibility(View.VISIBLE); h.btnStop.setTypeface(tf, Typeface.BOLD); h.btnStop.setOnClickListener(v -> { HapticEngine.tap(ctx, v); listener.onStop(p); });
        } else {
            h.btnOpen.setText("Run"); h.btnOpen.setBackgroundResource(banned ? R.drawable.bg_btn_stop : R.drawable.bg_btn_run);
            h.btnOpen.setTextColor(banned ? Color.WHITE : Color.parseColor("#04131C")); h.btnStop.setVisibility(View.GONE);
        }
        h.btnOpen.setOnClickListener(v -> { HapticEngine.tap(ctx, v); listener.onOpen(p); });
        h.cardRoot.setOnLongClickListener(v -> { HapticEngine.tap(ctx, v); listener.onLongPress(pid); return true; });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        LinearLayout cardRoot; CheckBox cbSelect; TextView tvAvatar, tvTitle, tvStatus, tvMeta, tvLastUsed;
        AppCompatButton btnCookies, btnShield, btn2fa, btnOpen, btnStop; ImageButton btnMore;
        VH(@NonNull View v) {
            super(v);
            cardRoot = v.findViewById(R.id.cardRoot); cbSelect = v.findViewById(R.id.cbSelect);
            tvAvatar = v.findViewById(R.id.tvAvatar); tvTitle = v.findViewById(R.id.tvTitle);
            tvStatus = v.findViewById(R.id.tvStatus); tvMeta = v.findViewById(R.id.tvMeta); tvLastUsed = v.findViewById(R.id.tvLastUsed);
            btnCookies = v.findViewById(R.id.btnCookies); btnShield = v.findViewById(R.id.btnShield);
            btn2fa = v.findViewById(R.id.btn2fa); btnOpen = v.findViewById(R.id.btnOpen);
            btnStop = v.findViewById(R.id.btnStop); btnMore = v.findViewById(R.id.btnMore);
        }
    }
}
