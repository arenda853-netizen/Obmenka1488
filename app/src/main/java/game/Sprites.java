package game;

import android.graphics.Bitmap;
import java.util.HashMap;
import java.util.Map;

/** Процедурная генерация всех спрайтов. */
public class Sprites {
    public static final int TILE = 32;
    private static Map<String, Bitmap> cache = new HashMap<>();

    // палитры скинов: [основной, тёмный, светлый, акцент]
    public static final int[][] SKINS = {
        {0x3B82F6, 0x1E40AF, 0x93C5FD, 0xFDE047}, // синий рыцарь
        {0xEF4444, 0x7F1D1D, 0xFCA5A5, 0xFDE047}, // красный демон
        {0x22C55E, 0x14532D, 0x86EFAC, 0xFDE047}, // зелёный лучник
        {0xA855F7, 0x581C87, 0xD8B4FE, 0xFDE047}, // фиолетовый маг
        {0xF97316, 0x7C2D12, 0xFDBA74, 0xFDE047}, // оранжевый варвар
        {0xEAB308, 0x713F12, 0xFDE047, 0xFFFFFF}, // золотой паладин
        {0x06B6D4, 0x164E63, 0x67E8F9, 0xFDE047}, // ледяной
        {0xEC4899, 0x831843, 0xF9A8D4, 0xFDE047}, // розовый неон
    };

    public static Bitmap get(String key) {
        Bitmap img = cache.get(key);
        if (img != null) return img;
        img = generate(key);
        cache.put(key, img);
        return img;
    }

    private static Bitmap generate(String key) {
                int[] px = new int[TILE * TILE];
        String[] parts = key.split(":");
        String type = parts[0];

        switch (type) {
            case "player": {
                int skin = Integer.parseInt(parts[1]);
                int frame = Integer.parseInt(parts[2]); // 0 idle, 1 walk1, 2 walk2, 3 attack
                int[] pal = SKINS[skin % SKINS.length];
                int c = pal[0], d = pal[1], l = pal[2], a = pal[3];
                // тело
                fillRect(px, 10, 12, 12, 12, c);
                fillRect(px, 11, 8, 10, 6, l);  // голова
                fillRect(px, 12, 10, 2, 2, 0x111111); // глаза
                fillRect(px, 17, 10, 2, 2, 0x111111);
                fillRect(px, 10, 12, 12, 2, d);
                // ноги (анимация ходьбы)
                if (frame == 1) { fillRect(px, 11, 24, 4, 6, d); fillRect(px, 17, 24, 4, 5, d); }
                else if (frame == 2) { fillRect(px, 11, 24, 4, 5, d); fillRect(px, 17, 24, 4, 6, d); }
                else { fillRect(px, 11, 24, 4, 6, d); fillRect(px, 17, 24, 4, 6, d); }
                // руки
                fillRect(px, 7, 13, 3, 8, l); fillRect(px, 22, 13, 3, 8, l);
                if (frame == 3) { // атака: меч впереди
                    fillRect(px, 24, 12, 8, 3, a);
                    fillRect(px, 30, 11, 2, 5, 0xCCCCCC);
                } else {
                    fillRect(px, 24, 20, 3, 6, a); // меч вниз
                }
                break;
            }
            case "slime": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0x4ADE80, d = 0x166534;
                int h = frame == 1 ? 2 : 0;
                fillRect(px, 8, 14 - h, 16, 14 + h, c);
                fillRect(px, 8, 24, 16, 4, d);
                fillRect(px, 11, 17 - h, 3, 3, 0x111111);
                fillRect(px, 18, 17 - h, 3, 3, 0x111111);
                fillRect(px, 13, 22 - h, 6, 2, d);
                break;
            }
            case "bat": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0x8B5CF6, d = 0x4C1D95;
                int wing = frame == 1 ? 3 : 0;
                fillRect(px, 12, 12, 8, 8, c);
                fillRect(px, 13, 14, 2, 2, 0xFDE047);
                fillRect(px, 17, 14, 2, 2, 0xFDE047);
                fillRect(px, 4, 10 - wing, 8, 4 + wing, d);
                fillRect(px, 20, 10 - wing, 8, 4 + wing, d);
                fillRect(px, 13, 8, 2, 4, d);
                fillRect(px, 17, 8, 2, 4, d);
                break;
            }
            case "skeleton": {
                int c = 0xE5E7EB, d = 0x6B7280;
                fillRect(px, 11, 6, 10, 8, c);   // череп
                fillRect(px, 12, 8, 2, 3, 0x111111);
                fillRect(px, 17, 8, 2, 3, 0x111111);
                fillRect(px, 12, 14, 8, 10, c);  // тело
                fillRect(px, 12, 16, 8, 1, d);
                fillRect(px, 12, 19, 8, 1, d);
                fillRect(px, 8, 14, 3, 8, c);    // руки
                fillRect(px, 21, 14, 3, 8, c);
                fillRect(px, 11, 24, 3, 6, c);   // ноги
                fillRect(px, 18, 24, 3, 6, c);
                fillRect(px, 24, 8, 2, 14, 0x9CA3AF); // копьё
                break;
            }
            case "boss": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0xDC2626, d = 0x450A0A, l = 0xFCA5A5;
                int h = frame == 1 ? 2 : 0;
                fillRect(px, 6, 8 - h, 20, 18 + h, c);
                fillRect(px, 8, 12 - h, 4, 4, 0xFDE047);
                fillRect(px, 20, 12 - h, 4, 4, 0xFDE047);
                fillRect(px, 9, 13 - h, 2, 2, 0x111111);
                fillRect(px, 21, 13 - h, 2, 2, 0x111111);
                fillRect(px, 10, 20 - h, 12, 3, d); // пасть
                fillRect(px, 4, 4 - h, 4, 6, l);    // рога
                fillRect(px, 24, 4 - h, 4, 6, l);
                fillRect(px, 6, 26, 5, 5, d);
                fillRect(px, 21, 26, 5, 5, d);
                break;
            }
            case "coin": {
                fillRect(px, 12, 8, 8, 16, 0xFDE047);
                fillRect(px, 10, 10, 12, 12, 0xFDE047);
                fillRect(px, 13, 12, 6, 8, 0xFACC15);
                fillRect(px, 14, 10, 2, 3, 0xFEF9C3);
                break;
            }
            case "potion": {
                fillRect(px, 13, 8, 6, 4, 0x94A3B8);
                fillRect(px, 11, 12, 10, 14, 0xEF4444);
                fillRect(px, 13, 14, 3, 8, 0xFCA5A5);
                break;
            }
            case "chest": {
                fillRect(px, 8, 12, 16, 12, 0x92400E);
                fillRect(px, 8, 12, 16, 4, 0xB45309);
                fillRect(px, 14, 15, 4, 5, 0xFDE047);
                fillRect(px, 8, 12, 16, 2, 0x451A03);
                break;
            }
            case "door": {
                fillRect(px, 10, 6, 12, 22, 0x78350F);
                fillRect(px, 12, 8, 8, 18, 0x92400E);
                fillRect(px, 19, 16, 2, 2, 0xFDE047);
                break;
            }
            case "wall": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++) {
                        boolean brick = ((y / 8) % 2 == 0) ? (x / 16 == 0) : (x / 16 == 1 && x % 16 < 8);
                        px[y * TILE + x] = brick ? 0x374151 : 0x4B5563;
                        if (y % 8 == 0) px[y * TILE + x] = 0x1F2937;
                    }
                break;
            }
            case "floor": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++) {
                        int v = 0x1E293B + (((x * 7 + y * 13) % 5 == 0) ? 0x080808 : 0);
                        px[y * TILE + x] = v;
                    }
                break;
            }
            case "spike": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++)
                        px[y * TILE + x] = 0x1E293B;
                for (int i = 0; i < 4; i++) {
                    int bx = i * 8 + 2;
                    for (int y = 0; y < 14; y++) {
                        int w = 3 - y / 5;
                        for (int x = -w; x <= w; x++)
                            if (bx + x >= 0 && bx + x < TILE && 18 - y >= 0)
                                px[(18 - y) * TILE + bx + x] = 0x9CA3AF;
                    }
                }
                break;
            }
            case "heart": {
                int c = 0xEF4444;
                fillRect(px, 10, 10, 5, 5, c); fillRect(px, 17, 10, 5, 5, c);
                fillRect(px, 9, 13, 14, 5, c);
                fillRect(px, 11, 18, 10, 3, c);
                fillRect(px, 13, 21, 6, 2, c);
                fillRect(px, 15, 23, 2, 2, c);
                break;
            }
            case "key": {
                fillRect(px, 10, 8, 8, 8, 0xFDE047);
                fillRect(px, 12, 10, 4, 4, 0x1E293B);
                fillRect(px, 14, 16, 3, 10, 0xFDE047);
                fillRect(px, 17, 22, 3, 2, 0xFDE047);
                break;
            }
            case "fireball": {
                fillRect(px, 12, 12, 8, 8, 0xF97316);
                fillRect(px, 14, 14, 4, 4, 0xFDE047);
                fillRect(px, 8, 14, 4, 4, 0xEF4444);
                fillRect(px, 20, 14, 4, 4, 0xEF4444);
                break;
            }
            default:
                fillRect(px, 0, 0, TILE, TILE, 0xFF00FF);
        }
        if (type.equals("wall") || type.equals("floor") || type.equals("spike"))
            for (int i = 0; i < px.length; i++) px[i] |= 0xFF000000;
        Bitmap img = Bitmap.createBitmap(px, TILE, TILE, Bitmap.Config.ARGB_8888);
        return img;
    }

    private static void fillRect(int[] px, int x, int y, int w, int h, int color) {
        for (int yy = y; yy < y + h; yy++)
            for (int xx = x; xx < x + w; xx++)
                if (xx >= 0 && xx < TILE && yy >= 0 && yy < TILE)
                    px[yy * TILE + xx] = color | 0xFF000000;
    }
}
