package com.neondungeon;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.MotionEvent;
import java.util.*;

public class Game {
    public static final int W = 960, H = 640;
    public volatile int viewW = 960, viewH = 640;
    public boolean[] keys = new boolean[6];
    public Entity player;
    public List<Entity> entities = new ArrayList<>();
    public ArrayList<Entity> bullets = new ArrayList<>();
    public Dungeon dungeon;
    public int state = 0; // 0 меню 1 игра 2 пауза 3 смерть 4 уровень 5 скины 6 помощь 7 магазин оружия
    public int selectedSkin = 0;
    public long seed;
    public int shake = 0;
    public Audio audio;
    public Weapon[] weapons = Weapon.all();
    public int currentWeapon = 2;
    public boolean[] ownedWeapons = new boolean[6];
    public int playerAttackAnim = 0;
    public float interp = 0f; // интерполяция между тиками
    private int menuSel = 0;
    private int deathTimer = 0;
    private boolean[] unlocked;
    private int highScore = 0;
    private SharedPreferences prefs;
    private Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RectF joyRect = new RectF(30, H - 190, 190, H - 30);
    private RectF btnAtk = new RectF(W - 200, H - 170, W - 60, H - 30);
    private RectF btnPot = new RectF(W - 330, H - 120, W - 230, H - 20);
    private RectF btnPause = new RectF(W - 70, 10, W - 10, 60);
    private int joyPointer = -1, joyDir = -1;

    public Game(Context ctx) {
        prefs = ctx.getSharedPreferences("neondungeon", Context.MODE_PRIVATE);
        audio = new Audio();
        seed = System.currentTimeMillis();
        unlocked = new boolean[Sprites.SKINS.length];
        unlocked[0] = true;
        ownedWeapons[0] = true;
        ownedWeapons[2] = true; // меч по умолчанию
        loadSave();
    }

    public void addShake(int s) { shake = Math.max(shake, s); }

    public void startGame() {
        dungeon = new Dungeon(1, seed);
        player = new Entity("player", dungeon.startX * 32 + 16, dungeon.startY * 32 + 16);
        player.skin = selectedSkin;
        entities = dungeon.spawnEnemies();
        entities.add(player);
        bullets.clear();
        state = 1;
    }

    public void nextLevel() {
        int lvl = dungeon.level + 1;
        dungeon = new Dungeon(lvl, seed);
        player.x = dungeon.startX * 32 + 16;
        player.y = dungeon.startY * 32 + 16;
        player.hasKey = false;
        entities = dungeon.spawnEnemies();
        entities.add(player);
        bullets.clear();
        audio.sfxDoor();
        state = 1;
    }

    public void update() {
        if (state != 1) return;
        for (Entity e : new ArrayList<>(entities)) e.update(dungeon, entities, audio, this);
        entities.removeIf(e -> e.dead && !e.type.equals("player"));
        for (Entity b : new ArrayList<>(bullets)) {
            b.update(dungeon, entities, audio, this);
            if (b.dead) bullets.remove(b);
        }
        // пули в entities тоже (если добавлены туда)
        if (playerAttackAnim > 0) playerAttackAnim--;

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
            if (Math.random() < 0.3) unlockSkin();
        }
        else if (t == 3) {
            if (dungeon.bossLevel) {
                boolean bossAlive = false;
                for (Entity e : entities) if (e.type.equals("boss") && !e.dead) bossAlive = true;
                if (!bossAlive) { player.score += 500; saveGame(); state = 4; }
            } else if (player.hasKey) { saveGame(); state = 4; }
        }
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

    // ---------------- рисование ----------------
    public void draw(Canvas g) {
        p.setShader(new LinearGradient(0, 0, 0, H, 0xFF0A0C18, 0xFF141028, Shader.TileMode.CLAMP));
        g.drawRect(0, 0, W, H, p);
        p.setShader(null);
        switch (state) {
            case 0: drawMenu(g); break;
            case 5: drawSkins(g); break;
            case 6: drawHelp(g); break;
            case 7: drawWeaponShop(g); break;
            default: drawGame(g); break;
        }
    }

    private void drawGame(Canvas g) {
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
                if (t == 0) g.drawBitmap(Sprites.get("wall"), null, new Rect(sx, sy, sx + 32, sy + 32), p);
                else {
                    g.drawBitmap(Sprites.get("floor"), null, new Rect(sx, sy, sx + 32, sy + 32), p);
                    String key = null;
                    switch (t) {
                        case 2: key = "spike"; break;
                        case 3:
                            if (!dungeon.bossLevel && !player.hasKey) {
                                p.setColor(0xFF783C14); g.drawRect(sx + 8, sy + 4, sx + 24, sy + 30, p);
                                p.setColor(Color.YELLOW); g.drawRect(sx + 14, sy + 14, sx + 18, sy + 20, p);
                            } else key = "door";
                            break;
                        case 4: key = "chest"; break;
                        case 5: key = "coin"; break;
                        case 6: key = "potion"; break;
                        case 7: key = "key"; break;
                        case 8: key = "heart"; break;
                    }
                    if (key != null) g.drawBitmap(Sprites.get(key), null, new Rect(sx, sy, sx + 32, sy + 32), p);
                }
            }

        for (Entity e : entities) {
            double rx = e.prevX + (e.x - e.prevX) * interp;
            double ry = e.prevY + (e.y - e.prevY) * interp;
            int sx = (int)rx - camX - 16, sy = (int)ry - camY - 16;
            if (sx < -40 || sy < -40 || sx > W + 40 || sy > H + 40) continue;
            Bitmap img;
            if (e.type.equals("player")) {
                int f = playerAttackAnim > 0 ? 3 : (e.animTimer < 4 && moving()) ? e.frame + 1 : 0;
                img = Sprites.get("player:" + e.skin + ":" + f + ":" + currentWeapon);
            }
            else if (e.type.equals("boss")) img = Sprites.get("boss:" + e.frame);
            else if (e.type.equals("fireball")) img = Sprites.get("fireball");
            else img = Sprites.get(e.type + ":" + e.frame);
            if (e.hurtTimer > 0) p.setAlpha(128);
            if (e.iframes > 0 && e.type.equals("player") && e.iframes % 4 < 2) p.setAlpha(77);
            // анимация укуса: рывок = растяжение
            Rect dst = new Rect(sx, sy, sx + 32, sy + 32);
            if (e.biteAnim >= 4 && e.biteAnim < 8) {
                int stretch = (8 - e.biteAnim) * 3;
                dst = new Rect(sx - stretch, sy - stretch, sx + 32 + stretch, sy + 32 + stretch);
            }
            g.drawBitmap(img, null, dst, p);
            p.setAlpha(255);
            if (!e.type.equals("player") && !e.type.equals("fireball") && e.hp < e.maxHp) {
                p.setColor(0xFF444444); g.drawRect(sx, sy - 6, sx + 32, sy - 2, p);
                p.setColor(Color.RED); g.drawRect(sx, sy - 6, sx + (int)(32f * e.hp / e.maxHp), sy - 2, p);
            }
        }
        // пули
        for (Entity b : bullets)
            g.drawBitmap(Sprites.get("bullet"), null, new Rect((int)b.x - camX - 8, (int)b.y - camY - 8, (int)b.x - camX + 8, (int)b.y - camY + 8), p);
        // вспышка выстрела
        if (playerAttackAnim > 3)
            g.drawBitmap(Sprites.get("muzzle"), null, new Rect((int)player.x - camX + player.dirX * 24 - 16, (int)player.y - camY + player.dirY * 24 - 16,
                (int)player.x - camX + player.dirX * 24 + 16, (int)player.y - camY + player.dirY * 24 + 16), p);

        drawHUD(g);
        drawTouchControls(g);

        if (state == 2) { p.setColor(0xB0000000); g.drawRect(0, 0, W, H, p);
            centerText(g, "ПАУЗА", 64, Color.WHITE, H / 2 - 40);
            centerText(g, "Коснись экрана, чтобы продолжить", 20, Color.LTGRAY, H / 2 + 20); }
        if (state == 3) { deathTimer++;
            p.setColor(Color.argb(Math.min(200, deathTimer * 3), 80, 0, 0)); g.drawRect(0, 0, W, H, p);
            centerText(g, "ВЫ ПОГИБЛИ", 56, Color.RED, H / 2 - 60);
            centerText(g, "Этаж: " + dungeon.level + "   Счёт: " + player.score, 24, Color.WHITE, H / 2);
            centerText(g, "Коснись — заново", 20, Color.LTGRAY, H / 2 + 50); }
        if (state == 4) { p.setColor(0xAA000000); g.drawRect(0, 0, W, H, p);
            centerText(g, dungeon.bossLevel ? "БОСС ПОВЕРЖЕН!" : "УРОВЕНЬ ПРОЙДЕН!", 48, 0xFFFDE047, H / 2 - 60);
            centerText(g, "Счёт: " + player.score + "   Монеты: " + player.coins, 22, Color.WHITE, H / 2);
            centerText(g, "Коснись — следующий этаж", 20, Color.LTGRAY, H / 2 + 50); }
    }

    private boolean moving() { return keys[0] || keys[1] || keys[2] || keys[3]; }

    private void drawHUD(Canvas g) {
        p.setColor(0x96000000); g.drawRect(0, 0, W, 56, p);
        p.setColor(0xFF444444); g.drawRect(16, 14, 236, 32, p);
        p.setColor(player.hp > player.maxHp * 0.3 ? 0xFFDC3C3C : Color.RED);
        g.drawRect(16, 14, 16 + (int)(220f * player.hp / player.maxHp), 32, p);
        p.setStyle(Paint.Style.STROKE); p.setColor(Color.WHITE); g.drawRect(16, 14, 236, 32, p); p.setStyle(Paint.Style.FILL);
        pText.setColor(Color.WHITE); pText.setTextSize(26); pText.setFakeBoldText(true);
        g.drawText("HP " + player.hp + "/" + player.maxHp, 22, 30, pText);
        p.setColor(0xFF444444); g.drawRect(16, 38, 236, 46, p);
        p.setColor(0xFF50C8FF); g.drawRect(16, 38, 16 + (int)(220f * player.xp / (player.level * 60)), 46, p);
        g.drawText("Ур. " + player.level, 244, 48, pText);
        g.drawBitmap(Sprites.get("coin"), null, new Rect(300, 12, 332, 44), p);
        g.drawText("" + player.coins, 340, 34, pText);
        g.drawBitmap(Sprites.get("potion"), null, new Rect(410, 12, 442, 44), p);
        g.drawText("x" + player.potions, 450, 34, pText);
        if (player.hasKey) { g.drawBitmap(Sprites.get("key"), null, new Rect(520, 12, 552, 44), p);
            g.drawText("Ключ!", 560, 34, pText); }
        g.drawText("Счёт: " + player.score, 660, 34, pText);
        g.drawText("Этаж: " + dungeon.level + (dungeon.bossLevel ? " (БОСС)" : ""), 800, 34, pText);
        // текущее оружие
        p.setColor(0x60000000); g.drawRect(W - 200, 66, W - 10, 100, p);
        pText.setColor(0xFFFDE047); pText.setTextSize(20);
        g.drawText(weapons[currentWeapon].name, W - 190, 92, pText);
        p.setColor(0xFF888888); pText.setTextSize(18); pText.setFakeBoldText(false);
        g.drawText("Джойстик — движение  МЕЧ — атака  ЗЕЛЬЕ — лечение", 16, H - 14, pText);
        p.setColor(0x60FFFFFF); g.drawRoundRect(btnPause, 10, 10, p);
        p.setColor(Color.WHITE); g.drawRect(W - 52, 22, W - 44, 48, p); g.drawRect(W - 36, 22, W - 28, 48, p);
    }

    private void drawTouchControls(Canvas g) {
        p.setColor(0x40FFFFFF); g.drawOval(joyRect, p);
        p.setColor(0x80FFFFFF);
        float cx = joyRect.centerX(), cy = joyRect.centerY();
        if (joyDir == 0) cy -= 50; if (joyDir == 1) cx += 50;
        if (joyDir == 2) cy += 50; if (joyDir == 3) cx -= 50;
        g.drawCircle(cx, cy, 30, p);
        p.setColor(0x60FDE047); g.drawRoundRect(btnAtk, 16, 16, p);
        pText.setColor(Color.WHITE); pText.setTextSize(22); pText.setFakeBoldText(true);
        g.drawText("АТАКА", btnAtk.centerX() - 36, btnAtk.centerY() + 8, pText);
        p.setColor(0x60FF6B6B); g.drawRoundRect(btnPot, 16, 16, p);
        g.drawText("ЗЕЛЬЕ x" + player.potions, btnPot.centerX() - 52, btnPot.centerY() + 8, pText);
    }

    private void drawMenu(Canvas g) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < 40; i++) {
            int px = (int)((i * 97 + t / 30) % (W + 40)) - 20;
            int py = (i * 53) % H;
            p.setColor(Color.argb(60 + (i * 7) % 100, 100, 150, 255));
            g.drawRect(px, py, px + 3, py + 3, p);
        }
        centerText(g, "NEON DUNGEON", 64, 0xFF8CB4FF, 130);
        centerText(g, "подземелье неона", 20, Color.GRAY, 175);
        String[] items = {"ИГРАТЬ", "СКИНЫ", "ОРУЖИЕ", "ПОМОЩЬ", "ВЫХОД"};
        for (int i = 0; i < items.length; i++) {
            boolean sel = i == menuSel;
            centerText(g, (sel ? "> " : "  ") + items[i] + (sel ? " <" : "  "), 30,
                sel ? 0xFFFDE047 : Color.WHITE, 270 + i * 52);
        }
        centerText(g, "Рекорд: " + highScore + "   Монеты: " + (player != null ? player.coins : 0), 18, Color.GRAY, H - 60);
        centerText(g, "Касайся пунктов", 14, Color.DKGRAY, H - 30);
    }

    private void drawSkins(Canvas g) {
        centerText(g, "МАГАЗИН СКИНОВ", 40, 0xFF8CB4FF, 60);
        centerText(g, "Монеты: " + player.coins, 22, 0xFFFDE047, 95);
        for (int i = 0; i < Sprites.SKINS.length; i++) {
            int cx = 150 + (i % 4) * 180, cy = 150 + (i / 4) * 190;
            boolean sel = i == selectedSkin;
            p.setColor(sel ? 0xFFFDE047 : 0xFF3C4664);
            g.drawRoundRect(cx - 10, cy - 10, cx + 74, cy + 100, 12, 12, p);
            g.drawBitmap(Sprites.get("player:" + i + ":0:2"), null, new Rect(cx, cy, cx + 64, cy + 64), p);
            pText.setColor(unlocked[i] ? Color.WHITE : Color.DKGRAY);
            pText.setTextSize(22);
            g.drawText(Sprites.SKIN_NAMES[i], cx, cy + 82, pText);
            pText.setColor(unlocked[i] ? 0xFF50C8FF : 0xFFFDE047);
            g.drawText(unlocked[i] ? "Куплено" : Sprites.SKIN_PRICES[i] + " монет", cx, cy + 100, pText);
        }
        centerText(g, "Коснись скина — купить/выбрать", 16, Color.GRAY, H - 40);
    }

    private void drawWeaponShop(Canvas g) {
        centerText(g, "ОРУЖЕЙНАЯ", 40, 0xFF8CB4FF, 60);
        centerText(g, "Монеты: " + player.coins, 22, 0xFFFDE047, 95);
        for (int i = 0; i < weapons.length; i++) {
            int y = 140 + i * 80;
            boolean sel = i == currentWeapon;
            p.setColor(sel ? 0xFFFDE047 : 0xFF3C4664);
            g.drawRoundRect(100, y, W - 100, y + 68, 12, 12, p);
            g.drawBitmap(Sprites.get("player:0:0:" + i), null, new Rect(120, y + 2, 184, y + 66), p);
            pText.setColor(Color.WHITE); pText.setTextSize(26); pText.setFakeBoldText(true);
            g.drawText(weapons[i].name, 200, y + 30, pText);
            pText.setColor(Color.LTGRAY); pText.setTextSize(20); pText.setFakeBoldText(false);
            g.drawText("Урон " + weapons[i].dmg + "  Скорость " + (60 / weapons[i].cooldown * 10) / 10.0 + "/с  Дальность " + weapons[i].range
                + (weapons[i].isGun ? "  [дальнобойное]" : ""), 200, y + 56, pText);
            pText.setColor(ownedWeapons[i] ? 0xFF50C8FF : 0xFFFDE047);
            g.drawText(ownedWeapons[i] ? (sel ? "Выбрано" : "Куплено") : weapons[i].price + " монет", W - 280, y + 40, pText);
        }
        centerText(g, "Коснись оружия — купить/выбрать", 16, Color.GRAY, H - 20);
    }

    private void drawHelp(Canvas g) {
        centerText(g, "ПОМОЩЬ", 40, 0xFF8CB4FF, 70);
        String[] lines = {
            "Цель: спустись как можно глубже в подземелье.",
            "Найди КЛЮЧ (или убей босса на 5-м этаже),",
            "чтобы открыть дверь на следующий этаж.",
            "",
            "Джойстик слева — движение, справа — атака и зелье",
            "Покупай скины и оружие за монеты в меню.",
            "Чем дороже оружие — тем сильнее убийство!",
            "",
            "Монстры качаются перед укусом: отходят и набрасываются.",
            "Шипы наносят урон. С каждым этажом враги сильнее.",
            "Смерть — конец забега. Рекорд сохраняется."
        };
        pText.setColor(Color.LTGRAY); pText.setTextSize(24);
        for (int i = 0; i < lines.length; i++) g.drawText(lines[i], 60, 130 + i * 38, pText);
        centerText(g, "Коснись — назад", 16, Color.GRAY, H - 25);
    }

    private void centerText(Canvas g, String s, int size, int color, int y) {
        pText.setColor(color); pText.setTextSize(size); pText.setFakeBoldText(true);
        float w = pText.measureText(s);
        g.drawText(s, (W - w) / 2, y, pText);
    }

    // ---------------- сенсорный ввод ----------------
    public void onTouch(MotionEvent e) {
        float x = e.getX() * W / viewW, y = e.getY() * H / viewH;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int idx = e.getActionIndex();
            handleTap(x, y, e.getPointerId(idx));
        } else if (action == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                if (e.getPointerId(i) == joyPointer) {
                    float px = e.getX(i) * W / viewW, py = e.getY(i) * H / viewH;
                    updateJoy(px, py);
                }
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            int idx = e.getActionIndex();
            if (e.getPointerId(idx) == joyPointer) { joyPointer = -1; joyDir = -1; keys[0]=keys[1]=keys[2]=keys[3]=false; }
        }
    }

    private void handleTap(float x, float y, int pid) {
        if (state == 1) {
            if (joyRect.contains(x, y)) { joyPointer = pid; updateJoy(x, y); return; }
            if (btnAtk.contains(x, y)) { keys[4] = true; return; }
            if (btnPot.contains(x, y)) { keys[5] = true; return; }
            if (btnPause.contains(x, y)) { state = 2; return; }
        } else if (state == 2) { state = 1; }
        else if (state == 3) { seed = System.currentTimeMillis(); startGame(); }
        else if (state == 4) { nextLevel(); }
        else if (state == 0) {
            if (y > 245 && y < 520) menuSel = Math.max(0, Math.min(4, (int)((y - 260) / 52)));
            switch (menuSel) {
                case 0: startGame(); break;
                case 1: state = 5; break;
                case 2: state = 7; break;
                case 3: state = 6; break;
                case 4: saveGame(); android.os.Process.killProcess(android.os.Process.myPid()); break;
            }
        } else if (state == 5) {
            for (int i = 0; i < Sprites.SKINS.length; i++) {
                int cx = 150 + (i % 4) * 180, cy = 150 + (i / 4) * 190;
                if (x > cx - 15 && x < cx + 80 && y > cy - 15 && y < cy + 105) {
                    selectedSkin = i;
                    if (unlocked[i]) { saveGame(); state = 0; }
                    else if (player.coins >= Sprites.SKIN_PRICES[i]) {
                        player.coins -= Sprites.SKIN_PRICES[i];
                        unlocked[i] = true;
                        saveGame();
                        audio.sfxBuy();
                    } else audio.sfxHit();
                }
            }
            if (y > H - 70) state = 0;
        } else if (state == 7) {
            for (int i = 0; i < weapons.length; i++) {
                int wy = 140 + i * 80;
                if (x > 100 && x < W - 100 && y > wy && y < wy + 68) {
                    if (ownedWeapons[i]) { currentWeapon = i; saveGame(); }
                    else if (player.coins >= weapons[i].price) {
                        player.coins -= weapons[i].price;
                        ownedWeapons[i] = true;
                        currentWeapon = i;
                        saveGame();
                        audio.sfxBuy();
                    } else audio.sfxHit();
                }
            }
            if (y > H - 50) state = 0;
        } else if (state == 6) { state = 0; }
    }

    private void updateJoy(float x, float y) {
        float cx = joyRect.centerX(), cy = joyRect.centerY();
        float dx = x - cx, dy = y - cy;
        keys[0]=keys[1]=keys[2]=keys[3]=false;
        if (Math.hypot(dx, dy) < 15) { joyDir = -1; return; }
        if (Math.abs(dx) > Math.abs(dy)) joyDir = dx > 0 ? 1 : 3;
        else joyDir = dy > 0 ? 2 : 0;
        keys[joyDir] = true;
    }

    // ---------------- сохранения ----------------
    private void saveGame() {
        if (player != null && player.score > highScore) highScore = player.score;
        SharedPreferences.Editor ed = prefs.edit();
        ed.putInt("high", highScore);
        StringBuilder sb = new StringBuilder();
        for (boolean b : unlocked) sb.append(b ? '1' : '0');
        ed.putString("skins", sb.toString());
        sb = new StringBuilder();
        for (boolean b : ownedWeapons) sb.append(b ? '1' : '0');
        ed.putString("weapons", sb.toString());
        ed.putInt("weapon", currentWeapon);
        ed.putInt("skin", selectedSkin);
        ed.putInt("coins", player != null ? player.coins : 0);
        ed.apply();
    }
    private void loadSave() {
        highScore = prefs.getInt("high", 0);
        String u = prefs.getString("skins", "1");
        for (int i = 0; i < Math.min(u.length(), unlocked.length); i++) unlocked[i] = u.charAt(i) == '1';
        String w = prefs.getString("weapons", "101000");
        for (int i = 0; i < Math.min(w.length(), ownedWeapons.length); i++) ownedWeapons[i] = w.charAt(i) == '1';
        currentWeapon = prefs.getInt("weapon", 2);
        selectedSkin = prefs.getInt("skin", 0);
    }
}
