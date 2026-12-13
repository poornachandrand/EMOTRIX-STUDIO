package com.emotrix.voice;

import java.io.ByteArrayOutputStream;
import javax.sound.sampled.*;

/** Records from the default microphone into memory only. Nothing is written to disk. */
public final class VoiceRecorder {
    public static final float SAMPLE_RATE = 16000f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private volatile boolean recording;
    private volatile double level;
    private Thread worker;
    private ByteArrayOutputStream buffer;

    public static boolean microphoneAvailable() {
        return AudioSystem.isLineSupported(new DataLine.Info(TargetDataLine.class, FORMAT));
    }

    /** Live input level from 0.0 (silence) to 1.0 (loud), for a level meter while recording. */
    public double currentLevel() { return level; }

    public synchronized void start() {
        if (recording) throw new IllegalStateException("Already recording");
        final TargetDataLine line;
        try {
            line = (TargetDataLine) AudioSystem.getLine(new DataLine.Info(TargetDataLine.class, FORMAT));
            line.open(FORMAT);
        } catch (LineUnavailableException | IllegalArgumentException e) {
            throw new IllegalStateException("Microphone unavailable: " + e.getMessage(), e);
        }
        final ByteArrayOutputStream buf = new ByteArrayOutputStream();
        buffer = buf;
        recording = true;
        level = 0;
        line.start();
        worker = new Thread(() -> {
            byte[] chunk = new byte[2048];
            try {
                while (recording) {
                    int r = line.read(chunk, 0, chunk.length);
                    if (r > 0) {
                        buf.write(chunk, 0, r);
                        double target = Math.max(0, Math.min(1, (rmsDb(chunk, r) + 60) / 60));
                        level = 0.6 * level + 0.4 * target;
                    }
                }
            } catch (RuntimeException ex) {
                recording = false;
            } finally {
                line.stop(); line.close();
            }
        }, "emotrix-mic");
        worker.setDaemon(true);
        worker.start();
    }

    /** Stops and returns the audio bytes (16-bit LE mono, 16 kHz). Caller owns the data and should discard it. */
    public synchronized byte[] stop() throws InterruptedException {
        if (worker == null) throw new IllegalStateException("Not recording");
        recording = false;
        worker.join(2000);
        level = 0;
        return buffer.toByteArray();
    }

    /** Average loudness in dB relative to full scale (0 dB = max). Returns -120 for silence or empty input. */
    public static double rmsDb(byte[] pcm) { return rmsDb(pcm, pcm.length); }

    public static double rmsDb(byte[] pcm, int len) {
        int n = len / 2;
        if (n == 0) return -120;
        double sum = 0;
        for (int i = 0; i + 1 < len; i += 2) {
            short s = (short) ((pcm[i + 1] << 8) | (pcm[i] & 0xff));
            double v = s / 32768.0;
            sum += v * v;
        }
        double rms = Math.sqrt(sum / n);
        return rms < 1e-6 ? -120 : 20 * Math.log10(rms);
    }

    /** Gain (1.0 = none) that lifts a quiet recording towards about -22 dB. Never attenuates, capped at 40x. */
    public static double suggestedGain(byte[] pcm) {
        double db = rmsDb(pcm);
        if (db <= -90) return 1.0;
        double gain = Math.min(Math.pow(10, (-22.0 - db) / 20.0), 40.0);
        return gain < 1.2 ? 1.0 : gain;
    }

    /** Returns a copy with the gain applied (clipped to 16-bit), or the same array when gain is 1. */
    public static byte[] applyGain(byte[] pcm, double gain) {
        if (gain <= 1.0) return pcm;
        byte[] out = new byte[pcm.length];
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short s = (short) ((pcm[i + 1] << 8) | (pcm[i] & 0xff));
            int v = (int) Math.round(s * gain);
            if (v > 32767) v = 32767; else if (v < -32768) v = -32768;
            out[i] = (byte) (v & 0xff);
            out[i + 1] = (byte) ((v >> 8) & 0xff);
        }
        return out;
    }
}
