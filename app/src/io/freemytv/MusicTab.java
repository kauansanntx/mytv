package io.freemytv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

final class MusicTab extends View {
    private static final float BAR = 5.0f;
    private static final float GAP = 22.0f;
    private static final int GREEN = -14756000;
    static final int HEIGHT = 130;
    private static final float MARK = 24.0f;
    private static final float PAD = 28.0f;
    static final String SPOTIFY = "com.spotify.tv.android";
    private static final float STEP = 9.0f;
    private static final int TALL = 92;
    private static final int TEXT_MAX = 330;
    static final int TOP = 302;
    static final int WIDTH = 900;
    private final Paint arc;
    private final TextPaint artist;
    private String artistText;
    private final RectF box;
    private final Paint fill;
    private float k;
    private final Spring open;
    private String rawArtist;
    private String rawSong;
    private boolean running;
    private final float[] shown;
    private final TextPaint song;
    private String songText;
    private final SoundWave sound;
    private double time;
    private final Spring wide;

    MusicTab(Context context) {
        super(context);
        this.sound = new SoundWave();
        this.shown = new float[30];
        this.open = new Spring(0.5f, 0.72f, 0.0f);
        this.wide = new Spring(0.45f, 0.85f, 0.0f);
        this.fill = new Paint(1);
        Paint paint = new Paint(1);
        this.arc = paint;
        this.song = new TextPaint();
        this.artist = new TextPaint();
        this.box = new RectF();
        this.rawSong = "";
        this.rawArtist = "";
        this.songText = "";
        this.artistText = "";
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void set(String str, String str2) {
        this.open.target = str == null ? 0.0f : 1.0f;
        if (str != null) {
            this.rawSong = str;
            if (str2 == null) {
                str2 = "";
            }
            this.rawArtist = str2;
            fit();
        }
        listen();
        invalidate();
    }

    void run(boolean z) {
        this.running = z;
        listen();
    }

    private void listen() {
        if (!this.running || this.open.target <= 0.0f) {
            this.sound.stop();
        } else {
            this.sound.start(getContext());
        }
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        this.k = i / 900.0f;
        this.song.set(Ui.text(Ui.medium, this.k * 25.0f, -1));
        this.artist.set(Ui.text(Ui.medium, this.k * 19.0f, -1493172225));
        fit();
    }

    private void fit() {
        float f = this.k;
        if (f == 0.0f) {
            return;
        }
        this.songText = TextUtils.ellipsize(this.rawSong, this.song, f * 330.0f, TextUtils.TruncateAt.END).toString();
        this.artistText = TextUtils.ellipsize(this.rawArtist, this.artist, this.k * 330.0f, TextUtils.TruncateAt.END).toString();
        this.wide.target = Math.max(this.song.measureText(this.songText), this.artist.measureText(this.artistText)) / this.k;
        if (this.open.value < 0.05f) {
            Spring spring = this.wide;
            spring.snap(spring.target);
        }
    }

    boolean showing() {
        return this.open.target > 0.0f || this.open.value > 0.005f;
    }

    boolean advance(float f) {
        float fSin;
        this.time += (double) f;
        boolean zLive = this.sound.live();
        for (int i = 0; i < this.shown.length; i++) {
            if (zLive) {
                fSin = this.sound.levels[i];
            } else {
                double d = i;
                fSin = (((float) Math.sin((this.time * 5.1d) + (0.55d * d))) * 0.22f) + 0.3f + (((float) Math.sin((this.time * 3.3d) - (d * 0.9d))) * 0.2f);
            }
            float[] fArr = this.shown;
            float f2 = fArr[i];
            fArr[i] = f2 + ((fSin - f2) * Math.min(1.0f, GAP * f));
        }
        return this.wide.step(f) | this.open.step(f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float f = this.open.value;
        float fClamp = Ui.clamp(f);
        if (f <= 0.005f) {
            return;
        }
        float f2 = this.wide.value + 98.0f + GAP + 8.0f + 266.0f + PAD;
        float width = getWidth() / 2.0f;
        float height = getHeight() / 2.0f;
        float f3 = this.k;
        float f4 = ((((f2 - 92.0f) * f) + 92.0f) / 2.0f) * f3;
        float f5 = f3 * 46.0f * ((fClamp * 0.4f) + 0.6f);
        this.box.set(width - f4, height - f5, f4 + width, height + f5);
        this.fill.setColor((Math.round(200.0f * fClamp) << 24) | 723982);
        canvas.drawRoundRect(this.box, f5, f5, this.fill);
        float fClamp2 = Ui.clamp((f - 0.55f) / 0.4f);
        float f6 = this.k;
        float f7 = (width - ((f2 / 2.0f) * f6)) + (PAD * f6);
        mark(canvas, f7 + (f6 * MARK), height, f6 * MARK, fClamp);
        if (fClamp2 <= 0.0f) {
            return;
        }
        canvas.save();
        canvas.clipRect(this.box);
        float f8 = f7 + (this.k * 70.0f);
        float f9 = 255.0f * fClamp2;
        this.song.setAlpha(Math.round(f9));
        this.artist.setAlpha(Math.round(166.0f * fClamp2));
        if (this.artistText.isEmpty()) {
            canvas.drawText(this.songText, f8, height + Ui.halfCap(this.song), this.song);
        } else {
            canvas.drawText(this.songText, f8, height - (this.k * BAR), this.song);
            canvas.drawText(this.artistText, f8, height + (this.k * MARK), this.artist);
        }
        float f10 = ((this.wide.value + GAP + 8.0f) * this.k) + f8;
        this.fill.setColor((Math.round(f9) << 24) | 2021216);
        int i = 0;
        while (true) {
            float[] fArr = this.shown;
            if (i < fArr.length) {
                float fClamp3 = (Ui.clamp(fArr[i]) * 29.0f) + 2.5f;
                float f11 = this.k;
                float f12 = fClamp3 * f11 * fClamp2;
                float f13 = f10 + (i * STEP * f11);
                canvas.drawRoundRect(f13, height - f12, f13 + (f11 * BAR), height + f12, f11 * 2.5f, f11 * 2.5f, this.fill);
                i++;
            } else {
                canvas.restore();
                return;
            }
        }
    }

    private void mark(Canvas canvas, float f, float f2, float f3, float f4) {
        int iRound = Math.round(255.0f * f4) << 24;
        this.fill.setColor(2021216 | iRound);
        canvas.drawCircle(f, f2, f3, this.fill);
        this.arc.setColor(iRound | 723982);
        for (int i = 0; i < 3; i++) {
            float f5 = i;
            float f6 = (0.62f - (0.1f * f5)) * f3;
            float f7 = (((0.31f * f5) - 0.3f) * f3) + f2;
            this.arc.setStrokeWidth((0.17f - (f5 * 0.025f)) * f3);
            canvas.drawArc(f - (1.35f * f6), f7 - (0.05f * f3), (1.2f * f6) + f, f7 + (f6 * 1.5f), 232.0f, 82.0f, false, this.arc);
        }
    }
}
