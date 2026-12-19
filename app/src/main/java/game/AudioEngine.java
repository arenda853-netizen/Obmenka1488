package game;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Синтезатор чиптюн-музыки и звуковых эффектов (Android, AudioTrack). Без внешних файлов. */
public class AudioEngine implements Runnable {
    public static final int SAMPLE_RATE = 22050;
    private static final int CHUNK = 512;

    private AudioTrack track;
    private volatile boolean running = true;
    private volatile boolean paused = false;
    private volatile boolean musicOn = true;
    private volatile double masterVol = 0.6;
    private final Random rnd = new Random();
    private final List<short[]> pendingSfx = new ArrayList<>();
    private final float[] acc = new float[SAMPLE_RATE * 2];

    private int bpm = 132;
    private int step = 0;
    private int bar = 0;
    private int[] bassLine   = {0,0,7,0, 5,5,3,3, 0,0,7,7, 10,10,7,5};
    private int[] arpNotes   = {0,3,7,12, 7,3,0,3, 5,8,12,8, 5,3,0,-5};
    private int[] leadMelody = {12,-1,15,-1, 19,-1,17,15, 12,-1,10,-1, 7,-1,10,12};
    private int root = 45;

    public AudioEngine() {
        try {
            int min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            track = new AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(min, CHUNK * 8), AudioTrack.MODE_STREAM);
            track.play();
            Thread t = new Thread(this, "audio");
            t.setDaemon(true);
            t.start();
        } catch (Throwable e) {
            track = null;
        }
    }

    public boolean isMusicOn() { return musicOn; }
    public void toggleMusic() { musicOn = !musicOn; }
    public void setPaused(boolean p) { paused = p; }

    private short[] synthNote(double freq, double durSec, int type, double vol, double slideTo) {
        int n = (int)(SAMPLE_RATE * durSec);
        short[] out = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double)i / SAMPLE_RATE;
            double f = freq + (slideTo - freq) * (t / durSec);
            phase += 2 * Math.PI * f / SAMPLE_RATE;
            double v;
            switch (type) {
                case 0: v = Math.signum(Math.sin(phase)); break;
                case 1: v = 2 * ((phase / (2 * Math.PI)) % 1) - 1; break;
                case 2: v = Math.sin(phase); break;
                default: v = (rnd.nextDouble() * 2 - 1) * Math.exp(-t * 30); break;
            }
            double env = Math.exp(-t * (type == 3 ? 18 : 4));
            out[i] = (short)(v * vol * env * 32767);
        }
        return out;
    }

    private void sfx(short[] s) {
        synchronized (pendingSfx) {
            if (pendingSfx.size() < 8) pendingSfx.add(s);
        }
    }

    public void sfxShoot()    { sfx(synthNote(880, 0.08, 0, 0.25, 220)); }
    public void sfxHit()      { sfx(synthNote(220, 0.12, 3, 0.4, 60)); }
    public void sfxPickup()   { sfx(synthNote(660, 0.1, 2, 0.3, 1320)); }
    public void sfxCoin()     { sfx(synthNote(1046, 0.06, 2, 0.25, 1568)); }
    public void sfxHurt()     { sfx(synthNote(160, 0.25, 1, 0.5, 40)); }
    public void sfxExplode()  { sfx(synthNote(90, 0.5, 3, 0.6, 30)); }
    public void sfxLevelUp()  { sfx(synthNote(523, 0.4, 2, 0.4, 1046)); }
    public void sfxDoor()     { sfx(synthNote(392, 0.3, 2, 0.3, 196)); }
    public void sfxBoss()     { sfx(synthNote(65, 1.2, 1, 0.6, 55)); }

    private void mix(short[] s) {
        int n = Math.min(s.length, acc.length);
        for (int i = 0; i < n; i++) acc[i] += s[i] / 32768f;
    }

    private static double midiToFreq(int m) { return 440.0 * Math.pow(2, (m - 69) / 12.0); }

    private void triggerStep(double stepDur) {
        double f;
        int bn = bassLine[step % 16];
        f = midiToFreq(root + bn);
        mix(synthNote(f, stepDur * 0.9, 0, 0.22 * masterVol, f));
        if (step % 2 == 0) {
            int an = arpNotes[(step / 2) % 16];
            f = midiToFreq(root + 12 + an);
            mix(synthNote(f, stepDur * 1.4, 1, 0.10 * masterVol, f));
        }
        if (bar % 2 == 1) {
            int ln = leadMelody[step % 16];
            if (ln >= 0) {
                f = midiToFreq(root + 24 + ln);
                mix(synthNote(f, stepDur * 1.8, 2, 0.16 * masterVol, f));
            }
        }
        if (step % 2 == 1) mix(synthNote(6000, 0.03, 3, 0.06 * masterVol, 6000));
        if (step % 4 == 0) mix(synthNote(150, 0.1, 2, 0.35 * masterVol, 40));
        step++;
        if (step % 16 == 0) bar++;
    }

    @Override
    public void run() {
        double stepDur = 60.0 / bpm / 4;
        int stepSamples = (int)(stepDur * SAMPLE_RATE);
        int untilStep = 0;
        short[] out = new short[CHUNK];
        while (running) {
            if (paused) {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                continue;
            }
            if (untilStep <= 0) {
                if (musicOn) triggerStep(stepDur);
                else { step++; if (step % 16 == 0) bar++; }
                untilStep += stepSamples;
            }
            List<short[]> take = null;
            synchronized (pendingSfx) {
                if (!pendingSfx.isEmpty()) { take = new ArrayList<>(pendingSfx); pendingSfx.clear(); }
            }
            if (take != null) for (short[] s : take) mix(s);

            for (int i = 0; i < CHUNK; i++) {
                float v = acc[i];
                if (v > 1f) v = 1f; else if (v < -1f) v = -1f;
                out[i] = (short)(v * 32767);
            }
            System.arraycopy(acc, CHUNK, acc, 0, acc.length - CHUNK);
            for (int i = acc.length - CHUNK; i < acc.length; i++) acc[i] = 0;
            untilStep -= CHUNK;
            try {
                if (track != null) track.write(out, 0, CHUNK);
                else Thread.sleep(20);
            } catch (Throwable e) { break; }
        }
    }

    public void stop() {
        running = false;
        try { if (track != null) { track.stop(); track.release(); } } catch (Throwable ignored) {}
    }
}
