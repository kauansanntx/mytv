package io.freemytv;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;

import java.io.IOException;

/**
 * What the screensaver shows: a silent video that loops (assets/descanso.mp4) under the home screen's clock, smaller,
 * at the top, and what's playing at the bottom. Without the video's file, or when it can't play: DreamView, the photos.
 */
final class SaverView extends FrameLayout implements SurfaceHolder.Callback {
    private static final String VIDEO = "descanso.mp4";
    private static final int MAX_FAILURES = 3;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable again = this::update;
    private final Runnable tick = this::tick;
    private Over over;          // null: the photos are showing
    private DreamView photos;
    private NowPlaying.Watch playing;
    private MediaPlayer player;
    private boolean running, surface, rolling;
    private int failures;

    SaverView(Context c) {
        super(c);
        try (AssetFileDescriptor file = c.getAssets().openFd(VIDEO)) {
            SurfaceView video = new SurfaceView(c);
            video.getHolder().addCallback(this);
            addView(video);
            over = new Over(c);
            addView(over);
            playing = new NowPlaying.Watch(c, () -> { if (over != null) over.fitPlaying(); });
        } catch (IOException e) {
            showPhotos();
        }
    }

    private void showPhotos() {
        if (playing != null) playing.stop();
        main.removeCallbacksAndMessages(null);
        over = null;
        removeAllViews();
        photos = new DreamView(getContext());
        addView(photos);
        if (running) photos.start();
    }

    void start() {
        if (running) return;
        running = true;
        if (photos != null) {
            photos.start();
            return;
        }
        failures = 0;
        tick();
        update();
    }

    void stop() {
        if (!running) return;
        running = false;
        main.removeCallbacksAndMessages(null);
        if (photos != null) {
            photos.stop();
            return;
        }
        playing.stop();
        release();
    }

    /** OK with Watch from the screensaver on: only a photo has a title to open. */
    boolean watch() {
        return photos != null && photos.watch();
    }

    /** On every minute: the clock, and the listener when it was allowed after the screensaver started. */
    private void tick() {
        if (!running || over == null) return;
        playing.start();
        over.readClock();
        main.postDelayed(tick, 60_000 - System.currentTimeMillis() % 60_000 + 20);
    }

    private void update() {
        main.removeCallbacks(again);
        if (!running || !surface || player != null || over == null) return;
        MediaPlayer p = new MediaPlayer();
        player = p;
        try (AssetFileDescriptor file = getContext().getAssets().openFd(VIDEO)) {
            p.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            p.setDisplay(((SurfaceView) getChildAt(0)).getHolder());
            p.setLooping(true);
            p.setVolume(0, 0);
            p.setOnPreparedListener(mp -> {
                if (mp == player) mp.start();
            });
            p.setOnInfoListener((mp, what, extra) -> {
                if (mp == player && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    rolling = true;
                    failures = 0;
                    if (over != null) over.invalidate();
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
        AppLog.w("screensaver video: " + why);
        release();
        if (++failures < MAX_FAILURES) main.postDelayed(again, 1500);
        else main.post(() -> { if (running && over != null) showPhotos(); });
    }

    /** release() can take a while: off the UI thread. */
    private void release() {
        MediaPlayer old = player;
        player = null;
        rolling = false;
        if (over != null) over.invalidate();
        if (old != null) new Thread(old::release, "saver-release").start();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        surface = true;
        update();
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        surface = false;
        if (over != null) release();
    }

    /** The clock and what's playing, over the video. */
    private final class Over extends View {
        private static final float DAY_CAP = 54, DAY_BASE = 116, DATE_BASE = 156, TIME_BASE = 200, SHADE = 330, PLAYING_UP = 72;
        private static final long BARS_MS = 50;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), shade = new Paint(Paint.DITHER_FLAG), bars = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bar = new RectF();
        private Paint datePaint, timePaint, playingPaint;
        private Path dayPath;
        private String day = "", date = "", time = "", line;
        private float k, lineWidth, cap;

        Over(Context c) {
            super(c);
            fill.setColor(0xFFFFFFFF);
            bars.setColor(0xE6FFFFFF);
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            k = w / 1920f;
            datePaint = Ui.text(Ui.semibold, 22 * k, 0xFFFFFFFF);
            datePaint.setTextAlign(Paint.Align.CENTER);
            datePaint.setLetterSpacing(0.1f);
            timePaint = Ui.numbers(Ui.semibold, 34 * k, 0xFFFFFFFF);
            timePaint.setTextAlign(Paint.Align.CENTER);
            timePaint.setLetterSpacing(0.04f);
            playingPaint = Ui.text(Ui.medium, 25 * k, 0xE6FFFFFF);
            for (Paint p : new Paint[] {fill, datePaint, timePaint, playingPaint, bars}) p.setShadowLayer(12 * k, 0, 2 * k, 0x99000000);
            shade.setShader(new LinearGradient(0, 0, 0, SHADE * k, 0x99000000, 0, Shader.TileMode.CLAMP));
            cap = Ui.cap(playingPaint);
            dayPath = null;
            readClock();
            fitPlaying();
        }

        void readClock() {
            long now = System.currentTimeMillis();
            String today = ClockLines.day(now);
            if (!today.equals(day)) dayPath = null;
            day = today;
            date = ClockLines.date(now);
            time = ClockLines.time(now);
            if (dayPath == null && timePaint != null) dayPath = ClockLines.dayPath(day, DAY_CAP * k, timePaint);
            invalidate();
        }

        void fitPlaying() {
            if (playingPaint == null) return;
            String now = playing.text;
            line = now == null ? null : TextUtils.ellipsize(now, new TextPaint(playingPaint), getWidth() * 0.7f, TextUtils.TruncateAt.END).toString();
            lineWidth = line == null ? 0 : playingPaint.measureText(line);
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            if (dayPath == null) return;
            int w = getWidth(), h = getHeight();
            if (rolling) c.drawRect(0, 0, w, SHADE * k, shade);
            else c.drawColor(0xFF000000);   // until its first picture
            float x = w / 2f;
            c.save();
            c.translate(x, DAY_BASE * k);
            c.drawPath(dayPath, fill);
            c.restore();
            c.drawText(date, x, DATE_BASE * k, datePaint);
            c.drawText(time, x, TIME_BASE * k, timePaint);
            if (line == null) return;
            float lead = NowPlaying.barsWidth(cap) + cap * 0.6f, left = x - (lead + lineWidth) / 2, base = h - PLAYING_UP * k;
            NowPlaying.drawBars(c, left, base, cap, bars, true, bar);
            c.drawText(line, left + lead, base, playingPaint);
            if (running) postInvalidateDelayed(BARS_MS);
        }
    }
}
