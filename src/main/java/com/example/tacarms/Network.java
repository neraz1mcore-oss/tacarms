package com.example.tacarms;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Network {
    public static final int FIRE = 0, RELOAD = 1;

    public record Action(int action, boolean aiming) implements CustomPacketPayload {
        public static final Type<Action> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(TacArms.ID, "action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::action, ByteBufCodecs.BOOL, Action::aiming, Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Action.TYPE, Action.CODEC, (msg, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (msg.action() == FIRE) GunLogic.fire(player, msg.aiming());
            else if (msg.action() == RELOAD) GunLogic.startReload(player);
        });
    }
}
