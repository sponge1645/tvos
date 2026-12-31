package io.tvos;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.FrameMetrics;
import android.view.Window;
import java.io.File;
import java.util.concurrent.TimeUnit;

/** Only Home frames are sampled. No periodic redraws, disk writes or network telemetry. */
final class HomePerformance {
    static final String DIAGNOSTICS = "home_frame_metrics";
    private static final long MB = 1024L * 1024;
    private static int tier;
    private static long lastCheck = -1;
    private static long frames, slow, lost, total, worst;
    private static int session;
    private HandlerThread thread;
    private Window.OnFrameMetricsAvailableListener listener;

    static synchronized int tier(Context app) {
        if (tier != 0) return tier;
        ActivityManager manager = app.getSystemService(ActivityManager.class);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager == null) return 1;
        manager.getMemoryInfo(memory);
        tier = manager.isLowRamDevice() || memory.totalMem < 1400*MB || manager.getMemoryClass() < 128
                ? 1 : memory.totalMem < 3200*MB ? 2 : 4;
        return tier;
    }

    static int posterMb(Context app) {
        int profile = tier(app);
        return profile == 1 ? 8 : profile == 2 ? 12 : 18;
    }

    static void maintain(Context app) {
        long now = android.os.SystemClock.elapsedRealtime();
        synchronized (HomePerformance.class) {
            if (lastCheck >= 0 && now - lastCheck < TimeUnit.HOURS.toMillis(6)) return;
            lastCheck = now;
        }
        File cache = app.getCacheDir();
        long free = cache.getUsableSpace();
        if (free <= 0 || free >= 512*MB) return;
        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7);
        for (String name : new String[]{"tmdb-posters", "recs"}) {
            File dir = new File(cache, name);
            if (java.nio.file.Files.isSymbolicLink(dir.toPath())) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            for (File f : files) {
                if (f.getName().endsWith(".part") || !f.isFile()) continue;
                long modified = f.lastModified();
                if (modified > 0 && modified < cutoff) f.delete();
            }
        }
    }

    @SuppressWarnings("deprecation")
    void start(Activity host) {
        if (thread != null || !host.getSharedPreferences("settings", 0).getBoolean(DIAGNOSTICS, false)) return;
        float hz = host.getWindowManager().getDefaultDisplay().getRefreshRate();
        long budget = Math.round(1_000_000_000d / (hz > 0 ? hz : 60));
        int id = reset();
        thread = new HandlerThread("home-frame-metrics");
        thread.start();
        listener = (window, metrics, dropped) -> {
            if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1) return;
            record(id, metrics.getMetric(FrameMetrics.TOTAL_DURATION), budget, dropped);
        };
        try {
            host.getWindow().addOnFrameMetricsAvailableListener(listener, new Handler(thread.getLooper()));
        } catch (RuntimeException unsupported) {
            thread.quitSafely();
            thread = null;
            listener = null;
        }
    }

    void stop(Activity host) {
        if (thread == null) return;
        try { host.getWindow().removeOnFrameMetricsAvailableListener(listener); }
        catch (RuntimeException ignored) { /* Window already detached by the TV. */ }
        thread.quitSafely();
        thread = null;
        listener = null;
    }

    private static synchronized int reset() {
        frames = slow = lost = total = worst = 0;
        return ++session;
    }
    private static synchronized void record(int id, long duration, long budget, int dropped) {
        if (session != id || duration <= 0) return;
        frames++;
        if (duration > budget) slow++;
        lost += dropped;
        total += duration;
        worst = Math.max(worst, duration);
    }
    static synchronized String report() {
        if (frames == 0) return AppStrings.get(R.string.perf_empty);
        return String.format(AppLanguage.current().locale, AppStrings.get(R.string.perf_summary),
                frames, slow, total / (frames * 1e6), worst / 1e6, lost);
    }
}
