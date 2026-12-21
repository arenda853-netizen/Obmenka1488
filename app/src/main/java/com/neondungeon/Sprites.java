package com.neondungeon;

import android.graphics.*;
import java.util.HashMap;
import java.util.Map;

/** Высококачественные векторные спрайты 64x64 с градиентами и сглаживанием. */
public class Sprites {
    public static final int TILE = 64;      // внутреннее разрешение спрайта
    public static final int DRAW = 32;      // размер на экране
    private static Map<String, Bitmap> cache = new HashMap<>();

    public static final int[][] SKINS = {
        {0x3B82F6, 0x1E3A8A, 0x93C5FD, 0xFDE047}, // Рыцарь
        {0xEF4444, 0x7F1D1D, 0xFCA5A5, 0xFDE047}, // Демон
        {0x22C55E, 0x14532D, 0x86EFAC, 0xFDE047}, // Лучник
        {0xA855F7, 0x581C87, 0xD8B4FE, 0xFDE047}, // Маг
        {0xF97316, 0x7C2D12, 0xFDBA74, 0xFDE047}, // Варвар
        {0xEAB308, 0x713F12, 0xFDE047, 0xFFFFFF}, // Паладин
        {0x06B6D4, 0x164E63, 0x67E8F9, 0xFDE047}, // Ледяной
        {0xEC4899, 0x831843, 0xF9A8D4, 0xFDE047}, // Неон
    };
    public static final String[] SKIN_NAMES = {"Рыцарь","Демон","Лучник","Маг","Варвар","Паладин","Ледяной","Неон"};
    public static final int[] SKIN_PRICES = {0, 150, 300, 500, 800, 1200, 1800, 2500};

    public static Bitmap get(String key) {
        Bitmap img = cache.get(key);
        if (img != null) return img;
        img = generate(key);
        cache.put(key, img);
        return img;
    }

    private static Bitmap generate(String key) {
        Bitmap img = Bitmap.createBitmap(TILE, TILE, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(img);
        cv.scale(2, 2); // рисуем в 32x32 логических координат, битмап 64x64
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        String[] parts = key.split(":");
        String type = parts[0];

        switch (type) {
            case "player": {
                int skin = Integer.parseInt(parts[1]);
                int frame = Integer.parseInt(parts[2]);
                int weapon = parts.length > 3 ? Integer.parseInt(parts[3]) : 2;
                drawPlayer(cv, p, skin, frame, weapon);
                break;
            }
            case "slime": drawSlime(cv, p, Integer.parseInt(parts[1])); break;
            case "bat": drawBat(cv, p, Integer.parseInt(parts[1])); break;
            case "skeleton": drawSkeleton(cv, p); break;
            case "boss": drawBoss(cv, p, Integer.parseInt(parts[1])); break;
            case "coin": drawCoin(cv, p); break;
            case "potion": drawPotion(cv, p); break;
            case "chest": drawChest(cv, p); break;
            case "door": drawDoor(cv, p); break;
            case "wall": drawWall(cv, p); break;
            case "floor": drawFloor(cv, p); break;
            case "spike": drawSpike(cv, p); break;
            case "heart": drawHeart(cv, p); break;
            case "key": drawKey(cv, p); break;
            case "fireball": drawFireball(cv, p); break;
            case "muzzle": drawMuzzle(cv, p); break;
            case "bullet": drawBullet(cv, p); break;
            default: p.setColor(0xFFFF00FF); cv.drawRect(0, 0, 32, 32, p);
        }
        return img;
    }

    // ============ ПЕРСОНАЖИ ============
    private static void drawPlayer(Canvas cv, Paint p, int skin, int frame, int weapon) {
        int[] pal = SKINS[skin % SKINS.length];
        int c = pal[0], d = pal[1], l = pal[2], a = pal[3];
        boolean attacking = frame == 3;

        // тень
        p.setColor(0x40000000);
        cv.drawOval(new RectF(8, 27, 24, 31), p);

        // ноги с анимацией ходьбы
        float legOff = frame == 1 ? 2 : frame == 2 ? -2 : 0;
        p.setColor(d);
        cv.drawRoundRect(new RectF(11, 22 + legOff, 15, 29), 2, 2, p);
        cv.drawRoundRect(new RectF(17, 22 - legOff, 21, 29), 2, 2, p);

        // тело (градиент)
        Shader bodyGrad = new LinearGradient(0, 12, 0, 24, c, d, Shader.TileMode.CLAMP);
        p.setShader(bodyGrad);
        cv.drawRoundRect(new RectF(9, 12, 23, 24), 4, 4, p);
        p.setShader(null);

        // голова
        Shader headGrad = new LinearGradient(0, 6, 0, 14, l, c, Shader.TileMode.CLAMP);
        p.setShader(headGrad);
        cv.drawRoundRect(new RectF(10, 5, 22, 14), 5, 5, p);
        p.setShader(null);
        // глаза (блики)
        p.setColor(0xFF111111);
        cv.drawCircle(13.5f, 9.5f, 1.4f, p);
        cv.drawCircle(18.5f, 9.5f, 1.4f, p);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(14, 9, 0.5f, p);
        cv.drawCircle(19, 9, 0.5f, p);

        // руки
        p.setColor(l);
        cv.drawRoundRect(new RectF(5, 13, 9, 21), 2, 2, p);
        cv.drawRoundRect(new RectF(23, 13, 27, 21), 2, 2, p);

        // оружие
        drawWeapon(cv, p, weapon, attacking, a);
    }

    private static void drawWeapon(Canvas cv, Paint p, int weapon, boolean attacking, int accent) {
        p.setStrokeWidth(2.5f);
        switch (weapon) {
            case 0: // кулаки
                p.setColor(accent);
                if (attacking) {
                    cv.drawCircle(27, 14, 3.5f, p);
                    cv.drawCircle(5, 14, 3.5f, p);
                } else {
                    cv.drawCircle(7, 20, 2.5f, p);
                    cv.drawCircle(25, 20, 2.5f, p);
                }
                break;
            case 1: // нож
                p.setColor(0xFFCCCCCC);
                if (attacking) {
                    cv.drawLine(24, 15, 31, 15, p);
                    p.setColor(accent); cv.drawCircle(30, 15, 2, p);
                } else {
                    cv.drawLine(25, 18, 25, 28, p);
                    p.setColor(accent); cv.drawLine(23, 27, 27, 27, p);
                }
                break;
            case 2: // меч
                p.setColor(0xFFDDDDDD);
                if (attacking) {
                    cv.drawLine(24, 14, 31, 14, p);
                    p.setColor(accent);
                    cv.drawLine(29, 11, 29, 17, p);
                } else {
                    cv.drawLine(26, 16, 26, 29, p);
                    p.setColor(accent);
                    cv.drawLine(23, 27, 29, 27, p);
                }
                break;
            case 3: // пистолет
                p.setColor(0xFF555555);
                if (attacking) {
                    cv.drawRect(new RectF(22, 12, 31, 16), p);
                    p.setColor(accent);
                    cv.drawRect(new RectF(29, 10, 32, 13), p);
                } else {
                    cv.drawRect(new RectF(23, 13, 31, 17), p);
                    p.setColor(0xFF333333);
                    cv.drawRect(new RectF(24, 17, 27, 22), p);
                }
                break;
            case 4: // коса
                p.setColor(0xFF92400E);
                cv.drawLine(26, 12, 26, 29, p);
                p.setColor(0xFFDDDDDD);
                if (attacking) {
                    cv.drawArc(new RectF(20, 6, 32, 16), 180, 120, false, p);
                } else {
                    cv.drawArc(new RectF(20, 8, 32, 18), 270, 120, false, p);
                }
                break;
            case 5: // автомат
                p.setColor(0xFF222222);
                if (attacking) {
                    cv.drawRect(new RectF(20, 11, 32, 16), p);
                    p.setColor(accent);
                    cv.drawRect(new RectF(30, 12, 32, 15), p);
                } else {
                    cv.drawRect(new RectF(21, 12, 32, 17), p);
                    p.setColor(0xFF111111);
                    cv.drawRect(new RectF(24, 17, 28, 23), p);
                }
                break;
        }
    }

    private static void drawSlime(Canvas cv, Paint p, int frame) {
        float h = frame == 1 ? 2 : 0;
        // тень
        p.setColor(0x40000000);
        cv.drawOval(new RectF(7, 26, 25, 30), p);
        // тело с градиентом
        Shader g = new RadialGradient(16, 18 - h, 12, 0xFF86EFAC, 0xFF166534, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(7, 13 - h, 25, 28), 8, 8, p);
        p.setShader(null);
        // глаза
        p.setColor(0xFF111111);
        cv.drawCircle(12, 18 - h, 1.8f, p);
        cv.drawCircle(20, 18 - h, 1.8f, p);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(12.5f, 17.5f - h, 0.6f, p);
        cv.drawCircle(20.5f, 17.5f - h, 0.6f, p);
        // рот
        p.setColor(0xFF14532D);
        cv.drawLine(13, 23 - h, 19, 23 - h, p);
    }

    private static void drawBat(Canvas cv, Paint p, int frame) {
        float wing = frame == 1 ? 3 : 0;
        // тень
        p.setColor(0x40000000);
        cv.drawOval(new RectF(10, 26, 22, 30), p);
        // крылья
        p.setColor(0xFF4C1D95);
        Path wl = new Path();
        wl.moveTo(14, 16); wl.lineTo(3, 12 - wing); wl.lineTo(5, 20 + wing); wl.close();
        cv.drawPath(wl, p);
        Path wr = new Path();
        wr.moveTo(18, 16); wr.lineTo(29, 12 - wing); wr.lineTo(27, 20 + wing); wr.close();
        cv.drawPath(wr, p);
        // тело
        Shader g = new RadialGradient(16, 16, 8, 0xFFA78BFA, 0xFF6D28D9, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawCircle(16, 16, 6, p);
        p.setShader(null);
        // глаза
        p.setColor(0xFFFDE047);
        cv.drawCircle(13.5f, 15, 1.5f, p);
        cv.drawCircle(18.5f, 15, 1.5f, p);
        // уши
        p.setColor(0xFF4C1D95);
        cv.drawLine(13, 11, 12, 7, p);
        cv.drawLine(19, 11, 20, 7, p);
    }

    private static void drawSkeleton(Canvas cv, Paint p) {
        // тень
        p.setColor(0x40000000);
        cv.drawOval(new RectF(8, 27, 24, 31), p);
        // кости
        p.setColor(0xFFE5E7EB);
        p.setStrokeWidth(2);
        // ноги
        cv.drawLine(13, 22, 13, 29, p);
        cv.drawLine(19, 22, 19, 29, p);
        // руки
        cv.drawLine(9, 14, 5, 21, p);
        cv.drawLine(23, 14, 27, 21, p);
        // тело
        cv.drawLine(16, 13, 16, 23, p);
        cv.drawLine(12, 15, 20, 15, p);
        cv.drawLine(12, 18, 20, 18, p);
        cv.drawLine(12, 21, 20, 21, p);
        // череп
        Shader g = new RadialGradient(14, 9, 8, 0xFFFFFFFF, 0xFF9CA3AF, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(11, 4, 21, 13), 4, 4, p);
        p.setShader(null);
        // глаза
        p.setColor(0xFF111111);
        cv.drawCircle(13.5f, 8.5f, 1.8f, p);
        cv.drawCircle(18.5f, 8.5f, 1.8f, p);
        // копьё
        p.setColor(0xFF9CA3AF);
        cv.drawLine(25, 6, 25, 26, p);
        p.setColor(0xFFCCCCCC);
        cv.drawLine(25, 6, 27, 9, p);
    }

    private static void drawBoss(Canvas cv, Paint p, int frame) {
        float h = frame == 1 ? 2 : 0;
        // тень
        p.setColor(0x50000000);
        cv.drawOval(new RectF(4, 26, 28, 31), p);
        // тело с градиентом
        Shader g = new RadialGradient(12, 14 - h, 16, 0xFFFCA5A5, 0xFF7F1D1D, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(4, 7 - h, 28, 27), 6, 6, p);
        p.setShader(null);
        // рога
        p.setColor(0xFFFCA5A5);
        Path hl = new Path();
        hl.moveTo(7, 8 - h); hl.lineTo(4, 2 - h); hl.lineTo(10, 6 - h); hl.close();
        cv.drawPath(hl, p);
        Path hr = new Path();
        hr.moveTo(25, 8 - h); hr.lineTo(28, 2 - h); hr.lineTo(22, 6 - h); hr.close();
        cv.drawPath(hr, p);
        // глаза
        p.setColor(0xFFFDE047);
        cv.drawCircle(10, 13 - h, 2.5f, p);
        cv.drawCircle(22, 13 - h, 2.5f, p);
        p.setColor(0xFF111111);
        cv.drawCircle(10, 13 - h, 1.2f, p);
        cv.drawCircle(22, 13 - h, 1.2f, p);
        // пасть
        p.setColor(0xFF450A0A);
        cv.drawRoundRect(new RectF(9, 19 - h, 23, 23 - h), 2, 2, p);
        // зубы
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 4; i++)
            cv.drawRect(new RectF(10 + i * 3.2f, 19 - h, 12 + i * 3.2f, 21 - h), p);
        // ноги
        p.setColor(0xFF450A0A);
        cv.drawRoundRect(new RectF(6, 26, 11, 30), 2, 2, p);
        cv.drawRoundRect(new RectF(21, 26, 26, 30), 2, 2, p);
    }

    // ============ ПРЕДМЕТЫ ============
    private static void drawCoin(Canvas cv, Paint p) {
        Shader g = new RadialGradient(13, 11, 9, 0xFFFEF9C3, 0xFFB45309, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawCircle(16, 16, 10, p);
        p.setShader(null);
        p.setColor(0xFFFDE047);
        cv.drawCircle(16, 16, 7, p);
        p.setColor(0xFFFACC15);
        cv.drawCircle(16, 16, 4, p);
        // блик
        p.setColor(0x99FFFFFF);
        cv.drawArc(new RectF(10, 8, 18, 14), 180, 90, true, p);
    }

    private static void drawPotion(Canvas cv, Paint p) {
        // пробка
        p.setColor(0xFF94A3B8);
        cv.drawRoundRect(new RectF(13, 5, 19, 9), 2, 2, p);
        // горлышко
        p.setColor(0xFFCBD5E1);
        cv.drawRect(new RectF(14, 9, 18, 12), p);
        // тело с жидкостью
        Shader g = new LinearGradient(0, 12, 0, 28, 0xFFFCA5A5, 0xFFDC2626, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(10, 12, 22, 28), 5, 5, p);
        p.setShader(null);
        // блик
        p.setColor(0x80FFFFFF);
        cv.drawRoundRect(new RectF(12, 14, 14, 24), 2, 2, p);
    }

    private static void drawChest(Canvas cv, Paint p) {
        // тень
        p.setColor(0x40000000);
        cv.drawOval(new RectF(7, 25, 25, 30), p);
        // тело
        Shader g = new LinearGradient(0, 10, 0, 28, 0xFFB45309, 0xFF78350F, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(7, 12, 25, 28), 3, 3, p);
        p.setShader(null);
        // крышка
        Shader g2 = new LinearGradient(0, 8, 0, 15, 0xFF92400E, 0xFF451A03, Shader.TileMode.CLAMP);
        p.setShader(g2);
        cv.drawRoundRect(new RectF(7, 8, 25, 15), 3, 3, p);
        p.setShader(null);
        // замок
        p.setColor(0xFFFDE047);
        cv.drawCircle(16, 16, 3, p);
        p.setColor(0xFF78350F);
        cv.drawCircle(16, 16, 1.5f, p);
    }

    private static void drawDoor(Canvas cv, Paint p) {
        Shader g = new LinearGradient(0, 4, 0, 30, 0xFF92400E, 0xFF451A03, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRoundRect(new RectF(9, 4, 23, 30), 6, 6, p);
        p.setShader(null);
        // рама
        p.setColor(0xFF78350F);
        p.setStrokeWidth(2);
        cv.drawRoundRect(new RectF(9, 4, 23, 30), 6, 6, p);
        // ручка
        p.setColor(0xFFFDE047);
        cv.drawCircle(20, 17, 1.8f, p);
        // доски
        p.setColor(0x60FFFFFF);
        cv.drawLine(13, 6, 13, 28, p);
        cv.drawLine(19, 6, 19, 28, p);
    }

    // ============ ТАЙЛЫ ============
    private static void drawWall(Canvas cv, Paint p) {
        Shader g = new LinearGradient(0, 0, 0, 32, 0xFF4B5563, 0xFF1F2937, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawRect(0, 0, 32, 32, p);
        p.setShader(null);
        // кирпичи
        p.setColor(0xFF374151);
        cv.drawRect(new RectF(0, 0, 16, 8), p);
        cv.drawRect(new RectF(16, 0, 32, 8), p);
        cv.drawRect(new RectF(-8, 8, 8, 16), p);
        cv.drawRect(new RectF(8, 8, 24, 16), p);
        cv.drawRect(new RectF(24, 8, 40, 16), p);
        cv.drawRect(new RectF(0, 16, 16, 24), p);
        cv.drawRect(new RectF(16, 16, 32, 24), p);
        cv.drawRect(new RectF(-8, 24, 8, 32), p);
        cv.drawRect(new RectF(8, 24, 24, 32), p);
        cv.drawRect(new RectF(24, 24, 40, 32), p);
        // швы
        p.setColor(0xFF111827);
        p.setStrokeWidth(1);
        for (int y = 0; y <= 32; y += 8) cv.drawLine(0, y, 32, y, p);
        // блик сверху
        p.setColor(0x20FFFFFF);
        cv.drawRect(new RectF(0, 0, 32, 3), p);
    }

    private static void drawFloor(Canvas cv, Paint p) {
        cv.drawColor(0xFF1E293B);
        // плитки с вариациями
        for (int ty = 0; ty < 2; ty++)
            for (int tx = 0; tx < 2; tx++) {
                int v = ((tx * 7 + ty * 13) % 3);
                p.setColor(v == 0 ? 0xFF232F42 : v == 1 ? 0xFF1E293B : 0xFF253244);
                cv.drawRect(new RectF(tx * 16, ty * 16, tx * 16 + 16, ty * 16 + 16), p);
            }
        // трещины
        p.setColor(0xFF182234);
        p.setStrokeWidth(1);
        cv.drawLine(8, 4, 12, 10, p);
        cv.drawLine(20, 20, 26, 24, p);
        cv.drawLine(4, 22, 8, 26, p);
    }

    private static void drawSpike(Canvas cv, Paint p) {
        cv.drawColor(0xFF1E293B);
        for (int i = 0; i < 4; i++) {
            float bx = i * 8 + 4;
            Shader g = new LinearGradient(0, 14, 0, 26, 0xFFE5E7EB, 0xFF6B7280, Shader.TileMode.CLAMP);
            p.setShader(g);
            Path path = new Path();
            path.moveTo(bx - 3, 26);
            path.lineTo(bx, 12);
            path.lineTo(bx + 3, 26);
            path.close();
            cv.drawPath(path, p);
            p.setShader(null);
        }
    }

    private static void drawHeart(Canvas cv, Paint p) {
        Shader g = new RadialGradient(13, 12, 10, 0xFFFCA5A5, 0xFFDC2626, Shader.TileMode.CLAMP);
        p.setShader(g);
        Path path = new Path();
        path.moveTo(16, 27);
        path.cubicTo(4, 18, 6, 8, 12, 8);
        path.cubicTo(14, 8, 16, 10, 16, 12);
        path.cubicTo(16, 10, 18, 8, 20, 8);
        path.cubicTo(26, 8, 28, 18, 16, 27);
        path.close();
        cv.drawPath(path, p);
        p.setShader(null);
        // блик
        p.setColor(0x80FFFFFF);
        cv.drawCircle(11, 12, 2, p);
    }

    private static void drawKey(Canvas cv, Paint p) {
        p.setColor(0xFFFDE047);
        cv.drawCircle(11, 10, 5, p);
        p.setColor(0xFF1E293B);
        cv.drawCircle(11, 10, 2.5f, p);
        p.setColor(0xFFFDE047);
        cv.drawRect(new RectF(14, 9, 26, 12), p);
        cv.drawRect(new RectF(22, 12, 25, 16), p);
        cv.drawRect(new RectF(18, 12, 21, 15), p);
    }

    private static void drawFireball(Canvas cv, Paint p) {
        Shader g = new RadialGradient(16, 16, 10, 0xFFFEF08A, 0xFFDC2626, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawCircle(16, 16, 9, p);
        p.setShader(null);
        // языки пламени
        p.setColor(0xFFF97316);
        Path f1 = new Path();
        f1.moveTo(8, 16); f1.lineTo(4, 12); f1.lineTo(9, 13); f1.close();
        cv.drawPath(f1, p);
        Path f2 = new Path();
        f2.moveTo(24, 16); f2.lineTo(28, 12); f2.lineTo(23, 13); f2.close();
        cv.drawPath(f2, p);
        p.setColor(0xFFFDE047);
        cv.drawCircle(16, 16, 4, p);
    }

    private static void drawMuzzle(Canvas cv, Paint p) {
        p.setColor(0xFFFDE047);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            cv.drawLine(16, 16, (float)(16 + Math.cos(a) * 12), (float)(16 + Math.sin(a) * 12), p);
        }
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(16, 16, 4, p);
    }

    private static void drawBullet(Canvas cv, Paint p) {
        Shader g = new LinearGradient(8, 16, 24, 16, 0xFFFEF08A, 0xFFF97316, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawOval(new RectF(8, 12, 24, 20), p);
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(12, 16, 2, p);
    }
}
