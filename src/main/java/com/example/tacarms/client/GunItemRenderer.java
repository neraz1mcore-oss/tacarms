package com.example.tacarms.client;

import com.example.tacarms.GunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Как оружие выглядит в инвентаре, на земле и в руках других игроков. */
public class GunItemRenderer extends BlockEntityWithoutLevelRenderer {
    public GunItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof GunItem gun)) return;
        GunModels.Model model = GunModels.get(gun.type);
        float min = 3, max = -3;
        for (var p : model.parts) {
            min = Math.min(min, p.z() - p.sz() / 2);
            max = Math.max(max, p.z() + p.sz() / 2);
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (context == ItemDisplayContext.GUI) {
            float s = 1.15f / (max - min);
            pose.mulPose(Axis.ZP.rotationDegrees(35));
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.scale(s, s, s);
            pose.translate(0, -1.0, -(min + max) / 2);
        } else {
            float s = 0.048f;
            pose.scale(s, s, s);
            if (context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
                if (context == ItemDisplayContext.FIXED) pose.mulPose(Axis.YP.rotationDegrees(90));
                pose.translate(0, 0, -(min + max) / 2);
            }
        }
        GunRender.draw(model, GunRender.Anim.NONE, pose, buffers, light, overlay);
        pose.popPose();
    }
}
