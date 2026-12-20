package com.neondungeon;

public class Weapon {
    public String name;
    public int dmg;
    public int cooldown;   // тики между атаками
    public int range;      // дальность
    public double knockback;
    public int price;
    public int sprite;     // 0 кулаки, 1 нож, 2 меч, 3 пистолет, 4 коса, 5 автомат
    public boolean isGun;  // дальнобойное (пуля летит)

    public Weapon(String name, int dmg, int cooldown, int range, double knockback, int price, int sprite, boolean isGun) {
        this.name = name;
        this.dmg = dmg;
        this.cooldown = cooldown;
        this.range = range;
        this.knockback = knockback;
        this.price = price;
        this.sprite = sprite;
        this.isGun = isGun;
    }

    public static Weapon[] all() {
        return new Weapon[] {
            new Weapon("Кулаки",   10, 16, 26,  3, 0,    0, false),
            new Weapon("Нож",      18, 14, 30,  4, 100,  1, false),
            new Weapon("Меч",      30, 18, 38,  6, 300,  2, false),
            new Weapon("Пистолет", 45, 22, 120, 3, 700,  3, true),
            new Weapon("Коса",     60, 20, 44,  8, 1200, 4, false),
            new Weapon("Автомат",  35, 7,  130, 2, 2500, 5, true),
        };
    }
}
