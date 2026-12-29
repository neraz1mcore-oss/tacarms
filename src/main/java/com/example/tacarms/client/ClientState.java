package com.example.tacarms.client;

import com.example.tacarms.GunItem;
import com.example.tacarms.GunType;
import com.example.tacarms.Network;
import com.example.tacarms.TacArms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Управление и таймеры анимаций на клиенте. */
public final class ClientState {
    private static float aim, aimOld, kick, kickOld;
    private static boolean toggleMode, toggled;
    private static int cooldown, sinceShot = 100, reloadTicks = -1, inspectTicks, equipTicks, slot = -1;
    private static GunType held;

    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;
        ItemStack stack = player.getMainHandItem();
        GunItem gun = stack.getItem() instanceof GunItem g ? g : null;

        aimOld = aim;
        kickOld = kick;
        kick *= 0.55f;
        sinceShot++;
        if (cooldown > 0) cooldown--;
        if (inspectTicks > 0) inspectTicks--;
        if (equipTicks > 0) equipTicks--;

        GunType now = gun == null ? null : gun.type;
        if (now != held || player.getInventory().selected != slot) {
            held = now;
            slot = player.getInventory().selected;
            reloadTicks = -1;
            toggled = false;
            inspectTicks = 0;
            equipTicks = 8;
            cooldown = 4;
            sinceShot = 100;
        }

        // Забираем все нажатия всегда, чтобы они не копились
        boolean fireClick = false, aimClick = false, reloadClick = false, inspectClick = false;
        while (Keys.FIRE.consumeClick()) fireClick = true;
        while (Keys.AIM.consumeClick()) aimClick = true;
        while (Keys.RELOAD.consumeClick()) reloadClick = true;
        while (Keys.INSPECT.consumeClick()) inspectClick = true;
        while (Keys.AIM_MODE.consumeClick()) {
            toggleMode = !toggleMode;
            toggled = false;
            player.displayClientMessage(Component.translatable(toggleMode ? "msg.tacarms.toggle" : "msg.tacarms.hold"), true);
        }

        if (gun == null || mc.screen != null || player.isSpectator()) {
            aim = 0;
            toggled = false;
            return;
        }
        GunType type = gun.type;

        if (toggleMode && aimClick) toggled = !toggled;
        boolean wantAim = (toggleMode ? toggled : Keys.AIM.isDown()) && reloadTicks < 0 && !player.isSprinting();
        aim = Mth.clamp(aim + (wantAim ? 0.25f : -0.25f), 0, 1);

        if (reloadTicks >= 0) {
            reloadTicks++;
            if (reloadTicks >= type.reload) {
                // дробовик заряжается по патрону, пока есть место
                boolean more = type == GunType.SHOTGUN && gun.ammo(stack) < type.mag - 1 && hasAmmo(player, type);
                reloadTicks = more ? 0 : -1;
            }
        }
        if (reloadClick && reloadTicks < 0 && gun.ammo(stack) < type.mag && hasAmmo(player, type)) {
            reloadTicks = 0;
            inspectTicks = 0;
            send(Network.RELOAD);
        }
        if (inspectClick && reloadTicks < 0 && aim == 0) inspectTicks = 50;

        boolean shoot = fireClick || (type.auto && Keys.FIRE.isDown());
        boolean interrupt = type == GunType.SHOTGUN && reloadTicks >= 0 && gun.ammo(stack) > 0;
        if (shoot && cooldown == 0 && (reloadTicks < 0 || interrupt)) {
            cooldown = type.delay;
            send(Network.FIRE);
            if (gun.ammo(stack) > 0) {
                reloadTicks = -1;
                inspectTicks = 0;
                sinceShot = 0;
                kick = 1;
                float r = type.recoil * (aim > 0.5f ? 0.65f : 1f);
                player.setXRot(Mth.clamp(player.getXRot() - r, -90, 90));
                player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5f) * r * 0.7f);
            } else if (hasAmmo(player, type)) {
                reloadTicks = 0; // пустой магазин: автоперезарядка
                send(Network.RELOAD);
            }
        }
    }

    private static void send(int action) { PacketDistributor.sendToServer(new Network.Action(action, aim > 0.5f)); }

    private static boolean hasAmmo(LocalPlayer p, GunType type) {
        return p.isCreative() || p.getInventory().countItem(TacArms.AMMO_ITEMS.get(type.ammo).get()) > 0;
    }

    static float aim(float pt) {
        float v = Mth.lerp(pt, aimOld, aim);
        return v * v * (3 - 2 * v);
    }
    static float kick(float pt) { return Mth.lerp(pt, kickOld, kick); }
    static float reloadProgress(float pt) {
        return reloadTicks < 0 || held == null ? -1 : Math.min(1, (reloadTicks + pt) / held.reload);
    }
    static float cycle(float pt, int delay) { return Math.min(1, (sinceShot + pt) / delay); }
    static float equip(float pt) { return Math.max(0, equipTicks - pt) / 8f; }
    static float inspect(float pt) {
        return inspectTicks <= 0 ? 0 : Mth.sin((50 - inspectTicks + pt) / 50f * Mth.PI);
    }
    static boolean flash() { return sinceShot == 0; }
}
