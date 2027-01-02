package io.tvos;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Process;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Serialized by OsOptimizer.WORK in :home. Persist the original before each first write. */
final class DeviceTuning {
    private final Context app;
    private final SharedPreferences prefs;
    private final PackageManager pm;
    private static final String[] KEYS = {"log.tag.ACodec", "log.tag.MediaCodec", "main", "system", "events"};
    private static final Pattern SIZE = Pattern.compile("ring buffer is\\s+(\\d+)\\s*([kKmM]?)[bB]");
    static final int[] LIMITS = {0, 262144, 524288, 1048576};

    DeviceTuning(Context context) {
        app = context.getApplicationContext();
        prefs = app.getSharedPreferences("os_tuning", Context.MODE_PRIVATE);
        pm = app.getPackageManager();
    }

    boolean quiet() { return prefs.getBoolean("quiet", false); }
    int limit() { return prefs.getInt("limit", 0); }
    boolean configured() { return quiet() || limit() != 0; }
    boolean failed() { return prefs.getBoolean("failed", false); }

    private static void require(boolean condition) throws IOException {
        if (!condition) throw new IOException("Device setting rejected");
    }

    private static String read(Adb adb, int i) throws IOException {
        if (i < 2) {
            String level = adb.shell("getprop " + KEYS[i]).trim();
            require(level.matches("[a-zA-Z0-9]*"));
            return level;
        }
        Matcher m = SIZE.matcher(adb.shell("logcat -b " + KEYS[i] + " -g"));
        require(m.find());
        long bytes = Long.parseLong(m.group(1));
        if ("k".equalsIgnoreCase(m.group(2))) bytes *= 1024;
        if ("m".equalsIgnoreCase(m.group(2))) bytes *= 1048576;
        require(bytes >= 65536 && bytes <= 268435456);
        return Long.toString(bytes);
    }

    private static void write(Adb adb, int i, String value) throws IOException {
        require(value.matches(i < 2 ? "[a-zA-Z0-9]*" : "[0-9]+"));
        String command = i < 2 ? "setprop " + KEYS[i] + " '" + value + "'"
                : "logcat -b " + KEYS[i] + " -G " + value;
        require(adb.shell(command + " && echo TVOS_OK").trim().equals("TVOS_OK"));
        require(read(adb, i).equals(value));
    }

    void logs(Adb adb, boolean tags, int choice) throws IOException {
        int start = tags ? 0 : 2, end = tags ? 2 : 5;
        String[] before = new String[end];
        SharedPreferences.Editor save = prefs.edit();
        for (int i = start; i < end; i++) {
            if (choice == 0 && !prefs.contains(KEYS[i])) continue;
            before[i] = read(adb, i);
            if (!prefs.contains(KEYS[i])) save.putString(KEYS[i], before[i]);
        }
        require(save.commit());
        SharedPreferences.Editor finish = prefs.edit();
        try {
            for (int i = start; i < end; i++) {
                if (before[i] == null) continue;
                String desired = choice == 0 ? prefs.getString(KEYS[i], "") :
                        tags ? "W" : Integer.toString(LIMITS[choice]);
                if (!desired.equals(before[i])) write(adb, i, desired);
                if (choice == 0) finish.remove(KEYS[i]);
            }
            if (tags) finish.putBoolean("quiet", choice != 0);
            else finish.putInt("limit", choice);
            require(finish.commit());
        } catch (IOException failure) {
            for (int i = start; i < end; i++) {
                if (before[i] != null) try {
                    if (!read(adb, i).equals(before[i])) write(adb, i, before[i]);
                } catch (IOException ignored) { /* Saved originals remain available for Restore. */ }
            }
            throw failure;
        }
    }

    void retry() {
        if (failed() && configured()) reapply();
    }

    void reapply() {
        if (!configured()) return;
        try (Adb adb = Adb.connect(app, 1500, () -> {})) {
            if (quiet()) logs(adb, true, 1);
            if (limit() != 0) logs(adb, false, limit());
            prefs.edit().remove("failed").apply();
        } catch (Exception blocked) {
            prefs.edit().putBoolean("failed", true).apply();
        }
    }

    enum Service {
        YA_HOME(YaHome.STOCK, R.string.ya_home, R.string.ya_home_help),
        YA_ALICE("com.yandex.tv.alice", R.string.ya_alice, R.string.ya_alice_help),
        YA_LIVE("com.yandex.tv.live", R.string.ya_live, R.string.ya_live_help),
        YA_DAYDREAM("com.yandex.tv.daydream", R.string.ya_daydream, R.string.ya_daydream_help),
        YA_WEBPLAYER("com.yandex.tv.webplayer", R.string.ya_webplayer, R.string.ya_webplayer_help),
        YA_YTPLAYER("com.yandex.tv.ytplayer", R.string.ya_ytplayer, R.string.ya_ytplayer_help),
        YA_VIDEOPLAYER("com.yandex.tv.videoplayer", R.string.ya_videoplayer, R.string.ya_videoplayer_help),
        YA_AD("com.yandex.android.advid", R.string.ya_ad, R.string.ya_ad_help),
        YA_REPORT("com.yandex.tv.bugreportsender", R.string.ya_reports, R.string.opt_telemetry),
        YA_PROMO("com.yandex.prebuiltstub", R.string.ya_stub, R.string.ya_stub_help),
        YA_MUSIC("com.yandex.tv.music", R.string.ya_music, R.string.ya_music_help),
        YA_BROWSER("com.yandex.browser.tv", R.string.ya_browser, R.string.ya_browser_help),
        ANALYTICS("com.miui.tv.analytics", R.string.opt_analytics, R.string.opt_telemetry),
        STATS("com.xiaomi.statistic", R.string.opt_stats, R.string.opt_telemetry),
        REPORTS("com.google.android.tv.bugreportsender", R.string.opt_reports, R.string.opt_telemetry),
        PATCH("com.mitv.tvhome.atv", 0, R.string.opt_patch),
        RECS("com.google.android.tvrecommendations", 0, R.string.opt_rec),
        VOICE("com.google.android.katniss", 0, R.string.opt_assistant),
        CAST("com.google.android.apps.mediashell", 0, R.string.opt_cast);

        final String pkg;
        final int label, help;
        Service(String name, int title, int description) { pkg = name; label = title; help = description; }
    }

    int state(Service s) throws IOException {
        try {
            ApplicationInfo a = pm.getApplicationInfo(s.pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            if ((a.flags & ApplicationInfo.FLAG_SYSTEM) == 0) return -1;
            int mode = pm.getApplicationEnabledSetting(s.pkg);
            if (mode == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && !a.enabled) return -1;
            return mode >= 0 && mode <= 3 ? mode : -1;
        } catch (PackageManager.NameNotFoundException missing) { return -1; }
    }

    String label(Service s) throws PackageManager.NameNotFoundException {
        return s.label != 0 ? AppStrings.get(s.label) :
                pm.getApplicationInfo(s.pkg, PackageManager.MATCH_DISABLED_COMPONENTS).loadLabel(pm).toString();
    }

    void change(Adb adb, Service s, int expected, boolean restore) throws IOException {
        require(expected >= 0 && state(s) == expected);
        int original = prefs.getInt(s.pkg, expected);
        int next = restore || (expected <= 1) != (original <= 1) ? original : expected <= 1 ? 3 : 1;
        if (next != expected) {
            if (next >= 2) {
                if (s == Service.YA_HOME) {
                    require(Process.myUid()/100000 == 0 && HomeDefault.selected(app)
                            && YaHome.resolves(adb::shell, app.getPackageName()));
                }
                if (s.name().startsWith("YA_")) {
                    require(!HomeMode.wifiOwners(adb).contains(s.pkg));
                    String[] shared;
                    try {
                        shared = pm.getPackagesForUid(pm.getApplicationInfo(
                                s.pkg, PackageManager.MATCH_DISABLED_COMPONENTS).uid);
                    } catch (PackageManager.NameNotFoundException missing) { throw new IOException(missing); }
                    if (s != Service.YA_HOME) require(shared != null && shared.length == 1);
                }
                ResolveInfo home = pm.resolveActivity(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
                require(home != null && home.activityInfo != null && !s.pkg.equals(home.activityInfo.packageName));
            }
            require(prefs.edit().putInt(s.pkg, original).commit());
            String[] ops = {"default-state", "enable", "disable", "disable-user"};
            if (s == Service.YA_HOME && next >= 2) {
                require(YaHome.disable(adb::shell, app.getPackageName(), ops[next]));
            } else {
                adb.shell("pm " + ops[next] + " --user " + Process.myUid()/100000 + " " + s.pkg);
            }
            require(state(s) == next);
        }
        if (next == original) require(prefs.edit().remove(s.pkg).commit());
    }

    boolean restore(Adb adb) {
        boolean ok = true;
        for (boolean tags : new boolean[]{true,false}) {
            try { logs(adb, tags, 0); } catch (Exception unavailable) { ok = false; }
        }
        for (Service s : Service.values()) if (prefs.contains(s.pkg)) {
            try { change(adb, s, state(s), true); } catch (Exception unavailable) { ok = false; }
        }
        if (ok) prefs.edit().remove("failed").apply();
        return ok;
    }
}
