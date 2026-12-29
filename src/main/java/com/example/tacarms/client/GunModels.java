package com.example.tacarms.client;

import com.example.tacarms.GunType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 3D-модели. Единица = 1/16 блока до масштаба. Ствол смотрит в -Z, вверх +Y,
 * точка (0,0,0) - место, где правая кисть держит рукоять.
 */
public final class GunModels {
    public static final int STEEL = 0, BLUED = 1, POLY = 2, WOOD = 3, TAN = 4, GRIP = 5, BRASS = 6,
            RED = 7, BLACK = 8, GLASS = 9, OLIVE = 10;

    public enum Group { BODY, SLIDE, MAG, PUMP, BOLT }

    public record Part(Group group, int mat, boolean round, float x, float y, float z,
                       float sx, float sy, float sz, float tilt) {}

    public static final class Model {
        public final List<Part> parts = new ArrayList<>();
        public float sightY, muzzleY, muzzleZ, supportZ, supportY;

        /** коробка: центр (x,y,z), размер, наклон вокруг оси X в градусах */
        Model box(Group g, int mat, float x, float y, float z, float sx, float sy, float sz, float tilt) {
            parts.add(new Part(g, mat, false, x, y, z, sx, sy, sz, tilt));
            return this;
        }
        Model box(int mat, float x, float y, float z, float sx, float sy, float sz) {
            return box(Group.BODY, mat, x, y, z, sx, sy, sz, 0);
        }
        /** цилиндр вдоль ствола: диаметр d, длина len */
        Model tube(Group g, int mat, float x, float y, float z, float d, float len) {
            parts.add(new Part(g, mat, true, x, y, z, d, d, len, 0));
            return this;
        }
        Model sights(float y, float rearZ, float frontZ, float baseY) {
            sightY = y;
            float h = y - baseY;
            box(BLACK, -0.28f, y - h / 2, rearZ, 0.3f, h, 0.4f);
            box(BLACK, 0.28f, y - h / 2, rearZ, 0.3f, h, 0.4f);
            box(BLACK, 0, y - h / 2 - 0.05f, frontZ, 0.14f, h - 0.1f, 0.3f);
            box(RED, 0, y - 0.1f, frontZ + 0.16f, 0.12f, 0.12f, 0.05f);
            return this;
        }
        Model trigger() {
            box(BLACK, 0, -0.1f, -1.9f, 0.3f, 0.25f, 2.0f);
            box(BLACK, 0, 0.3f, -2.8f, 0.3f, 1.0f, 0.25f);
            box(Group.BODY, STEEL, 0, 0.45f, -1.6f, 0.2f, 0.9f, 0.25f, 15);
            return this;
        }
        Model muzzle(float y, float z) { muzzleY = y; muzzleZ = z; return this; }
        Model support(float y, float z) { supportY = y; supportZ = z; return this; }
    }

    private static final Map<GunType, Model> MODELS = new EnumMap<>(GunType.class);

    public static Model get(GunType type) { return MODELS.computeIfAbsent(type, GunModels::build); }

    private static Model build(GunType type) {
        Model m = new Model();
        switch (type) {
            case PISTOL -> {
                m.box(Group.BODY, POLY, 0, -0.8f, 0.3f, 1.3f, 3.6f, 1.9f, 14)
                 .box(Group.BODY, GRIP, 0, -0.8f, 0.3f, 1.45f, 2.9f, 1.4f, 14)
                 .box(POLY, 0, 1.15f, -2.2f, 1.3f, 0.7f, 6.4f)
                 .box(Group.SLIDE, BLUED, 0, 2.1f, -2.1f, 1.45f, 1.3f, 7.2f, 0)
                 .tube(Group.BODY, STEEL, 0, 2.15f, -5.9f, 0.7f, 0.8f)
                 .box(Group.MAG, BLACK, 0, -2.65f, 0.75f, 1.4f, 0.5f, 2.1f, 14);
                for (int i = 0; i < 4; i++) m.box(Group.SLIDE, BLACK, 0, 2.1f, 0.2f + i * 0.3f, 1.52f, 1.0f, 0.12f, 0);
                m.trigger().sights(3.2f, 1.1f, -5.3f, 2.7f).muzzle(2.15f, -6.4f).support(-1.3f, 0.2f);
            }
            case MAGNUM -> {
                m.box(Group.BODY, BLUED, 0, -0.9f, 0.35f, 1.5f, 3.9f, 2.2f, 14)
                 .box(Group.BODY, WOOD, 0, -0.9f, 0.35f, 1.7f, 3.2f, 1.7f, 14)
                 .box(STEEL, 0, 1.2f, -2.6f, 1.55f, 0.9f, 7.4f)
                 .box(Group.SLIDE, STEEL, 0, 2.25f, -0.4f, 1.7f, 1.4f, 4.6f, 0)
                 .box(STEEL, 0, 2.25f, -5.2f, 1.3f, 1.4f, 5.0f)
                 .box(STEEL, 0, 3.05f, -4.3f, 0.6f, 0.25f, 6.8f)
                 .tube(Group.BODY, BLACK, 0, 2.25f, -7.75f, 0.8f, 0.15f)
                 .box(Group.MAG, BLUED, 0, -3.0f, 0.85f, 1.6f, 0.5f, 2.4f, 14);
                m.trigger().sights(4.0f, 1.3f, -7.2f, 3.05f).muzzle(2.25f, -7.9f).support(-1.4f, 0.2f);
            }
            case RIFLE -> {
                m.box(Group.BODY, WOOD, 0, -0.8f, 0.3f, 1.2f, 3.2f, 1.5f, 18)
                 .box(BLUED, 0, 1.7f, -2.8f, 1.7f, 1.7f, 9.0f)
                 .box(STEEL, 0, 2.75f, -2.2f, 1.4f, 0.5f, 7.4f)
                 .box(Group.BOLT, STEEL, 1.1f, 2.2f, -2.6f, 0.6f, 0.35f, 0.5f, 0)
                 .box(Group.BODY, WOOD, 0, 1.0f, 4.6f, 1.3f, 2.1f, 6.2f, 9)
                 .box(Group.BODY, WOOD, 0, 0.35f, 7.9f, 1.35f, 3.2f, 1.6f, 9)
                 .box(BLACK, 0, 0.2f, 8.85f, 1.45f, 3.3f, 0.35f)
                 .box(WOOD, 0, 1.45f, -10.0f, 1.8f, 1.5f, 5.4f)
                 .tube(Group.BODY, WOOD, 0, 2.6f, -9.8f, 1.1f, 4.8f)
                 .tube(Group.BODY, BLUED, 0, 1.8f, -15.8f, 0.6f, 6.4f)
                 .tube(Group.BODY, BLUED, 0, 2.65f, -13.4f, 0.55f, 2.6f)
                 .tube(Group.BODY, BLACK, 0, 1.8f, -19.4f, 0.85f, 1.2f)
                 .box(Group.MAG, BLUED, 0, -0.3f, -5.0f, 1.25f, 2.4f, 2.4f, -8)
                 .box(Group.MAG, BLUED, 0, -2.4f, -5.5f, 1.2f, 2.2f, 2.3f, -22)
                 .box(Group.MAG, BLUED, 0, -4.2f, -6.5f, 1.2f, 2.0f, 2.2f, -36);
                m.trigger().sights(4.1f, -3.2f, -18.2f, 2.1f).muzzle(1.8f, -20.2f).support(0.5f, -10.0f);
            }
            case CARBINE -> {
                m.box(Group.BODY, POLY, 0, -0.9f, 0.4f, 1.2f, 3.4f, 1.5f, 20)
                 .box(POLY, 0, 1.3f, -2.6f, 1.5f, 1.3f, 7.6f)
                 .box(BLUED, 0, 2.45f, -2.6f, 1.6f, 1.1f, 8.2f)
                 .box(Group.BOLT, STEEL, 0, 3.0f, 1.5f, 1.1f, 0.3f, 0.6f, 0)
                 .box(TAN, 0, 2.1f, -10.2f, 1.8f, 1.9f, 7.2f)
                 .tube(Group.BODY, BLUED, 0, 2.2f, -15.6f, 0.65f, 3.8f)
                 .tube(Group.BODY, BLACK, 0, 2.2f, -18.0f, 0.9f, 1.4f)
                 .tube(Group.BODY, BLUED, 0, 2.0f, 3.2f, 1.0f, 3.6f)
                 .box(TAN, 0, 1.4f, 6.4f, 1.3f, 2.8f, 3.6f)
                 .box(BLACK, 0, 1.3f, 8.35f, 1.45f, 3.1f, 0.35f)
                 .box(Group.MAG, STEEL, 0, -0.9f, -5.0f, 1.2f, 3.6f, 2.2f, -7)
                 .box(Group.MAG, STEEL, 0, -3.0f, -5.45f, 1.2f, 1.8f, 2.2f, -17);
                for (int i = 0; i < 14; i++) m.box(BLACK, 0, 3.15f, 0.8f - i * 1.0f, 1.0f, 0.3f, 0.55f);
                for (int i = 0; i < 4; i++) m.box(BLACK, 0, 2.1f, -8.0f - i * 1.5f, 1.86f, 0.6f, 0.8f);
                m.trigger().sights(4.6f, -0.5f, -13.0f, 3.2f).muzzle(2.2f, -18.8f).support(1.0f, -10.0f);
            }
            case SMG -> {
                m.box(Group.BODY, POLY, 0, -0.8f, 0.3f, 1.2f, 3.2f, 1.5f, 15)
                 .box(BLUED, 0, 2.0f, -2.6f, 1.6f, 2.2f, 8.6f)
                 .tube(Group.BODY, BLUED, 0, 3.1f, -4.0f, 1.0f, 9.0f)
                 .box(Group.BOLT, STEEL, -1.0f, 3.1f, -7.0f, 0.7f, 0.35f, 0.5f, 0)
                 .box(POLY, 0, 1.7f, -8.4f, 1.9f, 1.9f, 3.4f)
                 .tube(Group.BODY, BLACK, 0, 2.0f, -10.8f, 0.8f, 1.6f)
                 .box(STEEL, -0.65f, 2.4f, 4.0f, 0.25f, 0.35f, 4.8f)
                 .box(STEEL, 0.65f, 2.4f, 4.0f, 0.25f, 0.35f, 4.8f)
                 .box(POLY, 0, 1.6f, 6.6f, 1.6f, 2.8f, 0.6f)
                 .box(Group.MAG, STEEL, 0, -1.2f, -4.4f, 1.0f, 4.4f, 1.6f, -6)
                 .box(Group.MAG, STEEL, 0, -3.8f, -4.9f, 1.0f, 1.4f, 1.6f, -16);
                m.trigger().sights(4.6f, 0.4f, -8.8f, 3.3f).muzzle(2.0f, -11.7f).support(0.6f, -8.4f);
            }
            case SHOTGUN -> {
                m.box(Group.BODY, WOOD, 0, -0.5f, 0.9f, 1.25f, 2.8f, 1.7f, 35)
                 .box(BLUED, 0, 1.7f, -2.2f, 1.8f, 2.2f, 7.4f)
                 .box(Group.BODY, WOOD, 0, 0.4f, 5.2f, 1.35f, 2.4f, 6.4f, 13)
                 .box(Group.BODY, WOOD, 0, -0.3f, 8.0f, 1.4f, 3.2f, 1.6f, 13)
                 .box(BLACK, 0, -0.55f, 9.0f, 1.5f, 3.3f, 0.4f)
                 .tube(Group.BODY, BLUED, 0, 2.3f, -12.4f, 1.0f, 13.2f)
                 .tube(Group.BODY, BLUED, 0, 1.15f, -11.2f, 0.95f, 10.8f)
                 .tube(Group.PUMP, WOOD, 0, 1.15f, -10.6f, 1.9f, 4.8f)
                 .box(BLACK, 0, 1.75f, -16.4f, 0.5f, 1.2f, 0.5f)
                 .box(BRASS, 0.92f, 1.8f, -1.8f, 0.06f, 0.8f, 2.2f);
                for (int i = 0; i < 5; i++) m.box(Group.PUMP, BLACK, 0, 1.15f, -9.0f - i * 0.8f, 1.95f, 1.0f, 0.2f, 0);
                m.trigger().sights(3.5f, 0.4f, -18.4f, 2.8f).muzzle(2.3f, -19.2f).support(0.4f, -10.6f);
            }
            case SNIPER -> {
                m.box(Group.BODY, OLIVE, 0, -0.8f, 0.4f, 1.3f, 3.2f, 1.6f, 22)
                 .box(OLIVE, 0, 1.0f, -5.0f, 1.8f, 1.4f, 13.0f)
                 .box(BLUED, 0, 2.2f, -2.4f, 1.5f, 1.2f, 8.0f)
                 .box(OLIVE, 0, 0.9f, 5.0f, 1.45f, 2.9f, 7.0f)
                 .box(OLIVE, 0, 2.55f, 4.8f, 1.2f, 0.7f, 3.8f)
                 .box(BLACK, 0, 0.8f, 8.7f, 1.55f, 3.6f, 0.45f)
                 .tube(Group.BODY, BLUED, 0, 2.2f, -14.4f, 0.8f, 16.0f)
                 .tube(Group.BODY, BLACK, 0, 2.2f, -23.2f, 1.2f, 1.8f)
                 .box(Group.BOLT, STEEL, 1.35f, 2.1f, 0.8f, 1.4f, 0.35f, 0.4f, 0)
                 .box(Group.BOLT, BLACK, 2.2f, 1.9f, 0.8f, 0.6f, 0.6f, 0.6f, 0)
                 .box(Group.MAG, BLACK, 0, -0.2f, -4.0f, 1.3f, 1.6f, 2.4f, 0)
                 .tube(Group.BODY, BLACK, 0, 4.4f, -2.4f, 1.1f, 7.0f)
                 .tube(Group.BODY, BLACK, 0, 4.4f, -6.8f, 1.8f, 2.2f)
                 .tube(Group.BODY, BLACK, 0, 4.4f, 1.6f, 1.5f, 1.6f)
                 .tube(Group.BODY, GLASS, 0, 4.4f, -7.95f, 1.5f, 0.1f)
                 .box(BLACK, 0, 5.2f, -2.4f, 0.7f, 0.7f, 0.9f)
                 .box(STEEL, 0, 3.3f, -4.2f, 0.6f, 1.2f, 0.7f)
                 .box(STEEL, 0, 3.3f, -0.4f, 0.6f, 1.2f, 0.7f);
                m.trigger().muzzle(2.2f, -24.2f).support(0.0f, -9.0f);
                m.sightY = 4.4f;
            }
        }
        return m;
    }
}
