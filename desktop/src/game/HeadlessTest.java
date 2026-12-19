package game;

public class HeadlessTest {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Game g = new Game();
        g.startGame();
        int errors = 0;

        // 1. Симуляция 3000 тиков с движением и атаками
        java.util.Random r = new java.util.Random(42);
        for (int i = 0; i < 3000 && g.state == 1; i++) {
            g.keys[r.nextInt(4)] = r.nextInt(3) == 0;
            g.keys[4] = r.nextInt(5) == 0;
            g.keys[5] = r.nextInt(20) == 0;
            g.update();
            // проверка инвариантов
            if (g.player.x < 0 || g.player.y < 0 || Double.isNaN(g.player.x) || Double.isNaN(g.player.y)) {
                System.out.println("FAIL: player pos invalid at tick " + i); errors++; break;
            }
            if (g.player.hp > g.player.maxHp) { System.out.println("FAIL: hp > maxHp"); errors++; break; }
        }
        System.out.println("Sim done. state=" + g.state + " playerHp=" + (g.player != null ? g.player.hp : "-")
            + " level=" + g.dungeon.level + " score=" + g.player.score + " enemies=" + g.entities.size());

        // 2. Принудительный переход через 10 уровней (включая босса)
        for (int lvl = 1; lvl <= 10; lvl++) {
            if (g.state == 3) { g.startGame(); }
            if (g.state == 4) g.nextLevel();
            // убить всех врагов, дать ключ, телепорт к двери
            for (Entity e : g.entities) if (!e.type.equals("player")) e.dead = true;
            g.entities.removeIf(e -> !e.type.equals("player"));
            g.player.hasKey = true;
            g.player.x = g.dungeon.doorX * 32 + 16;
            g.player.y = g.dungeon.doorY * 32 + 16;
            g.update();
            if (g.state != 4) { System.out.println("FAIL: door didn't open on level " + lvl + " state=" + g.state); errors++; }
            if (lvl < 10) g.nextLevel();
        }
        System.out.println("10 levels traversal OK, state=" + g.state);

        // 3. Тест генерации 50 подземелий
        for (int s = 0; s < 50; s++) {
            Dungeon d = new Dungeon(1 + s % 10, 12345);
            boolean foundStart = false, foundDoor = false;
            for (int x = 0; x < d.w; x++) for (int y = 0; y < d.h; y++) {
                if (x == d.startX && y == d.startY) foundStart = true;
                if (x == d.doorX && y == d.doorY && d.tiles[x][y] == 3) foundDoor = true;
            }
            if (!foundStart || !foundDoor) { System.out.println("FAIL: dungeon " + s); errors++; }
            // связность: BFS от старта
            boolean[][] vis = new boolean[d.w][d.h];
            java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            q.add(new int[]{d.startX, d.startY}); vis[d.startX][d.startY] = true;
            int reach = 0;
            while (!q.isEmpty()) {
                int[] c = q.poll(); reach++;
                for (int[] dir : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    int nx = c[0]+dir[0], ny = c[1]+dir[1];
                    if (nx>=0&&ny>=0&&nx<d.w&&ny<d.h&&!vis[nx][ny]&&!d.isWall(nx,ny)) { vis[nx][ny]=true; q.add(new int[]{nx,ny}); }
                }
            }
            int floorCount = 0;
            for (int x = 0; x < d.w; x++) for (int y = 0; y < d.h; y++) if (!d.isWall(x,y)) floorCount++;
            if (reach < floorCount * 0.9) { System.out.println("FAIL: dungeon " + s + " unreachable tiles " + reach + "/" + floorCount); errors++; }
        }
        System.out.println("50 dungeons generation OK");

        // 4. Спрайты
        String[] keys = {"player:0:0","player:7:3","slime:0","slime:1","bat:0","skeleton:0","boss:0","boss:1",
                         "coin","potion","chest","door","wall","floor","spike","heart","key","fireball"};
        for (String k : keys) {
            java.awt.image.BufferedImage img = Sprites.get(k);
            if (img == null || img.getWidth() != 32) { System.out.println("FAIL: sprite " + k); errors++; }
        }
        System.out.println("Sprites OK");

        // 5. Смерть игрока
        g.startGame();
        g.player.hurt(9999, 0, 0);
        g.update();
        if (g.state != 3) { System.out.println("FAIL: death state=" + g.state); errors++; }
        System.out.println("Death test OK");

        // 6. Сохранение
        g.player.score = 777;
        java.lang.reflect.Method m = Game.class.getDeclaredMethod("saveGame");
        m.setAccessible(true); m.invoke(g);
        java.io.File f = new java.io.File("save.txt");
        if (!f.exists()) { System.out.println("FAIL: save.txt missing"); errors++; }
        else { f.delete(); }
        System.out.println("Save test OK");

        g.audio.stop();
        System.out.println(errors == 0 ? "ALL TESTS PASSED" : "ERRORS: " + errors);
        System.exit(errors == 0 ? 0 : 1);
    }
}
