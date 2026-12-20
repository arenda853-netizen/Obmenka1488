package com.neondungeon;

import android.graphics.Bitmap;
import java.util.HashMap;
import java.util.Map;

public class Sprites {
    public static final int TILE = 32;
    private static final Map<String, Bitmap> cache = new HashMap<>();

    // Полный ARGB (с альфа-каналом 0xFF), иначе спрайты игрока будут прозрачными
    public static final int[][] SKINS = {
        {0xFF3B82F6, 0xFF1E40AF, 0xFF93C5FD, 0xFFFDE047},
        {0xFFEF4444, 0xFF7F1D1D, 0xFFFCA5A5, 0xFFFDE047},
        {0xFF22C55E, 0xFF14532D, 0xFF86EFAC, 0xFFFDE047},
        {0xFFA855F7, 0xFF581C87, 0xFFD8B4FE, 0xFFFDE047},
        {0xFFF97316, 0xFF7C2D12, 0xFFFDBA74, 0xFFFDE047},
        {0xFFEAB308, 0xFF713F12, 0xFFFDE047, 0xFFFFFFFF},
        {0xFF06B6D4, 0xFF164E63, 0xFF67E8F9, 0xFFFDE047},
        {0xFFEC4899, 0xFF831843, 0xFFF9A8D4, 0xFFFDE047},
    };

    public static final String[] SKIN_NAMES = {"Рыцарь", "Демон", "Лучник", "Маг", "Варвар", "Паладин", "Ледяной", "Неон"};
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
        int[] px = new int[TILE * TILE];
        String[] parts = key.split(":");
        String type = parts[0];

        switch (type) {
            case "player": {
                int skin = Integer.parseInt(parts[1]);
                int frame = Integer.parseInt(parts[2]); // 0 idle, 1 walk1, 2 walk2, 3 attack
                int weapon = parts.length > 3 ? Integer.parseInt(parts[3]) : 2;
                int[] pal = SKINS[skin % SKINS.length];
                int c = pal[0], d = pal[1], l = pal[2], a = pal[3];
                fillRect(px, 10, 12, 12, 12, c);
                fillRect(px, 11, 8, 10, 6, l);
                fillRect(px, 12, 10, 2, 2, 0xFF111111);
                fillRect(px, 17, 10, 2, 2, 0xFF111111);
                fillRect(px, 10, 12, 12, 2, d);
                if (frame == 1) {
                    fillRect(px, 11, 24, 4, 6, d);
                    fillRect(px, 17, 24, 4, 5, d);
                } else if (frame == 2) {
                    fillRect(px, 11, 24, 4, 5, d);
                    fillRect(px, 17, 24, 4, 6, d);
                } else {
                    fillRect(px, 11, 24, 4, 6, d);
                    fillRect(px, 17, 24, 4, 6, d);
                }
                fillRect(px, 7, 13, 3, 8, l);
                fillRect(px, 22, 13, 3, 8, l);
                drawWeapon(px, weapon, frame, a);
                break;
            }
            case "slime": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0xFF4ADE80, d = 0xFF166534;
                int h = frame == 1 ? 2 : 0;
                fillRect(px, 8, 14 - h, 16, 14 + h, c);
                fillRect(px, 8, 24, 16, 4, d);
                fillRect(px, 11, 17 - h, 3, 3, 0xFF111111);
                fillRect(px, 18, 17 - h, 3, 3, 0xFF111111);
                fillRect(px, 13, 22 - h, 6, 2, d);
                break;
            }
            case "bat": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0xFF8B5CF6, d = 0xFF4C1D95;
                int wing = frame == 1 ? 3 : 0;
                fillRect(px, 12, 12, 8, 8, c);
                fillRect(px, 13, 14, 2, 2, 0xFFFDE047);
                fillRect(px, 17, 14, 2, 2, 0xFFFDE047);
                fillRect(px, 4, 10 - wing, 8, 4 + wing, d);
                fillRect(px, 20, 10 - wing, 8, 4 + wing, d);
                fillRect(px, 13, 8, 2, 4, d);
                fillRect(px, 17, 8, 2, 4, d);
                break;
            }
            case "skeleton": {
                int c = 0xFFE5E7EB, d = 0xFF6B7280;
                fillRect(px, 11, 6, 10, 8, c);
                fillRect(px, 12, 8, 2, 3, 0xFF111111);
                fillRect(px, 17, 8, 2, 3, 0xFF111111);
                fillRect(px, 12, 14, 8, 10, c);
                fillRect(px, 12, 16, 8, 1, d);
                fillRect(px, 12, 19, 8, 1, d);
                fillRect(px, 8, 14, 3, 8, c);
                fillRect(px, 21, 14, 3, 8, c);
                fillRect(px, 11, 24, 3, 6, c);
                fillRect(px, 18, 24, 3, 6, c);
                fillRect(px, 24, 8, 2, 14, 0xFF9CA3AF);
                break;
            }
            case "boss": {
                int frame = Integer.parseInt(parts[1]);
                int c = 0xFFDC2626, d = 0xFF450A0A, l = 0xFFFCA5A5;
                int h = frame == 1 ? 2 : 0;
                fillRect(px, 6, 8 - h, 20, 18 + h, c);
                fillRect(px, 8, 12 - h, 4, 4, 0xFFFDE047);
                fillRect(px, 20, 12 - h, 4, 4, 0xFFFDE047);
                fillRect(px, 9, 13 - h, 2, 2, 0xFF111111);
                fillRect(px, 21, 13 - h, 2, 2, 0xFF111111);
                fillRect(px, 10, 20 - h, 12, 3, d);
                fillRect(px, 4, 4 - h, 4, 6, l);
                fillRect(px, 24, 4 - h, 4, 6, l);
                fillRect(px, 6, 26, 5, 5, d);
                fillRect(px, 21, 26, 5, 5, d);
                break;
            }
            case "coin": {
                fillRect(px, 12, 8, 8, 16, 0xFFFDE047);
                fillRect(px, 10, 10, 12, 12, 0xFFFDE047);
                fillRect(px, 13, 12, 6, 8, 0xFFFACC15);
                fillRect(px, 14, 10, 2, 3, 0xFFFEF9C3);
                break;
            }
            case "potion": {
                fillRect(px, 13, 8, 6, 4, 0xFF94A3B8);
                fillRect(px, 11, 12, 10, 14, 0xFFEF4444);
                fillRect(px, 13, 14, 3, 8, 0xFFFCA5A5);
                break;
            }
            case "chest": {
                fillRect(px, 8, 12, 16, 12, 0xFF92400E);
                fillRect(px, 8, 12, 16, 4, 0xFFB45309);
                fillRect(px, 14, 15, 4, 5, 0xFFFDE047);
                fillRect(px, 8, 12, 16, 2, 0xFF451A03);
                break;
            }
            case "door": {
                fillRect(px, 10, 6, 12, 22, 0xFF78350F);
                fillRect(px, 12, 8, 8, 18, 0xFF92400E);
                fillRect(px, 19, 16, 2, 2, 0xFFFDE047);
                break;
            }
            case "wall": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++) {
                        boolean brick = ((y / 8) % 2 == 0) ? (x / 16 == 0) : (x / 16 == 1 && x % 16 < 8);
                        px[y * TILE + x] = brick ? 0xFF374151 : 0xFF4B5563;
                        if (y % 8 == 0) px[y * TILE + x] = 0xFF1F2937;
                    }
                break;
            }
            case "floor": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++) {
                        int v = 0xFF1E293B + (((x * 7 + y * 13) % 5 == 0) ? 0x00080808 : 0);
                        px[y * TILE + x] = v;
                    }
                break;
            }
            case "spike": {
                for (int y = 0; y < TILE; y++)
                    for (int x = 0; x < TILE; x++)
                        px[y * TILE + x] = 0xFF1E293B;
                for (int i = 0; i < 4; i++) {
                    int bx = i * 8 + 2;
                    for (int y = 0; y < 14; y++) {
                        int w = 3 - y / 5;
                        for (int x = -w; x <= w; x++)
                            if (bx + x >= 0 && bx + x < TILE && 18 - y >= 0)
                                px[(18 - y) * TILE + bx + x] = 0xFF9CA3AF;
                    }
                }
                break;
            }
            case "heart": {
                int c = 0xFFEF4444;
                fillRect(px, 10, 10, 5, 5, c);
                fillRect(px, 17, 10, 5, 5, c);
                fillRect(px, 9, 13, 14, 5, c);
                fillRect(px, 11, 18, 10, 3, c);
                fillRect(px, 13, 21, 6, 2, c);
                fillRect(px, 15, 23, 2, 2, c);
                break;
            }
            case "key": {
                fillRect(px, 10, 8, 8, 8, 0xFFFDE047);
                fillRect(px, 12, 10, 4, 4, 0xFF1E293B);
                fillRect(px, 14, 16, 3, 10, 0xFFFDE047);
                fillRect(px, 17, 22, 3, 2, 0xFFFDE047);
                break;
            }
            case "fireball": {
                fillRect(px, 12, 12, 8, 8, 0xFFF97316);
                fillRect(px, 14, 14, 4, 4, 0xFFFDE047);
                fillRect(px, 8, 14, 4, 4, 0xFFEF4444);
                fillRect(px, 20, 14, 4, 4, 0xFFEF4444);
                break;
            }
            case "muzzle": {
                fillRect(px, 12, 12, 8, 8, 0xFFFDE047);
                fillRect(px, 14, 8, 4, 16, 0xFFFDE047);
                fillRect(px, 8, 14, 16, 4, 0xFFFDE047);
                fillRect(px, 14, 14, 4, 4, 0xFFFFFFFF);
                break;
            }
            case "bullet": {
                fillRect(px, 13, 13, 6, 6, 0xFFFDE047);
                fillRect(px, 15, 11, 2, 10, 0xFFF97316);
                break;
            }
            default:
                fillRect(px, 0, 0, TILE, TILE, 0xFFFF00FF);
        }
        img.setPixels(px, 0, TILE, 0, 0, TILE, TILE);
        return img;
    }

    private static void drawWeapon(int[] px, int weapon, int frame, int accent) {
        boolean attacking = frame == 3;
        switch (weapon) {
            case 0: // кулаки
                if (attacking) {
                    fillRect(px, 24, 12, 6, 6, accent);
                    fillRect(px, 2, 12, 6, 6, accent);
                } else {
                    fillRect(px, 7, 20, 4, 4, accent);
                    fillRect(px, 21, 20, 4, 4, accent);
                }
                break;
            case 1: // нож
                if (attacking) {
                    fillRect(px, 24, 14, 8, 3, 0xFFCCCCCC);
                    fillRect(px, 29, 13, 3, 5, accent);
                } else {
                    fillRect(px, 24, 18, 3, 9, 0xFFCCCCCC);
                    fillRect(px, 23, 26, 5, 3, accent);
                }
                break;
            case 2: // меч
                if (attacking) {
                    fillRect(px, 23, 12, 9, 4, 0xFFCCCCCC);
                    fillRect(px, 29, 10, 3, 8, accent);
                } else {
                    fillRect(px, 25, 16, 3, 12, 0xFFCCCCCC);
                    fillRect(px, 23, 27, 7, 3, accent);
                }
                break;
            case 3: // пистолет
                if (attacking) {
                    fillRect(px, 22, 12, 10, 5, 0xFF666666);
                    fillRect(px, 28, 10, 4, 3, accent);
                } else {
                    fillRect(px, 24, 14, 8, 5, 0xFF666666);
                    fillRect(px, 24, 19, 3, 5, 0xFF444444);
                }
                break;
            case 4: // коса
                if (attacking) {
                    for (int i = 0; i < 12; i++) px[(14 + i) * TILE + Math.min(31, 24 + i)] = 0xFFCCCCCC;
                    fillRect(px, 28, 8, 4, 10, accent);
                } else {
                    for (int i = 0; i < 12; i++) px[(16 + i) * TILE + 26] = 0xFF92400E;
                    fillRect(px, 24, 12, 8, 4, 0xFFCCCCCC);
                }
                break;
            case 5: // автомат
                if (attacking) {
                    fillRect(px, 20, 11, 12, 6, 0xFF333333);
                    fillRect(px, 28, 12, 4, 4, accent);
                } else {
                    fillRect(px, 22, 13, 10, 6, 0xFF333333);
                    fillRect(px, 26, 19, 4, 6, 0xFF222222);
                }
                break;
        }
    }

    private static void fillRect(int[] px, int x, int y, int w, int h, int color) {
        for (int yy = y; yy < y + h; yy++)
            for (int xx = x; xx < x + w; xx++)
                if (xx >= 0 && xx < TILE && yy >= 0 && yy < TILE)
                    px[yy * TILE + xx] = color;
    }
}
