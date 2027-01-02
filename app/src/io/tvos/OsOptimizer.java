package io.tvos;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Process;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.text.format.Formatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

final class OsOptimizer {
    private static final int QUICK = 0, CLEAN = 1, KILL = 2, APPS = 3, SCAN = 4,
            QUIET = 5, LIMIT = 6, SERVICES = 7, RESTORE = 8, FRAMES = 9;
    static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private final Activity host;
    private final DeviceTuning tuning;
    private final Context app;
    private final Runnable redraw;
    private final BooleanSupplier visible;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int user = Process.myUid() / 100000;
    private int busy = -1;
    private String used = "—", cache = "—", ram = "—", zram = "—", status = "";
    private int cacheTitle = R.string.opt_cache;
    private float fraction;

    OsOptimizer(Activity activity, Runnable changed, BooleanSupplier active) {
        host = activity;
        tuning = new DeviceTuning(activity);
        app = activity.getApplicationContext();
        redraw = changed;
        visible = active;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Ui.displaySemibold);
    }

    private static String text(int id) { return AppStrings.get(id); }
    private String size(long bytes) { return Formatter.formatFileSize(app, bytes); }
    private boolean active() { return !host.isFinishing() && !host.isDestroyed() && visible.getAsBoolean(); }
    boolean pending(int row) { return busy == row; }

    void draw(Canvas canvas, float scale, boolean light) {
        canvas.save();
        canvas.scale(scale, scale);
        int ink = light ? 0xff253942 : 0xfff6f7fa;
        int muted = light ? 0xff49636f : 0xffaebdc8;
        line(canvas, text(R.string.opt_storage), 224, 30, muted);
        line(canvas, used, 284, 48, ink);
        paint.setColor(light ? 0x28405260 : 0x38ffffff);
        canvas.drawRoundRect(241, 311, 803, 329, 9, 9, paint);
        paint.setColor(light ? 0xff0075b8 : 0xff55bdff);
        canvas.drawRoundRect(241, 311, 241 + 562 * fraction, 329, 9, 9, paint);
        line(canvas, text(cacheTitle), 393, 30, muted);
        line(canvas, cache, 449, 46, ink);
        line(canvas, text(R.string.opt_ram), 517, 30, muted);
        line(canvas, ram, 570, 42, ink);
        line(canvas, text(R.string.opt_zram), 640, 30, muted);
        line(canvas, zram, 696, 42, ink);
        line(canvas, busy < 0 ? status : text(busy == SCAN ? R.string.opt_busy : R.string.opt_working), 787, 27, muted);
        canvas.restore();
    }

    private void line(Canvas c, String label, int y, int font, int color) {
        paint.setTextSize(font);
        paint.setColor(color);
        float width = paint.measureText(label);
        if (width > 730) paint.setTextSize(730 * font / width);
        c.drawText(label, 522, y, paint);
    }

    private interface Task { Runnable run() throws Exception; }
    private void submit(int row, Task work) {
        if (busy >= 0 || !active()) return;
        busy = row;
        redraw.run();
        WORK.execute(() -> {
            try {
                Runnable result = work.run();
                host.runOnUiThread(() -> {
                    busy = -1;
                    if (!host.isDestroyed()) {
                        result.run();
                        redraw.run();
                    }
                });
            } catch (Exception failed) {
                host.runOnUiThread(() -> {
                    busy = -1;
                    status = text(row == SCAN ? R.string.opt_error : R.string.opt_adb);
                    redraw.run();
                });
            }
        });
    }

    void refresh() { submit(SCAN, () -> { tuning.retry(); return measure(""); }); }

    private StatFs storage() { return new StatFs(app.getDataDir().getPath()); }

    private Runnable measure(String message) {
        StatFs disk = storage();
        long total = disk.getTotalBytes(), occupied = total - disk.getAvailableBytes();
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        app.getSystemService(ActivityManager.class).getMemoryInfo(info);
        StorageStatsManager stats = app.getSystemService(StorageStatsManager.class);
        Set<Integer> seen = new HashSet<>();
        long bytes = 0;
        int measured = 0;
        boolean other = false;
        // Without usage access only our own UID is readable. Avoid a Binder
        // exception per installed package on restricted Android TV builds.
        List<ApplicationInfo> candidates = StorageApps.usageAllowed(app)
                ? app.getPackageManager().getInstalledApplications(0)
                : java.util.Collections.singletonList(app.getApplicationInfo());
        for (ApplicationInfo item : candidates) {
            if (item.storageUuid != null && !StorageManager.UUID_DEFAULT.equals(item.storageUuid)) continue;
            if (!seen.add(item.uid)) continue;
            try {
                bytes += Math.max(0, stats.queryStatsForUid(StorageManager.UUID_DEFAULT, item.uid).getCacheBytes());
                measured++;
                if (item.uid != Process.myUid()) other = true;
            } catch (Exception unavailable) { /* Missing usage access or unsupported storage stats. */ }
        }
        String physical = zramUsage();
        String diskText = size(occupied) + " / " + size(total);
        String cacheText = measured == 0 ? "—" : size(bytes);
        String memory = size(info.availMem) + " / " + size(info.totalMem);
        int title = !other ? R.string.opt_local : measured < seen.size() ? R.string.opt_partial : R.string.opt_cache;
        String note = message.isEmpty() && !other ? text(R.string.opt_limited) : message;
        return () -> {
            used = diskText;
            fraction = total > 0 ? occupied / (float) total : 0;
            cache = cacheText;
            cacheTitle = title;
            ram = memory;
            zram = physical;
            status = tuning.failed() && message.isEmpty() ? text(R.string.opt_check) : note;
        };
    }

    void activate(int row) {
        if (busy >= 0 || !active()) return;
        if (row == QUICK) {
            confirm(text(R.string.opt_quick), text(R.string.opt_quick_help),
                    () -> submit(QUICK, this::quick));
            return;
        }
        if (row >= QUIET) { advanced(row); return; }
        if (row == SCAN) {
            if (cacheTitle == R.string.opt_local) {
                new AlertDialog.Builder(host).setTitle(text(R.string.opt_scan))
                        .setMessage(text(R.string.opt_limited))
                        .setNegativeButton(text(R.string.opt_scan), (d,i) -> refresh())
                        .setPositiveButton(text(R.string.opt_access), (d,i) -> {
                            try {
                                host.startActivity(new android.content.Intent(
                                        android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));
                            } catch (RuntimeException unavailable) {
                                refresh();
                            }
                        }).show();
            } else refresh();
            return;
        }
        if (row == APPS) { submit(APPS, this::chooseApp); return; }
        boolean clean = row == CLEAN;
        confirm(text(clean ? R.string.settings_clear_cache : R.string.opt_kill),
                text(clean ? R.string.opt_clean_help : R.string.opt_kill_help),
                () -> submit(row, () -> maintain(clean)));
    }

    private boolean diagnostics() {
        return app.getSharedPreferences("settings", 0).getBoolean(HomePerformance.DIAGNOSTICS, false);
    }

    String value(int row) {
        if (row == FRAMES) return text(diagnostics() ? R.string.opt_on : R.string.opt_off);
        if (row == QUIET) return text(tuning.quiet() ? R.string.opt_on : R.string.opt_off);
        if (row == LIMIT) return limitLabel(tuning.limit());
        return "";
    }

    private String limitLabel(int index) {
        if (index == 0) return text(R.string.opt_default);
        return text(index == 3 ? R.string.opt_limit_1 : index == 2 ? R.string.opt_limit_512 : R.string.opt_limit_256);
    }

    private void advanced(int row) {
        if (row == FRAMES) {
            boolean enabled = diagnostics();
            new AlertDialog.Builder(host).setTitle(text(R.string.perf_title))
                    .setMessage((enabled ? HomePerformance.report() + "\n\n" : "") + text(R.string.perf_help))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(text(enabled ? R.string.opt_disable : R.string.opt_enable), (d,i) -> {
                        app.getSharedPreferences("settings", 0).edit()
                                .putBoolean(HomePerformance.DIAGNOSTICS, !enabled).apply();
                        redraw.run();
                    }).show();
            return;
        }
        if (row == QUIET) {
            int choice = tuning.quiet() ? 0 : 1;
            confirm(text(R.string.opt_quiet), text(choice == 0 ? R.string.opt_disable : R.string.opt_quiet_help),
                    () -> applyLogs(true, choice));
        } else if (row == LIMIT) {
            String[] labels = new String[DeviceTuning.LIMITS.length];
            for (int i = 0; i < labels.length; i++)
                labels[i] = (i == tuning.limit() ? "✓  " : "") + limitLabel(i);
            new AlertDialog.Builder(host).setTitle(text(R.string.opt_size))
                    .setItems(labels, (d,i) -> applyLogs(false, i))
                    .setNegativeButton(text(R.string.settings_cancel), null).show();
        } else if (row == SERVICES) submit(SERVICES, this::services);
        else if (row == RESTORE) confirm(text(R.string.opt_undo), text(R.string.opt_undo_help),
                () -> submit(RESTORE, () -> {
                    try (Adb adb = connect()) { return outcome(tuning.restore(adb)); }
                }));
    }

    private Runnable outcome(boolean ok) {
        return () -> status = text(ok ? R.string.opt_done : R.string.opt_fail);
    }

    private void applyLogs(boolean tags, int choice) {
        submit(tags ? QUIET : LIMIT, () -> {
            try (Adb adb = connect()) {
                tuning.logs(adb, tags, choice);
                return outcome(true);
            }
        });
    }

    private Runnable services() throws Exception {
        List<DeviceTuning.Service> items = new ArrayList<>();
        List<Integer> states = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (DeviceTuning.Service s : DeviceTuning.Service.values()) {
            int state = tuning.state(s);
            if (state < 0) continue;
            items.add(s);
            states.add(state);
            labels.add(tuning.label(s) + "  ·  " + text(state <= 1 ? R.string.opt_on : R.string.opt_off));
        }
        return () -> {
            if (!active()) return;
            if (items.isEmpty()) { status = text(R.string.opt_empty); return; }
            new AlertDialog.Builder(host).setTitle(text(R.string.opt_services))
                    .setItems(labels.toArray(new String[0]), (d,i) -> {
                        DeviceTuning.Service s = items.get(i);
                        int mode = states.get(i);
                        confirm(text(mode <= 1 ? R.string.opt_disable : R.string.opt_enable) + " · " + labels.get(i).split("  ·  ")[0],
                                s.pkg + "\n\n" + text(s.help), () -> submit(SERVICES, () -> {
                                    try (Adb adb = connect()) {
                                        try { tuning.change(adb, s, mode, false); }
                                        catch (java.io.IOException refused) {
                                            if (s == DeviceTuning.Service.YA_HOME)
                                                return () -> status = text(R.string.ya_home_error);
                                            return outcome(false);
                                        }
                                        return outcome(true);
                                    }
                                }));
                    }).setNegativeButton(text(R.string.settings_cancel), null).show();
        };
    }

    private void confirm(String title, String prompt, Runnable yes) {
        if (!active()) return;
        new AlertDialog.Builder(host).setTitle(title).setMessage(prompt)
                .setNegativeButton(text(R.string.settings_cancel), null)
                .setPositiveButton(android.R.string.ok, (d, i) -> yes.run()).show();
    }

    private Adb connect() throws java.io.IOException {
        return Adb.connect(app, 10000, () -> {});
    }

    private String zramUsage() {
        // Avoid unsolicited authorization dialogs on devices without paired ADB.
        try (Adb adb = Adb.connect(app, -1, null)) {
            long bytes = QuickMaintenance.physical(adb.shell("dumpsys meminfo | grep 'ZRAM:'"));
            return bytes < 0 ? "—" : size(bytes);
        } catch (Exception unavailable) { return "—"; }
    }

    private Runnable quick() {
        StatFs disk = storage();
        long before = disk.getAvailableBytes();
        int result;
        try (Adb adb = connect()) {
            result = QuickMaintenance.run(adb::shell, disk.getTotalBytes());
        } catch (Exception unavailable) { result = 0; }
        String message = result == (QuickMaintenance.CACHE | QuickMaintenance.PROCESSES) ? delta(before)
                : text(result == QuickMaintenance.CACHE ? R.string.opt_cache_only :
                        result == QuickMaintenance.PROCESSES ? R.string.opt_ram_only : R.string.opt_adb);
        return measure(message);
    }

    private Runnable maintain(boolean clean) {
        StatFs disk = storage();
        long before = disk.getAvailableBytes();
        // trim-caches expects the desired free space, not a byte count to delete.
        String command = clean ? "pm trim-caches " + disk.getTotalBytes() : "am kill-all";
        try (Adb adb = connect()) {
            if (!adb.shell(command + " && echo TVOS_OK").trim().equals("TVOS_OK"))
                throw new java.io.IOException();
        } catch (Exception unavailable) {
            if (!clean) return measure(text(R.string.opt_adb));
            return () -> {
                status = text(R.string.opt_adb);
                confirm(text(R.string.settings_clear_cache), text(R.string.opt_local_clean),
                        () -> submit(CLEAN, () -> {
                            long localBefore = storage().getAvailableBytes();
                            boolean ok = SettingsDeviceDialogs.deleteCacheContents(app.getCacheDir());
                            return measure(ok ? delta(localBefore) : text(R.string.settings_some_cache_could_not_be_cleared));
                        }));
            };
        }
        return measure(clean ? delta(before) : text(R.string.opt_done));
    }

    private String delta(long before) {
        return text(R.string.opt_delta) + "  " + size(Math.max(0, storage().getAvailableBytes() - before));
    }

    private boolean eligible(PackageInfo p) {
        ApplicationInfo a = p.applicationInfo;
        if (a == null || !a.enabled || a.uid == Process.myUid() || a.uid % 100000 < 10000 ||
                (a.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) return false;
        PackageManager pm = app.getPackageManager();
        String[] packages = pm.getPackagesForUid(a.uid);
        if (packages == null || packages.length != 1) return false;
        if (pm.getLaunchIntentForPackage(p.packageName) == null &&
                pm.getLeanbackLaunchIntentForPackage(p.packageName) == null) return false;
        if (p.services != null) for (ServiceInfo s : p.services) {
            if (s.permission != null && s.permission.startsWith("android.permission.BIND_")) return false;
        }
        if (p.receivers != null) for (android.content.pm.ActivityInfo r : p.receivers)
            if ("android.permission.BIND_DEVICE_ADMIN".equals(r.permission)) return false;
        return true;
    }

    private static final int FLAGS = PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS
            | PackageManager.MATCH_DISABLED_COMPONENTS;

    private Runnable chooseApp() {
        PackageManager pm = app.getPackageManager();
        List<PackageInfo> apps = new ArrayList<>();
        java.util.Map<String,String> labels = new java.util.HashMap<>();
        for (PackageInfo p : pm.getInstalledPackages(FLAGS)) {
            if (!eligible(p)) continue;
            apps.add(p);
            labels.put(p.packageName, p.applicationInfo.loadLabel(pm) + "  ·  " + p.packageName);
        }
        apps.sort((a,b) -> labels.get(a.packageName).compareToIgnoreCase(labels.get(b.packageName)));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = labels.get(apps.get(i).packageName);
        return () -> {
            if (!active()) return;
            if (names.length == 0) { status = text(R.string.opt_empty); return; }
            new AlertDialog.Builder(host).setTitle(text(R.string.opt_apps))
                    .setItems(names, (d,i) -> submit(APPS, () -> background(apps.get(i), names[i], null)))
                    .setNegativeButton(text(R.string.settings_cancel), null).show();
        };
    }

    private Runnable background(PackageInfo selected, String name, String expected) throws Exception {
        PackageInfo current = app.getPackageManager().getPackageInfo(selected.packageName, FLAGS);
        if (!eligible(current) || current.applicationInfo.uid != selected.applicationInfo.uid ||
                current.firstInstallTime != selected.firstInstallTime) return unknown();
        String target = OptimizerPolicy.target(user, selected.packageName);
        String get = "cmd appops get" + target;
        try (Adb adb = connect()) {
            String mode = OptimizerPolicy.mode(adb.shell(get));
            if (mode.isEmpty()) return unknown();
            if (expected == null) {
                int action = mode.equals("allow") ? R.string.opt_restrict : R.string.opt_restore;
                return () -> confirm(text(action), name + "\n\n" + text(R.string.opt_apps_help),
                        () -> submit(APPS, () -> background(selected, name, mode)));
            }
            if (!mode.equals(expected)) return unknown();
            String next = mode.equals("allow") ? "ignore" : "allow";
            if (!adb.shell("cmd appops set" + target + " " + next).trim().isEmpty()
                    || !next.equals(OptimizerPolicy.mode(adb.shell(get)))) return unknown();
            return () -> status = text(R.string.opt_done);
        }
    }

    private Runnable unknown() { return () -> status = text(R.string.opt_unknown); }
}
