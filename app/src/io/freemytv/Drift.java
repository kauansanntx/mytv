package io.freemytv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

final class Drift {
    private static final float GONE = 4.2f;
    private static final float HOLD = 2.4f;
    private final Paint code;
    private final Paint line;
    private int moves;
    private double time;
    private static final float[] LEVEL = {-12.0f, 12.0f, -8.0f, 16.0f, -14.0f, 8.0f, -16.0f, 13.0f};
    private static final String[] CODES = {"0x3F", "0xA7", "0x1C", "0xE2", "0x58", "0xB0", "0x9D", "0x46", "0xF1", "0x0B", "0x7E"};
    private Spring[] hop = new Spring[0];
    private float[] half = new float[0];
    private int focused = -1;
    private float age = GONE;
    private float pulse = 99.0f;

    Drift() {
        Paint paint = new Paint(1);
        this.line = paint;
        Paint paint2 = new Paint(1);
        this.code = paint2;
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint2.setTypeface(Typeface.MONOSPACE);
        paint2.setTextAlign(Paint.Align.CENTER);
    }

    void aim(int i, int i2) {
        if (this.hop.length != i) {
            this.hop = new Spring[i];
            this.half = new float[i];
            for (int i3 = 0; i3 < i; i3++) {
                this.hop[i3] = new Spring(0.5f, 0.42f, 0.0f);
            }
            this.focused = -1;
        }
        if (i2 == this.focused) {
            return;
        }
        this.focused = i2;
        if (i2 < 0) {
            return;
        }
        this.hop[i2].velocity = -11.0f;
        this.moves++;
        link();
    }

    void link() {
        float f = this.age;
        this.age = f > 2.7f ? 0.0f : Math.min(f, 1.2f);
        this.pulse = 0.0f;
    }

    void advance(float f) {
        this.time += (double) f;
        this.age = Math.min(GONE, this.age + f);
        this.pulse += f;
    }

    boolean step(float f) {
        boolean zStep = false;
        for (Spring spring : this.hop) {
            zStep |= spring.step(f);
        }
        return zStep;
    }

    float x(int i, Spring[] springArr) {
        float fSin = ((float) Math.sin((this.time * ((((double) (i % 5)) * 0.07d) + 0.55d)) + (((double) i) * 2.1d))) * 5.0f;
        int iMax = Math.max(0, i - 2);
        while (iMax <= Math.min(springArr.length - 1, i + 2)) {
            if (iMax != i) {
                fSin += Ui.clamp(springArr[iMax].value) * (i > iMax ? 1 : -1) * (Math.abs(i - iMax) == 1 ? 16 : 6);
            }
            iMax++;
        }
        return fSin;
    }

    float y(int i) {
        float[] fArr = LEVEL;
        float fSin = fArr[i % fArr.length] + (((float) Math.sin((this.time * ((((double) (i % 4)) * 0.11d) + 0.95d)) + (((double) i) * 1.7d))) * 8.0f);
        Spring[] springArr = this.hop;
        return fSin + (i < springArr.length ? springArr[i].value * 42.0f : 0.0f);
    }

    float angle(int i) {
        return ((float) Math.sin((this.time * ((((double) (i % 3)) * 0.09d) + 0.7d)) + (((double) i) * 2.9d))) * 1.3f;
    }

    void reach(int i, float f) {
        float[] fArr = this.half;
        if (i < fArr.length) {
            fArr[i] = f;
        }
    }

    void draw(Canvas canvas, RectF[] rectFArr, Spring[] springArr, int i, int i2, float f) {
        int i3;
        if (this.age >= GONE || this.half.length < i2) {
            return;
        }
        int i4 = this.focused;
        int i5 = i4 < 0 ? i : i4;
        this.code.setTextSize(13.0f * f);
        int i6 = i;
        while (true) {
            int i7 = i6 + 1;
            if (i7 >= i2) {
                return;
            }
            int i8 = i6 >= i5 ? i6 - i5 : (i5 - i6) - 1;
            float f2 = i8;
            float fClamp = Ui.clamp((this.age * 6.0f) - (0.55f * f2));
            float fClamp2 = Ui.clamp(((this.age - HOLD) - (f2 * 0.09f)) / 0.5f);
            float f3 = fClamp * fClamp * (3.0f - (fClamp * 2.0f));
            if (f3 <= 0.0f || fClamp2 >= 1.0f) {
                i3 = i7;
            } else {
                float fCenterX = rectFArr[i6].centerX() + (x(i6, springArr) * f);
                float fCenterY = rectFArr[i6].centerY() + (y(i6) * f);
                float fCenterX2 = (rectFArr[i7].centerX() + (x(i7, springArr) * f)) - fCenterX;
                float fCenterY2 = (rectFArr[i7].centerY() + (y(i7) * f)) - fCenterY;
                float fSqrt = (float) Math.sqrt((fCenterX2 * fCenterX2) + (fCenterY2 * fCenterY2));
                float f4 = 12.0f * f;
                float fEdge = (edge(i6, springArr, rectFArr) + f4) / fSqrt;
                float fEdge2 = 1.0f - ((edge(i7, springArr, rectFArr) + f4) / fSqrt);
                float f5 = fEdge2 - fEdge;
                if (f5 < 0.04f) {
                    i3 = i7;
                } else {
                    boolean z = i6 >= i5;
                    float f6 = z ? (f5 * fClamp2) + fEdge : fEdge2 - (f5 * f3);
                    float f7 = z ? (f5 * f3) + fEdge : fEdge2 - (f5 * fClamp2);
                    float fNear = near(i8) * (1.0f - (0.5f * fClamp2));
                    float f8 = f * 5.0f;
                    i3 = i7;
                    stroke(canvas, fCenterX, fCenterY, fCenterX2, fCenterY2, f6, f7, f8, fNear * 0.1f);
                    stroke(canvas, fCenterX, fCenterY, fCenterX2, fCenterY2, f6, f7, f * 1.6f, fNear * 0.75f);
                    float f9 = f * 3.2f;
                    node(canvas, fCenterX + ((z ? f6 : f7) * fCenterX2), fCenterY + ((z ? f6 : f7) * fCenterY2), f9, fNear);
                    float f10 = fCenterX + ((z ? f7 : f6) * fCenterX2);
                    if (z) {
                        f6 = f7;
                    }
                    node(canvas, f10, fCenterY + (f6 * fCenterY2), f9, fNear);
                    float f11 = (this.pulse * 7.0f) - f2;
                    if (f11 > 0.0f && f11 < 1.0f) {
                        float f12 = f5 * f11;
                        float f13 = z ? fEdge + f12 : fEdge2 - f12;
                        stroke(canvas, fCenterX, fCenterY, fCenterX2, fCenterY2, Math.max(fEdge, f13 - 0.09f), Math.min(fEdge2, f13 + 0.09f), f * 4.0f, 1.0f);
                        node(canvas, fCenterX + (fCenterX2 * f13), fCenterY + (f13 * fCenterY2), f8, 1.0f);
                    }
                    if (f3 >= 1.0f && fClamp2 <= 0.0f) {
                        this.code.setColor((Math.round(fNear * 150.0f) << 24) | 16777215);
                        String[] strArr = CODES;
                        float f14 = fEdge + fEdge2;
                        canvas.drawText(strArr[((i6 * 3) + this.moves) % strArr.length], fCenterX + ((fCenterX2 * f14) / 2.0f), (fCenterY + ((fCenterY2 * f14) / 2.0f)) - (9.0f * f), this.code);
                    }
                }
            }
            i6 = i3;
        }
    }

    private static float near(int i) {
        return Math.max(0.45f, 1.0f - (i * 0.12f));
    }

    private float edge(int i, Spring[] springArr, RectF[] rectFArr) {
        float fWidth = this.half[i];
        if (fWidth <= 0.0f) {
            fWidth = rectFArr[i].width() * 0.36f;
        }
        return fWidth + ((Math.max(fWidth, rectFArr[i].width() * 0.65f) - fWidth) * Ui.clamp(springArr[i].value));
    }

    private void stroke(Canvas canvas, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8) {
        if (f6 <= f5) {
            return;
        }
        this.line.setStrokeWidth(f7);
        this.line.setColor((Math.round(Ui.clamp(f8) * 255.0f) << 24) | 16777215);
        canvas.drawLine((f3 * f5) + f, (f5 * f4) + f2, (f3 * f6) + f, (f4 * f6) + f2, this.line);
    }

    private void node(Canvas canvas, float f, float f2, float f3, float f4) {
        this.line.setColor((Math.round(Ui.clamp(f4) * 255.0f) << 24) | 16777215);
        canvas.drawRect(f - f3, f2 - f3, f + f3, f2 + f3, this.line);
    }
}
