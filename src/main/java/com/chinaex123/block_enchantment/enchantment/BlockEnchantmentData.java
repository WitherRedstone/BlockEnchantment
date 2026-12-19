package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BENetwork;
import com.chinaex123.block_enchantment.util.BEEnchantmentUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class BlockEnchantmentData extends SavedData {
    private static final String DATA_NAME = BlockEnchantment.MODID + "_blocks";
    private static final String BLOCKS_TAG = "blocks";
    private static final String BLOCK_TAG = "block";
    private static final String ENCHANTMENTS_TAG = "enchantments";
    private static final long PENDING_TRANSFER_TTL = 2L;
    private static final SavedData.Factory<BlockEnchantmentData> FACTORY =
            new SavedData.Factory<>(BlockEnchantmentData::new, BlockEnchantmentData::load);

    private static final Map<ServerLevel, Map<Long, PendingTransfer>> PENDING_TRANSFERS = new WeakHashMap<>();

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    public static BlockEnchantmentData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Entry get(ServerLevel level, BlockPos pos) {
        Entry entry = this.entries.get(pos);
        if (entry == null) {
            return null;
        }
        Block currentBlock = level.getBlockState(pos).getBlock();
        if (currentBlock != entry.block()) {
            Entry transferred = transferSoilEnchantments(level, pos, entry, currentBlock);
            if (transferred != null) {
                return transferred;
            }
            this.entries.remove(pos);
            this.setDirty();
            BENetwork.sendGlowUpdate(level, pos, false);
            BENetwork.sendEffectUpdate(level, pos, 0);
            refreshLight(level, pos, entry, null);
            return null;
        }
        return entry;
    }

    private Entry transferSoilEnchantments(ServerLevel level, BlockPos pos, Entry entry, Block currentBlock) {
        if (!inheritsSoilEnchantments(entry.block(), currentBlock)) {
            return null;
        }
        Entry transferred = new Entry(currentBlock, entry.enchantments());
        this.entries.put(pos, transferred);
        this.setDirty();
        BENetwork.sendGlowUpdate(level, pos, isGlowing(transferred.enchantments()));
        BENetwork.sendEffectUpdate(level, pos, BEEffects.flags(transferred.enchantments()));
        refreshLight(level, pos, entry, transferred);
        return transferred;
    }

    private static boolean inheritsSoilEnchantments(Block previous, Block next) {
        if (previous == next) {
            return false;
        }
        return isSoilBlock(previous) && isSoilBlock(next);
    }

    private static boolean isSoilBlock(Block block) {
        return block.defaultBlockState().is(BlockTags.DIRT)
                || block == Blocks.FARMLAND
                || block == Blocks.DIRT_PATH
                || block == Blocks.GRASS_BLOCK
                || block == Blocks.COARSE_DIRT
                || block == Blocks.DIRT
                || block == Blocks.ROOTED_DIRT
                || block instanceof FarmBlock
                || block instanceof GrassBlock
                || block instanceof DirtPathBlock;
    }

    public static void queueTransfer(ServerLevel level, BlockPos pos, Block targetBlock, ItemEnchantments enchantments) {
        PENDING_TRANSFERS.computeIfAbsent(level, ignored -> new HashMap<>())
                .put(pos.asLong(), new PendingTransfer(targetBlock, enchantments, level.getGameTime()));
    }

    public static void applyPendingTransfer(ServerLevel level, BlockPos pos, BlockState newState) {
        Map<Long, PendingTransfer> pending = PENDING_TRANSFERS.get(level);
        if (pending == null) {
            return;
        }
        PendingTransfer transfer = pending.remove(pos.asLong());
        if (transfer == null || newState.getBlock() != transfer.targetBlock()) {
            return;
        }
        BlockEnchantmentData data = get(level);
        Entry existing = data.peek(pos);
        if (existing != null && existing.block() == transfer.targetBlock()) {
            return;
        }
        data.put(level, pos, transfer.targetBlock(), transfer.enchantments());
    }

    public static void prunePendingTransfers(ServerLevel level) {
        Map<Long, PendingTransfer> pending = PENDING_TRANSFERS.get(level);
        if (pending == null) {
            return;
        }
        long now = level.getGameTime();
        pending.values().removeIf(transfer -> now - transfer.gameTime() > PENDING_TRANSFER_TTL);
        if (pending.isEmpty()) {
            PENDING_TRANSFERS.remove(level);
        }
    }

    public Entry peek(BlockPos pos) {
        return this.entries.get(pos);
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public void put(ServerLevel level, BlockPos pos, Block block, ItemEnchantments enchantments) {
        if (enchantments.isEmpty()) {
            this.remove(level, pos);
        } else {
            Entry previous = this.entries.get(pos);
            Entry entry = new Entry(block, enchantments);
            this.entries.put(pos.immutable(), entry);
            this.setDirty();
            BENetwork.sendGlowUpdate(level, pos, isGlowing(enchantments));
            BENetwork.sendEffectUpdate(level, pos, BEEffects.flags(enchantments));
            refreshLight(level, pos, previous, entry);
        }
    }

    public void remove(ServerLevel level, BlockPos pos) {
        Entry previous = this.entries.remove(pos);
        if (previous != null) {
            this.setDirty();
            BENetwork.sendGlowUpdate(level, pos, false);
            BENetwork.sendEffectUpdate(level, pos, 0);
            refreshLight(level, pos, previous, null);
        }
    }

    public Set<BlockPos> glowingPositions(ServerLevel level) {
        Set<BlockPos> positions = new HashSet<>();
        Iterator<Map.Entry<BlockPos, Entry>> iterator = this.entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, Entry> mapEntry = iterator.next();
            BlockPos pos = mapEntry.getKey();
            Entry entry = mapEntry.getValue();
            Block currentBlock = level.getBlockState(pos).getBlock();
            if (currentBlock != entry.block()) {
                Entry transferred = inheritsSoilEnchantments(entry.block(), currentBlock)
                        ? new Entry(currentBlock, entry.enchantments())
                        : null;
                if (transferred != null) {
                    mapEntry.setValue(transferred);
                    this.setDirty();
                    entry = transferred;
                } else {
                    iterator.remove();
                    this.setDirty();
                    BENetwork.sendGlowUpdate(level, pos, false);
                    BENetwork.sendEffectUpdate(level, pos, 0);
                    refreshLight(level, pos, entry, null);
                    continue;
                }
            }
            if (isGlowing(entry.enchantments())) {
                positions.add(pos);
            }
        }
        return positions;
    }

    private static void refreshLight(ServerLevel level, BlockPos pos, @Nullable Entry previous, @Nullable Entry next) {
        boolean was = previous != null && BEEnchantmentHelper.has(previous.enchantments(), BEEnchantments.SELFLIGHT);
        boolean is = next != null && BEEnchantmentHelper.has(next.enchantments(), BEEnchantments.SELFLIGHT);
        boolean wasPhantom = previous != null && BEEnchantmentHelper.has(previous.enchantments(), BEEnchantments.PHANTOM);
        boolean isPhantom = next != null && BEEnchantmentHelper.has(next.enchantments(), BEEnchantments.PHANTOM);
        if (wasPhantom != isPhantom) {
            var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            chunk.getSkyLightSources().update(chunk, pos.getX() & 15, pos.getY(), pos.getZ() & 15);
            level.getLightEngine().checkBlock(pos);
        }
        if (was != is) {
            level.getLightEngine().checkBlock(pos);
        }
    }

    public Map<BlockPos, Integer> effectPositions() {
        Map<BlockPos, Integer> positions = new HashMap<>();
        for (Map.Entry<BlockPos, Entry> entry : this.entries.entrySet()) {
            int flags = BEEffects.flags(entry.getValue().enchantments());
            if (flags != 0) {
                positions.put(entry.getKey().immutable(), flags);
            }
        }
        return positions;
    }

    public Set<BlockPos> positionsWith(ResourceKey<Enchantment> key) {
        Set<BlockPos> positions = new HashSet<>();
        for (Map.Entry<BlockPos, Entry> entry : this.entries.entrySet()) {
            if (BEEnchantmentHelper.has(entry.getValue().enchantments(), key)) {
                positions.add(entry.getKey());
            }
        }
        return positions;
    }

    public Set<BlockPos> positions(int chunkX, int chunkZ, int flag) {
        Set<BlockPos> positions = new HashSet<>();
        for (Map.Entry<BlockPos, Entry> entry : this.entries.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ
                    && (BEEffects.flags(entry.getValue().enchantments()) & flag) != 0) {
                positions.add(pos);
            }
        }
        return positions;
    }

    public static boolean isGlowing(ItemEnchantments enchantments) {
        return !enchantments.isEmpty() && !BEEnchantmentHelper.has(enchantments, BEEnchantments.GLOWLESS);
    }

    public boolean hasEnchantment(ServerLevel level, BlockPos pos, ResourceKey<Enchantment> key) {
        Entry entry = this.get(level, pos);
        return entry != null && BEEnchantmentHelper.has(entry.enchantments(), key);
    }

    public boolean protectsFromFire(ServerLevel level, BlockPos pos) {
        return this.hasEnchantment(level, pos, BEEnchantments.FIREPROOF)
                || this.hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag blocksTag = new CompoundTag();
        for (Map.Entry<BlockPos, Entry> entry : this.entries.entrySet()) {
            CompoundTag blockTag = new CompoundTag();
            BlockPos pos = entry.getKey();
            blockTag.putInt("x", pos.getX());
            blockTag.putInt("y", pos.getY());
            blockTag.putInt("z", pos.getZ());
            blockTag.putString(BLOCK_TAG, BuiltInRegistries.BLOCK.getKey(entry.getValue().block()).toString());
            blockTag.put(ENCHANTMENTS_TAG, BEEnchantmentUtil.saveEnchantments(entry.getValue().enchantments()));
            blocksTag.put(Long.toString(pos.asLong()), blockTag);
        }
        tag.put(BLOCKS_TAG, blocksTag);
        return tag;
    }

    public static BlockEnchantmentData load(CompoundTag tag, HolderLookup.Provider registries) {
        BlockEnchantmentData data = new BlockEnchantmentData();
        CompoundTag blocksTag = tag.getCompound(BLOCKS_TAG);
        for (String key : blocksTag.getAllKeys()) {
            CompoundTag blockTag = blocksTag.getCompound(key);
            BlockPos pos = new BlockPos(blockTag.getInt("x"), blockTag.getInt("y"), blockTag.getInt("z"));
            ResourceLocation blockId = ResourceLocation.tryParse(blockTag.getString(BLOCK_TAG));
            if (blockId == null) {
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.getOptional(blockId).orElse(null);
            if (block == null) {
                continue;
            }
            ItemEnchantments immutable = BEEnchantmentUtil.loadEnchantments(registries, blockTag.getCompound(ENCHANTMENTS_TAG));
            if (!immutable.isEmpty()) {
                data.entries.put(pos, new Entry(block, immutable));
            }
        }
        return data;
    }

    public record Entry(Block block, ItemEnchantments enchantments) {
    }

    private record PendingTransfer(Block targetBlock, ItemEnchantments enchantments, long gameTime) {
    }
}
