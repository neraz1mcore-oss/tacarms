package com.example.tacarms;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Серверная часть: выстрелы, урон, перезарядка. */
public final class GunLogic {
    private static final class State {
        long nextShot;
        long reloadEnd;
        int reloadSlot = -1;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer p) { return STATES.computeIfAbsent(p.getUUID(), id -> new State()); }

    static void fire(ServerPlayer player, boolean aiming) {
        ItemStack stack = player.getMainHandItem();
        if (player.isSpectator() || !(stack.getItem() instanceof GunItem gun)) return;
        GunType type = gun.type;
        State s = state(player);
        long now = player.level().getGameTime();
        // Запас в 2 тика на неровный приход пакетов по сети.
        // Слишком далёкое nextShot означает, что игрок сменил мир со своим счётчиком времени.
        if (s.nextShot > now + 100) s.nextShot = now;
        if (now + 2 < s.nextShot) return;
        if (s.reloadSlot >= 0) {
            if (type != GunType.SHOTGUN || gun.ammo(stack) == 0) return;
            s.reloadSlot = -1; // дробовик можно прервать выстрелом
        }
        if (gun.ammo(stack) <= 0) {
            sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.6f);
            return;
        }
        s.nextShot = Math.max(now, s.nextShot) + type.delay;
        if (!player.isCreative()) gun.setAmmo(stack, gun.ammo(stack) - 1);

        float spread = aiming ? type.spread * 0.12f : type.spread;
        if (type == GunType.SHOTGUN) spread = aiming ? 3.5f : type.spread;
        if (!player.onGround()) spread += 3f;
        else if (player.isCrouching()) spread *= 0.7f;

        ServerLevel level = player.serverLevel();
        Map<LivingEntity, Float> hits = new HashMap<>();
        Vec3 start = player.getEyePosition();
        for (int i = 0; i < type.pellets; i++) trace(player, level, type, start, spread, hits);
        hits.forEach((target, damage) -> {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().playerAttack(player), damage);
        });

        switch (type) {
            case PISTOL -> sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 2.5f, 1.4f);
            case SMG -> sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 2.2f, 1.7f);
            case CARBINE -> sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 3f, 1.15f);
            case RIFLE -> sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 3.5f, 0.9f);
            default -> sound(player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 4f,
                    type == GunType.SNIPER ? 0.6f : 0.85f);
        }
    }

    private static void trace(ServerPlayer player, ServerLevel level, GunType type, Vec3 start, float spread,
                              Map<LivingEntity, Float> hits) {
        double k = Math.tan(Math.toRadians(spread)) * 0.5;
        var r = player.getRandom();
        Vec3 dir = player.getLookAngle().add(r.nextGaussian() * k, r.nextGaussian() * k, r.nextGaussian() * k).normalize();
        double range = type == GunType.SHOTGUN ? 40 : type == GunType.SNIPER ? 160 : 96;
        Vec3 end = start.add(dir.scale(range));
        HitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = new AABB(start, end).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end, area,
                (Entity e) -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.isPickable(),
                start.distanceToSqr(end));
        if (hit != null) {
            LivingEntity target = (LivingEntity) hit.getEntity();
            Vec3 at = hit.getLocation();
            boolean head = at.y > target.getEyeY() - 0.22;
            hits.merge(target, type.damage * (head ? 2f : 1f), Float::sum);
            level.sendParticles(head ? ParticleTypes.CRIT : ParticleTypes.DAMAGE_INDICATOR,
                    at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.05);
        } else if (block.getType() != HitResult.Type.MISS) {
            level.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 4, 0.02, 0.02, 0.02, 0.01);
        }
    }

    static void startReload(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof GunItem gun)) return;
        State s = state(player);
        if (s.reloadSlot >= 0 || gun.ammo(stack) >= gun.type.mag) return;
        if (!player.isCreative() && count(player, TacArms.AMMO_ITEMS.get(gun.type.ammo).get()) == 0) return;
        s.reloadSlot = player.getInventory().selected;
        s.reloadEnd = player.level().getGameTime() + gun.type.reload;
        sound(player, SoundEvents.IRON_TRAPDOOR_OPEN, 0.6f, 1.6f);
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s == null || s.reloadSlot < 0) return;
        ItemStack stack = player.getMainHandItem();
        if (player.getInventory().selected != s.reloadSlot || !(stack.getItem() instanceof GunItem gun)) {
            s.reloadSlot = -1;
            return;
        }
        long now = player.level().getGameTime();
        if (now < s.reloadEnd) return;
        boolean single = gun.type == GunType.SHOTGUN;
        int need = single ? 1 : gun.type.mag - gun.ammo(stack);
        Item ammo = TacArms.AMMO_ITEMS.get(gun.type.ammo).get();
        int got = player.isCreative() ? need : take(player, ammo, need);
        gun.setAmmo(stack, gun.ammo(stack) + got);
        sound(player, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.6f, 1.7f);
        boolean more = single && got > 0 && gun.ammo(stack) < gun.type.mag
                && (player.isCreative() || count(player, ammo) > 0);
        if (more) s.reloadEnd = now + gun.type.reload;
        else s.reloadSlot = -1;
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent event) { STATES.remove(event.getEntity().getUUID()); }

    private static int count(ServerPlayer p, Item item) { return p.getInventory().countItem(item); }

    private static int take(ServerPlayer p, Item item, int need) {
        int got = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && got < need; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.is(item)) continue;
            int n = Math.min(need - got, st.getCount());
            st.shrink(n);
            got += n;
        }
        return got;
    }

    private static void sound(ServerPlayer p, SoundEvent event, float volume, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }
}
