package com.chinaex123.block_enchantment.network;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class BEEffectClientCache {
    private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> EFFECTS = new HashMap<>();

    public static void apply(BEEffectSyncPayload payload) {
        ResourceKey<Level> dimension = payload.dimension();
        if (payload.fullSync()) {
            Map<BlockPos, Integer> effects = new HashMap<>();
            for (int i = 0; i < payload.positions().size(); i++) {
                effects.put(payload.positions().get(i).immutable(), payload.flags().get(i));
            }
            if (effects.isEmpty()) {
                EFFECTS.remove(dimension);
            } else {
                EFFECTS.put(dimension, effects);
            }
            return;
        }

        Map<BlockPos, Integer> effects = EFFECTS.computeIfAbsent(dimension, key -> new HashMap<>());
        for (int i = 0; i < payload.positions().size(); i++) {
            BlockPos pos = payload.positions().get(i).immutable();
            int flags = payload.flags().get(i);
            if (flags == 0) {
                effects.remove(pos);
            } else {
                effects.put(pos, flags);
            }
        }
        if (effects.isEmpty()) {
            EFFECTS.remove(dimension);
        }
    }

    public static boolean has(ResourceKey<Level> dimension, BlockPos pos, int flag) {
        Map<BlockPos, Integer> effects = EFFECTS.get(dimension);
        Integer flags = effects == null ? null : effects.get(pos);
        return flags != null && (flags & flag) != 0;
    }

    public static Set<BlockPos> positions(ResourceKey<Level> dimension, int chunkX, int chunkZ, int flag) {
        Map<BlockPos, Integer> effects = EFFECTS.get(dimension);
        if (effects == null) {
            return Set.of();
        }
        Set<BlockPos> positions = new HashSet<>();
        for (Map.Entry<BlockPos, Integer> entry : effects.entrySet()) {
            BlockPos pos = entry.getKey();
            if ((entry.getValue() & flag) != 0 && pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ) {
                positions.add(pos);
            }
        }
        return positions;
    }

    public static Set<BlockPos> positions(ResourceKey<Level> dimension, int flag) {
        Map<BlockPos, Integer> effects = EFFECTS.get(dimension);
        if (effects == null) {
            return Set.of();
        }
        Set<BlockPos> positions = new HashSet<>();
        for (Map.Entry<BlockPos, Integer> entry : effects.entrySet()) {
            if ((entry.getValue() & flag) != 0) {
                positions.add(entry.getKey());
            }
        }
        return positions;
    }

    public static void clear() {
        EFFECTS.clear();
    }
}
