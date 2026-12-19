package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.network.BEEffectClientCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.*;

public final class BEPhantomState {
    private static final long HIDE_DELAY_TICKS = 60L;

    private static volatile Set<BlockPos> hidden = Collections.emptySet();
    private static final Map<BlockPos, Long> hideAt = new HashMap<>();
    private static ResourceKey<Level> lastDimension;

    public static boolean isHidden(BlockPos pos) {
        return hidden.contains(pos);
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level instanceof ClientLevel clientLevel ? clientLevel : null;
        Player player = minecraft.player;

        if (level != null && !level.dimension().equals(lastDimension)) {
            hidden = Collections.emptySet();
            hideAt.clear();
            lastDimension = level.dimension();
        }

        Set<BlockPos> desiredHidden = Collections.emptySet();
        if (level != null && player != null) {
            Set<BlockPos> phantomPositions = BEEffectClientCache.positions(level.dimension(), BEEffects.PHANTOM);
            if (!phantomPositions.isEmpty()) {
                Set<Block> heldBlocks = heldBlocks(player);
                Set<BlockPos> result = new HashSet<>();
                for (BlockPos pos : phantomPositions) {
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    Block block = rawBlockAt(level, pos);
                    if (block != null && !heldBlocks.contains(block)) {
                        result.add(pos.immutable());
                    }
                }
                if (!result.isEmpty()) {
                    desiredHidden = result;
                }
            }
        }

        long gameTime = level != null ? level.getGameTime() : 0L;
        hideAt.keySet().retainAll(desiredHidden);
        Set<BlockPos> next = new HashSet<>();
        for (BlockPos pos : desiredHidden) {
            if (hidden.contains(pos)) {
                next.add(pos);
                continue;
            }
            Long pending = hideAt.get(pos);
            if (pending == null) {
                hideAt.put(pos, gameTime + HIDE_DELAY_TICKS);
            } else if (gameTime >= pending) {
                hideAt.remove(pos);
                next.add(pos);
            }
        }

        Set<BlockPos> previous = hidden;
        if (!previous.equals(next)) {
            hidden = next;
            markDirty(minecraft, previous);
            markDirty(minecraft, next);
        }
    }

    private static Set<Block> heldBlocks(Player player) {
        Set<Block> blocks = new HashSet<>(2);
        addHeldBlock(blocks, player.getMainHandItem());
        addHeldBlock(blocks, player.getOffhandItem());
        return blocks;
    }

    private static void addHeldBlock(Set<Block> blocks, ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
            blocks.add(blockItem.getBlock());
        }
    }

    private static Block rawBlockAt(ClientLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, false);
        if (chunk == null) {
            return null;
        }
        BlockState state = chunk.getBlockState(pos);
        return state.isAir() ? null : state.getBlock();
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
        hideAt.clear();
        lastDimension = null;
    }
}
