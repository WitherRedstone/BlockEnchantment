package com.chinaex123.block_enchantment.enchantment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

public final class BEOutputBonuses {

    public static final float BOUNTY_BASE_CHANCE = 0.25F;
    public static final float RICH_SMELTING_BASE_CHANCE = 0.15F;
    public static final float CHANCE_PER_LEVEL = 0.05F;

    public static float bountyChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, BOUNTY_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    public static float richSmeltingChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, RICH_SMELTING_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    public static final class MachineInventory {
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
        public static MachineInventory of(ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
            if (blockEntity instanceof Container container) {
                return new MachineInventory(container, null, container.getContainerSize());
            }
            IItemHandler handler = findItemHandler(level, pos, null);
            if (handler != null) {
                return new MachineInventory(null, handler, handler.getSlots());
            }
            return null;
        }

        @Nullable
        private static IItemHandler findItemHandler(ServerLevel level, BlockPos pos, @Nullable Direction side) {
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
            if (handler != null) {
                return handler;
            }
            if (side != null) {
                handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
                if (handler != null) {
                    return handler;
                }
            }
            for (Direction direction : Direction.values()) {
                if (direction == side) {
                    continue;
                }
                handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
                if (handler != null) {
                    return handler;
                }
            }
            return null;
        }

        public void capture() {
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

        public boolean applyBonuses(ServerLevel level, BlockPos pos, int bountyLevel, int richLevel) {
            float bountyChance = bountyChance(bountyLevel);
            float richChance = richSmeltingChance(richLevel);
            if (bountyChance <= 0.0F && richChance <= 0.0F) {
                return false;
            }
            boolean changed = false;
            for (int slot = 0; slot < this.size; slot++) {
                ItemStack after = this.current(slot);
                if (after.isEmpty()) {
                    continue;
                }
                ItemStack old = this.before[slot];
                int produced;
                if (old == null || old.isEmpty()) {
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
            return changed;
        }

        public boolean eject(ServerLevel level, BlockPos pos) {
            boolean changed = false;
            for (int slot = 0; slot < this.size; slot++) {
                ItemStack current = this.current(slot);
                if (current.isEmpty()) {
                    continue;
                }
                ItemStack template = current.copyWithCount(1);
                if (!this.isOutputSlot(slot, template)) {
                    continue;
                }
                int available = current.getCount();
                if (this.container == null && !(this.handler instanceof IItemHandlerModifiable)) {
                    available = Math.min(available, this.handler.extractItem(slot, available, true).getCount());
                }
                if (available <= 0) {
                    continue;
                }
                ItemStack remainder = current.copyWithCount(available);
                for (Direction direction : Direction.values()) {
                    if (remainder.isEmpty()) {
                        break;
                    }
                    BlockPos neighborPos = pos.relative(direction);
                    if (!level.isLoaded(neighborPos)) {
                        continue;
                    }
                    IItemHandler neighbor = findItemHandler(level, neighborPos, direction.getOpposite());
                    if (neighbor != null) {
                        remainder = ItemHandlerHelper.insertItemStacked(neighbor, remainder, false);
                    }
                }
                int moved = available - remainder.getCount();
                if (moved <= 0) {
                    continue;
                }
                if (this.container != null) {
                    this.container.setItem(slot, remainder);
                } else if (this.handler instanceof IItemHandlerModifiable modifiable) {
                    modifiable.setStackInSlot(slot, remainder);
                } else {
                    this.handler.extractItem(slot, moved, false);
                }
                changed = true;
            }
            return changed;
        }

        private int addToSlot(int slot, ItemStack template, int amount) {
            if (this.container != null) {
                ItemStack current = this.container.getItem(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, template)) {
                    return amount;
                }
                int max = this.container.getMaxStackSize(current);
                int add = Math.clamp(max - current.getCount(), 0, amount);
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
                int add = Math.clamp(max - current.getCount(), 0, amount);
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
