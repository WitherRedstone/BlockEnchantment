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
import java.util.Map;

public record BEEffectSyncPayload(ResourceKey<Level> dimension, boolean fullSync, List<BlockPos> positions, List<Integer> flags)
        implements CustomPacketPayload {
    public static final Type<BEEffectSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockEnchantment.MODID, "sync_block_effects"));

    public static final StreamCodec<FriendlyByteBuf, BEEffectSyncPayload> STREAM_CODEC =
            StreamCodec.ofMember(BEEffectSyncPayload::encode, BEEffectSyncPayload::decode);

    public static BEEffectSyncPayload fullSync(ResourceKey<Level> dimension, Map<BlockPos, Integer> effects) {
        List<BlockPos> positions = new ArrayList<>(effects.size());
        List<Integer> flags = new ArrayList<>(effects.size());
        for (Map.Entry<BlockPos, Integer> entry : effects.entrySet()) {
            positions.add(entry.getKey().immutable());
            flags.add(entry.getValue());
        }
        return new BEEffectSyncPayload(dimension, true, List.copyOf(positions), List.copyOf(flags));
    }

    public static BEEffectSyncPayload update(ResourceKey<Level> dimension, BlockPos pos, int flags) {
        return new BEEffectSyncPayload(dimension, false, List.of(pos.immutable()), List.of(flags));
    }

    @Override
    public Type<BEEffectSyncPayload> type() {
        return TYPE;
    }

    private static void encode(BEEffectSyncPayload payload, FriendlyByteBuf buf) {
        buf.writeResourceLocation(payload.dimension.location());
        buf.writeBoolean(payload.fullSync);
        buf.writeVarInt(payload.positions.size());
        for (int i = 0; i < payload.positions.size(); i++) {
            buf.writeBlockPos(payload.positions.get(i));
            buf.writeVarInt(payload.flags.get(i));
        }
    }

    private static BEEffectSyncPayload decode(FriendlyByteBuf buf) {
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation());
        boolean fullSync = buf.readBoolean();
        int size = buf.readVarInt();
        List<BlockPos> positions = new ArrayList<>(size);
        List<Integer> flags = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            positions.add(buf.readBlockPos().immutable());
            flags.add(buf.readVarInt());
        }
        return new BEEffectSyncPayload(dimension, fullSync, List.copyOf(positions), List.copyOf(flags));
    }
}
