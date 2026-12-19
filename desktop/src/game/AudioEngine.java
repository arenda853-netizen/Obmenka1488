package game;

import javax.sound.sampled.*;
import java.util.Random;

/** Синтезатор чиптюн-музыки и звуковых эффектов. Без внешних файлов. */
public class AudioEngine implements Runnable {
    public static final int SAMPLE_RATE = 22050;
    private static final int BUFFER = 2048;

    private SourceDataLine line;
    private volatile boolean running = true;
    private volatile boolean musicOn = true;
    private volatile double masterVol = 0.6;
    private final Random rnd = new Random();

    // --- музыкальные параметры ---
    private int bpm = 132;
    private int step = 0;           // 16-я доля
    private long nextStepTime;
    private int bar = 0;
    private int[] bassLine   = {0,0,7,0, 5,5,3,3, 0,0,7,7, 10,10,7,5};
    private int[] arpNotes   = {0,3,7,12, 7,3,0,3, 5,8,12,8, 5,3,0,-5};
    private int[] leadMelody = {12,-1,15,-1, 19,-1,17,15, 12,-1,10,-1, 7,-1,10,12};
    private int root = 45; // A2

    public AudioEngine() {
        try {
            AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, BUFFER * 4);
            line.start();
            Thread t = new Thread(this, "audio");
            t.setDaemon(true);
            t.start();
        } catch (Exception e) {
            System.err.println("Audio init failed: " + e.getMessage());
        }
    }

    public void setMusicOn(boolean on) { musicOn = on; }
    public void setVolume(double v) { masterVol = Math.max(0, Math.min(1, v)); }
    public void toggleMusic() { musicOn = !musicOn; }

    // ---------- генерация сэмплов ----------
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
                case 0: v = Math.signum(Math.sin(phase)); break;                 // square
                case 1: v = 2 * (phase / (2*Math.PI) % 1) - 1; break;          // saw
                case 2: v = Math.sin(phase); break;                            // sine
                default: v = (rnd.nextDouble()*2-1) * Math.exp(-t*30); break;   // noise
            }
            double env = Math.exp(-t * (type == 3 ? 18 : 4));
            out[i] = (short)(v * vol * env * 32767);
        }
        return out;
    }

    private void play(short[] samples) {
        if (line == null) return;
        byte[] b = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            b[i*2]   = (byte)(samples[i] & 0xFF);
            b[i*2+1] = (byte)((samples[i] >> 8) & 0xFF);
        }
        line.write(b, 0, b.length);
    }

    // ---------- SFX ----------
    public void sfxShoot()    { play(synthNote(880, 0.08, 0, 0.25, 220)); }
    public void sfxHit()      { play(synthNote(220, 0.12, 3, 0.4, 60)); }
    public void sfxPickup()   { play(synthNote(660, 0.1, 2, 0.3, 1320)); }
    public void sfxCoin()     { play(synthNote(1046, 0.06, 2, 0.25, 1568)); }
    public void sfxHurt()     { play(synthNote(160, 0.25, 1, 0.5, 40)); }
    public void sfxExplode()  { play(synthNote(90, 0.5, 3, 0.6, 30)); }
    public void sfxLevelUp()  { play(synthNote(523, 0.4, 2, 0.4, 1046)); }
    public void sfxDoor()     { play(synthNote(392, 0.3, 2, 0.3, 196)); }
    public void sfxBoss()     { play(synthNote(65, 1.2, 1, 0.6, 55)); }

    // ---------- музыкальный поток ----------
    @Override
    public void run() {
        nextStepTime = System.nanoTime();
        double stepDur = 60.0 / bpm / 4;
        while (running) {
            if (musicOn) {
                double f;
                // бас
                int bn = bassLine[step % 16];
                f = midiToFreq(root + bn);
                play(synthNote(f, stepDur * 0.9, 0, 0.22 * masterVol, f));
                // арпеджио каждые 2 шага
                if (step % 2 == 0) {
                    int an = arpNotes[(step / 2) % 16];
                    f = midiToFreq(root + 12 + an);
                    play(synthNote(f, stepDur * 1.4, 1, 0.10 * masterVol, f));
                }
                // мелодия в чётных тактах
                if (bar % 2 == 1) {
                    int ln = leadMelody[step % 16];
                    if (ln >= 0) {
                        f = midiToFreq(root + 24 + ln);
                        play(synthNote(f, stepDur * 1.8, 2, 0.16 * masterVol, f));
                    }
                }
                // хэт
                if (step % 2 == 1) play(synthNote(6000, 0.03, 3, 0.06 * masterVol, 6000));
                // кик
                if (step % 4 == 0) play(synthNote(150, 0.1, 2, 0.35 * masterVol, 40));
            }
            step++;
            if (step % 16 == 0) bar++;
            nextStepTime += (long)(stepDur * 1e9);
            long sleep = nextStepTime - System.nanoTime();
            if (sleep > 0) {
                try { Thread.sleep(sleep / 1_000_000); }
                catch (InterruptedException ignored) {}
            } else {
                nextStepTime = System.nanoTime();
            }
        }
    }

    private static double midiToFreq(int m) { return 440.0 * Math.pow(2, (m - 69) / 12.0); }

    public void stop() { running = false; if (line != null) line.close(); }
}
