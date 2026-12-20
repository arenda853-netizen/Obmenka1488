package com.neondungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Dungeon {
    public int w, h;
    public int[][] tiles; // 0 стена, 1 пол, 2 шипы, 3 дверь, 4 сундук, 5 монета, 6 зелье, 7 ключ, 8 сердце
    public int level;
    public Random rnd;
    public int startX, startY;
    public int doorX, doorY;
    public boolean bossLevel;
    public boolean doorOpen = false;
    public List<int[]> chests = new ArrayList<>();

    public Dungeon(int level, long seed) {
        this.level = level;
        this.bossLevel = (level % 5 == 0);
        rnd = new Random(seed + level * 7919L);
        w = 40;
        h = 30;
        tiles = new int[w][h];
        generate();
    }

    private void generate() {
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                tiles[x][y] = 0;

        List<int[]> rooms = new ArrayList<>();
        int roomCount = bossLevel ? 6 : 8 + rnd.nextInt(5);
        for (int attempt = 0; attempt < 200 && rooms.size() < roomCount; attempt++) {
            int rw = 5 + rnd.nextInt(6), rh = 4 + rnd.nextInt(5);
            int rx = 1 + rnd.nextInt(w - rw - 2), ry = 1 + rnd.nextInt(h - rh - 2);
            boolean ok = true;
            for (int[] r : rooms) {
                if (rx < r[0] + r[2] + 1 && rx + rw + 1 > r[0] && ry < r[1] + r[3] + 1 && ry + rh + 1 > r[1]) {
                    ok = false;
                    break;
                }
            }
            if (ok) rooms.add(new int[]{rx, ry, rw, rh});
        }
        // Запасной вариант, если комнат оказалось меньше двух
        if (rooms.size() < 2) {
            rooms.clear();
            rooms.add(new int[]{3, 3, 8, 6});
            rooms.add(new int[]{24, 18, 9, 7});
        }

        for (int[] r : rooms)
            for (int x = r[0]; x < r[0] + r[2]; x++)
                for (int y = r[1]; y < r[1] + r[3]; y++)
                    tiles[x][y] = 1;

        for (int i = 1; i < rooms.size(); i++) {
            int[] a = center(rooms.get(i - 1)), b = center(rooms.get(i));
            carveCorridor(a[0], a[1], b[0], b[1]);
            if (rnd.nextInt(3) == 0) {
                int[] c = center(rooms.get(rnd.nextInt(i)));
                carveCorridor(b[0], b[1], c[0], c[1]);
            }
        }

        int[] s = center(rooms.get(0));
        startX = s[0];
        startY = s[1];
        int[] d = center(rooms.get(rooms.size() - 1));
        doorX = d[0];
        doorY = d[1];
        tiles[doorX][doorY] = 3;

        int spikes = bossLevel ? 4 : 6 + level;
        for (int i = 0; i < spikes; i++) {
            int[] r = rooms.get(1 + rnd.nextInt(rooms.size() - 1));
            int x = r[0] + rnd.nextInt(r[2]), y = r[1] + rnd.nextInt(r[3]);
            if (tiles[x][y] == 1 && !(x == startX && y == startY)) tiles[x][y] = 2;
        }

        int nc = 2 + rnd.nextInt(2);
        for (int i = 0; i < nc; i++) {
            int[] r = rooms.get(1 + rnd.nextInt(rooms.size() - 1));
            int x = r[0] + rnd.nextInt(r[2]), y = r[1] + rnd.nextInt(r[3]);
            if (tiles[x][y] == 1) {
                tiles[x][y] = 4;
                chests.add(new int[]{x, y, 0});
            }
        }

        scatter(rooms, 5, 8 + level * 2);
        scatter(rooms, 6, 2);
        scatter(rooms, 8, 3);
        if (!bossLevel) scatter(rooms, 7, 1);
    }

    private void scatter(List<int[]> rooms, int item, int count) {
        for (int i = 0; i < count; i++) {
            int[] r = rooms.get(rnd.nextInt(rooms.size()));
            int x = r[0] + rnd.nextInt(r[2]), y = r[1] + rnd.nextInt(r[3]);
            if (tiles[x][y] == 1) tiles[x][y] = item;
        }
    }

    private int[] center(int[] r) {
        return new int[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    private void carveCorridor(int x1, int y1, int x2, int y2) {
        int x = x1, y = y1;
        while (x != x2) {
            tiles[x][y] = 1;
            x += Integer.signum(x2 - x);
        }
        while (y != y2) {
            tiles[x][y] = 1;
            y += Integer.signum(y2 - y);
        }
        tiles[x][y] = 1;
    }

    public boolean isWall(int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) return true;
        return tiles[x][y] == 0;
    }

    public boolean isSpike(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && tiles[x][y] == 2;
    }

    public List<Entity> spawnEnemies() {
        List<Entity> list = new ArrayList<>();
        if (bossLevel) {
            Entity b = new Entity("boss", doorX * 32 + 16, Math.max(48, doorY * 32 - 64));
            b.scaleToLevel(level);
            list.add(b);
            return list;
        }
        int n = 8 + level * 3;
        for (int i = 0; i < n; i++) {
            int x, y, tries = 0;
            do {
                x = rnd.nextInt(w);
                y = rnd.nextInt(h);
                tries++;
            } while ((tiles[x][y] != 1 || (Math.abs(x - startX) < 4 && Math.abs(y - startY) < 4)) && tries < 200);
            if (tries >= 200) continue;
            String t = level >= 3 && rnd.nextInt(3) == 0 ? "skeleton" : rnd.nextInt(2) == 0 ? "slime" : "bat";
            Entity en = new Entity(t, x * 32 + 16, y * 32 + 16);
            en.scaleToLevel(level);
            list.add(en);
        }
        return list;
    }
}
