package com.winlator.cmod;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class DgrUpdateChecker {
    private static final String LATEST_RELEASE_API =
        "https://api.github.com/repos/Haicu256/drunken-goddess-reflux-ludashi-android/releases/latest";
    private static final String FALLBACK_RELEASES_URL =
        "https://github.com/Haicu256/drunken-goddess-reflux-ludashi-android/releases/latest";
    private static final String PREF_SKIPPED_TAG = "dgr_skipped_update_tag";
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 3000;
    private static final int MAX_BODY_CHARS = 480;

    public static final class ReleaseInfo {
        public final String tagName;
        public final String htmlUrl;
        public final String downloadUrl;
        public final String summary;

        public ReleaseInfo(String tagName, String htmlUrl, String downloadUrl, String summary) {
            this.tagName = tagName;
            this.htmlUrl = htmlUrl;
            this.downloadUrl = downloadUrl;
            this.summary = summary;
        }
    }

    /**
     * Pure version comparator: returns true iff remoteTag is strictly newer than localVersion.
     * Supports prefixes like "v5.0.2" vs "5.0.1", multi-digit segments ("5.0.10" > "5.0.2"),
     * and suffixes like "-beta".
     */
    public static boolean isNewerVersion(String remoteTag, String localVersion) {
        int[] r = parseVersionParts(remoteTag);
        int[] l = parseVersionParts(localVersion);
        if (r == null || l == null) return false;
        int len = Math.max(r.length, l.length);
        for (int i = 0; i < len; i++) {
            int rv = i < r.length ? r[i] : 0;
            int lv = i < l.length ? l[i] : 0;
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    static int[] parseVersionParts(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.length() == 0) return null;
        if (s.charAt(0) == 'v' || s.charAt(0) == 'V') {
            s = s.substring(1).trim();
        }
        int dash = s.indexOf('-');
        if (dash >= 0) s = s.substring(0, dash);
        int plus = s.indexOf('+');
        if (plus >= 0) s = s.substring(0, plus);
        if (s.length() == 0) return null;

        String[] parts = s.split("\\.");
        if (parts.length == 0) return null;
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.length() == 0) return null;
            int val = 0;
            for (int j = 0; j < p.length(); j++) {
                char c = p.charAt(j);
                if (c < '0' || c > '9') return null;
                val = val * 10 + (c - '0');
            }
            nums[i] = val;
        }
        return nums;
    }

    public static ReleaseInfo parseReleaseJson(String json) {
        if (json == null || json.length() == 0) return null;
        try {
            JSONObject obj = new JSONObject(json);
            if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
                return null;
            }
            String tag = obj.optString("tag_name", "").trim();
            if (tag.length() == 0) return null;

            String htmlUrl = obj.optString("html_url", FALLBACK_RELEASES_URL).trim();
            if (htmlUrl.length() == 0) htmlUrl = FALLBACK_RELEASES_URL;

            String apkUrl = htmlUrl;
            JSONArray assets = obj.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    String dl = a.optString("browser_download_url", "").trim();
                    if (name.toLowerCase().endsWith(".apk") && dl.startsWith("https://")) {
                        apkUrl = dl;
                        break;
                    }
                }
            }

            String summary = cleanReleaseNotes(obj.optString("body", ""));
            return new ReleaseInfo(tag, htmlUrl, apkUrl, summary);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static String cleanReleaseNotes(String body) {
        if (body == null) return "";
        String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.length() == 0) continue;
            while (line.startsWith("#")) line = line.substring(1).trim();
            line = line.replace("**", "").replace("`", "");
            if (line.length() == 0) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(line);
            if (sb.length() >= MAX_BODY_CHARS) break;
        }
        String out = sb.toString().trim();
        if (out.length() > MAX_BODY_CHARS) {
            out = out.substring(0, MAX_BODY_CHARS - 3).trim() + "...";
        }
        return out;
    }

    private static boolean hasNetwork(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static String getInstalledVersionName(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi != null && pi.versionName != null) return pi.versionName;
        } catch (Throwable ignored) {}
        return "0.0.0";
    }

    private static ReleaseInfo fetchLatestRelease() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(LATEST_RELEASE_API);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "DrunkenGoddessReflux-Android");
            int code = conn.getResponseCode();
            if (code != 200) return null;

            InputStream in = conn.getInputStream();
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                int total = 0;
                while ((n = in.read(buf)) > 0 && total < 131072) {
                    baos.write(buf, 0, n);
                    total += n;
                }
                return parseReleaseJson(new String(baos.toByteArray(), StandardCharsets.UTF_8));
            } finally {
                in.close();
            }
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Checks GitHub Releases synchronously on the calling background thread.
     * - If an update is available (and not skipped), shows an AlertDialog on UI thread
     *   and lets the user choose to download, skip, or continue into the game.
     * - Otherwise immediately dispatches proceedToGame on UI thread.
     */
    public static void checkAndPrompt(final MainActivity activity, final Runnable proceedToGame) {
        if (activity == null || activity.isFinishing()) return;
        final Context ctx = activity.getApplicationContext();
        if (!hasNetwork(ctx)) {
            activity.runOnUiThread(proceedToGame);
            return;
        }

        final String localVer = getInstalledVersionName(ctx);
        final ReleaseInfo latest = fetchLatestRelease();
        if (latest == null || !isNewerVersion(latest.tagName, localVer)) {
            activity.runOnUiThread(proceedToGame);
            return;
        }

        final SharedPreferences prefs = ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", Context.MODE_PRIVATE);
        String skipped = prefs.getString(PREF_SKIPPED_TAG, "");
        if (latest.tagName.equals(skipped)) {
            activity.runOnUiThread(proceedToGame);
            return;
        }

        activity.runOnUiThread(new ShowUpdateDialogTask(activity, prefs, localVer, latest, proceedToGame));
    }

    static final class ShowUpdateDialogTask implements Runnable {
        private final MainActivity activity;
        private final SharedPreferences prefs;
        private final String localVer;
        private final ReleaseInfo info;
        private final Runnable proceedToGame;

        ShowUpdateDialogTask(MainActivity a, SharedPreferences p, String lv, ReleaseInfo ri, Runnable next) {
            this.activity = a;
            this.prefs = p;
            this.localVer = lv;
            this.info = ri;
            this.proceedToGame = next;
        }

        @Override
        public void run() {
            if (activity.isFinishing()) return;
            StringBuilder msg = new StringBuilder();
            msg.append("Đang cài: v").append(localVer);
            msg.append("\nBản mới: ").append(info.tagName);
            msg.append("\n(Tải APK mới cài đè trực tiếp, giữ nguyên save)");
            if (info.summary != null && info.summary.length() > 0) {
                msg.append("\n\nNội dung thay đổi:\n").append(info.summary);
            }

            try {
                new AlertDialog.Builder(activity)
                    .setTitle("Có bản cập nhật mới (" + info.tagName + ")")
                    .setMessage(msg.toString())
                    .setCancelable(false)
                    .setPositiveButton("Tải cập nhật", new DownloadClick(activity, info, proceedToGame))
                    .setNegativeButton("Để sau", new LaterClick(proceedToGame))
                    .setNeutralButton("Bỏ qua bản này", new SkipClick(prefs, info.tagName, proceedToGame))
                    .show();
            } catch (Throwable ignored) {
                proceedToGame.run();
            }
        }
    }

    static final class DownloadClick implements DialogInterface.OnClickListener {
        private final MainActivity activity;
        private final ReleaseInfo info;
        private final Runnable proceedToGame;

        DownloadClick(MainActivity a, ReleaseInfo ri, Runnable next) {
            this.activity = a;
            this.info = ri;
            this.proceedToGame = next;
        }

        @Override
        public void onClick(DialogInterface d, int which) {
            try {
                Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl));
                view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(view);
                Toast.makeText(activity, "Đang mở link tải bản " + info.tagName + "...", Toast.LENGTH_LONG).show();
            } catch (Throwable t) {
                try {
                    Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl));
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(fallback);
                } catch (Throwable ignored) {
                    Toast.makeText(activity, "Không mở được trình duyệt", Toast.LENGTH_SHORT).show();
                    proceedToGame.run();
                }
            }
        }
    }

    static final class LaterClick implements DialogInterface.OnClickListener {
        private final Runnable proceedToGame;
        LaterClick(Runnable next) { this.proceedToGame = next; }
        @Override public void onClick(DialogInterface d, int which) {
            proceedToGame.run();
        }
    }

    static final class SkipClick implements DialogInterface.OnClickListener {
        private final SharedPreferences prefs;
        private final String tag;
        private final Runnable proceedToGame;
        SkipClick(SharedPreferences p, String t, Runnable next) {
            this.prefs = p; this.tag = t; this.proceedToGame = next;
        }
        @Override public void onClick(DialogInterface d, int which) {
            prefs.edit().putString(PREF_SKIPPED_TAG, tag).apply();
            proceedToGame.run();
        }
    }
}
