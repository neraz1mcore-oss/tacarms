package com.example.tacarms;

/** Все характеристики оружия. Меняйте числа здесь. */
public enum GunType {
    //      id        урон дробь маг  темп перезар. авто   разброс отдача приближ. патрон
    PISTOL ("pistol",   5f, 1, 17,  4, 36, false, 2.0f, 1.4f, 1.25f, Ammo.PISTOL),
    MAGNUM ("magnum",  11f, 1,  7,  9, 44, false, 2.5f, 4.5f, 1.3f,  Ammo.PISTOL),
    RIFLE  ("rifle",    7f, 1, 30,  2, 52, true,  3.0f, 1.9f, 1.4f,  Ammo.RIFLE),
    CARBINE("carbine",  6f, 1, 30,  2, 48, true,  2.4f, 1.2f, 1.6f,  Ammo.RIFLE),
    SMG    ("smg",      4f, 1, 30,  2, 42, true,  3.2f, 0.8f, 1.3f,  Ammo.PISTOL),
    SHOTGUN("shotgun",  3f, 9,  8, 18, 12, false, 6.0f, 6.0f, 1.2f,  Ammo.SHELL),
    SNIPER ("sniper",  30f, 1,  5, 30, 60, false, 7.0f, 7.0f, 6.0f,  Ammo.SNIPER);

    public enum Ammo { PISTOL, RIFLE, SNIPER, SHELL }

    public final String id;
    public final float damage, spread, recoil, zoom;
    public final int pellets, mag, delay, reload;
    public final boolean auto;
    public final Ammo ammo;

    GunType(String id, float damage, int pellets, int mag, int delay, int reload, boolean auto,
            float spread, float recoil, float zoom, Ammo ammo) {
        this.id = id; this.damage = damage; this.pellets = pellets; this.mag = mag; this.delay = delay;
        this.reload = reload; this.auto = auto; this.spread = spread; this.recoil = recoil;
        this.zoom = zoom; this.ammo = ammo;
    }

    public boolean isPistol() { return this == PISTOL || this == MAGNUM; }
}
