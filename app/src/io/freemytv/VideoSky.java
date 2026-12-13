package io.freemytv;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The home screen's background: a video that loops (assets/<name>.mp4), with its first picture (<name>.jpg) until it
 * plays. <name>.bin holds a tiny gray copy of it, 10 pictures a second, 96 x 54 each after a 4-byte count: the glass
 * reads the one of this moment (shader), as a video's own pixels can't be read back cheaply. Every video with those
 * three files (adicionar-wallpaper.ps1 makes them) is one the top button goes through (next).
 */
final class VideoSky extends SurfaceView implements SurfaceHolder.Callback {
    /** The video is drawn this many 54ths of the screen lower, under a black edge that fades at the top. */
    private static final int DOWN = 9;
    private static final int FPS = 10;
    static final int W = 96, H = 54;

    private final Runnable changed;
    private final Runnable again = this::update;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Bitmap glass = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final int[] px = new int[W * H];
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint shade = new Paint(Paint.DITHER_FLAG);
    private final RectF place = new RectF();
    private static List<String> names;
    private String name, loading;
    private Bitmap poster;
    private byte[] frames;
    private MediaPlayer player;
    private LinearGradient edge;
    private float edgeTop;
    private int failures, shown = -1;
    private boolean wanted, surface, rolling, releasing;

    /** Null where the video's files are missing: the background is LiveSky's then. */
    static VideoSky of(Context context, Runnable changed) {
        VideoSky sky = new VideoSky(context, changed);
        return sky.poster == null || sky.frames == null ? null : sky;
    }

    /** Whether there is another video to go to; without a context, as the home screen's own VideoSky found. */
    static synchronized boolean several(Context context) {
        List<String> all = context == null ? names : names(context);
        return all != null && all.size() > 1;
    }

    /** The videos in the app, "fundo" (the default) first. */
    static synchronized List<String> names(Context context) {
        if (names != null) return names;
        List<String> found = new ArrayList<>();
        try {
            Set<String> files = new HashSet<>(Arrays.asList(context.getAssets().list("")));
            for (String f : files) {
                String n = f.endsWith(".mp4") ? f.substring(0, f.length() - 4) : "";
                if (!n.isEmpty() && files.contains(n + ".jpg") && files.contains(n + ".bin")) found.add(n);
            }
        } catch (IOException e) {
            AppLog.w("no background videos: " + e.getMessage());
        }
        Collections.sort(found);
        if (found.remove("fundo")) found.add(0, "fundo");
        return names = found;
    }

    static int down(int height) {
        return height * DOWN / H;
    }

    private VideoSky(Context context, Runnable changed) {
        super(context);
        this.changed = changed;
        List<String> all = names(context);
        if (all.isEmpty()) return;
        name = all.contains(Prefs.wallpaper()) ? Prefs.wallpaper() : all.get(0);
        try {
            poster = poster(name);
            frames = frames(name);
        } catch (IOException e) {
            AppLog.w("background video " + name + ": " + e.getMessage());
        }
        setFocusable(false);
        getHolder().addCallback(this);
    }

    private Bitmap poster(String n) throws IOException {
        try (InputStream in = getContext().getAssets().open(n + ".jpg")) {
            return BitmapFactory.decodeStream(in);
        }
    }

    private byte[] frames(String n) throws IOException {
        try (DataInputStream in = new DataInputStream(getContext().getAssets().open(n + ".bin"))) {
            byte[] all = new byte[in.readInt() * W * H];
            in.readFully(all);
            return all;
        }
    }

    /** The next video, kept for the next start. Its files are read off the UI thread; of quick presses, only the last shows. */
    void next() {
        List<String> all = names(getContext());
        if (all.size() < 2) return;
        String n = all.get((all.indexOf(loading != null ? loading : name) + 1) % all.size());
        loading = n;
        Prefs.setWallpaper(n);
        new Thread(() -> {
            try {
                Bitmap picture = poster(n);
                byte[] gray = frames(n);
                main.post(() -> show(n, picture, gray));
            } catch (IOException e) {
                AppLog.w("background video " + n + ": " + e.getMessage());
                main.post(() -> { if (n.equals(loading)) loading = null; });
            }
        }, "wallpaper").start();
    }

    private void show(String n, Bitmap picture, byte[] gray) {
        if (!n.equals(loading)) return;
        loading = null;
        if (n.equals(name) || picture == null) return;
        name = n;
        poster = picture;
        frames = gray;
        shown = -1;
        failures = 0;
        stop();
        changed.run();
        update();
    }

    void play(boolean on) {
        if (on == wanted) return;
        wanted = on;
        failures = 0;
        update();
    }

    private void update() {
        main.removeCallbacks(again);
        if (!wanted || !surface) {
            stop();
            return;
        }
        if (player != null || releasing || failures > 3) return;
        MediaPlayer p = new MediaPlayer();
        player = p;
        try (AssetFileDescriptor file = getContext().getAssets().openFd(name + ".mp4")) {
            p.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            p.setDisplay(getHolder());
            p.setLooping(true);
            p.setOnPreparedListener(mp -> {
                if (mp == player) mp.start();
            });
            p.setOnInfoListener((mp, what, extra) -> {
                if (mp == player && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && !rolling) {
                    rolling = true;
                    failures = 0;
                    changed.run();
                }
                return false;
            });
            p.setOnErrorListener((mp, what, extra) -> {
                if (mp == player) fail("error " + what + " " + extra);
                return true;
            });
            p.prepareAsync();
        } catch (IOException | RuntimeException e) {
            fail(e.toString());
        }
    }

    private void fail(String why) {
        AppLog.w("background video: " + why);
        failures++;
        stop();
        main.postDelayed(again, 1500);
    }

    /** release() can take a while: off the UI thread, and no other player starts until it's done. */
    private void stop() {
        MediaPlayer old = player;
        player = null;
        if (old != null) {
            releasing = true;
            new Thread(() -> {
                old.release();
                main.post(() -> {
                    releasing = false;
                    if (failures == 0) update();
                });
            }, "video-release").start();
        }
        if (rolling) {
            rolling = false;
            changed.run();
        }
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        surface = true;
        update();
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        surface = false;
        update();
    }

    /** Brings the glass's copy to this moment of the video; true when it changed. */
    boolean move() {
        int count = frames.length / (W * H), now = 0;
        MediaPlayer p = player;
        if (rolling && p != null) {
            try {
                now = p.getCurrentPosition() * FPS / 1000 % count;
            } catch (IllegalStateException e) {
                now = 0;
            }
        }
        if (now == shown) return false;
        shown = now;
        int start = now * W * H, top = DOWN * W;
        for (int i = 0; i < px.length; i++) {
            int v = frames[start + (i < top ? i % W : i - top)] & 255;
            px[i] = 0xFF000000 | (v - v * v / 480) * 0x010101;
        }
        glass.setPixels(px, 0, W, 0, 0, W, H);
        return true;
    }

    /** A new one each time: a shader keeps the pixels as they were. */
    BitmapShader shader() {
        return new BitmapShader(glass, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    /** What goes over the video: its first picture until it plays, the dark edge at the top and the drawer's veil. */
    void over(Canvas c, RectF screen, float veil) {
        float top = down(Math.round(screen.height()));
        if (!rolling) {
            place.set(screen);
            place.offset(0, top);
            c.drawBitmap(poster, (Rect) null, place, paint);
        }
        if (edge == null || edgeTop != top) {
            edgeTop = top;
            edge = new LinearGradient(0, top, 0, top * 1.7f, 0xFF000000, 0, Shader.TileMode.CLAMP);
        }
        shade.setShader(edge);
        c.drawRect(screen.left, screen.top, screen.right, top * 1.7f, shade);
        shade.setShader(null);
        int alpha = Math.round(Ui.clamp(veil) * 255);
        if (alpha == 0) return;
        shade.setColor(alpha << 24);
        c.drawRect(screen, shade);
        shade.setColor(0xFF000000);
    }
}
