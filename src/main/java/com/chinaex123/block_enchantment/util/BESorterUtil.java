package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public final class BESorterUtil {

    public static final int SAMPLE_SLOT = 0;

    public static boolean hasSorter(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(server).peek(pos);
        return entry != null && BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.SORTER);
    }

    public static boolean hasSorter(Container container) {
        return container instanceof BlockEntity blockEntity
                && blockEntity.getLevel() != null
                && hasSorter(blockEntity.getLevel(), blockEntity.getBlockPos());
    }

    public static ItemStack getSample(Container container) {
        return container.getContainerSize() > SAMPLE_SLOT ? container.getItem(SAMPLE_SLOT) : ItemStack.EMPTY;
    }

    public static ItemStack getSample(IItemHandler handler) {
        return handler.getSlots() > SAMPLE_SLOT ? handler.getStackInSlot(SAMPLE_SLOT) : ItemStack.EMPTY;
    }

    public static boolean matchesSample(ItemStack sample, ItemStack stack) {
        return sample.isEmpty() || (!stack.isEmpty() && ItemStack.isSameItem(sample, stack));
    }

    public static boolean canInsert(Container container, int slot, ItemStack stack) {
        if (!hasSorter(container)) {
            return true;
        }
        if (slot == SAMPLE_SLOT) {
            return false;
        }
        return matchesSample(getSample(container), stack);
    }

    public static boolean isSampleSlot(Container container, int slot) {
        return slot == SAMPLE_SLOT && hasSorter(container);
    }

    public static ItemStack insertSorted(ServerLevel level, BlockPos pos, IItemHandler handler, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!hasSorter(level, pos)) {
            return ItemHandlerHelper.insertItemStacked(handler, stack, false);
        }
        ItemStack sample = getSample(handler);
        if (!matchesSample(sample, stack)) {
            return stack;
        }
        ItemStack remaining = stack.copy();
        int slots = handler.getSlots();
        for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
            for (int slot = 0; slot < slots && !remaining.isEmpty(); slot++) {
                if (slot == SAMPLE_SLOT) {
                    continue;
                }
                ItemStack current = handler.getStackInSlot(slot);
                if (pass == 0) {
                    if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, remaining)) {
                        continue;
                    }
                } else if (!current.isEmpty()) {
                    continue;
                }
                int before = remaining.getCount();
                ItemStack rest = handler.insertItem(slot, remaining, false);
                if (rest.getCount() < before) {
                    remaining = rest;
                }
            }
        }
        return remaining;
    }
}
