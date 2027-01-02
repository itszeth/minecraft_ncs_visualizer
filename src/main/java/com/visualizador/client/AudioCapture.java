package com.visualizador.client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.TargetDataLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AudioCapture {
    private static final Logger LOG = LoggerFactory.getLogger("visualizador");

    static void start() {
        Thread thread = new Thread(AudioCapture::run, "visualizador-audio");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run() {
        Analyzer analyzer = new Analyzer();
        boolean windows = System.getProperty("os.name").toLowerCase().startsWith("windows");
        String lastError = "";
        while (true) {
            try {
                if (windows) WasapiLoopback.capture(analyzer);
                else captureInput(analyzer);
            } catch (InterruptedException e) {
                return;
            } catch (Throwable e) {
                if (!String.valueOf(e).equals(lastError)) {
                    lastError = String.valueOf(e);
                    LOG.warn("No se pudo capturar el audio", e);
                }
                analyzer.silence();
                try { Thread.sleep(2000); } catch (InterruptedException x) { return; }
            }
        }
    }

    // Linux/macOS: usa la entrada predeterminada (ponla en "monitor" o BlackHole).
    private static void captureInput(Analyzer analyzer) throws Exception {
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
        try (TargetDataLine line = AudioSystem.getTargetDataLine(format)) {
            line.open(format, 8192);
            line.start();
            byte[] buf = new byte[1024];
            while (true) {
                int n = line.read(buf, 0, buf.length);
                for (int i = 0; i + 1 < n; i += 2) {
                    analyzer.push((short) ((buf[i] & 0xff) | (buf[i + 1] << 8)) / 32768f, 44100);
                }
            }
        }
    }
}
