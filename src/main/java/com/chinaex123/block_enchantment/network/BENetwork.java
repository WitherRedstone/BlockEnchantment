package com.chinaex123.block_enchantment.network;

import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.Set;

public final class BENetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BENetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(BEGlowSyncPayload.TYPE, BEGlowSyncPayload.STREAM_CODEC,
                (payload, context) -> BEGlowClientCache.apply(payload));
    }

    public static void sendFullSync(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        sendFullSync(player, level);
    }

    public static void sendFullSync(ServerPlayer player, ServerLevel level) {
        Set<BlockPos> positions = BlockEnchantmentData.get(level).glowingPositions(level);
        PacketDistributor.sendToPlayer(player,
                BEGlowSyncPayload.fullSync(level.dimension(), List.copyOf(positions)));
    }

    public static void sendGlowUpdate(ServerLevel level, BlockPos pos, boolean glowing) {
        PacketDistributor.sendToPlayersInDimension(level,
                BEGlowSyncPayload.update(level.dimension(), pos, glowing));
    }
}
