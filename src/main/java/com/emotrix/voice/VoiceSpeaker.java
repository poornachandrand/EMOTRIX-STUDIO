package com.emotrix.voice;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

/** Non-blocking Windows Text-to-Speech and PCM audio playback helper. */
public final class VoiceSpeaker {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "emotrix-voice-speaker");
        t.setDaemon(true);
        return t;
    });
    private static final AtomicBoolean MUTED = new AtomicBoolean(false);
    private static volatile Process activeTts;

    private VoiceSpeaker() { }

    public static boolean isMuted() { return MUTED.get(); }

    public static void setMuted(boolean muted) {
        MUTED.set(muted);
        if (muted) stopSpeaking();
    }

    public static void stopSpeaking() {
        Process p = activeTts;
        if (p != null && p.isAlive()) p.destroyForcibly();
    }

    public static void speak(String text) {
        if (MUTED.get() || text == null || text.isBlank()) return;
        String clean = text.replaceAll("[#*_`~>]", " ").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return;

        stopSpeaking();
        EXEC.submit(() -> {
            if (MUTED.get()) return;
            try {
                String b64 = Base64.getEncoder().encodeToString(clean.getBytes(StandardCharsets.UTF_16LE));
                String ps = "Add-Type -AssemblyName System.Speech; "
                        + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                        + "$s.Rate = 0; $s.Volume = 100; "
                        + "$t = [System.Text.Encoding]::Unicode.GetString([System.Convert]::FromBase64String('" + b64 + "')); "
                        + "$s.Speak($t)";
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", ps)
                        .redirectErrorStream(true)
                        .start();
                activeTts = p;
                p.waitFor();
            } catch (Exception ignored) { }
        });
    }

    public static void playPcm(byte[] pcmData, float sampleRate, Runnable onFinished) {
        if (pcmData == null || pcmData.length == 0) return;
        stopSpeaking();
        EXEC.submit(() -> {
            AudioFormat fmt = new AudioFormat(sampleRate, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
            try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                line.open(fmt);
                line.start();
                line.write(pcmData, 0, pcmData.length);
                line.drain();
            } catch (Exception ignored) {
            } finally {
                if (onFinished != null) onFinished.run();
            }
        });
    }
}