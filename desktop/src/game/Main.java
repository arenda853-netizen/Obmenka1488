package game;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Neon Dungeon — Java Roguelike");
            Game game = new Game();
            frame.add(game);
            frame.pack();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setResizable(false);
            frame.setVisible(true);
            game.requestFocusInWindow();

            // игровой цикл ~60 FPS
            long last = System.nanoTime();
            double nsPerTick = 1e9 / 60.0;
            double delta = 0;
            while (true) {
                long now = System.nanoTime();
                delta += (now - last) / nsPerTick;
                last = now;
                while (delta >= 1) {
                    game.update();
                    delta--;
                }
                game.render();
                try { Thread.sleep(2); } catch (InterruptedException ignored) {}
            }
        });
    }
}
