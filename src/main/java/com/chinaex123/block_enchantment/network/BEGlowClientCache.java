package com.chinaex123.block_enchantment.network;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class BEGlowClientCache {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> GLOWING = new HashMap<>();

    public static void apply(BEGlowSyncPayload payload) {
        ResourceKey<Level> dimension = payload.dimension();
        if (payload.fullSync()) {
            if (payload.positions().isEmpty()) {
                GLOWING.remove(dimension);
            } else {
                GLOWING.put(dimension, new HashSet<>(payload.positions()));
            }
            return;
        }

        Set<BlockPos> positions = GLOWING.computeIfAbsent(dimension, key -> new HashSet<>());
        for (BlockPos pos : payload.positions()) {
            if (payload.glowing()) {
                positions.add(pos.immutable());
            } else {
                positions.remove(pos);
            }
        }
        if (positions.isEmpty()) {
            GLOWING.remove(dimension);
        }
    }

    public static Set<BlockPos> get(ResourceKey<Level> dimension) {
        return GLOWING.getOrDefault(dimension, Set.of());
    }

    public static void clear() {
        GLOWING.clear();
    }
}
