package game;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ArrayList;
import java.io.*;

public class Game extends Canvas implements KeyListener, MouseListener {
    public static final int W = 960, H = 640;
    public boolean[] keys = new boolean[6]; // 0 up 1 right 2 down 3 left 4 attack 5 potion
    public AudioEngine audio;
    public Entity player;
    public List<Entity> entities = new ArrayList<>();
    public Dungeon dungeon;
    public int state = 0; // 0 меню, 1 игра, 2 пауза, 3 смерть, 4 победа уровня, 5 выбор скина, 6 помощь
    public int selectedSkin = 0;
    public long seed;
    public int shake = 0;
    private int menuSel = 0;
    private int deathTimer = 0;
    private BufferedImage buffer;
    private boolean[] unlocked;
    private int highScore = 0;
    private long startTime;

    public Game() {
        setPreferredSize(new Dimension(W, H));
        addKeyListener(this);
        addMouseListener(this);
        setFocusable(true);
        buffer = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        audio = new AudioEngine();
        seed = System.currentTimeMillis();
        unlocked = new boolean[Sprites.SKINS.length];
        unlocked[0] = true;
        loadSave();
    }

    public void addShake(int s) { shake = Math.max(shake, s); }

    public void startGame() {
        dungeon = new Dungeon(1, seed);
        player = new Entity("player", dungeon.startX * 32 + 16, dungeon.startY * 32 + 16);
        player.skin = selectedSkin;
        entities = dungeon.spawnEnemies();
        entities.add(player);
        state = 1;
        startTime = System.currentTimeMillis();
    }

    public void nextLevel() {
        int lvl = dungeon.level + 1;
        dungeon = new Dungeon(lvl, seed);
        player.x = dungeon.startX * 32 + 16;
        player.y = dungeon.startY * 32 + 16;
        player.hasKey = false;
        entities = dungeon.spawnEnemies();
        entities.add(player);
        audio.sfxDoor();
        state = 1;
    }

    public void update() {
        if (state != 1) return;
        for (Entity e : new ArrayList<>(entities)) e.update(dungeon, entities, audio, this);
        entities.removeIf(e -> e.dead && !e.type.equals("player"));

        // подбор предметов
        int tx = (int)(player.x / 32), ty = (int)(player.y / 32);
        int t = dungeon.tiles[tx][ty];
        if (t == 5) { player.coins += 10; player.score += 25; dungeon.tiles[tx][ty] = 1; audio.sfxCoin(); }
        else if (t == 6) { player.potions++; dungeon.tiles[tx][ty] = 1; audio.sfxPickup(); }
        else if (t == 7) { player.hasKey = true; dungeon.tiles[tx][ty] = 1; audio.sfxPickup(); }
        else if (t == 8) { player.hp = Math.min(player.maxHp, player.hp + 25); dungeon.tiles[tx][ty] = 1; audio.sfxPickup(); }
        else if (t == 4) {
            dungeon.tiles[tx][ty] = 1;
            player.coins += 30; player.potions += 1; player.score += 100;
            audio.sfxCoin();
            if (Math.random() < 0.4) unlockSkin();
        }
        else if (t == 3) {
            if (dungeon.bossLevel) {
                boolean bossAlive = false;
                for (Entity e : entities) if (e.type.equals("boss") && !e.dead) bossAlive = true;
                if (!bossAlive) { player.score += 500; saveGame(); state = 4; }
            } else if (player.hasKey || dungeon.doorOpen) {
                saveGame(); state = 4;
            }
        }
        // зелье
        if (keys[5] && player.potions > 0 && player.hp < player.maxHp) {
            player.potions--; player.hp = Math.min(player.maxHp, player.hp + 40);
            audio.sfxPickup(); keys[5] = false;
        }
        if (player.dead) { deathTimer = 0; state = 3; audio.sfxExplode(); addShake(15); }
        if (shake > 0) shake--;
    }

    private void unlockSkin() {
        for (int i = 0; i < unlocked.length; i++)
            if (!unlocked[i]) { unlocked[i] = true; audio.sfxLevelUp(); return; }
    }

    // ---------- рендер ----------
    public void render() {
        Graphics2D g = buffer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // фон
        GradientPaint bg = new GradientPaint(0, 0, new Color(10, 12, 24), 0, H, new Color(20, 16, 40));
        g.setPaint(bg); g.fillRect(0, 0, W, H);

        switch (state) {
            case 0: drawMenu(g); break;
            case 5: drawSkinSelect(g); break;
            case 6: drawHelp(g); break;
            default: drawGame(g); break;
        }
        g.dispose();
        Graphics sg = getGraphics();
        if (sg != null) { sg.drawImage(buffer, 0, 0, null); sg.dispose(); }
    }

    private void drawGame(Graphics2D g) {
        if (dungeon == null) return;
        int camX = (int)player.x - W / 2, camY = (int)player.y - H / 2;
        if (shake > 0) { camX += (int)(Math.random() * shake * 2 - shake); camY += (int)(Math.random() * shake * 2 - shake); }
        camX = Math.max(0, Math.min(dungeon.w * 32 - W, camX));
        camY = Math.max(0, Math.min(dungeon.h * 32 - H, camY));

        for (int x = 0; x < dungeon.w; x++)
            for (int y = 0; y < dungeon.h; y++) {
                int t = dungeon.tiles[x][y];
                int sx = x * 32 - camX, sy = y * 32 - camY;
                if (sx < -32 || sy < -32 || sx > W || sy > H) continue;
                if (t == 0) g.drawImage(Sprites.get("wall"), sx, sy, null);
                else {
                    g.drawImage(Sprites.get("floor"), sx, sy, null);
                    switch (t) {
                        case 2: g.drawImage(Sprites.get("spike"), sx, sy, null); break;
                        case 3:
                            if (!dungeon.bossLevel && !player.hasKey) {
                                g.setColor(new Color(120, 60, 20)); g.fillRect(sx + 8, sy + 4, 16, 26);
                                g.setColor(Color.YELLOW); g.fillRect(sx + 14, sy + 14, 4, 6);
                            } else g.drawImage(Sprites.get("door"), sx, sy, null);
                            break;
                        case 4: g.drawImage(Sprites.get("chest"), sx, sy, null); break;
                        case 5: g.drawImage(Sprites.get("coin"), sx, sy, null); break;
                        case 6: g.drawImage(Sprites.get("potion"), sx, sy, null); break;
                        case 7: g.drawImage(Sprites.get("key"), sx, sy, null); break;
                        case 8: g.drawImage(Sprites.get("heart"), sx, sy, null); break;
                    }
                }
            }

        for (Entity e : entities) {
            int sx = (int)e.x - camX - 16, sy = (int)e.y - camY - 16;
            if (sx < -40 || sy < -40 || sx > W + 40 || sy > H + 40) continue;
            BufferedImage img;
            if (e.type.equals("player")) {
                int f = e.attackCd > 12 ? 3 : (e.animTimer < 4 && (keys[0]||keys[1]||keys[2]||keys[3])) ? e.frame + 1 : 0;
                img = Sprites.get("player:" + e.skin + ":" + f);
            }
            else if (e.type.equals("boss")) img = Sprites.get("boss:" + e.frame);
            else if (e.type.equals("fireball")) img = Sprites.get("fireball");
            else img = Sprites.get(e.type + ":" + e.frame);
            if (e.hurtTimer > 0) { g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f)); }
            if (e.iframes > 0 && e.type.equals("player") && e.iframes % 4 < 2) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
            g.drawImage(img, sx, sy, null);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            // полоска HP врагов
            if (!e.type.equals("player") && !e.type.equals("fireball") && e.hp < e.maxHp) {
                g.setColor(Color.DARK_GRAY); g.fillRect(sx, sy - 6, 32, 4);
                g.setColor(Color.RED); g.fillRect(sx, sy - 6, (int)(32.0 * e.hp / e.maxHp), 4);
            }
        }

        drawHUD(g);

        if (state == 2) { g.setColor(new Color(0,0,0,180)); g.fillRect(0,0,W,H); centerText(g, "ПАУЗА", 64, Color.WHITE, H/2 - 40); centerText(g, "P — продолжить, M — музыка, ESC — меню", 20, Color.LIGHT_GRAY, H/2 + 20); }
        if (state == 3) {
            deathTimer++;
            g.setColor(new Color(80,0,0,Math.min(200, deathTimer * 3))); g.fillRect(0,0,W,H);
            centerText(g, "ВЫ ПОГИБЛИ", 56, Color.RED, H/2 - 60);
            centerText(g, "Уровень: " + dungeon.level + "   Счёт: " + player.score, 24, Color.WHITE, H/2);
            centerText(g, "ENTER — заново, ESC — меню", 20, Color.LIGHT_GRAY, H/2 + 50);
        }
        if (state == 4) {
            g.setColor(new Color(0,0,0,170)); g.fillRect(0,0,W,H);
            centerText(g, dungeon.bossLevel ? "БОСС ПОВЕРЖЕН!" : "УРОВЕНЬ ПРОЙДЕН!", 48, new Color(253,224,71), H/2 - 60);
            centerText(g, "Счёт: " + player.score + "   Монеты: " + player.coins + "   Уровень героя: " + player.level, 22, Color.WHITE, H/2);
            centerText(g, "ENTER — следующий уровень, ESC — меню", 20, Color.LIGHT_GRAY, H/2 + 50);
        }
    }

    private void drawHUD(Graphics2D g) {
        g.setColor(new Color(0,0,0,150)); g.fillRect(0, 0, W, 56);
        // HP
        g.setColor(Color.DARK_GRAY); g.fillRect(16, 14, 220, 18);
        g.setColor(player.hp > player.maxHp * 0.3 ? new Color(220,60,60) : Color.RED);
        g.fillRect(16, 14, (int)(220.0 * player.hp / player.maxHp), 18);
        g.setColor(Color.WHITE); g.drawRect(16, 14, 220, 18);
        g.setFont(new Font("Monospaced", Font.BOLD, 14));
        g.drawString("HP " + player.hp + "/" + player.maxHp, 22, 28);
        // опыт
        g.setColor(Color.DARK_GRAY); g.fillRect(16, 38, 220, 8);
        g.setColor(new Color(80,200,255)); g.fillRect(16, 38, (int)(220.0 * player.xp / (player.level * 60)), 8);
        g.drawString("Ур. " + player.level, 244, 46);
        // монеты, зелья, ключ, счёт
        g.drawImage(Sprites.get("coin"), 300, 12, null);
        g.drawString("" + player.coins, 336, 28);
        g.drawImage(Sprites.get("potion"), 400, 12, null);
        g.drawString("x" + player.potions + " [Q]", 436, 28);
        if (player.hasKey) { g.drawImage(Sprites.get("key"), 520, 12, null); g.drawString("Ключ!", 556, 28); }
        g.drawString("Счёт: " + player.score, 660, 28);
        g.drawString("Этаж: " + dungeon.level + (dungeon.bossLevel ? " (БОСС)" : ""), 820, 28);
        g.setColor(Color.GRAY); g.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g.drawString("WASD — движение  J/Пробел — атака  Q — зелье  P — пауза  M — музыка", 16, H - 12);
    }

    private void drawMenu(Graphics2D g) {
        // анимированные частицы
        for (int i = 0; i < 40; i++) {
            int px = (int)((i * 97 + System.currentTimeMillis() / 30) % (W + 40)) - 20;
            int py = (i * 53) % H;
            g.setColor(new Color(100, 150, 255, 60 + (i * 7) % 100));
            g.fillRect(px, py, 3, 3);
        }
        centerText(g, "NEON DUNGEON", 64, new Color(140, 180, 255), 140);
        centerText(g, "подземелье неона", 20, Color.GRAY, 185);
        String[] items = {"ИГРАТЬ", "СКИНЫ", "ПОМОЩЬ", "ВЫХОД"};
        g.setFont(new Font("Monospaced", Font.BOLD, 30));
        for (int i = 0; i < items.length; i++) {
            boolean sel = i == menuSel;
            g.setColor(sel ? new Color(253, 224, 71) : Color.WHITE);
            centerText(g, (sel ? "> " : "  ") + items[i] + (sel ? " <" : "  "), 30, sel ? new Color(253,224,71) : Color.WHITE, 300 + i * 55);
        }
        centerText(g, "Рекорд: " + highScore, 18, Color.GRAY, H - 60);
        centerText(g, "Стрелки + ENTER", 14, Color.DARK_GRAY, H - 30);
    }

    private void drawSkinSelect(Graphics2D g) {
        centerText(g, "ВЫБОР СКИНА", 40, new Color(140,180,255), 70);
        int perRow = 4;
        for (int i = 0; i < Sprites.SKINS.length; i++) {
            int cx = 150 + (i % perRow) * 180, cy = 160 + (i / perRow) * 190;
            boolean sel = i == selectedSkin;
            g.setColor(sel ? new Color(253,224,71) : new Color(60,70,100));
            g.fillRoundRect(cx - 10, cy - 10, 84, 110, 12, 12);
            g.drawImage(Sprites.get("player:" + i + ":0"), cx, cy, 64, 64, null);
            g.setColor(unlocked[i] ? Color.WHITE : Color.DARK_GRAY);
            g.setFont(new Font("Monospaced", Font.BOLD, 13));
            String[] names = {"Рыцарь","Демон","Лучник","Маг","Варвар","Паладин","Ледяной","Неон"};
            g.drawString(unlocked[i] ? names[i] : "???", cx, cy + 82);
            if (sel) { g.setColor(new Color(253,224,71)); g.drawRoundRect(cx - 12, cy - 12, 88, 114, 12, 12); }
        }
        centerText(g, "Стрелки — выбор, ENTER — подтвердить, ESC — назад", 16, Color.GRAY, H - 40);
    }

    private void drawHelp(Graphics2D g) {
        centerText(g, "ПОМОЩЬ", 40, new Color(140,180,255), 80);
        String[] lines = {
            "Цель: спустись как можно глубже в подземелье.",
            "Найди КЛЮЧ (или убей босса на 5-м этаже),",
            "чтобы открыть дверь на следующий этаж.",
            "",
            "WASD / стрелки — движение",
            "J или Пробел — атака мечом",
            "Q — выпить зелье лечения",
            "P — пауза, M — вкл/выкл музыку",
            "",
            "Сундуки дают монеты, зелья и открывают новые скины.",
            "Шипы наносят урон. Враги сильнее на глубоких этажах.",
            "Смерть — конец забега. Рекорд сохраняется."
        };
        g.setFont(new Font("Monospaced", Font.PLAIN, 18));
        for (int i = 0; i < lines.length; i++) {
            g.setColor(Color.LIGHT_GRAY);
            g.drawString(lines[i], 120, 150 + i * 32);
        }
        centerText(g, "ESC — назад", 16, Color.GRAY, H - 30);
    }

    private void centerText(Graphics2D g, String s, int size, Color c, int y) {
        g.setFont(new Font("Monospaced", Font.BOLD, size));
        g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (W - fm.stringWidth(s)) / 2, y);
    }

    // ---------- сохранения ----------
    private void saveGame() {
        if (player.score > highScore) highScore = player.score;
        try (PrintWriter pw = new PrintWriter(new FileWriter("save.txt"))) {
            pw.println(highScore);
            for (boolean b : unlocked) pw.print(b ? "1" : "0");
            pw.println();
            pw.println(selectedSkin);
        } catch (IOException ignored) {}
    }
    private void loadSave() {
        File f = new File("save.txt");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            highScore = Integer.parseInt(br.readLine().trim());
            String u = br.readLine();
            for (int i = 0; i < Math.min(u.length(), unlocked.length); i++) unlocked[i] = u.charAt(i) == '1';
            selectedSkin = Integer.parseInt(br.readLine().trim());
        } catch (Exception ignored) {}
    }

    // ---------- ввод ----------
    @Override public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (state == 1) {
            if (k == KeyEvent.VK_W || k == KeyEvent.VK_UP) keys[0] = true;
            if (k == KeyEvent.VK_D || k == KeyEvent.VK_RIGHT) keys[1] = true;
            if (k == KeyEvent.VK_S || k == KeyEvent.VK_DOWN) keys[2] = true;
            if (k == KeyEvent.VK_A || k == KeyEvent.VK_LEFT) keys[3] = true;
            if (k == KeyEvent.VK_J || k == KeyEvent.VK_SPACE) keys[4] = true;
            if (k == KeyEvent.VK_Q) keys[5] = true;
            if (k == KeyEvent.VK_P) state = 2;
            if (k == KeyEvent.VK_M) audio.toggleMusic();
            if (k == KeyEvent.VK_ESCAPE) { saveGame(); state = 0; }
        } else if (state == 2) {
            if (k == KeyEvent.VK_P) state = 1;
            if (k == KeyEvent.VK_M) audio.toggleMusic();
            if (k == KeyEvent.VK_ESCAPE) { saveGame(); state = 0; }
        } else if (state == 0) {
            if (k == KeyEvent.VK_UP) menuSel = (menuSel + 3) % 4;
            if (k == KeyEvent.VK_DOWN) menuSel = (menuSel + 1) % 4;
            if (k == KeyEvent.VK_ENTER) {
                switch (menuSel) {
                    case 0: startGame(); break;
                    case 1: state = 5; break;
                    case 2: state = 6; break;
                    case 3: saveGame(); System.exit(0); break;
                }
            }
        } else if (state == 5) {
            if (k == KeyEvent.VK_LEFT) selectedSkin = (selectedSkin + Sprites.SKINS.length - 1) % Sprites.SKINS.length;
            if (k == KeyEvent.VK_RIGHT) selectedSkin = (selectedSkin + 1) % Sprites.SKINS.length;
            if (k == KeyEvent.VK_UP) selectedSkin = (selectedSkin + Sprites.SKINS.length - 4) % Sprites.SKINS.length;
            if (k == KeyEvent.VK_DOWN) selectedSkin = (selectedSkin + 4) % Sprites.SKINS.length;
            if (k == KeyEvent.VK_ENTER) { if (unlocked[selectedSkin]) { saveGame(); state = 0; } else audio.sfxHit(); }
            if (k == KeyEvent.VK_ESCAPE) state = 0;
        } else if (state == 6) {
            if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_ENTER) state = 0;
        } else if (state == 3 || state == 4) {
            if (k == KeyEvent.VK_ENTER) {
                if (state == 3) { seed = System.currentTimeMillis(); startGame(); }
                else nextLevel();
            }
            if (k == KeyEvent.VK_ESCAPE) { saveGame(); state = 0; }
        }
    }
    @Override public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_W || k == KeyEvent.VK_UP) keys[0] = false;
        if (k == KeyEvent.VK_D || k == KeyEvent.VK_RIGHT) keys[1] = false;
        if (k == KeyEvent.VK_S || k == KeyEvent.VK_DOWN) keys[2] = false;
        if (k == KeyEvent.VK_A || k == KeyEvent.VK_LEFT) keys[3] = false;
        if (k == KeyEvent.VK_J || k == KeyEvent.VK_SPACE) keys[4] = false;
    }
    @Override public void keyTyped(KeyEvent e) {}
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
