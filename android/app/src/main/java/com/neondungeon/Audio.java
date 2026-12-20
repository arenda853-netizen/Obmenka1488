package com.neondungeon;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Синтезатор чиптюн-музыки и SFX через AudioTrack (Android). */
public class Audio implements Runnable {
    public static final int SR = 22050;
    private AudioTrack track;
    private final Object lock = new Object();
    private final ExecutorService sfxExecutor = Executors.newSingleThreadExecutor();
    private volatile boolean running = true;
    private volatile boolean musicOn = true;
    private double masterVol = 0.5;
    private final Random rnd = new Random();
    private int bpm = 132, step = 0, bar = 0;
    private long nextStep;
    private final int[] bassLine   = {0, 0, 7, 0, 5, 5, 3, 3, 0, 0, 7, 7, 10, 10, 7, 5};
    private final int[] arpNotes   = {0, 3, 7, 12, 7, 3, 0, 3, 5, 8, 12, 8, 5, 3, 0, -5};
    private final int[] leadMelody = {12, -1, 15, -1, 19, -1, 17, 15, 12, -1, 10, -1, 7, -1, 10, 12};
    private final int root = 45;

    public Audio() {
        try {
            int minBuf = AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (minBuf <= 0) minBuf = SR;
            track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .setAudioFormat(new AudioFormat.Builder()
                    .setSampleRate(SR)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build())
                .setBufferSizeInBytes(Math.max(minBuf, SR * 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();
            if (track.getState() == AudioTrack.STATE_INITIALIZED) {
                track.play();
                Thread t = new Thread(this, "audio");
                t.setDaemon(true);
                t.start();
            }
        } catch (Throwable ignored) {
            track = null;
        }
    }

    public void toggleMusic() { musicOn = !musicOn; }

    private short[] synth(double freq, double dur, int type, double vol, double slideTo) {
        int n = (int)(SR * dur);
        short[] out = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double)i / SR;
            double f = freq + (slideTo - freq) * (t / dur);
            phase += 2 * Math.PI * f / SR;
            double v;
            switch (type) {
                case 0: v = Math.signum(Math.sin(phase)); break;
                case 1: v = 2 * ((phase / (2 * Math.PI)) % 1) - 1; break;
                case 2: v = Math.sin(phase); break;
                default: v = (rnd.nextDouble() * 2 - 1) * Math.exp(-t * 30); break;
            }
            double env = Math.exp(-t * (type == 3 ? 18 : 4));
            out[i] = (short)(v * vol * env * 32767 * masterVol);
        }
        return out;
    }

    private void play(short[] s) {
        if (!running || track == null) return;
        byte[] b = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            b[i * 2] = (byte)(s[i] & 0xFF);
            b[i * 2 + 1] = (byte)((s[i] >> 8) & 0xFF);
        }
        synchronized (lock) {
            try {
                if (running && track != null && track.getState() == AudioTrack.STATE_INITIALIZED) {
                    track.write(b, 0, b.length);
                }
            } catch (IllegalStateException ignored) {}
        }
    }

    private void playAsync(Runnable r) {
        if (!running || track == null || sfxExecutor.isShutdown()) return;
        try { sfxExecutor.execute(r); } catch (Throwable ignored) {}
    }

    public void sfxShoot()   { playAsync(() -> play(synth(880, 0.08, 0, 0.25, 220))); }
    public void sfxHit()     { playAsync(() -> play(synth(220, 0.12, 3, 0.4, 60))); }
    public void sfxPickup()  { playAsync(() -> play(synth(660, 0.1, 2, 0.3, 1320))); }
    public void sfxCoin()    { playAsync(() -> play(synth(1046, 0.06, 2, 0.25, 1568))); }
    public void sfxHurt()    { playAsync(() -> play(synth(160, 0.25, 1, 0.5, 40))); }
    public void sfxExplode() { playAsync(() -> play(synth(90, 0.5, 3, 0.6, 30))); }
    public void sfxLevelUp() { playAsync(() -> play(synth(523, 0.4, 2, 0.4, 1046))); }
    public void sfxDoor()    { playAsync(() -> play(synth(392, 0.3, 2, 0.3, 196))); }
    public void sfxGun()     { playAsync(() -> play(synth(1200, 0.06, 3, 0.5, 200))); }
    public void sfxBuy()     { playAsync(() -> { play(synth(784, 0.15, 2, 0.35, 1175)); play(synth(1175, 0.2, 2, 0.3, 1568)); }); }

    @Override
    public void run() {
        nextStep = System.nanoTime();
        double stepDur = 60.0 / bpm / 4;
        while (running) {
            if (musicOn) {
                double f = midiToFreq(root + bassLine[step % 16]);
                play(synth(f, stepDur * 0.9, 0, 0.22, f));
                if (step % 2 == 0) {
                    f = midiToFreq(root + 12 + arpNotes[(step / 2) % 16]);
                    play(synth(f, stepDur * 1.4, 1, 0.10, f));
                }
                if (bar % 2 == 1) {
                    int ln = leadMelody[step % 16];
                    if (ln >= 0) {
                        f = midiToFreq(root + 24 + ln);
                        play(synth(f, stepDur * 1.8, 2, 0.16, f));
                    }
                }
                if (step % 2 == 1) play(synth(6000, 0.03, 3, 0.06, 6000));
                if (step % 4 == 0) play(synth(150, 0.1, 2, 0.35, 40));
            }
            step++;
            if (step % 16 == 0) bar++;
            nextStep += (long)(stepDur * 1e9);
            long sleep = nextStep - System.nanoTime();
            if (sleep > 0) {
                try { Thread.sleep(sleep / 1_000_000); } catch (InterruptedException ignored) {}
            } else {
                nextStep = System.nanoTime();
            }
        }
    }

    private static double midiToFreq(int m) {
        return 440.0 * Math.pow(2, (m - 69) / 12.0);
    }

    public void stop() {
        running = false;
        sfxExecutor.shutdownNow();
        synchronized (lock) {
            if (track != null) {
                try { track.stop(); } catch (IllegalStateException ignored) {}
                try { track.release(); } catch (Throwable ignored) {}
                track = null;
            }
        }
    }
}
