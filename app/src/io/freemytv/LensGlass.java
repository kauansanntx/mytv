package io.freemytv;

import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

final class LensGlass {
    private static final int ARC = 10;
    private static final int EDGE = 56;
    static final float[] RIM;
    private static final short[] RIM_INDEX;
    private static final int RINGS = 6;
    private static final int SIDE = 3;
    private static final int VERTS = 265;
    private final Paint body;
    private final Matrix matrix;
    private final Paint rim;
    private final int[] rimColors;
    private final float[] rimXy;
    private final Paint sheen;
    private final LinearGradient topLight;
    private static final int POINTS = 44;
    private static final float[] NX = new float[POINTS];
    private static final float[] NY = new float[POINTS];
    private static final short[] INDEX = new short[1452];
    static final float[] RIM_ALPHA = {0.0f, 1.0f, 0.9f, 0.2f, 0.0f};
    private static final float[] COS = new float[49];
    private final float[] xy = new float[530];
    private final float[] uv = new float[530];

    static {
        float[] fArr = {-0.7f, 0.5f, 1.6f, 2.6f, 7.5f};
        RIM = fArr;
        RIM_INDEX = new short[(fArr.length - 1) * EDGE * RINGS];
        int i = 0;
        while (true) {
            float[] fArr2 = COS;
            if (i >= fArr2.length) {
                break;
            }
            fArr2[i] = (float) Math.cos((((double) i) * 3.141592653589793d) / ((double) (fArr2.length - 1)));
            i++;
        }
        int i2 = 0;
        for (int i3 = 0; i3 < RIM.length - 1; i3++) {
            int i4 = 0;
            while (i4 < EDGE) {
                int i5 = i3 * EDGE;
                int i6 = i5 + i4;
                i4++;
                int i7 = i5 + (i4 % EDGE);
                short[] sArr = RIM_INDEX;
                int i8 = i2 + 1;
                sArr[i2] = (short) i6;
                int i9 = i8 + 1;
                short s = (short) i7;
                sArr[i8] = s;
                int i10 = i9 + 1;
                short s2 = (short) (i6 + EDGE);
                sArr[i9] = s2;
                int i11 = i10 + 1;
                sArr[i10] = s;
                int i12 = i11 + 1;
                sArr[i11] = (short) (i7 + EDGE);
                i2 = i12 + 1;
                sArr[i12] = s2;
            }
        }
        for (int i13 = 0; i13 < 4; i13++) {
            for (int i14 = 0; i14 <= ARC; i14++) {
                double d = ((((double) i13) * 0.5d) + 1.0d + ((((double) i14) * 0.5d) / 10.0d)) * 3.141592653589793d;
                int i15 = (i13 * 11) + i14;
                NX[i15] = (float) Math.cos(d);
                NY[i15] = (float) Math.sin(d);
            }
        }
        int i16 = 0;
        for (int i17 = 0; i17 < RINGS; i17++) {
            int i18 = 0;
            while (i18 < POINTS) {
                int i19 = i17 * POINTS;
                int i20 = i19 + i18;
                i18++;
                int i21 = i19 + (i18 % POINTS);
                if (i17 == 5) {
                    short[] sArr2 = INDEX;
                    int i22 = i16 + 1;
                    sArr2[i16] = (short) i20;
                    int i23 = i22 + 1;
                    sArr2[i22] = (short) i21;
                    sArr2[i23] = 264;
                    i16 = i23 + 1;
                } else {
                    short[] sArr3 = INDEX;
                    int i24 = i16 + 1;
                    sArr3[i16] = (short) i20;
                    int i25 = i24 + 1;
                    short s3 = (short) i21;
                    sArr3[i24] = s3;
                    int i26 = i25 + 1;
                    short s4 = (short) (i20 + POINTS);
                    sArr3[i25] = s4;
                    int i27 = i26 + 1;
                    sArr3[i26] = s3;
                    int i28 = i27 + 1;
                    sArr3[i27] = (short) (i21 + POINTS);
                    i16 = i28 + 1;
                    sArr3[i28] = s4;
                }
            }
        }
    }

    static float cosine(int i, int i2) {
        float[] fArr = COS;
        return fArr[i * ((fArr.length - 1) / i2)];
    }

    static float lightAt(float f, float f2) {
        float f3;
        float f4;
        float f5;
        float fMax = Math.max(0.0f, Math.min(1.0f, (((f - 0.1f) * 0.8f) + f2) / 1.64f));
        float f6 = 0.25f;
        if (fMax < 0.25f) {
            f4 = fMax * 2.4f;
            f5 = 0.95f;
        } else {
            if (fMax >= 0.5f) {
                if (fMax < 0.75f) {
                    f3 = (fMax - 0.5f) * 0.52f;
                    f6 = 0.12f;
                } else {
                    f3 = (fMax - 0.75f) * 1.8f;
                }
                return f3 + f6;
            }
            f4 = (fMax - 0.25f) * 0.92f;
            f5 = 0.35f;
        }
        return f5 - f4;
    }

    static int rimColor(int i, float f) {
        int i2;
        int iRound = Math.round(Math.max(0.0f, Math.min(1.0f, f)) * 255.0f) << 24;
        if (i < 2) {
            i2 = 15923455;
        } else {
            i2 = i == 2 ? 16777215 : 16774136;
        }
        return i2 | iRound;
    }

    LensGlass() {
        Paint paint = new Paint(RINGS);
        this.body = paint;
        float[] fArr = RIM;
        this.rimXy = new float[fArr.length * EDGE * 2];
        this.rimColors = new int[fArr.length * EDGE * 2];
        Paint paint2 = new Paint();
        this.rim = paint2;
        Paint paint3 = new Paint(1);
        this.sheen = paint3;
        this.matrix = new Matrix();
        LinearGradient linearGradient = new LinearGradient(0.0f, 0.0f, 0.0f, 0.55f, 822083583, 16777215, Shader.TileMode.CLAMP);
        this.topLight = linearGradient;
        paint2.setColor(-1);
        paint3.setShader(linearGradient);
        paint.setColorFilter(new ColorMatrixColorFilter(new float[]{1.3644091f, -0.203832f, -0.020577f, 0.0f, 7.0f, -0.060590997f, 1.221168f, -0.020577f, 0.0f, 7.0f, -0.060590997f, -0.203832f, 1.404423f, 0.0f, 9.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f}));
    }

    void body(Canvas canvas, RectF rectF, float f, BitmapShader bitmapShader, float f2, float f3, float f4) {
        float fMin = Math.min(f, Math.min(rectF.width(), rectF.height()) / 2.0f);
        float f5 = fMin - 0.75f;
        float f6 = 1.0f;
        float fMax = Math.max(1.0f, Math.min(f2, f5));
        int i = 0;
        int i2 = 0;
        while (i < RINGS) {
            float f7 = i / 5.0f;
            float f8 = f5 - (fMax * f7);
            float f9 = f6 - f7;
            float f10 = f9 * f9 * f3;
            for (int i3 = 0; i3 < POINTS; i3++) {
                int i4 = i3 / 11;
                float f11 = (i4 == 0 || i4 == SIDE) ? rectF.left + fMin : rectF.right - fMin;
                float[] fArr = NX;
                float f12 = f11 + (fArr[i3] * f8);
                float f13 = i4 < 2 ? rectF.top + fMin : rectF.bottom - fMin;
                float[] fArr2 = NY;
                float f14 = f13 + (fArr2[i3] * f8);
                float[] fArr3 = this.xy;
                fArr3[i2] = f12;
                float[] fArr4 = this.uv;
                int i5 = i2 + 1;
                fArr4[i2] = f12 - (fArr[i3] * f10);
                fArr3[i5] = f14;
                i2 = i5 + 1;
                fArr4[i5] = f14 - (fArr2[i3] * f10);
            }
            i++;
            f6 = 1.0f;
        }
        float[] fArr5 = this.xy;
        float[] fArr6 = this.uv;
        float fCenterX = rectF.centerX();
        fArr6[i2] = fCenterX;
        fArr5[i2] = fCenterX;
        int i6 = i2 + 1;
        float[] fArr7 = this.xy;
        float[] fArr8 = this.uv;
        float fCenterY = rectF.centerY();
        fArr8[i6] = fCenterY;
        fArr7[i6] = fCenterY;
        this.body.setShader(bitmapShader);
        this.body.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, f4)) * 255.0f));
        Canvas.VertexMode vertexMode = Canvas.VertexMode.TRIANGLES;
        float[] fArr9 = this.xy;
        float[] fArr10 = this.uv;
        short[] sArr = INDEX;
        canvas.drawVertices(vertexMode, 530, fArr9, 0, fArr10, 0, null, 0, sArr, 0, sArr.length, this.body);
        this.body.setShader(null);
    }

    void light(Canvas canvas, RectF rectF, float f, float f2, float f3, float f4) {
        if (f3 <= 0.001f || f4 <= 0.004f) {
            return;
        }
        float fMin = Math.min(f, Math.min(rectF.width(), rectF.height()) / 2.0f);
        this.matrix.setScale(rectF.width(), rectF.height());
        this.matrix.postTranslate(rectF.left, rectF.top);
        this.topLight.setLocalMatrix(this.matrix);
        float fMin2 = Math.min(1.0f, f3) * 255.0f * Math.min(1.0f, f4);
        this.sheen.setAlpha(Math.round(fMin2));
        canvas.drawRoundRect(rectF, fMin, fMin, this.sheen);
        rim(canvas, rectF, fMin, f2, fMin2 / 255.0f);
    }

    private void rim(Canvas canvas, RectF rectF, float f, float f2, float f3) {
        float f4;
        float f5;
        int i = 0;
        int i2 = 0;
        while (true) {
            float[] fArr = RIM;
            int i3 = 2;
            if (i < fArr.length) {
                float fMax = Math.max(0.0f, f - (fArr[i] * f2));
                float f6 = RIM_ALPHA[i] * f3;
                int i4 = 0;
                while (i4 < 4) {
                    float f7 = (i4 == 0 || i4 == SIDE) ? rectF.left + f : rectF.right - f;
                    float f8 = i4 < i3 ? rectF.top + f : rectF.bottom - f;
                    if (i4 == 0) {
                        f4 = rectF.right - f;
                    } else {
                        f4 = i4 == i3 ? rectF.left + f : f7;
                    }
                    int i5 = 1;
                    if (i4 == 1) {
                        f5 = rectF.bottom - f;
                    } else {
                        f5 = i4 == SIDE ? rectF.top + f : f8;
                    }
                    int i6 = 0;
                    while (i6 <= 13) {
                        int iMin = (i4 * 11) + Math.min(i6, ARC);
                        float f9 = i6 <= ARC ? 0.0f : (i6 - 10) / 4.0f;
                        float f10 = f7 + ((f4 - f7) * f9) + (NX[iMin] * fMax);
                        float f11 = f8 + ((f5 - f8) * f9) + (NY[iMin] * fMax);
                        float[] fArr2 = this.rimXy;
                        int i7 = i2 * 2;
                        fArr2[i7] = f10;
                        fArr2[i7 + i5] = f11;
                        this.rimColors[i2] = rimColor(i, lightAt((f10 - rectF.left) / rectF.width(), (f11 - rectF.top) / rectF.height()) * f6);
                        i6++;
                        i2++;
                        i5 = 1;
                    }
                    i4++;
                    i3 = 2;
                }
                i++;
            } else {
                Canvas.VertexMode vertexMode = Canvas.VertexMode.TRIANGLES;
                int i8 = i2 * 2;
                float[] fArr3 = this.rimXy;
                int[] iArr = this.rimColors;
                short[] sArr = RIM_INDEX;
                canvas.drawVertices(vertexMode, i8, fArr3, 0, null, 0, iArr, 0, sArr, 0, sArr.length, this.rim);
                return;
            }
        }
    }
}
