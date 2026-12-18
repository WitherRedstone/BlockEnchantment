package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/**
 * 方块产出类附魔：增产 / 富熔炼。
 *
 * <p>在方块实体 tick 前后对自身库存做快照对比，只统计输出槽新产出的物品。
 * 输出槽通过容器 / 物品处理器能力中“不可放入（{@code canPlaceItem} /
 * {@code isItemValid} 为 false）”且数量增加的槽位识别，因此输入槽、燃料槽等
 * 可放入槽位的新增不会触发。适用于原版熔炉、烟熏炉、高炉，以及通过
 * {@link Container} 或 {@link IItemHandler} 能力暴露自身库存的其他模组机器。</p>
 */
public final class BEOutputBonuses {

    /** 增产 I 级的额外产出概率，每提升一级增加 {@link #CHANCE_PER_LEVEL}。 */
    public static final float BOUNTY_BASE_CHANCE = 0.25F;
    /** 富熔炼 I 级的三倍产出概率，每提升一级增加 {@link #CHANCE_PER_LEVEL}。 */
    public static final float RICH_SMELTING_BASE_CHANCE = 0.15F;
    /** 每提升一级增加的概率。 */
    public static final float CHANCE_PER_LEVEL = 0.05F;

    private BEOutputBonuses() {
    }

    public static float bountyChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, BOUNTY_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    public static float richSmeltingChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, RICH_SMELTING_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    /**
     * 若坐标处方块带有产出类附魔，则执行方块实体 tick 并在产出后结算额外产出；
     * 否则直接执行原 tick。
     */
    public static void tickWithBonus(ServerLevel level, BlockPos pos, Runnable tick) {
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(level).get(level, pos);
        if (entry == null) {
            tick.run();
            return;
        }
        int bountyLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.BOUNTY);
        int richLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.RICH_SMELTING);
        if (bountyLevel <= 0 && richLevel <= 0) {
            tick.run();
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        MachineInventory inventory = blockEntity == null ? null : MachineInventory.of(level, pos, blockEntity);
        if (inventory == null) {
            tick.run();
            return;
        }
        inventory.capture();
        tick.run();
        if (blockEntity.isRemoved()) {
            return;
        }
        inventory.applyBonuses(level, pos, bountyChance(bountyLevel), richSmeltingChance(richLevel));
    }

    private static final class MachineInventory {
        private final Container container;
        private final IItemHandler handler;
        private final ItemStack[] before;
        private final int size;

        private MachineInventory(Container container, IItemHandler handler, int size) {
            this.container = container;
            this.handler = handler;
            this.size = size;
            this.before = new ItemStack[size];
        }

        @Nullable
        private static MachineInventory of(ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
            if (blockEntity instanceof Container container) {
                return new MachineInventory(container, null, container.getContainerSize());
            }
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
            if (handler != null) {
                return new MachineInventory(null, handler, handler.getSlots());
            }
            return null;
        }

        private void capture() {
            for (int slot = 0; slot < this.size; slot++) {
                this.before[slot] = this.current(slot).copy();
            }
        }

        private ItemStack current(int slot) {
            return this.container != null
                    ? this.container.getItem(slot)
                    : this.handler.getStackInSlot(slot);
        }

        private boolean isOutputSlot(int slot, ItemStack stack) {
            if (this.container != null) {
                return !this.container.canPlaceItem(slot, stack);
            }
            return !this.handler.isItemValid(slot, stack);
        }

        private void applyBonuses(ServerLevel level, BlockPos pos, float bountyChance, float richChance) {
            boolean changed = false;
            for (int slot = 0; slot < this.size; slot++) {
                ItemStack after = this.current(slot);
                if (after.isEmpty()) {
                    continue;
                }
                ItemStack old = this.before[slot];
                int produced;
                if (old.isEmpty()) {
                    produced = after.getCount();
                } else if (ItemStack.isSameItemSameComponents(old, after)) {
                    produced = after.getCount() - old.getCount();
                } else {
                    // 槽位物品被替换（如湿海绵把燃料槽的水桶变成水桶）：不是产出，跳过
                    continue;
                }
                if (produced <= 0) {
                    continue;
                }
                ItemStack template = after.copyWithCount(1);
                if (!this.isOutputSlot(slot, template)) {
                    continue;
                }

                int extra = 0;
                if (bountyChance > 0.0F && level.random.nextFloat() < bountyChance) {
                    extra += produced;
                }
                if (richChance > 0.0F && level.random.nextFloat() < richChance) {
                    extra += produced * 2;
                }
                if (extra <= 0) {
                    continue;
                }

                int leftover = this.addToSlot(slot, template, extra);
                if (leftover > 0) {
                    drop(level, pos, template, leftover);
                }
                changed = true;
            }
            if (changed && this.container != null) {
                this.container.setChanged();
            }
        }

        /** 向输出槽追加物品，返回放不下的数量。 */
        private int addToSlot(int slot, ItemStack template, int amount) {
            if (this.container != null) {
                ItemStack current = this.container.getItem(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, template)) {
                    return amount;
                }
                int max = this.container.getMaxStackSize(current);
                int add = Math.min(Math.max(0, max - current.getCount()), amount);
                if (add > 0) {
                    ItemStack updated = current.copy();
                    updated.grow(add);
                    this.container.setItem(slot, updated);
                }
                return amount - add;
            }
            if (this.handler instanceof IItemHandlerModifiable modifiable) {
                ItemStack current = modifiable.getStackInSlot(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, template)) {
                    return amount;
                }
                int max = Math.min(this.handler.getSlotLimit(slot), current.getMaxStackSize());
                int add = Math.min(Math.max(0, max - current.getCount()), amount);
                if (add > 0) {
                    ItemStack updated = current.copy();
                    updated.grow(add);
                    modifiable.setStackInSlot(slot, updated);
                }
                return amount - add;
            }
            int remaining = amount;
            int max = Math.max(1, template.getMaxStackSize());
            while (remaining > 0) {
                ItemStack attempt = template.copyWithCount(Math.min(remaining, max));
                ItemStack rest = this.handler.insertItem(slot, attempt, false);
                int inserted = attempt.getCount() - rest.getCount();
                if (inserted <= 0) {
                    break;
                }
                remaining -= inserted;
            }
            return remaining;
        }

        private static void drop(ServerLevel level, BlockPos pos, ItemStack template, int amount) {
            int max = Math.max(1, template.getMaxStackSize());
            while (amount > 0) {
                int count = Math.min(amount, max);
                ItemStack stack = template.copyWithCount(count);
                level.addFreshEntity(new ItemEntity(
                        level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack));
                amount -= count;
            }
        }
    }
}
