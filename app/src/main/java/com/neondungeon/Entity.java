package com.neondungeon;

import java.util.List;
import java.util.ArrayList;

public class Entity {
    public double x, y;
    public double prevX, prevY; // для интерполяции рендера
    public double vx, vy;
    public int hp, maxHp;
    public int dmg;
    public double speed;
    public String type;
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
    // физика столкновений: радиус тела
    public int radius = 12;
    // анимация укуса: -1 нет, 0..9 фазы
    public int biteAnim = -1;
    public double biteDirX, biteDirY;
    public double baseX, baseY; // точка для возврата после укуса

    public Entity(String type, double x, double y) {
        this.type = type;
        this.x = x; this.y = y;
        switch (type) {
            case "player": maxHp = 100; dmg = 15; speed = 2.6; break;
            case "slime":   maxHp = 30;  dmg = 8;  speed = 1.2; break;
            case "bat":     maxHp = 20;  dmg = 6;  speed = 2.0; break;
            case "skeleton":maxHp = 45;  dmg = 12; speed = 1.4; break;
            case "boss":    maxHp = 400; dmg = 25; speed = 1.6; break;
            case "fireball":maxHp = 1;   dmg = 10; speed = 3.5; radius = 8; break;
            case "bullet":   maxHp = 1;   dmg = 20; speed = 6;   radius = 6; break;
        }
        hp = maxHp;
    }

    /** Масштабирование сложности по этажу */
    public void scaleToLevel(int lvl) {
        if (type.equals("player")) return;
        double mul = 1 + (lvl - 1) * 0.15;
        maxHp = (int)(maxHp * mul);
        hp = maxHp;
        dmg = (int)(dmg * (1 + (lvl - 1) * 0.1));
        speed = Math.min(3.2, speed * (1 + (lvl - 1) * 0.04));
    }

    public void hurt(int amount, double kx, double ky) {
        if (dead) return;
        if (iframes > 0 && type.equals("player")) return;
        hp -= amount;
        hurtTimer = 10;
        knockX = kx; knockY = ky;
        if (type.equals("player")) iframes = 30;
        if (hp <= 0) dead = true;
    }

    public void update(Dungeon d, List<Entity> entities, Audio audio, Game game) {
        if (dead) return;
        prevX = x; prevY = y;
        if (hurtTimer > 0) hurtTimer--;
        if (iframes > 0) iframes--;
        if (attackCd > 0) attackCd--;

        if (Math.abs(knockX) > 0.1 || Math.abs(knockY) > 0.1) {
            move(d, knockX, knockY);
            knockX *= 0.8; knockY *= 0.8;
        }

        // физика столкновений: не проходить сквозь друг друга
        for (Entity o : entities) {
            if (o == this || o.dead) continue;
            double dx = x - o.x, dy = y - o.y;
            double dist = Math.hypot(dx, dy);
            double minDist = radius + o.radius;
            if (dist < minDist && dist > 0.01) {
                double push = (minDist - dist) / 2;
                double nx = dx / dist, ny = dy / dist;
                if (!type.equals("player")) { x += nx * push; y += ny * push; }
                if (!o.type.equals("player")) { o.x -= nx * push; o.y -= ny * push; }
            }
        }

        switch (type) {
            case "player": updatePlayer(d, entities, audio, game); break;
            case "slime": updateSlime(d, entities, audio); break;
            case "bat": updateBat(d, entities, audio); break;
            case "skeleton": updateSkeleton(d, entities, audio); break;
            case "boss": updateBoss(d, entities, audio, game); break;
            case "fireball": updateFireball(d, game); break;
            case "bullet": updateBullet(d, game); break;
        }

        animTimer++;
        if (animTimer > 12) { animTimer = 0; frame = (frame + 1) % 2; }

        // анимация укуса: отход-набег
        if (biteAnim >= 0) {
            biteAnim++;
            if (biteAnim < 4) { // отход (замах)
                move(d, -biteDirX * 1.5, -biteDirY * 1.5);
            } else if (biteAnim < 8) { // рывок вперёд
                move(d, biteDirX * 4.5, biteDirY * 4.5);
                // урон в конце рывка
                if (biteAnim == 6) {
                    Entity p = nearestPlayer(entities);
                    if (p != null && Math.hypot(p.x - x, p.y - y) < radius + p.radius + 10) {
                        p.hurt(dmg, biteDirX * 7, biteDirY * 7);
                        audio.sfxHit();
                    }
                }
            } else { // возврат
                move(d, -biteDirX * 1.2, -biteDirY * 1.2);
                if (biteAnim > 12) biteAnim = -1;
            }
        }
    }

    private void updatePlayer(Dungeon d, List<Entity> entities, Audio audio, Game game) {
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
        // атака оружием
        if (game.keys[4] && attackCd <= 0) {
            Weapon w = game.weapons[game.currentWeapon];
            attackCd = w.cooldown;
            if (w.isGun) {
                audio.sfxGun();
                Entity bl = new Entity("bullet", x + dirX * 20, y + dirY * 20);
                bl.vx = dirX * 6; bl.vy = dirY * 6;
                bl.dmg = w.dmg;
                game.bullets.add(bl);
                game.addShake(3);
                game.playerAttackAnim = 5;
                return;
            }
            audio.sfxShoot();
            game.addShake(2);
            double ax = x + dirX * w.range * 0.6, ay = y + dirY * w.range * 0.6;
            boolean hitAny = false;
            for (Entity e : entities) {
                if (e == this || e.dead || e.type.equals("fireball")) continue;
                double dist = Math.hypot(e.x - ax, e.y - ay);
                // надёжный хитбокс: учитываем радиусы
                if (dist < w.range + e.radius) {
                    // проверка направления удара
                    double dot = (e.x - x) * dirX + (e.y - y) * dirY;
                    if (dot > -10 || dist < 30) { // ближний бой всегда попадает
                        e.hurt(w.dmg, dirX * w.knockback, dirY * w.knockback);
                        hitAny = true;
                        if (e.dead) onKill(e, audio, game);
                    }
                }
            }
            if (hitAny) { audio.sfxHit(); game.addShake(4); }
            game.playerAttackAnim = 6;
        }
        if (d.isSpike((int)(x / 32), (int)(y / 32)) && iframes <= 0) {
            hurt(10, 0, 0);
            audio.sfxHurt();
        }
    }

    private void updateSlime(Dungeon d, List<Entity> entities, Audio audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (biteAnim < 0) {
            if (dist < 200 && dist > 26) {
                move(d, dx / dist * speed, dy / dist * speed);
                dirX = dx > 0 ? 1 : -1;
            }
            if (dist < 30 && attackCd <= 0) startBite(dx / dist, dy / dist);
        }
    }

    private void updateBat(Dungeon d, List<Entity> entities, Audio audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (biteAnim < 0) {
            if (dist < 240) {
                double wob = Math.sin(System.currentTimeMillis() / 200.0) * 0.8;
                move(d, dx / dist * speed - dy / dist * wob, dy / dist * speed + dx / dist * wob);
                dirX = dx > 0 ? 1 : -1;
            }
            if (dist < 28 && attackCd <= 0) startBite(dx / dist, dy / dist);
        }
    }

    private void updateSkeleton(Dungeon d, List<Entity> entities, Audio audio) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (biteAnim < 0) {
            if (dist < 220 && dist > 50) {
                move(d, dx / dist * speed, dy / dist * speed);
                dirX = dx > 0 ? 1 : -1;
            }
            if (dist <= 55 && attackCd <= 0) startBite(dx / dist, dy / dist);
        }
    }

    private int bossPhase = 0;
    private int shootTimer = 0;
    private void updateBoss(Dungeon d, List<Entity> entities, Audio audio, Game game) {
        Entity p = nearestPlayer(entities);
        if (p == null) return;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        bossPhase = hp > maxHp * 0.66 ? 0 : hp > maxHp * 0.33 ? 1 : 2;
        double sp = speed + bossPhase * 0.5;
        if (biteAnim < 0 && dist > 44) move(d, dx / dist * sp, dy / dist * sp);
        dirX = dx > 0 ? 1 : -1;
        if (dist < 48 && attackCd <= 0) startBite(dx / dist, dy / dist);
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

    private void startBite(double nx, double ny) {
        attackCd = 45;
        biteAnim = 0;
        biteDirX = nx; biteDirY = ny;
    }

    private void updateBullet(Dungeon d, Game game) {
        move(d, vx, vy);
        if (d.isWall((int)(x / 32), (int)(y / 32))) { dead = true; return; }
        for (Entity en : game.entities) {
            if (en.dead || en.type.equals("player") || en.type.equals("fireball") || en.type.equals("bullet")) continue;
            if (Math.hypot(en.x - x, en.y - y) < radius + en.radius) {
                en.hurt(dmg, vx * 0.5, vy * 0.5);
                game.audio.sfxHit();
                if (en.dead && game.player != null) {
                    game.player.xp += en.type.equals("boss") ? 200 : en.type.equals("skeleton") ? 30 : 15;
                    game.player.coins += en.type.equals("boss") ? 50 : 5 + (int)(Math.random() * 6);
                    game.player.score += en.type.equals("boss") ? 1000 : 100;
                    game.audio.sfxCoin();
                }
                dead = true;
                return;
            }
        }
    }

    private void updateFireball(Dungeon d, Game game) {
        move(d, vx, vy);
        if (d.isWall((int)(x / 32), (int)(y / 32))) dead = true;
        Entity p = game.player;
        if (p != null && !p.dead && Math.hypot(p.x - x, p.y - y) < radius + p.radius) {
            p.hurt(dmg, vx, vy);
            game.audio.sfxHit();
            dead = true;
        }
    }

    private void onKill(Entity e, Audio audio, Game game) {
        audio.sfxExplode();
        game.addShake(6);
        if (type.equals("player")) {
            xp += e.type.equals("boss") ? 200 : e.type.equals("skeleton") ? 30 : 15;
            coins += e.type.equals("boss") ? 50 : 5 + (int)(Math.random() * 6);
            score += e.type.equals("boss") ? 1000 : 100;
            audio.sfxCoin();
            if (xp >= level * 60) {
                xp = 0; level++;
                maxHp += 15; hp = maxHp;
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
        double nx = x + mx;
        if (!d.isWall((int)((nx + (mx > 0 ? radius : -radius)) / 32), (int)(y / 32))) x = nx;
        double ny = y + my;
        if (!d.isWall((int)(x / 32), (int)((ny + (my > 0 ? radius : -radius)) / 32))) y = ny;
    }
}
