package com.example.tacarms.client;

import com.example.tacarms.GunItem;
import com.example.tacarms.GunType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Оружие и обе руки от первого лица. */
public final class FirstPerson {
    private static final float SCALE = 0.033f;

    static void render(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof GunItem gun)) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        float pt = event.getPartialTick();
        GunType type = gun.type;
        float aim = ClientState.aim(pt);
        if (type == GunType.SNIPER && aim > 0.9f) return; // вместо модели рисуется оптика

        GunModels.Model model = GunModels.get(type);
        float kick = ClientState.kick(pt);
        float reload = ClientState.reloadProgress(pt); // 0..1, -1 если не перезаряжаемся
        float wave = reload < 0 ? 0 : Mth.sin(Mth.clamp(reload, 0, 1) * Mth.PI);
        float inspect = ClientState.inspect(pt);
        float equip = ClientState.equip(pt);
        float sprint = mc.player.isSprinting() && aim < 0.1f && reload < 0 ? 1 : 0;

        // Положение точки хвата: от бедра и в прицеле (мушка строго в центре экрана)
        float hx = 0.17f, hy = type.isPistol() ? -0.19f : -0.21f, hz = type.isPistol() ? -0.52f : -0.42f;
        float az = type.isPistol() ? -0.55f : -0.36f;
        float x = Mth.lerp(aim, hx, 0f);
        float y = Mth.lerp(aim, hy, -model.sightY * SCALE);
        float z = Mth.lerp(aim, hz, az);

        float cycle = ClientState.cycle(pt, type.delay); // 0 сразу после выстрела, 1 готово
        float move = cycle < 1 ? Mth.sin(cycle * Mth.PI) : 0;
        float slide = type.isPistol() ? Math.max(0, 1 - cycle * 2) * 1.8f : 0;
        float mag = reload < 0 || type == GunType.SHOTGUN ? 0 : wave * 9f;
        float pump = type == GunType.SHOTGUN ? move * 2.6f : 0;
        float bolt = type == GunType.SNIPER ? move * 2.4f : (!type.isPistol() ? Math.max(0, 1 - cycle) * 1.2f : 0);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(x, y - equip * 0.35f - sprint * 0.06f, z + kick * 0.05f);
        pose.mulPose(Axis.XP.rotationDegrees(kick * (type.isPistol() ? 9f : 3.5f) * (1 - aim * 0.6f)
                + wave * 14f - equip * 40f));
        pose.mulPose(Axis.YP.rotationDegrees(sprint * 35f + inspect * 55f));
        pose.mulPose(Axis.ZP.rotationDegrees(wave * 28f + inspect * 30f));

        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();

        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        GunRender.draw(model, new GunRender.Anim(slide, mag, pump, bolt), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        if (ClientState.flash()) {
            pose.pushPose();
            pose.translate(0, model.muzzleY, model.muzzleZ - 1.2f);
            flash(pose, buffers);
            pose.popPose();
        }
        pose.popPose();

        // Правая кисть на рукояти
        Vector3f right = new Vector3f(0.3f, -0.6f, 0.4f).mul(SCALE);
        Vector3f rightElbow = new Vector3f(type.isPistol() ? 0.16f : 0.14f, -0.2f, 0.34f);
        arm(mc.player, pose, buffers, light, right, rightElbow, true);

        // Левая: под правой (пистолет) или на цевье (длинное оружие)
        Vector3f left = new Vector3f(type.isPistol() ? -0.7f : -0.5f, model.supportY - 0.6f, model.supportZ).mul(SCALE);
        float pumpShift = pump * SCALE;
        left.z += pumpShift;
        if (reload >= 0) left.lerp(new Vector3f(-1f, -5f - mag, -3f).mul(SCALE), wave);
        Vector3f leftElbow = new Vector3f(type.isPistol() ? -0.26f : -0.3f, -0.24f, type.isPistol() ? 0.32f : 0.06f);
        arm(mc.player, pose, buffers, light, left, leftElbow, false);
        pose.popPose();
    }

    private static void flash(PoseStack pose, MultiBufferSource buffers) {
        var out = buffers.getBuffer(RenderType.lightning());
        var m = pose.last().pose();
        for (int i = 0; i < 6; i++) {
            float a = Mth.TWO_PI * i / 6, b = a + 0.5f;
            out.addVertex(m, 0, 0, 0.8f).setColor(255, 240, 170, 230);
            out.addVertex(m, Mth.cos(a) * 1.8f, Mth.sin(a) * 1.8f, 0).setColor(255, 140, 30, 0);
            out.addVertex(m, Mth.cos(b) * 0.7f, Mth.sin(b) * 0.7f, -2.5f).setColor(255, 180, 60, 120);
            out.addVertex(m, 0, 0, -1.5f).setColor(255, 240, 170, 230);
        }
    }

    /** Рука игрока (с его скином) от локтя к кисти. */
    private static void arm(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffers, int light,
                            Vector3f hand, Vector3f elbowOffset, boolean rightSide) {
        var renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher()
                .<AbstractClientPlayer>getRenderer(player);
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        ModelPart part = rightSide ? model.rightArm : model.leftArm;
        ModelPart sleeve = rightSide ? model.rightSleeve : model.leftSleeve;
        var out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));

        Vector3f direction = new Vector3f(elbowOffset).negate().normalize();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction));
        pose.scale(0.45f, 0.85f, 0.45f); // толщина и длина рук
        pose.translate((rightSide ? 1 : -1) / 16f, -10 / 16f, 0);
        for (ModelPart p : new ModelPart[]{part, sleeve}) {
            PartPose saved = p.storePose();
            boolean visible = p.visible;
            p.loadPose(PartPose.ZERO);
            p.visible = true;
            p.render(pose, out, light, OverlayTexture.NO_OVERLAY);
            p.loadPose(saved);
            p.visible = visible;
        }
        pose.popPose();
    }
}
