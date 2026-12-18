package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.network.BEEffectClientCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class BEPhaseState {
    private static final double OVERLAP_EPSILON = 1.0E-4;

    private static volatile Set<BlockPos> hidden = Collections.emptySet();

    private static volatile int lastHandLight = LightTexture.FULL_BRIGHT;

    public static boolean isHidden(BlockPos pos) {
        return hidden.contains(pos);
    }

    public static int handLight() {
        return lastHandLight;
    }

    public static void rememberHandLight(int packedLight) {
        lastHandLight = packedLight;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        Player player = minecraft.player;

        Set<BlockPos> next = Collections.emptySet();
        if (level instanceof ClientLevel && player != null && !player.isSpectator()) {
            Set<BlockPos> occupied = hiddenPhaseBlocks(level, player);
            if (!occupied.isEmpty()) {
                next = occupied;
            }
        }

        Set<BlockPos> previous = hidden;
        if (!previous.equals(next)) {
            hidden = next;
            markDirty(minecraft, previous);
            markDirty(minecraft, next);
        }
    }

    private static Set<BlockPos> hiddenPhaseBlocks(Level level, Player player) {
        AABB box = player.getBoundingBox();
        int minX = Mth.floor(box.minX + OVERLAP_EPSILON);
        int minY = Mth.floor(box.minY + OVERLAP_EPSILON);
        int minZ = Mth.floor(box.minZ + OVERLAP_EPSILON);
        int maxX = Mth.ceil(box.maxX - OVERLAP_EPSILON) - 1;
        int maxY = Mth.ceil(box.maxY - OVERLAP_EPSILON) - 1;
        int maxZ = Mth.ceil(box.maxZ - OVERLAP_EPSILON) - 1;

        Set<BlockPos> result = new HashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (BEEffectClientCache.has(level.dimension(), pos, BEEffects.PHASE)) {
                        result.add(pos.immutable());
                    }
                }
            }
        }
        return result;
    }

    private static void markDirty(Minecraft minecraft, Set<BlockPos> positions) {
        if (positions.isEmpty()) {
            return;
        }
        LevelRenderer renderer = minecraft.levelRenderer;
        for (BlockPos pos : positions) {
            renderer.setSectionDirtyWithNeighbors(
                    SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getY()),
                    SectionPos.blockToSectionCoord(pos.getZ()));
        }
    }

    public static void clear() {
        hidden = Collections.emptySet();
        lastHandLight = LightTexture.FULL_BRIGHT;
    }
}
