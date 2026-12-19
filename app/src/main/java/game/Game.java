package game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/** Логика и отрисовка игры (Android-версия). Виртуальные координаты 960x640. */
public class Game {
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
    private int deathTimer = 0;
    private boolean[] unlocked;
    private int highScore = 0;
    private final File saveFile;
    private final Runnable quit;

    // touch
    private int joyId = -1;
    private float joyOx, joyOy, joyX, joyY;
    private static final float JOY_R = 70f;
    private static final float[] ATK = {850, 500, 68};
    private static final float[] POT = {712, 560, 46};
    private static final float[] PAUSE = {915, 100, 30};

    // paints
    private final Paint fill = new Paint();
    private final Paint stroke = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmp = new Paint();
    private final RectF rf = new RectF();

    public Game(Context ctx, Runnable quit) {
        this.quit = quit;
        saveFile = new File(ctx.getFilesDir(), "save.txt");
        audio = new AudioEngine();
        seed = System.currentTimeMillis();
        unlocked = new boolean[Sprites.SKINS.length];
        unlocked[0] = true;
        loadSave();
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2);
        stroke.setAntiAlias(true);
        fill.setAntiAlias(false);
        bmp.setFilterBitmap(false);
        text.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    public void addShake(int s) { shake = Math.max(shake, s); }

    public void startGame() {
        dungeon = new Dungeon(1, seed);
        player = new Entity("player", dungeon.startX * 32 + 16, dungeon.startY * 32 + 16);
        player.skin = selectedSkin;
        entities = dungeon.spawnEnemies();
        entities.add(player);
        clearInput();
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
        audio.sfxDoor();
        clearInput();
        state = 1;
    }

    private void clearInput() {
        for (int i = 0; i < keys.length; i++) keys[i] = false;
        joyId = -1;
    }

    public void update() {
        if (state != 1) return;
        for (Entity e : new ArrayList<>(entities)) e.update(dungeon, entities, audio, this);
        for (int i = entities.size() - 1; i >= 0; i--) {
            Entity e = entities.get(i);
            if (e.dead && !e.type.equals("player")) entities.remove(i);
        }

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
                if (!bossAlive) { player.score += 500; saveGame(); clearInput(); state = 4; }
            } else if (player.hasKey || dungeon.doorOpen) {
                saveGame(); clearInput(); state = 4;
            }
        }
        if (keys[5] && player.potions > 0 && player.hp < player.maxHp) {
            player.potions--; player.hp = Math.min(player.maxHp, player.hp + 40);
            audio.sfxPickup();
        }
        keys[5] = false;
        if (player.dead) { deathTimer = 0; saveGame(); clearInput(); state = 3; audio.sfxExplode(); addShake(15); }
        if (shake > 0) shake--;
    }

    private void unlockSkin() {
        for (int i = 0; i < unlocked.length; i++)
            if (!unlocked[i]) { unlocked[i] = true; audio.sfxLevelUp(); return; }
    }

    // ---------- рисование ----------
    private void rect(Canvas c, int color, float x, float y, float w, float h) {
        fill.setColor(color);
        c.drawRect(x, y, x + w, y + h, fill);
    }

    private void img(Canvas c, Bitmap b, float x, float y) { c.drawBitmap(b, x, y, bmp); }

    private void str(Canvas c, String s, float size, int color, float x, float y, Paint.Align a) {
        text.setTextSize(size);
        text.setColor(color);
        text.setTextAlign(a);
        c.drawText(s, x, y, text);
    }

    private void centerText(Canvas c, String s, float size, int color, float y) {
        str(c, s, size, color, W / 2f, y, Paint.Align.CENTER);
    }

    private void button(Canvas c, String label, float cx, float cy) {
        rf.set(cx - 150, cy - 27, cx + 150, cy + 27);
        fill.setColor(Color.argb(200, 40, 52, 90));
        c.drawRoundRect(rf, 12, 12, fill);
        stroke.setColor(Color.rgb(140, 180, 255));
        c.drawRoundRect(rf, 12, 12, stroke);
        str(c, label, 24, Color.WHITE, cx, cy + 8, Paint.Align.CENTER);
    }

    private boolean hitBtn(float x, float y, float cx, float cy) {
        return Math.abs(x - cx) <= 150 && Math.abs(y - cy) <= 27;
    }

    private boolean hitCircle(float x, float y, float[] c) {
        return Math.hypot(x - c[0], y - c[1]) <= c[2];
    }

    public void render(Canvas c, int vw, int vh) {
        c.drawColor(Color.BLACK);
        float scale = Math.min(vw / (float) W, vh / (float) H);
        float ox = (vw - W * scale) / 2f, oy = (vh - H * scale) / 2f;
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);
        c.clipRect(0, 0, W, H);

        fill.setShader(new LinearGradient(0, 0, 0, H, Color.rgb(10, 12, 24), Color.rgb(20, 16, 40), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, fill);
        fill.setShader(null);

        switch (state) {
            case 0: drawMenu(c); break;
            case 5: drawSkinSelect(c); break;
            case 6: drawHelp(c); break;
            default: drawGame(c); break;
        }
        c.restore();
    }

    private void drawGame(Canvas c) {
        if (dungeon == null) return;
        int camX = (int) player.x - W / 2, camY = (int) player.y - H / 2;
        if (shake > 0) {
            camX += (int)(Math.random() * shake * 2 - shake);
            camY += (int)(Math.random() * shake * 2 - shake);
        }
        camX = Math.max(0, Math.min(dungeon.w * 32 - W, camX));
        camY = Math.max(0, Math.min(dungeon.h * 32 - H, camY));

        for (int x = 0; x < dungeon.w; x++)
            for (int y = 0; y < dungeon.h; y++) {
                int t = dungeon.tiles[x][y];
                int sx = x * 32 - camX, sy = y * 32 - camY;
                if (sx < -32 || sy < -32 || sx > W || sy > H) continue;
                if (t == 0) img(c, Sprites.get("wall"), sx, sy);
                else {
                    img(c, Sprites.get("floor"), sx, sy);
                    switch (t) {
                        case 2: img(c, Sprites.get("spike"), sx, sy); break;
                        case 3:
                            if (!dungeon.bossLevel && !player.hasKey) {
                                rect(c, Color.rgb(120, 60, 20), sx + 8, sy + 4, 16, 26);
                                rect(c, Color.YELLOW, sx + 14, sy + 14, 4, 6);
                            } else img(c, Sprites.get("door"), sx, sy);
                            break;
                        case 4: img(c, Sprites.get("chest"), sx, sy); break;
                        case 5: img(c, Sprites.get("coin"), sx, sy); break;
                        case 6: img(c, Sprites.get("potion"), sx, sy); break;
                        case 7: img(c, Sprites.get("key"), sx, sy); break;
                        case 8: img(c, Sprites.get("heart"), sx, sy); break;
                    }
                }
            }

        boolean moving = keys[0] || keys[1] || keys[2] || keys[3];
        for (Entity e : entities) {
            int sx = (int) e.x - camX - 16, sy = (int) e.y - camY - 16;
            if (sx < -40 || sy < -40 || sx > W + 40 || sy > H + 40) continue;
            Bitmap b;
            if (e.type.equals("player")) {
                int f = e.attackCd > 12 ? 3 : (e.animTimer < 4 && moving) ? e.frame + 1 : 0;
                b = Sprites.get("player:" + e.skin + ":" + f);
            }
            else if (e.type.equals("boss")) b = Sprites.get("boss:" + e.frame);
            else if (e.type.equals("fireball")) b = Sprites.get("fireball");
            else b = Sprites.get(e.type + ":" + e.frame);
            int alpha = 255;
            if (e.hurtTimer > 0) alpha = 128;
            if (e.iframes > 0 && e.type.equals("player") && e.iframes % 4 < 2) alpha = 77;
            bmp.setAlpha(alpha);
            img(c, b, sx, sy);
            bmp.setAlpha(255);
            if (!e.type.equals("player") && !e.type.equals("fireball") && e.hp < e.maxHp) {
                rect(c, Color.DKGRAY, sx, sy - 6, 32, 4);
                rect(c, Color.RED, sx, sy - 6, (float)(32.0 * e.hp / e.maxHp), 4);
            }
        }

        drawHUD(c);
        if (state == 1) drawTouchControls(c);

        if (state == 2) {
            rect(c, Color.argb(180, 0, 0, 0), 0, 0, W, H);
            centerText(c, "ПАУЗА", 64, Color.WHITE, H / 2f - 80);
            button(c, "Продолжить", W / 2f, 300);
            button(c, audio.isMusicOn() ? "Музыка: вкл" : "Музыка: выкл", W / 2f, 370);
            button(c, "В меню", W / 2f, 440);
        }
        if (state == 3) {
            deathTimer++;
            rect(c, Color.argb(Math.min(200, deathTimer * 3), 80, 0, 0), 0, 0, W, H);
            centerText(c, "ВЫ ПОГИБЛИ", 56, Color.RED, H / 2f - 60);
            centerText(c, "Уровень: " + dungeon.level + "   Счёт: " + player.score, 24, Color.WHITE, H / 2f);
            button(c, "Заново", W / 2f, 380);
            button(c, "В меню", W / 2f, 450);
        }
        if (state == 4) {
            rect(c, Color.argb(170, 0, 0, 0), 0, 0, W, H);
            centerText(c, dungeon.bossLevel ? "БОСС ПОВЕРЖЕН!" : "УРОВЕНЬ ПРОЙДЕН!", 48, Color.rgb(253, 224, 71), H / 2f - 60);
            centerText(c, "Счёт: " + player.score + "   Монеты: " + player.coins + "   Герой: " + player.level + " ур.", 22, Color.WHITE, H / 2f);
            button(c, "Дальше", W / 2f, 380);
            button(c, "В меню", W / 2f, 450);
        }
    }

    private void drawHUD(Canvas c) {
        rect(c, Color.argb(150, 0, 0, 0), 0, 0, W, 56);
        rect(c, Color.DKGRAY, 16, 14, 220, 18);
        rect(c, player.hp > player.maxHp * 0.3 ? Color.rgb(220, 60, 60) : Color.RED, 16, 14,
                (float)(220.0 * Math.max(0, player.hp) / player.maxHp), 18);
        stroke.setColor(Color.WHITE);
        c.drawRect(16, 14, 236, 32, stroke);
        str(c, "HP " + Math.max(0, player.hp) + "/" + player.maxHp, 14, Color.WHITE, 22, 28, Paint.Align.LEFT);
        rect(c, Color.DKGRAY, 16, 38, 220, 8);
        rect(c, Color.rgb(80, 200, 255), 16, 38, (float)(220.0 * player.xp / (player.level * 60)), 8);
        str(c, "Ур. " + player.level, 14, Color.WHITE, 244, 46, Paint.Align.LEFT);
        img(c, Sprites.get("coin"), 300, 12);
        str(c, "" + player.coins, 14, Color.WHITE, 336, 28, Paint.Align.LEFT);
        img(c, Sprites.get("potion"), 400, 12);
        str(c, "x" + player.potions, 14, Color.WHITE, 436, 28, Paint.Align.LEFT);
        if (player.hasKey) { img(c, Sprites.get("key"), 500, 12); str(c, "Ключ!", 14, Color.WHITE, 536, 28, Paint.Align.LEFT); }
        str(c, "Счёт: " + player.score, 14, Color.WHITE, 620, 28, Paint.Align.LEFT);
        str(c, "Этаж: " + dungeon.level + (dungeon.bossLevel ? " (БОСС)" : ""), 14, Color.WHITE, 780, 28, Paint.Align.LEFT);
    }

    private void drawTouchControls(Canvas c) {
        // пауза
        fill.setColor(Color.argb(110, 255, 255, 255));
        c.drawCircle(PAUSE[0], PAUSE[1], PAUSE[2], fill);
        rect(c, Color.argb(220, 20, 20, 40), PAUSE[0] - 9, PAUSE[1] - 11, 6, 22);
        rect(c, Color.argb(220, 20, 20, 40), PAUSE[0] + 3, PAUSE[1] - 11, 6, 22);
        // атака
        fill.setColor(keys[4] ? Color.argb(170, 253, 224, 71) : Color.argb(100, 253, 224, 71));
        c.drawCircle(ATK[0], ATK[1], ATK[2], fill);
        str(c, "АТАКА", 18, Color.argb(230, 20, 20, 40), ATK[0], ATK[1] + 6, Paint.Align.CENTER);
        // зелье
        fill.setColor(Color.argb(110, 239, 68, 68));
        c.drawCircle(POT[0], POT[1], POT[2], fill);
        str(c, "ЗЕЛЬЕ", 14, Color.WHITE, POT[0], POT[1] + 5, Paint.Align.CENTER);
        // джойстик
        if (joyId >= 0) {
            fill.setColor(Color.argb(60, 255, 255, 255));
            c.drawCircle(joyOx, joyOy, JOY_R, fill);
            float dx = joyX - joyOx, dy = joyY - joyOy;
            float d = (float) Math.hypot(dx, dy);
            if (d > JOY_R) { dx *= JOY_R / d; dy *= JOY_R / d; }
            fill.setColor(Color.argb(150, 140, 180, 255));
            c.drawCircle(joyOx + dx, joyOy + dy, 32, fill);
        } else {
            fill.setColor(Color.argb(35, 255, 255, 255));
            c.drawCircle(150, 500, JOY_R, fill);
            str(c, "двигайся здесь", 14, Color.argb(120, 255, 255, 255), 150, 505, Paint.Align.CENTER);
        }
    }

    private void drawMenu(Canvas c) {
        for (int i = 0; i < 40; i++) {
            int px = (int)((i * 97 + System.currentTimeMillis() / 30) % (W + 40)) - 20;
            int py = (i * 53) % H;
            rect(c, Color.argb(60 + (i * 7) % 100, 100, 150, 255), px, py, 3, 3);
        }
        centerText(c, "NEON DUNGEON", 64, Color.rgb(140, 180, 255), 140);
        centerText(c, "подземелье неона", 20, Color.GRAY, 185);
        String[] items = {"ИГРАТЬ", "СКИНЫ", "ПОМОЩЬ", "ВЫХОД"};
        for (int i = 0; i < items.length; i++) button(c, items[i], W / 2f, 300 + i * 70);
        centerText(c, "Рекорд: " + highScore, 18, Color.GRAY, H - 40);
    }

    private void drawSkinSelect(Canvas c) {
        centerText(c, "ВЫБОР СКИНА", 40, Color.rgb(140, 180, 255), 70);
        String[] names = {"Рыцарь", "Демон", "Лучник", "Маг", "Варвар", "Паладин", "Ледяной", "Неон"};
        for (int i = 0; i < Sprites.SKINS.length; i++) {
            int cx = 150 + (i % 4) * 180, cy = 160 + (i / 4) * 190;
            boolean sel = i == selectedSkin;
            rf.set(cx - 10, cy - 10, cx + 74, cy + 100);
            fill.setColor(sel ? Color.rgb(253, 224, 71) : Color.rgb(60, 70, 100));
            c.drawRoundRect(rf, 12, 12, fill);
            rf.set(cx, cy, cx + 64, cy + 64);
            c.drawBitmap(Sprites.get("player:" + i + ":0"), null, rf, bmp);
            str(c, unlocked[i] ? names[i] : "???", 13, unlocked[i] ? Color.WHITE : Color.DKGRAY, cx, cy + 82, Paint.Align.LEFT);
        }
        centerText(c, "Тап по скину — выбрать, второй тап — подтвердить", 16, Color.GRAY, 530);
        centerText(c, "Новые скины открываются в сундуках", 14, Color.GRAY, 555);
        button(c, "Назад", W / 2f, 600);
    }

    private void drawHelp(Canvas c) {
        centerText(c, "ПОМОЩЬ", 40, Color.rgb(140, 180, 255), 80);
        String[] lines = {
            "Цель: спустись как можно глубже в подземелье.",
            "Найди КЛЮЧ (или убей босса на 5-м этаже),",
            "чтобы открыть дверь на следующий этаж.",
            "",
            "Левая половина экрана — джойстик (двигайся).",
            "АТАКА — удар мечом (можно удерживать).",
            "ЗЕЛЬЕ — выпить зелье лечения.",
            "Кнопка || — пауза. Кнопка Назад — пауза/меню.",
            "",
            "Сундуки дают монеты, зелья и открывают скины.",
            "Шипы наносят урон. Враги сильнее на глубине.",
            "Смерть — конец забега. Рекорд сохраняется."
        };
        for (int i = 0; i < lines.length; i++)
            str(c, lines[i], 18, Color.LTGRAY, 100, 140 + i * 32, Paint.Align.LEFT);
        centerText(c, "Тап — назад", 16, Color.GRAY, H - 30);
    }

    // ---------- сохранения ----------
    private void saveGame() {
        if (player != null && player.score > highScore) highScore = player.score;
        try (PrintWriter pw = new PrintWriter(new FileWriter(saveFile))) {
            pw.println(highScore);
            for (boolean b : unlocked) pw.print(b ? "1" : "0");
            pw.println();
            pw.println(selectedSkin);
        } catch (Exception ignored) {}
    }

    private void loadSave() {
        if (!saveFile.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(saveFile))) {
            highScore = Integer.parseInt(br.readLine().trim());
            String u = br.readLine();
            for (int i = 0; i < Math.min(u.length(), unlocked.length); i++) unlocked[i] = u.charAt(i) == '1';
            selectedSkin = Integer.parseInt(br.readLine().trim());
            if (selectedSkin < 0 || selectedSkin >= unlocked.length || !unlocked[selectedSkin]) selectedSkin = 0;
        } catch (Exception ignored) {}
    }

    // ---------- жизненный цикл ----------
    public void onPause() {
        if (state == 1) { clearInput(); state = 2; }
        saveGame();
        audio.setPaused(true);
    }

    public void onResume() { audio.setPaused(false); }

    public void onDestroy() { audio.stop(); }

    public void back() {
        switch (state) {
            case 1: clearInput(); state = 2; break;
            case 2: case 3: case 4: saveGame(); state = 0; break;
            case 5: leaveSkins(); break;
            case 6: state = 0; break;
            default: saveGame(); quit.run(); break;
        }
    }

    private void leaveSkins() {
        if (!unlocked[selectedSkin]) selectedSkin = 0;
        saveGame();
        state = 0;
    }

    // ---------- ввод (виртуальные координаты) ----------
    /** x, y — в виртуальных координатах 960x640 */
    public void touch(MotionEvent e, float scale, float ox, float oy) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        boolean isDown = action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN;
        boolean allUp = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
        int upIdx = action == MotionEvent.ACTION_POINTER_UP ? idx : -1;

        if (isDown) {
            float x = (e.getX(idx) - ox) / scale, y = (e.getY(idx) - oy) / scale;
            if (state == 1) {
                if (hitCircle(x, y, PAUSE)) { clearInput(); state = 2; return; }
                if (hitCircle(x, y, POT)) keys[5] = true;
                else if (!hitCircle(x, y, ATK) && x < 520 && joyId < 0) {
                    joyId = e.getPointerId(idx);
                    joyOx = x; joyOy = y; joyX = x; joyY = y;
                }
            } else {
                tap(x, y);
                return;
            }
        }

        if (state != 1) return;

        if (allUp) {
            for (int i = 0; i < 5; i++) keys[i] = false;
            joyId = -1;
            return;
        }

        boolean atk = false;
        boolean joyAlive = false;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i == upIdx) continue;
            float x = (e.getX(i) - ox) / scale, y = (e.getY(i) - oy) / scale;
            if (e.getPointerId(i) == joyId) { joyAlive = true; joyX = x; joyY = y; }
            else if (hitCircle(x, y, ATK)) atk = true;
        }
        if (!joyAlive) joyId = -1;
        keys[4] = atk;
        float th = JOY_R * 0.3f;
        if (joyId >= 0) {
            float dx = joyX - joyOx, dy = joyY - joyOy;
            keys[0] = dy < -th; keys[2] = dy > th;
            keys[3] = dx < -th; keys[1] = dx > th;
        } else {
            keys[0] = keys[1] = keys[2] = keys[3] = false;
        }
    }

    private void tap(float x, float y) {
        switch (state) {
            case 0:
                for (int i = 0; i < 4; i++) {
                    if (!hitBtn(x, y, W / 2f, 300 + i * 70)) continue;
                    if (i == 0) startGame();
                    else if (i == 1) state = 5;
                    else if (i == 2) state = 6;
                    else { saveGame(); quit.run(); }
                    return;
                }
                break;
            case 2:
                if (hitBtn(x, y, W / 2f, 300)) { clearInput(); state = 1; }
                else if (hitBtn(x, y, W / 2f, 370)) audio.toggleMusic();
                else if (hitBtn(x, y, W / 2f, 440)) { saveGame(); state = 0; }
                break;
            case 3:
                if (deathTimer < 30) break;
                if (hitBtn(x, y, W / 2f, 380)) { seed = System.currentTimeMillis(); startGame(); }
                else if (hitBtn(x, y, W / 2f, 450)) { saveGame(); state = 0; }
                break;
            case 4:
                if (hitBtn(x, y, W / 2f, 380)) nextLevel();
                else if (hitBtn(x, y, W / 2f, 450)) { saveGame(); state = 0; }
                break;
            case 5:
                if (hitBtn(x, y, W / 2f, 600)) { leaveSkins(); return; }
                for (int i = 0; i < Sprites.SKINS.length; i++) {
                    int cx = 150 + (i % 4) * 180, cy = 160 + (i / 4) * 190;
                    if (x < cx - 10 || x > cx + 74 || y < cy - 10 || y > cy + 100) continue;
                    if (i == selectedSkin) {
                        if (unlocked[i]) leaveSkins(); else audio.sfxHit();
                    } else selectedSkin = i;
                    return;
                }
                break;
            case 6:
                state = 0;
                break;
        }
    }
}
