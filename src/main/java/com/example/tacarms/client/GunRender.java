package com.example.tacarms.client;

import com.example.tacarms.TacArms;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class GunRender {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TacArms.ID, "textures/gun/materials.png");
    private static final int SIDES = 16;

    /** Смещения подвижных частей в единицах модели */
    public record Anim(float slide, float mag, float pump, float bolt) {
        public static final Anim NONE = new Anim(0, 0, 0, 0);
    }

    public static void draw(GunModels.Model model, Anim anim, PoseStack pose, MultiBufferSource buffers,
                            int light, int overlay) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (GunModels.Part p : model.parts) {
            pose.pushPose();
            switch (p.group()) {
                case SLIDE -> pose.translate(0, 0, anim.slide());
                case MAG -> pose.translate(0, -anim.mag(), 0);
                case PUMP -> pose.translate(0, 0, anim.pump());
                case BOLT -> pose.translate(0, 0, anim.bolt());
                default -> {}
            }
            pose.translate(p.x(), p.y(), p.z());
            if (p.tilt() != 0) pose.mulPose(Axis.XP.rotationDegrees(p.tilt()));
            if (p.round()) cylinder(out, pose.last(), p.mat(), p.sx() / 2, p.sz() / 2, light, overlay);
            else box(out, pose.last(), p.mat(), p.sx() / 2, p.sy() / 2, p.sz() / 2, light, overlay);
            pose.popPose();
        }
    }

    private static void box(VertexConsumer o, PoseStack.Pose e, int m, float x, float y, float z, int l, int ov) {
        float[][][] faces = {
            {{-x,-y,z},{x,-y,z},{x,y,z},{-x,y,z}},     {{x,-y,-z},{-x,-y,-z},{-x,y,-z},{x,y,-z}},
            {{x,-y,z},{x,-y,-z},{x,y,-z},{x,y,z}},     {{-x,-y,-z},{-x,-y,z},{-x,y,z},{-x,y,-z}},
            {{-x,y,z},{x,y,z},{x,y,-z},{-x,y,-z}},     {{-x,-y,-z},{x,-y,-z},{x,-y,z},{-x,-y,z}}};
        float[][] normals = {{0,0,1},{0,0,-1},{1,0,0},{-1,0,0},{0,1,0},{0,-1,0}};
        float[][] sizes = {{x,y},{x,y},{z,y},{z,y},{x,z},{x,z}};
        for (int f = 0; f < 6; f++) {
            // 12 пикселей текстуры на единицу модели
            float w = Math.min(sizes[f][0] * 2 * 12, 126), h = Math.min(sizes[f][1] * 2 * 12, 126);
            float[][] uv = {{0,h},{w,h},{w,0},{0,0}};
            for (int i = 0; i < 4; i++)
                vertex(o, e, faces[f][i], m, uv[i][0], uv[i][1], normals[f], l, ov);
        }
    }

    private static void cylinder(VertexConsumer o, PoseStack.Pose e, int m, float r, float z, int l, int ov) {
        float len = Math.min(z * 2 * 12, 126);
        for (int i = 0; i < SIDES; i++) {
            double a = Math.PI * 2 * i / SIDES, b = Math.PI * 2 * (i + 1) / SIDES;
            float ax = (float) Math.cos(a) * r, ay = (float) Math.sin(a) * r;
            float bx = (float) Math.cos(b) * r, by = (float) Math.sin(b) * r;
            float[] n = {(float) Math.cos((a + b) / 2), (float) Math.sin((a + b) / 2), 0};
            float u0 = 126f * i / SIDES, u1 = 126f * (i + 1) / SIDES;
            vertex(o, e, new float[]{ax, ay, z}, m, u0, 0, n, l, ov);
            vertex(o, e, new float[]{bx, by, z}, m, u1, 0, n, l, ov);
            vertex(o, e, new float[]{bx, by, -z}, m, u1, len, n, l, ov);
            vertex(o, e, new float[]{ax, ay, -z}, m, u0, len, n, l, ov);
            for (float cap : new float[]{z, -z}) {
                float[] cn = {0, 0, Math.signum(cap)};
                vertex(o, e, new float[]{0, 0, cap}, m, 60, 60, cn, l, ov);
                vertex(o, e, new float[]{ax, ay, cap}, m, 60 + ax * 12, 60 + ay * 12, cn, l, ov);
                vertex(o, e, new float[]{bx, by, cap}, m, 60 + bx * 12, 60 + by * 12, cn, l, ov);
                vertex(o, e, new float[]{0, 0, cap}, m, 60, 60, cn, l, ov);
            }
        }
    }

    private static void vertex(VertexConsumer o, PoseStack.Pose e, float[] p, int m, float u, float v,
                               float[] n, int light, int overlay) {
        float tu = ((m % 4) * 128 + 1 + u) / 512f, tv = ((m / 4) * 128 + 1 + v) / 512f;
        o.addVertex(e.pose(), p[0], p[1], p[2]).setColor(255, 255, 255, 255).setUv(tu, tv)
                .setOverlay(overlay).setLight(light).setNormal(e, n[0], n[1], n[2]);
    }
}
