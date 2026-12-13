package io.freemytv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

final class LiquidDrop {
    private static final int COLS = 48;
    private static final int ROWS = 7;
    private float ah;
    private float ar;
    private float aw;
    private float ax;
    private float bh;
    private float blend;
    private float br;
    private float bw;
    private float bx;
    private final int[] color;
    private float cy;
    private final float[] ex;
    private final float[] ey;
    private float height;
    private final short[] index;
    private float leap;
    private int ni;
    private int nv;
    private final float[] nx;
    private final float[] ny;
    private final Paint paint;
    private float radius;
    private float width;
    private final float[] xy;
    private static final int EDGE = 98;
    private static final int MAX_V = (((LensGlass.RIM.length + 2) * EDGE) + 343) * 2;
    private static final int MAX_I = ((((LensGlass.RIM.length + 1) - 1) * EDGE) + 288) * 12;
    private static final float[] ROW = {-1.0f, -0.82f, -0.5f, 0.0f, 0.5f, 0.82f, 1.0f};
    private final Spring head = new Spring(0.3f, 0.68f, 0.0f);
    private final Spring tail = new Spring(0.5f, 0.8f, 0.0f);
    private final Spring show = new Spring(0.36f, 0.62f, 0.0f);

    LiquidDrop() {
        int i = MAX_V;
        this.xy = new float[i * 2];
        this.color = new int[i * 2];
        this.index = new short[MAX_I];
        this.ex = new float[EDGE];
        this.ey = new float[EDGE];
        this.nx = new float[EDGE];
        this.ny = new float[EDGE];
        Paint paint = new Paint();
        this.paint = paint;
        paint.setColor(-1);
    }

    void aim(RectF rectF, float f, float f2, float f3) {
        this.show.target = rectF == null ? 0.0f : 1.0f;
        if (rectF == null) {
            return;
        }
        float f4 = f2 * 2.0f;
        this.width = (rectF.width() * f) + f4;
        float fHeight = (rectF.height() * f) + f4;
        this.height = fHeight;
        this.radius = Math.min((f3 * f) + f2, fHeight / 2.0f);
        this.cy = rectF.centerY();
        float fCenterX = rectF.centerX();
        if (this.show.value < 0.05f) {
            this.head.snap(fCenterX);
            this.tail.snap(fCenterX);
        }
        if (fCenterX != this.head.target) {
            this.leap = Math.abs(fCenterX - this.head.value);
        }
        Spring spring = this.head;
        this.tail.target = fCenterX;
        spring.target = fCenterX;
    }

    void settle() {
        Spring spring = this.head;
        spring.snap(spring.target);
        Spring spring2 = this.tail;
        spring2.snap(spring2.target);
        Spring spring3 = this.show;
        spring3.snap(spring3.target);
    }

    float jump() {
        if (this.leap < 1.0f) {
            return 0.0f;
        }
        float fClamp = Ui.clamp(1.0f - (Math.abs(this.head.target - this.head.value) / this.leap));
        return 4.0f * fClamp * (1.0f - fClamp);
    }

    boolean step(float f) {
        return this.show.step(f) | glide(this.head, f) | glide(this.tail, f);
    }

    private static boolean glide(Spring spring, float f) {
        if (spring.value == spring.target && spring.velocity == 0.0f) {
            return false;
        }
        if (Math.abs(spring.value - spring.target) < 0.2f && Math.abs(spring.velocity) < 6.0f) {
            spring.snap(spring.target);
            return true;
        }
        return spring.step(f);
    }

    void draw(Canvas canvas, float f, float f2, float f3) {
        if (this.show.value < 0.02f || this.width <= 0.0f) {
            return;
        }
        float f4 = (this.show.value * 0.4f) + 0.6f;
        float fClamp = Ui.clamp(this.show.value * 1.6f);
        float fAbs = Math.abs(this.head.value - this.tail.value);
        float fClamp2 = Ui.clamp(fAbs / this.width);
        float f5 = fClamp2 * fClamp2 * (3.0f - (fClamp2 * 2.0f));
        float fMin = Math.min(1.0f, Math.abs(this.head.velocity) / (this.width * 9.0f));
        this.ax = this.head.value;
        this.aw = (this.width / 2.0f) * f4 * ((0.1f * fMin) + 1.0f);
        this.ah = (this.height / 2.0f) * f4 * (1.0f - (0.13f * fMin));
        this.bx = this.tail.value;
        float f6 = 1.0f - (0.5f * f5);
        this.bw = (this.width / 2.0f) * f4 * f6;
        this.bh = (this.height / 2.0f) * f4 * f6;
        this.ar = Math.min(this.radius * f4 * ((fMin * 0.8f) + 1.0f), Math.min(this.aw, this.ah));
        this.br = Math.min(this.radius * f4 * ((f5 * 1.2f) + 1.0f), Math.min(this.bw, this.bh));
        this.blend = Math.min(this.height * 0.62f, fAbs * 0.55f);
        this.ni = 0;
        this.nv = 0;
        float fOuter = outer(-1);
        float fOuter2 = outer(1);
        float fSplit = split();
        if (Float.isNaN(fSplit)) {
            body(fOuter, fOuter2, f, f2, f3, fClamp);
        } else {
            float f7 = this.bx;
            float f8 = this.ax;
            boolean z = f7 < f8;
            float f9 = z ? f7 : f8;
            float f10 = z ? f8 : f7;
            body(fOuter, cross(f9, fSplit), f, f2, f3, fClamp);
            body(cross(f10, fSplit), fOuter2, f, f2, f3, fClamp);
        }
        canvas.drawVertices(Canvas.VertexMode.TRIANGLES, this.nv * 2, this.xy, 0, null, 0, this.color, 0, this.index, 0, this.ni, this.paint);
    }

    private float distance(float f, float f2) {
        float fBox = box(f - this.ax, f2, this.aw, this.ah, this.ar);
        float fBox2 = box(f - this.bx, f2, this.bw, this.bh, this.br);
        float f3 = this.blend;
        if (f3 < 0.5f) {
            return Math.min(fBox, fBox2);
        }
        float fMax = Math.max(0.0f, f3 - Math.abs(fBox - fBox2)) / this.blend;
        return Math.min(fBox, fBox2) - (((fMax * fMax) * this.blend) * 0.25f);
    }

    private static float box(float f, float f2, float f3, float f4, float f5) {
        float fMax;
        float fAbs = (Math.abs(f) - f3) + f5;
        float fAbs2 = (Math.abs(f2) - f4) + f5;
        if (fAbs > 0.0f && fAbs2 > 0.0f) {
            fMax = (float) Math.sqrt((fAbs * fAbs) + (fAbs2 * fAbs2));
        } else {
            fMax = Math.max(fAbs, fAbs2);
        }
        return fMax - f5;
    }

    private float outer(int i) {
        float f = this.ax;
        float f2 = i;
        float f3 = (this.aw * f2) + f;
        float f4 = this.bx;
        float f5 = (this.bw * f2) + f4;
        boolean z = true;
        if (i >= 0 ? f3 <= f5 : f3 >= f5) {
            z = false;
        }
        if (!z) {
            f = f4;
        }
        return cross(f, (i < 0 ? Math.min(f3, f5) : Math.max(f3, f5)) + (f2 * (this.blend + 2.0f)));
    }

    private float cross(float f, float f2) {
        for (int i = 0; i < 12; i++) {
            float f3 = (f + f2) / 2.0f;
            if (distance(f3, 0.0f) < 0.0f) {
                f = f3;
            } else {
                f2 = f3;
            }
        }
        return f;
    }

    private float split() {
        float f = Float.NaN;
        float f2 = 0.0f;
        for (int i = 1; i < 24; i++) {
            float f3 = this.ax;
            float f4 = f3 + (((this.bx - f3) * i) / 24.0f);
            float fDistance = distance(f4, 0.0f);
            if (fDistance > f2) {
                f = f4;
                f2 = fDistance;
            }
        }
        return f;
    }

    private void body(float f, float f2, float f3, float f4, float f5, float f6) {
        float f7 = f2 - f;
        if (f7 < 2.0f) {
            return;
        }
        float f8 = 1.0f;
        float fMax = Math.max(this.ah, this.bh) + (this.blend * 0.25f) + 1.0f;
        float fMax2 = Math.max(1.0f, this.height * 0.24f);
        int i = 0;
        while (true) {
            float f9 = 0.0f;
            if (i > COLS) {
                break;
            }
            float fCosine = ((f + f2) / 2.0f) - ((f7 / 2.0f) * LensGlass.cosine(i, COLS));
            float f10 = fMax;
            float f11 = 0.0f;
            for (int i2 = 0; i2 < 11; i2++) {
                float f12 = (f11 + f10) / 2.0f;
                if (distance(fCosine, f12) < 0.0f) {
                    f11 = f12;
                } else {
                    f10 = f12;
                }
            }
            float fDistance = distance(fCosine + 0.5f, f11) - distance(fCosine - 0.5f, f11);
            float fDistance2 = distance(fCosine, f11 + 0.5f) - distance(fCosine, f11 - 0.5f);
            if (i == 0 || i == COLS) {
                fDistance = i == 0 ? -1.0f : 1.0f;
                fDistance2 = 0.0f;
            }
            float fSqrt = (float) Math.sqrt((fDistance * fDistance) + (fDistance2 * fDistance2));
            if (fSqrt < 1.0E-4f) {
                fSqrt = 1.0f;
                fDistance2 = 1.0f;
            } else {
                f9 = fDistance;
            }
            int i3 = 97 - i;
            float[] fArr = this.ex;
            fArr[i3] = fCosine;
            fArr[i] = fCosine;
            float[] fArr2 = this.ey;
            fArr2[i] = -f11;
            fArr2[i3] = f11;
            float[] fArr3 = this.nx;
            float f13 = f9 / fSqrt;
            fArr3[i3] = f13;
            fArr3[i] = f13;
            float[] fArr4 = this.ny;
            fArr4[i] = (-fDistance2) / fSqrt;
            fArr4[i3] = fDistance2 / fSqrt;
            i++;
        }
        int i4 = this.nv;
        int iRound = Math.round((255.0f * f5) * f6) << 24;
        int i5 = 0;
        while (i5 < 2) {
            float f14 = (i5 == 0 ? -4.0f : 24.0f) * f3;
            for (int i6 = 0; i6 < EDGE; i6++) {
                vertex(this.ex[i6] + (this.nx[i6] * f14), this.cy + (9.0f * f3) + this.ey[i6] + (this.ny[i6] * f14), i5 == 0 ? iRound : 0);
            }
            i5++;
        }
        strip(i4, 2);
        int i7 = this.nv;
        int i8 = 0;
        while (i8 <= COLS) {
            float f15 = this.ey[97 - i8];
            int i9 = 0;
            while (i9 < ROWS) {
                float f16 = ROW[i9] * f15;
                float fMax3 = Math.max(0.0f, (Math.min(0.0f, distance(this.ex[i8], f16)) / fMax2) + f8);
                float fMax4 = (0.13f * fMax3 * fMax3) + 0.07f + (Math.max(0.0f, (-f16) / fMax) * 0.07f);
                vertex(this.ex[i8], this.cy + f16, white(f6 * (fMax4 + ((0.97f - fMax4) * f4))));
                i9++;
                f8 = 1.0f;
            }
            i8++;
            f8 = 1.0f;
        }
        for (int i10 = 0; i10 < COLS; i10++) {
            for (int i11 = 0; i11 < 6; i11++) {
                int i12 = (i10 * ROWS) + i7 + i11;
                int i13 = ((i10 + 1) * ROWS) + i7 + i11;
                quad(i12, i13, i12 + 1, i13 + 1);
            }
        }
        int i14 = this.nv;
        for (int i15 = 0; i15 < LensGlass.RIM.length; i15++) {
            float f17 = LensGlass.RIM[i15] * f3;
            float f18 = LensGlass.RIM_ALPHA[i15] * f6;
            for (int i16 = 0; i16 < EDGE; i16++) {
                vertex(this.ex[i16] - (this.nx[i16] * f17), (this.cy + this.ey[i16]) - (this.ny[i16] * f17), LensGlass.rimColor(i15, LensGlass.lightAt((this.ex[i16] - f) / f7, (this.ey[i16] / (fMax * 2.0f)) + 0.5f) * f18));
            }
        }
        strip(i14, LensGlass.RIM.length);
    }

    private static int white(float f) {
        return (Math.round(Ui.clamp(f) * 255.0f) << 24) | 16777215;
    }

    private void vertex(float f, float f2, int i) {
        float[] fArr = this.xy;
        int i2 = this.nv;
        fArr[i2 * 2] = f;
        fArr[(i2 * 2) + 1] = f2;
        int[] iArr = this.color;
        this.nv = i2 + 1;
        iArr[i2] = i;
    }

    private void strip(int i, int i2) {
        for (int i3 = 0; i3 < i2 - 1; i3++) {
            int i4 = 0;
            while (i4 < EDGE) {
                int i5 = (i3 * EDGE) + i;
                int i6 = i5 + i4;
                i4++;
                int i7 = i5 + (i4 % EDGE);
                quad(i6, i7, i6 + EDGE, i7 + EDGE);
            }
        }
    }

    private void quad(int i, int i2, int i3, int i4) {
        short[] sArr = this.index;
        int i5 = this.ni;
        int i6 = i5 + 1;
        sArr[i5] = (short) i;
        int i7 = i6 + 1;
        short s = (short) i2;
        sArr[i6] = s;
        int i8 = i7 + 1;
        short s2 = (short) i3;
        sArr[i7] = s2;
        int i9 = i8 + 1;
        sArr[i8] = s;
        int i10 = i9 + 1;
        sArr[i9] = (short) i4;
        this.ni = i10 + 1;
        sArr[i10] = s2;
    }
}
