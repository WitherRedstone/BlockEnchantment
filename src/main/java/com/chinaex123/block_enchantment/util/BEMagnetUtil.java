package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.Set;

public final class BEMagnetUtil {

    public static final int MAGNET_INTERVAL_TICKS = 20;
    public static final int MAX_LEVEL = 3;


    public static void tick(ServerLevel level) {
        if (level.getGameTime() % MAGNET_INTERVAL_TICKS != 0L) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.MAGNET);
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null) {
                continue;
            }
            int magnetLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.MAGNET);
            if (magnetLevel <= 0) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) {
                continue;
            }
            IItemHandler handler = findHandler(level, pos, blockEntity);
            if (handler == null) {
                continue;
            }
            int radius = Math.min(magnetLevel, MAX_LEVEL);
            AABB area = new AABB(
                    pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1
            ).inflate(radius);
            boolean changed = false;
            for (ItemEntity itemEntity : level.getEntitiesOfClass(
                    ItemEntity.class, area, entity -> entity.isAlive() && !entity.getItem().isEmpty())) {
                ItemStack stack = itemEntity.getItem();
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack remainder = BESorterUtil.insertSorted(level, pos, handler, stack);
                int moved = stack.getCount() - remainder.getCount();
                if (moved <= 0) {
                    continue;
                }
                changed = true;
                if (remainder.isEmpty()) {
                    itemEntity.discard();
                } else {
                    itemEntity.setItem(remainder);
                }
            }
            if (changed) {
                blockEntity.setChanged();
            }
        }
    }

    private static IItemHandler findHandler(ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler != null) {
            return handler;
        }
        for (Direction direction : Direction.values()) {
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
            if (handler != null) {
                return handler;
            }
        }
        if (blockEntity instanceof Container container) {
            return new InvWrapper(container);
        }
        return null;
    }
}
