package com.example.tacarms;

import com.example.tacarms.client.ClientSetup;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.EnumMap;
import java.util.Map;

@Mod(TacArms.ID)
public class TacArms {
    public static final String ID = "tacarms";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AMMO =
            COMPONENTS.register("ammo", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final Map<GunType, DeferredItem<GunItem>> GUNS = new EnumMap<>(GunType.class);
    public static final Map<GunType.Ammo, DeferredItem<Item>> AMMO_ITEMS = new EnumMap<>(GunType.Ammo.class);

    static {
        for (GunType type : GunType.values())
            GUNS.put(type, ITEMS.register(type.id, () -> new GunItem(type)));
        for (GunType.Ammo ammo : GunType.Ammo.values()) {
            String name = ammo == GunType.Ammo.SHELL ? "shell" : ammo.name().toLowerCase(java.util.Locale.ROOT) + "_ammo";
            AMMO_ITEMS.put(ammo, ITEMS.registerSimpleItem(name));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.tacarms"))
                .icon(() -> new ItemStack(GUNS.get(GunType.RIFLE).get()))
                .displayItems((params, out) -> {
                    for (var gun : GUNS.values()) {
                        ItemStack stack = new ItemStack(gun.get());
                        gun.get().setAmmo(stack, gun.get().type.mag);
                        out.accept(stack);
                    }
                    AMMO_ITEMS.values().forEach(a -> out.accept(a.get()));
                }).build());
    }

    public TacArms(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(Network::register);
        NeoForge.EVENT_BUS.addListener(GunLogic::tick);
        NeoForge.EVENT_BUS.addListener(GunLogic::logout);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientSetup.init(modBus);
    }
}
