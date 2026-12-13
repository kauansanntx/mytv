package io.freemytv;

import android.content.Context;
import android.media.audiofx.Visualizer;
import android.os.Handler;
import android.os.HandlerThread;

final class SoundWave {
    static final int BANDS = 30;
    static final String PERMISSION = "android.permission.RECORD_AUDIO";
    private static final int SILENT_STEPS = 60;
    private static final int STEP_MS = 33;
    final float[] levels = new float[BANDS];
    private volatile boolean live;
    private HandlerThread thread;

    SoundWave() {
    }

    static boolean allowed(Context context) {
        return context.checkSelfPermission(PERMISSION) == 0;
    }

    boolean live() {
        return this.live;
    }

    void start(Context context) {
        if (this.thread == null && allowed(context)) {
            HandlerThread handlerThread = new HandlerThread("sound-wave");
            this.thread = handlerThread;
            handlerThread.start();
            Handler handler = new Handler(this.thread.getLooper());
            handler.post(new Reader(handler, this.thread));
        }
    }

    void stop() {
        HandlerThread handlerThread = this.thread;
        if (handlerThread == null) {
            return;
        }
        this.thread = null;
        this.live = false;
        handlerThread.interrupt();
    }

    private final class Reader implements Runnable {
        private byte[] fft;
        private final Handler handler;
        private final HandlerThread own;
        private int silent;
        private Visualizer visualizer;
        private final float[] edges = new float[31];
        private float top = 20.0f;

        Reader(Handler handler, HandlerThread handlerThread) {
            this.handler = handler;
            this.own = handlerThread;
        }

        @Override
        public void run() {
            try {
                if (SoundWave.this.thread != this.own) {
                    end();
                    return;
                }
                if (this.visualizer == null) {
                    open();
                }
                read();
                this.handler.postDelayed(this, 33L);
            } catch (RuntimeException | UnsatisfiedLinkError e) {
                AppLog.w("sound wave: " + e.getMessage());
                if (SoundWave.this.thread == this.own) {
                    SoundWave.this.live = false;
                }
                end();
            }
        }

        private void open() {
            Visualizer visualizer = new Visualizer(0);
            this.visualizer = visualizer;
            visualizer.setEnabled(false);
            this.visualizer.setCaptureSize(Math.min(1024, Visualizer.getCaptureSizeRange()[1]));
            this.fft = new byte[this.visualizer.getCaptureSize()];
            float samplingRate = (this.visualizer.getSamplingRate() / 1000.0f) / this.fft.length;
            for (int i = 0; i <= SoundWave.BANDS; i++) {
                this.edges[i] = ((float) (Math.pow(240.0d, ((double) i) / 30.0d) * 50.0d)) / samplingRate;
            }
            this.visualizer.setEnabled(true);
        }

        private void read() {
            float size;
            if (this.visualizer.getFft(this.fft) != 0) {
                return;
            }
            int length = (this.fft.length / 2) - 1;
            int i = 0;
            float fMax = 0.0f;
            while (i < SoundWave.BANDS) {
                float[] fArr = this.edges;
                float f = fArr[i];
                int i2 = (int) f;
                int i3 = i + 1;
                int i4 = (int) fArr[i3];
                if (i4 <= i2) {
                    float f2 = f - i2;
                    size = (size(Math.min(length, Math.max(1, i2))) * (1.0f - f2)) + (size(Math.min(length, i2 + 1)) * f2);
                } else {
                    float fMax2 = 0.0f;
                    for (int iMax = Math.max(1, i2); iMax <= Math.min(length, i4); iMax++) {
                        fMax2 = Math.max(fMax2, size(iMax));
                    }
                    size = fMax2;
                }
                float f3 = size * (((i * 1.5f) / 30.0f) + 0.7f);
                fMax = Math.max(fMax, f3);
                float fSqrt = (float) Math.sqrt(f3 / this.top);
                float f4 = SoundWave.this.levels[i];
                SoundWave.this.levels[i] = Math.min(1.0f, f4 + ((fSqrt - f4) * (fSqrt > f4 ? 0.75f : 0.28f)));
                i = i3;
            }
            this.top = Math.max(12.0f, Math.max(fMax, this.top * 0.992f));
            this.silent = fMax > 0.0f ? 0 : this.silent + 1;
            if (SoundWave.this.thread == this.own) {
                SoundWave.this.live = this.silent < SoundWave.SILENT_STEPS;
            }
        }

        private float size(int i) {
            byte[] bArr = this.fft;
            int i2 = i * 2;
            float f = bArr[i2];
            float f2 = bArr[i2 + 1];
            return (float) Math.sqrt((f * f) + (f2 * f2));
        }

        private void end() {
            Visualizer visualizer = this.visualizer;
            if (visualizer != null) {
                visualizer.release();
            }
            this.visualizer = null;
            this.own.quit();
        }
    }
}
