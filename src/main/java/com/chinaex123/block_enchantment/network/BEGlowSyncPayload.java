package com.chinaex123.block_enchantment.network;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public record BEGlowSyncPayload(ResourceKey<Level> dimension, boolean fullSync, List<BlockPos> positions, boolean glowing)
        implements CustomPacketPayload {
    public static final Type<BEGlowSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockEnchantment.MODID, "sync_block_glow"));

    public static final StreamCodec<FriendlyByteBuf, BEGlowSyncPayload> STREAM_CODEC =
            StreamCodec.ofMember(BEGlowSyncPayload::encode, BEGlowSyncPayload::decode);

    public static BEGlowSyncPayload fullSync(ResourceKey<Level> dimension, List<BlockPos> positions) {
        return new BEGlowSyncPayload(dimension, true, List.copyOf(positions), false);
    }

    public static BEGlowSyncPayload update(ResourceKey<Level> dimension, BlockPos pos, boolean glowing) {
        return new BEGlowSyncPayload(dimension, false, List.of(pos.immutable()), glowing);
    }

    @Override
    public Type<BEGlowSyncPayload> type() {
        return TYPE;
    }

    private static void encode(BEGlowSyncPayload payload, FriendlyByteBuf buf) {
        buf.writeResourceLocation(payload.dimension.location());
        buf.writeBoolean(payload.fullSync);
        buf.writeVarInt(payload.positions.size());
        for (BlockPos pos : payload.positions) {
            buf.writeBlockPos(pos);
        }
        if (!payload.fullSync) {
            buf.writeBoolean(payload.glowing);
        }
    }

    private static BEGlowSyncPayload decode(FriendlyByteBuf buf) {
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation());
        boolean fullSync = buf.readBoolean();
        int size = buf.readVarInt();
        List<BlockPos> positions = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            positions.add(buf.readBlockPos());
        }
        boolean glowing = !fullSync && buf.readBoolean();
        return new BEGlowSyncPayload(dimension, fullSync, List.copyOf(positions), glowing);
    }
}
