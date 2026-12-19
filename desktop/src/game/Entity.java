package game;

import java.util.List;
import java.util.ArrayList;

public class Entity {
    public double x, y;      // позиция в пикселях
    public double vx, vy;
    public int hp, maxHp;
    public int dmg;
    public double speed;
    public String type;      // player, slime, bat, skeleton, boss, fireball
    public int skin;
    public int frame = 0;
    public int animTimer = 0;
    public int dirX = 1, dirY = 0;
    public int attackCd = 0;
    public int hurtTimer = 0;
    public boolean dead = false;
    public int xp = 0;
    public int level = 1;
    public int coins = 0;
    public int potions = 1;
    public boolean hasKey = false;
    public int score = 0;
    public int iframes = 0;
    public double knockX, knockY;

    public Entity(String type, double x, double y) {
        this.type = type;
        this.x = x; this.y = y;
        switch (type) {
            case "player": maxHp = 100; dmg = 15; speed = 2.6; break;
            case "slime":   maxHp = 30;  dmg = 8;  speed = 1.2; break;
            case "bat":     maxHp = 20;  dmg = 6;  speed = 2.0; break;
            case "skeleton":maxHp = 45;  dmg = 12; speed = 1.4; break;
            case "boss":    maxHp = 400; dmg = 25; speed = 1.6; break;
            case "fireball":maxHp = 1;   dmg = 10; speed = 3.5; break;
        }
        hp = maxHp;
    }

    public void hurt(int amount, double kx, double ky) {
        if (iframes > 0 && type.equals("player")) return;
        hp -= amount;
        hurtTimer = 10;
        knockX = kx; knockY = ky;
        if (type.equals("player")) iframes = 30;
        if (hp <= 0) dead = true;
    }

    public void update(Dungeon d, List<Entity> entities, AudioEngine audio, Game game) {
        if (dead) return;
        if (hurtTimer > 0) hurtTimer--;
        if (iframes > 0) iframes--;
        if (attackCd > 0) attackCd--;

        // отбрасывание
        if (Math.abs(knockX) > 0.1 || Math.abs(knockY) > 0.1) {
            move(d, knockX, knockY);
            knockX *= 0.8; knockY *= 0.8;
        }

        switch (type) {
            case "player": updatePlayer(d, entities, audio, game); break;
            case "slime": updateSlime(d, entities, audio); break;
            case "bat": updateBat(d, entities, audio); break;
            case "skeleton": updateSkeleton(d, entities, audio); break;
            case "boss": updateBoss(d, entities, audio, game); break;
            case "fireball": updateFireball(d, game); break;
        }

        animTimer++;
        if (animTimer > 8) { animTimer = 0; frame = (frame + 1) % 2; }
    }

    private void updatePlayer(Dungeon d, List<Entity> entities, AudioEngine audio, Game game) {
        double mx = 0, my = 0;
        if (game.keys[0]) my -= 1;
        if (game.keys[2]) my += 1;
        if (game.keys[3]) mx -= 1;
        if (game.keys[1]) mx += 1;
        if (mx != 0 || my != 0) {
            double len = Math.hypot(mx, my);
            move(d, mx / len * speed, my / len * speed);
            if (mx != 0) dirX = mx > 0 ? 1 : -1;
            dirY = my > 0 ? 1 : my < 0 ? -1 : 0;
        }
        // атака
        if (game.keys[4] && attackCd <= 0) {
            attackCd = 18;
            audio.sfxShoot();
            double ax = x + dirX * 30, ay = y + dirY * 30;
            for (Entity e : entities) {
                if (e == this || e.dead || e.type.equals("fireball")) continue;
                if (Math.abs(e.x - ax) < 26 && Math.abs(e.y - ay) < 26) {
                    e.hurt(dmg, dirX * 4, dirY * 4);
                    audio.sfxHit();
                    if (e.dead) onKill(e, audio, game);
                }
            }
        }
        // ловушки
        if (d.isSpike((int)(x / 32), (int)(y / 32)) && iframes <= 0) {
            hurt(10, 0, 0);
            audio.sfxHurt();
        }
    }

    private void updateSlime(Dungeon d, List<Entity> entities, AudioEngine audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (dist < 200 && dist > 20) {
            move(d, dx / dist * speed, dy / dist * speed);
            dirX = dx > 0 ? 1 : -1;
        }
        if (dist < 26 && attackCd <= 0) {
            attackCd = 40;
            p.hurt(dmg, dx / dist * 5, dy / dist * 5);
            audio.sfxHit();
        }
    }

    private void updateBat(Dungeon d, List<Entity> entities, AudioEngine audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (dist < 240) {
            // зигзаг
            double wob = Math.sin(System.currentTimeMillis() / 200.0) * 0.8;
            move(d, dx / dist * speed - dy / dist * wob, dy / dist * speed + dx / dist * wob);
            dirX = dx > 0 ? 1 : -1;
        }
        if (dist < 24 && attackCd <= 0) {
            attackCd = 35;
            p.hurt(dmg, dx / dist * 4, dy / dist * 4);
            audio.sfxHit();
        }
    }

    private void updateSkeleton(Dungeon d, List<Entity> entities, AudioEngine audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (dist < 220 && dist > 60) {
            move(d, dx / dist * speed, dy / dist * speed);
            dirX = dx > 0 ? 1 : -1;
        }
        if (dist <= 60 && attackCd <= 0) {
            attackCd = 50;
            p.hurt(dmg, dx / dist * 6, dy / dist * 6);
            audio.sfxHit();
        }
    }

    private int bossPhase = 0;
    private int shootTimer = 0;
    private void updateBoss(Dungeon d, List<Entity> entities, AudioEngine audio, Game game) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        bossPhase = hp > maxHp * 0.66 ? 0 : hp > maxHp * 0.33 ? 1 : 2;
        double sp = speed + bossPhase * 0.5;
        if (dist > 40) move(d, dx / dist * sp, dy / dist * sp);
        dirX = dx > 0 ? 1 : -1;
        if (dist < 44 && attackCd <= 0) {
            attackCd = 45;
            p.hurt(dmg, dx / dist * 8, dy / dist * 8);
            audio.sfxHurt();
        }
        shootTimer++;
        int interval = bossPhase == 2 ? 30 : 55;
        if (shootTimer >= interval && dist < 300) {
            shootTimer = 0;
            Entity fb = new Entity("fireball", x, y);
            fb.vx = dx / dist * fb.speed;
            fb.vy = dy / dist * fb.speed;
            entities.add(fb);
            audio.sfxShoot();
        }
    }

    private void updateFireball(Dungeon d, Game game) {
        move(d, vx, vy);
        if (d.isWall((int)(x / 32), (int)(y / 32))) dead = true;
        Entity p = game.player;
        if (p != null && !p.dead && Math.abs(p.x - x) < 20 && Math.abs(p.y - y) < 20) {
            p.hurt(dmg, vx, vy);
            game.audio.sfxHit();
            dead = true;
        }
    }

    private void onKill(Entity e, AudioEngine audio, Game game) {
        audio.sfxExplode();
        game.addShake(6);
        if (type.equals("player")) {
            xp += e.type.equals("boss") ? 200 : e.type.equals("skeleton") ? 30 : 15;
            coins += e.type.equals("boss") ? 50 : 5 + (int)(Math.random() * 6);
            score += e.type.equals("boss") ? 1000 : 100;
            audio.sfxCoin();
            if (xp >= level * 60) {
                xp = 0; level++;
                maxHp += 15; hp = maxHp; dmg += 3;
                audio.sfxLevelUp();
                game.addShake(10);
            }
        }
    }

    private Entity nearestPlayer(List<Entity> entities) {
        for (Entity e : entities) if (e.type.equals("player") && !e.dead) return e;
        return null;
    }

    public void move(Dungeon d, double mx, double my) {
        int r = 12;
        double nx = x + mx;
        if (!d.isWall((int)((nx + (mx > 0 ? r : -r)) / 32), (int)(y / 32))) x = nx;
        double ny = y + my;
        if (!d.isWall((int)(x / 32), (int)((ny + (my > 0 ? r : -r)) / 32))) y = ny;
    }
}
