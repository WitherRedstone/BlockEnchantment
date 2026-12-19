package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class BERetentionUtil {

    private static final String CUSTOM_KEY = "BlockEnchantmentRetention";
    private static final long PENDING_TTL_TICKS = 40;

    private static final Map<ServerLevel, Map<BlockPos, Long>> ARMED = new WeakHashMap<>();
    private static final Map<ServerLevel, Map<BlockPos, Pending>> PENDING = new WeakHashMap<>();

    public static void arm(ServerLevel level, BlockPos pos) {
        ARMED.computeIfAbsent(level, key -> new HashMap<>())
                .put(pos.immutable(), level.getGameTime());
    }

    public static boolean capture(ServerLevel level, BlockPos pos, Container container) {
        Map<BlockPos, Long> armed = ARMED.get(level);
        if (armed == null) {
            return false;
        }
        Long armTime = armed.remove(pos);
        if (armTime == null || level.getGameTime() - armTime > PENDING_TTL_TICKS) {
            return false;
        }
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(level).peek(pos);
        if (entry == null || !BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.RETENTION)) {
            return false;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        boolean hasItem = false;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                items.set(slot, stack.copy());
                hasItem = true;
            }
        }
        if (hasItem) {
            CompoundTag tag = new CompoundTag();
            ContainerHelper.saveAllItems(tag, items, level.registryAccess());
            PENDING.computeIfAbsent(level, key -> new HashMap<>())
                    .put(pos.immutable(), new Pending(tag, level.getGameTime()));
        }
        return true;
    }

    public static CompoundTag takePending(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Pending> pending = PENDING.get(level);
        if (pending == null) {
            return null;
        }
        Pending data = pending.remove(pos);
        return data == null ? null : data.tag();
    }

    public static void prune(ServerLevel level) {
        long now = level.getGameTime();
        Map<BlockPos, Long> armed = ARMED.get(level);
        if (armed != null) {
            armed.entrySet().removeIf(entry -> now - entry.getValue() > PENDING_TTL_TICKS);
        }
        Map<BlockPos, Pending> pending = PENDING.get(level);
        if (pending != null) {
            pending.entrySet().removeIf(entry -> now - entry.getValue().time() > PENDING_TTL_TICKS);
        }
    }

    public static void attach(ItemStack stack, CompoundTag contents) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(CUSTOM_KEY, contents.copy()));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    public static CompoundTag read(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag root = customData.copyTag();
        return root.contains(CUSTOM_KEY, 10) ? root.getCompound(CUSTOM_KEY) : null;
    }

    public static void restore(Container container, CompoundTag contents, HolderLookup.Provider registries) {
        NonNullList<ItemStack> items = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(contents, items, registries);
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            container.setItem(slot, items.get(slot));
        }
        container.setChanged();
    }

    private record Pending(CompoundTag tag, long time) {
    }
}
