package com.visualizador.client;

/** Convierte el audio en tres niveles (graves, medios, agudos) entre 0 y 1. */
public final class Analyzer {
    private static final int N = 2048;
    private final float[] ring = new float[N];
    private final float[] re = new float[N], im = new float[N];
    private int pos, pending;
    private final float[] peak = {1e-3f, 1e-3f, 1e-3f};
    private final float[] level = new float[3];

    public static volatile float bass, mid, high;

    void push(float sample, int rate) {
        ring[pos] = sample;
        pos = (pos + 1) % N;
        if (++pending >= 512) {
            pending = 0;
            analyze(rate);
        }
    }

    void silence() {
        for (int i = 0; i < 3; i++) level[i] *= 0.85f;
        publish();
    }

    private void analyze(int rate) {
        for (int i = 0; i < N; i++) {
            float window = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (N - 1)));
            re[i] = ring[(pos + i) % N] * window;
            im[i] = 0;
        }
        fft(re, im);
        float[][] bands = {{20, 160}, {160, 2000}, {2000, 9000}};
        for (int b = 0; b < 3; b++) {
            int lo = Math.max(1, (int) (bands[b][0] * N / rate));
            int hi = Math.min(N / 2 - 1, (int) (bands[b][1] * N / rate));
            float sum = 0;
            for (int k = lo; k <= hi; k++) sum += re[k] * re[k] + im[k] * im[k];
            float v = (float) Math.sqrt(sum / (hi - lo + 1));
            // ganancia automática: funciona igual con el volumen alto o bajo
            peak[b] = Math.max(v, Math.max(peak[b] * 0.998f, 0.05f));
            float target = (float) Math.pow(v / peak[b], 1.6);
            level[b] += (target - level[b]) * (target > level[b] ? 0.6f : 0.15f);
        }
        publish();
    }

    private void publish() {
        bass = level[0];
        mid = level[1];
        high = level[2];
    }

    static void fft(float[] re, float[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j |= bit;
            if (i < j) {
                float t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double a = -2 * Math.PI / len;
            for (int i = 0; i < n; i += len) {
                for (int k = 0; k < len / 2; k++) {
                    float wr = (float) Math.cos(a * k), wi = (float) Math.sin(a * k);
                    int u = i + k, v = u + len / 2;
                    float xr = re[v] * wr - im[v] * wi, xi = re[v] * wi + im[v] * wr;
                    re[v] = re[u] - xr; im[v] = im[u] - xi;
                    re[u] += xr; im[u] += xi;
                }
            }
        }
    }
}
