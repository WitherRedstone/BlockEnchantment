package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BENetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class BlockEnchantmentData extends SavedData {
    private static final String DATA_NAME = BlockEnchantment.MODID + "_blocks";
    private static final String BLOCKS_TAG = "blocks";
    private static final String BLOCK_TAG = "block";
    private static final String ENCHANTMENTS_TAG = "enchantments";

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    public static BlockEnchantmentData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(BlockEnchantmentData::new, BlockEnchantmentData::load),
                DATA_NAME
        );
    }

    public Entry get(ServerLevel level, BlockPos pos) {
        Entry entry = this.entries.get(pos);
        if (entry == null) {
            return null;
        }
        if (level.getBlockState(pos).getBlock() != entry.block()) {
            this.entries.remove(pos);
            this.setDirty();
            BENetwork.sendGlowUpdate(level, pos, false);
            BENetwork.sendEffectUpdate(level, pos, 0);
            refreshLight(level, pos, entry, null);
            return null;
        }
        return entry;
    }

    public Entry peek(BlockPos pos) {
        return this.entries.get(pos);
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
        this.entries.entrySet().removeIf(entry -> {
            if (level.getBlockState(entry.getKey()).getBlock() != entry.getValue().block()) {
                this.setDirty();
                BENetwork.sendGlowUpdate(level, entry.getKey(), false);
                BENetwork.sendEffectUpdate(level, entry.getKey(), 0);
                refreshLight(level, entry.getKey(), entry.getValue(), null);
                return true;
            }
            return false;
        });
        for (Map.Entry<BlockPos, Entry> entry : this.entries.entrySet()) {
            if (isGlowing(entry.getValue().enchantments())) {
                positions.add(entry.getKey());
            }
        }
        return positions;
    }

    private static void refreshLight(ServerLevel level, BlockPos pos, @Nullable Entry previous, @Nullable Entry next) {
        boolean was = previous != null && BEEnchantmentHelper.has(previous.enchantments(), BEEnchantments.SELFLIGHT);
        boolean is = next != null && BEEnchantmentHelper.has(next.enchantments(), BEEnchantments.SELFLIGHT);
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
            blockTag.put(ENCHANTMENTS_TAG, saveEnchantments(entry.getValue().enchantments()));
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
            ItemEnchantments immutable = loadEnchantments(registries, blockTag.getCompound(ENCHANTMENTS_TAG));
            if (!immutable.isEmpty()) {
                data.entries.put(pos, new Entry(block, immutable));
            }
        }
        return data;
    }

    public static CompoundTag saveEnchantments(ItemEnchantments enchantments) {
        CompoundTag tag = new CompoundTag();
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            holder.unwrapKey().ifPresent(key ->
                    tag.putInt(key.location().toString(), enchantments.getLevel(holder)));
        }
        return tag;
    }

    public static ItemEnchantments loadEnchantments(HolderLookup.Provider registries, CompoundTag tag) {
        HolderLookup.RegistryLookup<Enchantment> enchantmentLookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (String id : tag.getAllKeys()) {
            ResourceLocation enchantmentId = ResourceLocation.tryParse(id);
            if (enchantmentId == null) {
                continue;
            }
            enchantmentLookup.get(ResourceKey.create(Registries.ENCHANTMENT, enchantmentId))
                    .ifPresent(holder -> enchantments.set(holder, tag.getInt(id)));
        }
        return enchantments.toImmutable();
    }

    public record Entry(Block block, ItemEnchantments enchantments) {
    }
}
