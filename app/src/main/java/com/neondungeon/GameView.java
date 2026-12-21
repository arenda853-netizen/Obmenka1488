package com.neondungeon;

import android.content.Context;
import android.graphics.*;
import android.view.*;

public class GameView extends SurfaceView implements SurfaceHolder.Callback {
    public static final int W = 960, H = 640;
    private GameThread thread;
    public Game game;

    public GameView(Context ctx) {
        super(ctx);
        getHolder().addCallback(this);
        setFocusable(true);
        game = new Game(ctx);
    }

    @Override public void surfaceCreated(SurfaceHolder h) {
        thread = new GameThread(getHolder(), game);
        thread.setRunning(true);
        thread.start();
    }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {}
    @Override public void surfaceDestroyed(SurfaceHolder h) {
        thread.setRunning(false);
        boolean retry = true;
        while (retry) {
            try { thread.join(); retry = false; }
            catch (InterruptedException ignored) {}
        }
    }

    public void pause() { if (thread != null) thread.setRunning(false); }
    public void resume() {
        if (thread == null || !thread.isAlive()) {
            thread = new GameThread(getHolder(), game);
            thread.setRunning(true);
            thread.start();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        game.viewW = Math.max(1, getWidth()); game.viewH = Math.max(1, getHeight());
        game.onTouch(e);
        return true;
    }
}

class GameThread extends Thread {
    private static final double NS_PER_TICK = 1e9 / 60.0;
    private static final int MAX_FRAMESKIP = 5;
    private final SurfaceHolder holder;
    private final Game game;
    private volatile boolean running;

    public GameThread(SurfaceHolder h, Game g) { holder = h; game = g; }
    public void setRunning(boolean r) { running = r; }

    @Override public void run() {
        long last = System.nanoTime();
        double delta = 0;
        while (running) {
            long now = System.nanoTime();
            delta += (now - last) / NS_PER_TICK;
            last = now;
            int loops = 0;
            while (delta >= 1 && loops < MAX_FRAMESKIP) {
                game.update();
                delta--;
                loops++;
            }
            if (loops == MAX_FRAMESKIP) delta = 0;
            float interp = (float)Math.min(1.0, Math.max(0.0, delta));
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    c.setDrawFilter(new PaintFlagsDrawFilter(0, Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
                    game.interp = interp;
                    game.draw(c);
                }
            } finally {
                if (c != null) holder.unlockCanvasAndPost(c);
            }
            long sleep = (long)((NS_PER_TICK - (System.nanoTime() - last)) / 1e6);
            if (sleep > 0) {
                try { Thread.sleep(sleep); } catch (InterruptedException ignored) {}
            }
        }
    }
}
