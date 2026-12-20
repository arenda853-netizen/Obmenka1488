package com.neondungeon;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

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
        try { thread.join(); } catch (InterruptedException ignored) {}
    }

    public void pause() { if (thread != null) thread.setRunning(false); }
    public void resume() {
        if (thread != null && !thread.isAlive()) {
            thread = new GameThread(getHolder(), game);
            thread.setRunning(true);
            thread.start();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        game.onTouch(e);
        return true;
    }
}

class GameThread extends Thread {
    private final SurfaceHolder holder;
    private final Game game;
    private volatile boolean running;
    public GameThread(SurfaceHolder h, Game g) { holder = h; game = g; }
    public void setRunning(boolean r) { running = r; }
    @Override public void run() {
        long last = System.nanoTime();
        double ns = 1e9 / 60.0, delta = 0;
        while (running) {
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    long now = System.nanoTime();
                    delta += (now - last) / ns;
                    last = now;
                    while (delta >= 1) { game.update(); delta--; }
                    game.draw(c);
                }
            } finally { if (c != null) holder.unlockCanvasAndPost(c); }
            try { Thread.sleep(2); } catch (InterruptedException ignored) {}
        }
    }
}
