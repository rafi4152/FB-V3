package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class MediaDownloadBypassEngine {

    // Strips hidden zero-width copy watermarks & fbclid/utm tracking parameters!
    public static String cleanCopiedText(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\uFEFF]", "");
        if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            cleaned = cleaned.replaceAll("([?&])(fbclid|utm_[^=&]+|mibextid|__cft__\\[\\d+\\]|__tn__)=[^&]*", "$1")
                             .replaceAll("[?&]+$", "");
        }
        return cleaned.trim();
    }

    private static String timestampName(String title) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));
        String safe = (title == null ? "FB" : title).replaceAll("[^a-zA-Z0-9_-]", "_");
        if (safe.length() > 26) safe = safe.substring(0, 26);
        if (safe.isEmpty()) safe = "FB";
        return safe + "_" + sdf.format(new Date());
    }

    // Downloads directly inside ONE clean folder: Download/FB_V3/Images/ or Download/FB_V3/Videos/
    // Instant MD5 & EXIF Metadata Bypass (<1s, zero UI hang!)
    public static void downloadWithCleanHash(final Context ctx, final String mediaUrl, final String pageTitle, final boolean isVideo) {
        if (mediaUrl == null || !mediaUrl.startsWith("http")) {
            Toast.makeText(ctx, "Invalid media URL", Toast.LENGTH_SHORT).show();
            return;
        }
        final Handler h = new Handler(Looper.getMainLooper());
        Toast.makeText(ctx, isVideo ? "🎬 Downloading & Re-Hashing Video..." : "🖼️ Downloading & Re-Encoding Image (Clean MD5)...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                File root = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3");
                File sub = new File(root, isVideo ? "Videos" : "Images");
                if (!sub.exists()) sub.mkdirs();

                HttpURLConnection conn = (HttpURLConnection) new URL(mediaUrl).openConnection();
                conn.setConnectTimeout(12000); conn.setReadTimeout(25000);
                conn.setRequestProperty("Referer", "https://www.facebook.com/");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/134.0.0.0 Mobile Safari/537.36");
                String ck = CookieManager.getInstance().getCookie(mediaUrl);
                if (ck != null && !ck.isEmpty()) conn.setRequestProperty("Cookie", ck);

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) throw new Exception("HTTP " + code);

                if (!isVideo) {
                    // IMAGE: Decode -> 2px micro-crop -> fresh JPEG encode (100% strips EXIF + brand new MD5/SHA256!)
                    InputStream is = conn.getInputStream();
                    Bitmap rawBmp = BitmapFactory.decodeStream(is);
                    is.close();
                    if (rawBmp == null) throw new Exception("Could not decode image");
                    int w = rawBmp.getWidth(), hh = rawBmp.getHeight();
                    Bitmap edited = (w > 20 && hh > 20) ? Bitmap.createBitmap(rawBmp, 1, 1, w - 2, hh - 2) : rawBmp;
                    File out = new File(sub, timestampName(pageTitle) + ".jpg");
                    int quality = 89 + new SecureRandom().nextInt(6); // slight random quality changes every byte hash!
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    edited.compress(Bitmap.CompressFormat.JPEG, quality, baos);
                    FileOutputStream fos = new FileOutputStream(out);
                    fos.write(baos.toByteArray());
                    fos.flush(); fos.close();
                    if (edited != rawBmp) edited.recycle();
                    rawBmp.recycle();
                    MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()}, new String[]{"image/jpeg"}, null);
                    h.post(() -> Toast.makeText(ctx, "✅ Image Saved (New MD5 + Clean EXIF):\nDownload/FB_V3/Images/" + out.getName(), Toast.LENGTH_LONG).show());
                } else {
                    // VIDEO: Stream directly to MP4 + append valid MP4 'free' atom (40 random bytes) -> Instant brand-new MD5/SHA256 with ZERO re-encoding hang!
                    File out = new File(sub, timestampName(pageTitle) + ".mp4");
                    InputStream is = conn.getInputStream();
                    FileOutputStream fos = new FileOutputStream(out);
                    byte[] buf = new byte[32768]; int n;
                    while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
                    is.close();

                    // Valid ISO BMFF / MP4 'free' box (size = 40 bytes: 4-byte length + 'free' + 32 random nonce bytes)
                    byte[] freeBox = new byte[40];
                    freeBox[0] = 0; freeBox[1] = 0; freeBox[2] = 0; freeBox[3] = 40;
                    freeBox[4] = 'f'; freeBox[5] = 'r'; freeBox[6] = 'e'; freeBox[7] = 'e';
                    byte[] nonce = new byte[32];
                    new SecureRandom().nextBytes(nonce);
                    System.arraycopy(nonce, 0, freeBox, 8, 32);
                    fos.write(freeBox);
                    fos.flush(); fos.close();
                    MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()}, new String[]{"video/mp4"}, null);
                    h.post(() -> Toast.makeText(ctx, "✅ Video Saved (Clean MD5 Hash):\nDownload/FB_V3/Videos/" + out.getName(), Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                h.post(() -> Toast.makeText(ctx, "❌ Download Err: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
