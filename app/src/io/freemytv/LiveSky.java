package io.freemytv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import java.lang.reflect.Array;

final class LiveSky {
    private static final int DAY_BASE = 16119287;
    static final int H = 54;
    private static final int LIGHTS = 5;
    private static final int NIGHT_BASE = 657938;
    static final long STEP_MS = 66;
    static final int W = 96;
    private static final float[][] PATH = {new float[]{0.78f, 0.22f, 0.16f, 0.14f, 0.071f, 0.093f, 0.34f, 0.4f}, new float[]{0.55f, 0.7f, 0.24f, 0.12f, 0.053f, 0.067f, 0.38f, 0.34f}, new float[]{0.92f, 0.62f, 0.12f, 0.2f, 0.083f, 0.047f, 0.28f, 0.42f}, new float[]{0.3f, 0.12f, 0.22f, 0.1f, 0.041f, 0.079f, 0.36f, 0.3f}, new float[]{0.16f, 0.88f, 0.16f, 0.12f, 0.061f, 0.037f, 0.34f, 0.32f}};
    private static final int[] NIGHT = {4927408, 1010828, 9054840, 1785756, 1208426};
    private static final int[] DAY = {13221109, 11854062, 15975650, 12571386, 12446685};
    private final Bitmap image = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final int[] px = new int[5184];
    private final float[][] col = (float[][]) Array.newInstance((Class<?>) Float.TYPE, LIGHTS, W);
    private final float[][] row = (float[][]) Array.newInstance((Class<?>) Float.TYPE, LIGHTS, H);
    private final Paint paint = new Paint(6);
    private float drawnNight = -1.0f;
    private double drawnAt = -1.0d;

    LiveSky() {
    }

    boolean move(long j, float f) {
        double d = ((j / STEP_MS) * STEP_MS) / 1000.0d;
        if (d == this.drawnAt && f == this.drawnNight) {
            return false;
        }
        render(d, f);
        this.drawnAt = d;
        this.drawnNight = f;
        return true;
    }

    BitmapShader shader() {
        return new BitmapShader(this.image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    void draw(Canvas canvas, RectF rectF, ColorFilter colorFilter) {
        this.paint.setColorFilter(colorFilter);
        canvas.drawBitmap(this.image, (Rect) null, rectF, this.paint);
        this.paint.setColorFilter(null);
    }

    private void render(double d, float f) {
        for (int i = 0; i < LIGHTS; i++) {
            float[] fArr = PATH[i];
            double d2 = i;
            float fSin = fArr[0] + (fArr[2] * ((float) Math.sin((((double) fArr[4]) * d) + (1.7d * d2))));
            float fCos = fArr[1] + (fArr[3] * ((float) Math.cos((((double) fArr[LIGHTS]) * d) + (2.3d * d2))));
            falloff(this.col[i], fSin, fArr[6], (((float) Math.sin((0.11d * d) + (d2 * 1.3d))) * 0.15f) + 0.85f);
            falloff(this.row[i], fCos, fArr[7], 1.0f);
        }
        for (int i2 = 0; i2 < H; i2++) {
            for (int i3 = 0; i3 < W; i3++) {
                float fMax = Math.max(0.0f, Math.min(1.0f, ((i3 / 96.0f) - 0.12f) / 0.45f));
                float f2 = (0.45f * fMax * fMax * (3.0f - (fMax * 2.0f))) + 0.55f;
                int iMixed = f > 0.001f ? mixed(i3, i2, NIGHT_BASE, NIGHT, f2) : 0;
                int iMixed2 = f < 0.999f ? mixed(i3, i2, DAY_BASE, DAY, f2) : 0;
                int[] iArr = this.px;
                int i4 = (i2 * W) + i3;
                if (f < 0.999f) {
                    iMixed = f <= 0.001f ? iMixed2 : blend(iMixed2, iMixed, f);
                }
                iArr[i4] = iMixed;
            }
        }
        this.image.setPixels(this.px, 0, W, 0, 0, W, H);
    }

    private static void falloff(float[] fArr, float f, float f2, float f3) {
        for (int i = 0; i < fArr.length; i++) {
            float length = (((i + 0.5f) / fArr.length) - f) / f2;
            fArr[i] = ((float) Math.exp((-2.2f) * length * length)) * f3;
        }
    }

    private int mixed(int i, int i2, int i3, int[] iArr, float f) {
        float f2 = (i3 >> 16) & 255;
        float f3 = (i3 >> 8) & 255;
        float f4 = i3 & 255;
        for (int i4 = 0; i4 < LIGHTS; i4++) {
            float f5 = 0.8f * f * this.col[i4][i] * this.row[i4][i2];
            int i5 = iArr[i4];
            f2 += (((i5 >> 16) & 255) - f2) * f5;
            f3 += (((i5 >> 8) & 255) - f3) * f5;
            f4 += ((i5 & 255) - f4) * f5;
        }
        return (Math.round(f2) << 16) | (-16777216) | (Math.round(f3) << 8) | Math.round(f4);
    }

    private static int blend(int i, int i2, float f) {
        float f2 = 1.0f - f;
        return Math.round(((i & 255) * f2) + ((i2 & 255) * f)) | (-16777216) | (Math.round((((i >> 16) & 255) * f2) + (((i2 >> 16) & 255) * f)) << 16) | (Math.round((((i >> 8) & 255) * f2) + (((i2 >> 8) & 255) * f)) << 8);
    }
}
