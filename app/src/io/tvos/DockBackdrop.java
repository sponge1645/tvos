package io.tvos;

import io.tvos.artwork.DockImageLoader;
import io.tvos.network.ConnectionObserver;
import static io.tvos.artwork.DockImageLoader.publishedImage;
import io.tvos.watching.DockPrograms;
import io.tvos.watching.DockPrograms.Candidate;

import io.tvos.watching.WatchingSources;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Focus-debounced static recommendations artwork. No per-frame queries or per-app bitmap collection. */
final class DockBackdrop {
    private static final long ROTATION_MS = 10 * 60 * 1000L;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final ExecutorService LOCAL = Executors.newSingleThreadExecutor();
    private static final ExecutorService CANCEL = Executors.newSingleThreadExecutor();
    private final Context context;
    private final DockPrograms programs;
    private final DockImageLoader images;
    private final Consumer<Artwork> changed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable load = this::loadFocused;
    private volatile int generation;
    private volatile HttpURLConnection activeConnection;
    private String focused;
    private String cachedPackage;
    private Artwork cached;
    private final java.util.Map<String, Artwork> warm = new java.util.HashMap<>();
    private Runnable prefetch;
    private int plan;

    void neighbors(String first, String second) {
        clearWarm();
        int ticket = plan;
        int token = generation;
        String a = bundled(first), b = bundled(second), current = bundled(focused);
        if (a == null && b == null) return;
        prefetch = () -> LOCAL.execute(() -> {
            int remaining = HomePerformance.tier(context) == 4 ? 2 : 1;
            String preparedFile = null;
            for (String file : new String[]{a, b}) {
                if (token != generation || remaining == 0) return;
                if (file == null || file.equals(current) || file.equals(preparedFile)) continue;
                try (InputStream in = context.getAssets().open("banners/" + file)) {
                    Bitmap bitmap = BitmapFactory.decodeStream(in);
                    if (bitmap == null) continue;
                    if (token != generation) { bitmap.recycle(); return; }
                    Artwork ready = new Artwork(Backdrop.wideHero(bitmap), "", null);
                    preparedFile = file;
                    remaining--;
                    main.post(() -> { if (token == generation && ticket == plan) warm.put(file, ready); });
                } catch (IOException | RuntimeException | OutOfMemoryError unavailable) {
                    return; // Speculation only. The regular focus path remains available.
                }
            }
        });
        main.postDelayed(prefetch, 850);
    }

    private void clearWarm() {
        plan++;
        if (prefetch != null) main.removeCallbacks(prefetch);
        prefetch = null;
        warm.clear();
    }
    private Runnable pendingLoading;
    // Deadlines survive focus changes and Home pauses; hidden apps need no background loads.
    private final java.util.Map<String, Rotation> rotations = new java.util.HashMap<>();
    private static final class Rotation {
        final String title;
        final long due;
        Rotation(String title, long due) { this.title = title; this.due = due; }
    }
    private final Runnable rotate = () -> {
        if (focused == null || bundled(focused) != null) return;
        generation++; cancelConnection(); cancelLoading(); main.removeCallbacks(load);
        loadFocused();
    };

    private void armRotation() {
        main.removeCallbacks(rotate);
        Rotation rotation = rotations.get(focused);
        if (focused != null && bundled(focused) == null && rotation != null)
            main.postDelayed(rotate, Math.max(0, rotation.due - android.os.SystemClock.elapsedRealtime()));
    }

    DockBackdrop(Context context, Consumer<Artwork> changed) {
        this.context = context.getApplicationContext(); this.changed = changed;
        programs = new DockPrograms(this.context, (url, owner) -> ProviderImages.allowed(this.context, url, owner));
        images = new DockImageLoader(this.context, new DockImageLoader.Requests() {
            public boolean active(int token) { return token == generation; }
            public void opened(int token, HttpURLConnection connection) { trackConnection(token, connection); }
            public void closed(HttpURLConnection connection) {
                releaseConnection(connection);
            }
        });
    }

    static final class Artwork {
        final Backdrop background;
        final String title;
        final Bitmap logo;
        final String owner, link;
        Artwork(Backdrop background, String title, Bitmap logo) { this(background, title, logo, "", ""); }
        Artwork(Backdrop background, String title, Bitmap logo, String owner, String link) {
            this.background = background; this.title = title; this.logo = logo; this.owner = owner; this.link = link;
        }
    }

    static void requestPermission(Activity activity) {
        if (activity.checkSelfPermission("android.permission.READ_TV_LISTINGS") == PackageManager.PERMISSION_GRANTED) return;
        android.content.SharedPreferences prefs = activity.getSharedPreferences("settings", Context.MODE_PRIVATE);
        if (prefs.getBoolean("dock_backdrop_permission_requested", false)) return;
        prefs.edit().putBoolean("dock_backdrop_permission_requested", true).apply();
        activity.requestPermissions(new String[]{"android.permission.READ_TV_LISTINGS"}, WatchingCatalog.PERMISSION_REQUEST);
    }

    void focus(String pkg) {
        if (java.util.Objects.equals(focused, pkg)) return;
        main.removeCallbacks(rotate);
        focused = pkg; generation++; cancelConnection(); cancelLoading(); main.removeCallbacks(load);
        Artwork prepared = warm.get(bundled(pkg));
        clearWarm();
        if (pkg == null) { changed.accept(null); return; }
        if (prepared != null) {
            cachedPackage = pkg;
            cached = prepared;
            changed.accept(prepared);
            return;
        }
        Rotation rotation = rotations.get(pkg);
        boolean expired = rotation != null && android.os.SystemClock.elapsedRealtime() >= rotation.due;
        if (!expired && pkg.equals(cachedPackage) && cached != null) {
            boolean temporary = loadingBanner(pkg) != null && cached.title.isEmpty() && cached.logo == null;
            if (!temporary) changed.accept(cached);
            if (bundled(pkg) != null || !cached.title.isEmpty() || cached.logo != null) { armRotation(); return; }
        }
        main.postDelayed(load, 450);
    }

    void pause() {
        clearWarm();
        main.removeCallbacks(rotate);
        generation++; cancelConnection(); cancelLoading(); focused = null; main.removeCallbacks(load);
        cached = null; cachedPackage = null;
    }

    private void cancelLoading() {
        if (pendingLoading != null) main.removeCallbacks(pendingLoading);
        pendingLoading = null;
    }

    private void scheduleLoading(String pkg, int token, Artwork ready, long requested,
            java.util.concurrent.atomic.AtomicBoolean imageReady) {
        main.post(() -> {
            if (token != generation || imageReady.get()) return;
            cancelLoading();
            pendingLoading = () -> {
                pendingLoading = null;
                if (token != generation || imageReady.get()) return;
                cachedPackage = pkg; cached = ready;
                changed.accept(ready);
            };
            long elapsed = (System.nanoTime() - requested) / 1_000_000;
            main.postDelayed(pendingLoading, Math.max(0, 2000 - elapsed));
        });
    }

    private void imagePrepared(int token, java.util.concurrent.atomic.AtomicBoolean imageReady) {
        imageReady.set(true);
        main.post(() -> { if (token == generation) cancelLoading(); });
    }

    private void cancelConnection() {
        HttpURLConnection connection = activeConnection;
        activeConnection = null;
        if (connection != null) CANCEL.execute(connection::disconnect);
    }

    private void trackConnection(int token, HttpURLConnection connection) {
        if (token != generation) {
            connection.disconnect();
            throw new java.util.concurrent.CancellationException();
        }
        activeConnection = connection;
        if (token != generation) {
            releaseConnection(connection);
            connection.disconnect();
            throw new java.util.concurrent.CancellationException();
        }
    }

    private void releaseConnection(HttpURLConnection connection) {
        if (activeConnection == connection) activeConnection = null;
    }

    private ConnectionObserver connectionObserver(int token) {
        return new ConnectionObserver() {
            @Override public void opened(HttpURLConnection connection) { trackConnection(token, connection); }
            @Override public void closed(HttpURLConnection connection) { releaseConnection(connection); }
        };
    }

    static String bundled(String pkg) {
        if ("com.applemusicktv".equals(pkg)) return "music.webp";
        if ("com.android.vending".equals(pkg) || "com.yandex.devices.appstore".equals(pkg)) return "googleplay.webp";
        if ("io.tvos".equals(pkg) || "com.android.tv.settings".equals(pkg)) return "settings.webp";
        if ("com.google.android.youtube.tv".equals(pkg) || "com.google.android.youtube".equals(pkg)
                || "io.gh.reisxd.tizentube.cobalt".equals(pkg)) return "youtube.webp";
        return null;
    }

    static String loadingBanner(String pkg) {
        if ("watch.kino".equals(pkg) || "watch.kino.mod".equals(pkg)) return "kinopub.webp";
        if ("com.seena.app".equals(pkg)) return "seena.webp";
        if ("top.rootu.lampa".equals(pkg)) return "lampa.webp";
        return null;
    }

    private static ExecutorService queue(String pkg) {
        return bundled(pkg) == null ? IO : LOCAL;
    }

    private void loadFocused() {
        final String pkg = focused;
        final int token = generation;
        if (pkg == null) return;
        final Rotation rotation = rotations.get(pkg);
        final String previousTitle = rotation == null ? "" : rotation.title;
        final long now = android.os.SystemClock.elapsedRealtime();
        final long steps = rotation == null || now < rotation.due ? 0
                : 1 + (now - rotation.due) / ROTATION_MS;
        final long nextDue = rotation == null ? now + ROTATION_MS : rotation.due + steps * ROTATION_MS;
        final long requested = System.nanoTime();
        final java.util.concurrent.atomic.AtomicBoolean imageReady = new java.util.concurrent.atomic.AtomicBoolean();
        queue(pkg).execute(() -> {
            if (token != generation) return;
            long started = System.nanoTime();
            Artwork result = null;
            String loading = loadingBanner(pkg);
            boolean hasLoading = false;
            try {
                String bundled = bundled(pkg);
                if (bundled != null) {
                    try (InputStream input = context.getAssets().open("banners/" + bundled)) {
                        Bitmap image = BitmapFactory.decodeStream(input);
                        if (image == null) throw new IOException("Unreadable bundled backdrop");
                        if (token != generation) { image.recycle(); return; }
                        publish(pkg, token, new Artwork(Backdrop.wideHero(image), "", null));
                    }
                    return;
                }
                if (loading != null && previousTitle.isEmpty()) {
                    try (InputStream input = context.getAssets().open("banners/" + loading)) {
                        Bitmap image = BitmapFactory.decodeStream(input);
                        if (image == null) throw new IOException("Unreadable loading backdrop");
                        if (token != generation) { image.recycle(); return; }
                        Artwork preview = new Artwork(Backdrop.wideHero(image), "", null);
                        scheduleLoading(pkg, token, preview, requested, imageReady);
                        hasLoading = true;
                    } catch (IOException | RuntimeException e) {
                        if (token == generation) AppLog.w("Dock loading backdrop unavailable: " + e.getClass().getSimpleName());
                    }
                }
                long stage = System.nanoTime();
                List<Candidate> choices = programs.candidates(pkg);
                // Catch up elapsed ten-minute slots, including time away from this app or Home.
                if (!previousTitle.isEmpty()) {
                    for (int i = 0; i < choices.size(); i++) {
                        if (previousTitle.equals(choices.get(i).title)) {
                            java.util.Collections.rotate(choices, -(int)((i + steps) % choices.size()));
                            break;
                        }
                    }
                }
                int landscapes = 0;
                for (Candidate candidate : choices) if (!candidate.urls.isEmpty()) landscapes++;
                trace(pkg, "channels", stage, "candidates=" + choices.size() + ", landscapes=" + landscapes);
                for (Candidate candidate : choices) {
                    if (token != generation) return;
                    Backdrop background = null;
                    DockArtwork extra = null;
                    boolean resolvedFirst = "lampa".equals(WatchingSources.id(pkg));
                    if (resolvedFirst) {
                        extra = lookup(candidate, pkg, token);
                        if (token != generation) return;
                        background = resolvedBackground(extra, pkg, token);
                    }
                    boolean publishedReady = false;
                    for (String url : candidate.urls) {
                        if (background != null || token != generation) break;
                        stage = System.nanoTime();
                        String outcome = "unusable";
                        try { Bitmap image = images.read(publishedImage(url), token, true, 2500); if (image != null) { background = Backdrop.hero(image); publishedReady = true; outcome = "ready"; } }
                        catch (IOException | SecurityException | IllegalArgumentException e) { outcome = e.getClass().getSimpleName(); }
                        if (token == generation) trace(pkg, "published image", stage, outcome);
                        if (background != null || token != generation) break;
                    }
                    if (token != generation) return;
                    if (publishedReady) {
                        imagePrepared(token, imageReady);
                        android.util.Log.i("tvOS-DockBackdrop", pkg + " published image ready in " + (System.nanoTime() - started) / 1_000_000 + " ms");
                        result = new Artwork(background, "", null);
                        publish(pkg, token, result);
                    }
                    if (extra == null) extra = lookup(candidate, pkg, token);
                    if (token != generation) return;
                    if (background == null && !resolvedFirst) background = resolvedBackground(extra, pkg, token);
                    if (background == null) continue;
                    imagePrepared(token, imageReady);
                    android.util.Log.i("tvOS-DockBackdrop", pkg + " background ready in " + (System.nanoTime() - started) / 1_000_000 + " ms");
                    if (!publishedReady) {
                        result = new Artwork(background, "", null);
                        publish(pkg, token, result);
                    }
                    result = new Artwork(background, candidate.title, null);
                    stage = System.nanoTime();
                    DockArtwork.loadLogo(extra, connectionObserver(token));
                    if (token != generation) return;
                    trace(pkg, "logo metadata", stage, extra.logo.isEmpty() ? "none" : "matched");
                    Bitmap logo = null;
                    if (!extra.logo.isEmpty() && token == generation) {
                        try { logo = read(extra.logo, token, false); }
                        catch (IOException | SecurityException | IllegalArgumentException e) { /* The published title remains available. */ }
                    }
                    android.util.Log.i("tvOS-DockBackdrop", pkg + " caption ready in " + (System.nanoTime() - started) / 1_000_000 + " ms");
                    result = new Artwork(background, candidate.title, logo, candidate.owner, candidate.link);
                    break;
                }
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                if (token == generation) AppLog.w("Dock backdrop unavailable: " + e.getClass().getSimpleName());
            }
            if (result != null) {
                imageReady.set(true);
                main.post(() -> { if (token == generation) cancelLoading(); });
                publish(pkg, token, result);
            } else if (!hasLoading) main.post(() -> { if (token == generation && !pkg.equals(cachedPackage)) changed.accept(null); });
            final String displayedTitle = result != null && !result.title.isEmpty() ? result.title : previousTitle;
            main.post(() -> {
                if (token != generation) return;
                rotations.put(pkg, new Rotation(displayedTitle, nextDue));
                armRotation();
            });
        });
    }

    private DockArtwork lookup(Candidate candidate, String pkg, int token) {
        long started = System.nanoTime();
        DockArtwork extra = new DockArtwork();
        try { extra = DockArtwork.lookup(candidate.title, candidate.poster, candidate.year, connectionObserver(token)); }
        catch (IOException | org.json.JSONException e) { AppLog.w("Dock artwork metadata unavailable: " + e.getClass().getSimpleName()); }
        if (token == generation) trace(pkg, "metadata", started, extra.backdrop.isEmpty() ? "no backdrop match" : "matched");
        return extra;
    }

    private Backdrop resolvedBackground(DockArtwork extra, String pkg, int token) {
        if (extra.backdrop.isEmpty() || token != generation) return null;
        long started = System.nanoTime();
        Backdrop background = null;
        try { Bitmap image = read(extra.backdrop, token, true); if (image != null) background = Backdrop.hero(image); }
        catch (IOException | SecurityException | IllegalArgumentException e) { /* Published artwork remains a fallback. */ }
        if (token == generation) trace(pkg, "fallback image", started, background == null ? "unusable" : "ready");
        return background;
    }

    private static void trace(String pkg, String stage, long started, String outcome) {
        android.util.Log.i("tvOS-DockBackdrop", pkg + " " + stage + ": "
                + (System.nanoTime() - started) / 1_000_000 + " ms, " + outcome);
    }

    private void publish(String pkg, int token, Artwork ready) {
        main.post(() -> {
            if (token != generation) return;
            cachedPackage = pkg; cached = ready;
            changed.accept(ready);
        });
    }

    private Bitmap read(String url, int token, boolean landscape) throws IOException {
        return images.read(url, token, landscape, 8000);
    }
}
