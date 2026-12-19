package game;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final Game game;
    private volatile boolean running = false;
    private Thread thread;

    public GameView(Context ctx, Game game) {
        super(ctx);
        this.game = game;
        getHolder().addCallback(this);
        setFocusable(true);
    }

    @Override public void surfaceCreated(SurfaceHolder h) {
        running = true;
        thread = new Thread(this, "game-loop");
        thread.start();
    }

    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {}

    @Override public void surfaceDestroyed(SurfaceHolder h) {
        running = false;
        if (thread != null) {
            try { thread.join(1000); } catch (InterruptedException ignored) {}
            thread = null;
        }
    }

    @Override public void run() {
        long last = System.nanoTime();
        double nsPerTick = 1e9 / 60.0, delta = 0;
        while (running) {
            long now = System.nanoTime();
            delta += (now - last) / nsPerTick;
            last = now;
            if (delta > 5) delta = 5;
            Canvas c = null;
            try {
                c = getHolder().lockCanvas();
                if (c != null) {
                    synchronized (game) {
                        while (delta >= 1) { game.update(); delta--; }
                        game.render(c, getWidth(), getHeight());
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (c != null) {
                    try { getHolder().unlockCanvasAndPost(c); } catch (Throwable ignored) {}
                }
            }
            try { Thread.sleep(4); } catch (InterruptedException ignored) {}
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float vw = getWidth(), vh = getHeight();
        float scale = Math.min(vw / Game.W, vh / Game.H);
        float ox = (vw - Game.W * scale) / 2f, oy = (vh - Game.H * scale) / 2f;
        synchronized (game) { game.touch(e, scale, ox, oy); }
        return true;
    }
}
