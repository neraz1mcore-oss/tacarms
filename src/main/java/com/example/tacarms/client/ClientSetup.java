package com.example.tacarms.client;

import com.example.tacarms.GunItem;
import com.example.tacarms.GunType;
import com.example.tacarms.TacArms;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientSetup {
    public static void init(IEventBus modBus) {
        modBus.addListener(Keys::register);
        modBus.addListener(ClientSetup::extensions);
        modBus.addListener(ClientSetup::layers);
        NeoForge.EVENT_BUS.addListener(ClientState::tick);
        NeoForge.EVENT_BUS.addListener(FirstPerson::render);
        NeoForge.EVENT_BUS.addListener(ClientSetup::fov);
        NeoForge.EVENT_BUS.addListener(ClientSetup::sensitivity);
        NeoForge.EVENT_BUS.addListener(ClientSetup::interaction);
        NeoForge.EVENT_BUS.addListener(ClientSetup::crosshair);
    }

    private static GunItem held() {
        var p = Minecraft.getInstance().player;
        return p != null && p.getMainHandItem().getItem() instanceof GunItem g ? g : null;
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions ext = new IClientItemExtensions() {
            private GunItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GunItemRenderer();
                return renderer;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
        };
        TacArms.GUNS.values().forEach(gun -> event.registerItem(ext, gun.get()));
    }

    private static void fov(ViewportEvent.ComputeFov event) {
        GunItem gun = held();
        if (gun == null || !event.usedConfiguredFov()) return;
        float aim = ClientState.aim((float) event.getPartialTick());
        event.setFOV(event.getFOV() / (1 + (gun.type.zoom - 1) * aim));
    }

    private static void sensitivity(CalculatePlayerTurnEvent event) {
        GunItem gun = held();
        if (gun != null && ClientState.aim(1) > 0.5f && gun.type == GunType.SNIPER)
            event.setMouseSensitivity(event.getMouseSensitivity() * 0.35);
    }

    /** С оружием в руках мышь не бьёт и не ломает блоки; двери и кнопки открываются. */
    private static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if (held() == null) return;
        var hit = Minecraft.getInstance().hitResult;
        boolean useOnBlock = event.isUseItem() && hit != null && hit.getType() == HitResult.Type.BLOCK;
        if (event.isAttack() || (event.isUseItem() && !useOnBlock)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static void crosshair(RenderGuiLayerEvent.Pre event) {
        if (held() != null && event.getName().equals(VanillaGuiLayers.CROSSHAIR)) event.setCanceled(true);
    }

    private static void layers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(TacArms.ID, "hud"), ClientSetup::hud);
    }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        GunItem gun = held();
        Minecraft mc = Minecraft.getInstance();
        if (gun == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float aim = ClientState.aim(delta.getGameTimeDeltaPartialTick(false));
        boolean first = mc.options.getCameraType().isFirstPerson();

        if (gun.type == GunType.SNIPER && aim > 0.9f && first) {
            int r = (int) (h * 0.45f);
            g.fill(0, 0, w, cy - r, 0xFF000000);
            g.fill(0, cy + r, w, h, 0xFF000000);
            for (int y = -r; y < r; y++) {
                int half = (int) Math.sqrt(r * r - y * y);
                g.fill(0, cy + y, cx - half, cy + y + 1, 0xFF000000);
                g.fill(cx + half, cy + y, w, cy + y + 1, 0xFF000000);
            }
            g.fill(cx - r, cy, cx + r, cy + 1, 0xFF000000);
            g.fill(cx, cy - r, cx + 1, cy + r, 0xFF000000);
        } else if (aim < 0.5f && gun.type != GunType.SNIPER) {
            int gap = (int) (3 + gun.type.spread + ClientState.kick(1) * 6);
            g.fill(cx - gap - 4, cy, cx - gap, cy + 1, 0xFFFFFFFF);
            g.fill(cx + gap, cy, cx + gap + 4, cy + 1, 0xFFFFFFFF);
            g.fill(cx, cy - gap - 4, cx + 1, cy - gap, 0xFFFFFFFF);
            g.fill(cx, cy + gap, cx + 1, cy + gap + 4, 0xFFFFFFFF);
        }

        ItemStack stack = mc.player.getMainHandItem();
        int reserve = mc.player.getInventory().countItem(TacArms.AMMO_ITEMS.get(gun.type.ammo).get());
        String text = gun.ammo(stack) + " / " + (mc.player.isCreative() ? "∞" : String.valueOf(reserve));
        g.drawString(mc.font, stack.getHoverName(), w - mc.font.width(stack.getHoverName()) - 10, h - 34, 0xFFFFFF);
        g.drawString(mc.font, text, w - mc.font.width(text) - 10, h - 22, gun.ammo(stack) == 0 ? 0xFF5555 : 0xFFD966);
    }
}
