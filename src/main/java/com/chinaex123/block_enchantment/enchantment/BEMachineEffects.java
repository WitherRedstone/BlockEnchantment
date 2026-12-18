package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class BEMachineEffects {

    public static final float FRUGAL_BASE_REDUCTION = 0.35F;
    public static final float FRUGAL_REDUCTION_PER_LEVEL = 0.05F;

    public static final float DAYSTRIDE_DAY_BASE = 0.25F;
    public static final float DAYSTRIDE_DAY_PER_LEVEL = 0.05F;
    public static final float DAYSTRIDE_NIGHT_BASE = 0.05F;
    public static final float DAYSTRIDE_NIGHT_PER_LEVEL = 0.04F;

    private static final Map<BlockEntity, Float> DAYSTRIDE_PROGRESS = new WeakHashMap<>();
    private static final Map<BlockEntity, Float> FRUGAL_ENERGY_CREDIT = new WeakHashMap<>();

    public static float frugalReduction(int level) {
        return level <= 0
                ? 0.0F
                : Math.min(0.95F, FRUGAL_BASE_REDUCTION + FRUGAL_REDUCTION_PER_LEVEL * (level - 1));
    }

    public static float daystrideSpeed(int level, boolean day) {
        if (level <= 0) {
            return 0.0F;
        }
        float speed = day
                ? DAYSTRIDE_DAY_BASE + DAYSTRIDE_DAY_PER_LEVEL * (level - 1)
                : DAYSTRIDE_NIGHT_BASE + DAYSTRIDE_NIGHT_PER_LEVEL * (level - 1);
        return Math.clamp(speed, 0.0F, 1.0F);
    }

    public static void tickWithEnchantments(ServerLevel level, BlockPos pos, Runnable tick) {
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(level).get(level, pos);
        if (entry == null) {
            tick.run();
            return;
        }
        ItemEnchantments enchantments = entry.enchantments();
        int bountyLevel = BEEnchantmentHelper.level(enchantments, BEEnchantments.BOUNTY);
        int richLevel = BEEnchantmentHelper.level(enchantments, BEEnchantments.RICH_SMELTING);
        boolean autoEject = BEEnchantmentHelper.has(enchantments, BEEnchantments.AUTO_EJECT);
        int frugalLevel = BEEnchantmentHelper.level(enchantments, BEEnchantments.FRUGAL);
        int daystrideLevel = BEEnchantmentHelper.level(enchantments, BEEnchantments.DAYSTRIDE);
        if (bountyLevel <= 0 && richLevel <= 0 && !autoEject && frugalLevel <= 0 && daystrideLevel <= 0) {
            tick.run();
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity.isRemoved()) {
            tick.run();
            return;
        }

        boolean needsInventory = bountyLevel > 0 || richLevel > 0 || autoEject;
        BEOutputBonuses.MachineInventory inventory = needsInventory
                ? BEOutputBonuses.MachineInventory.of(level, pos, blockEntity)
                : null;
        if (inventory != null && (bountyLevel > 0 || richLevel > 0)) {
            inventory.capture();
        }
        EnergySnapshot energy = frugalLevel > 0 ? EnergySnapshot.capture(level, pos) : null;
        if (frugalLevel <= 0) {
            FRUGAL_ENERGY_CREDIT.remove(blockEntity);
        }

        int extraTicks = 0;
        if (daystrideLevel > 0) {
            extraTicks = consumeDaystrideTicks(blockEntity, daystrideSpeed(daystrideLevel, isDaytime(level)));
        } else {
            DAYSTRIDE_PROGRESS.remove(blockEntity);
        }

        tick.run();
        for (int i = 0; i < extraTicks && !blockEntity.isRemoved(); i++) {
            tick.run();
        }

        if (blockEntity.isRemoved()) {
            DAYSTRIDE_PROGRESS.remove(blockEntity);
            FRUGAL_ENERGY_CREDIT.remove(blockEntity);
            return;
        }
        if (energy != null) {
            energy.refund(blockEntity, frugalReduction(frugalLevel));
        }
        if (inventory != null) {
            boolean changed = false;
            if (bountyLevel > 0 || richLevel > 0) {
                changed = inventory.applyBonuses(level, pos, bountyLevel, richLevel);
            }
            if (autoEject) {
                changed |= inventory.eject(level, pos);
            }
            if (changed) {
                blockEntity.setChanged();
            }
        }
    }

    private static int consumeDaystrideTicks(BlockEntity blockEntity, float speed) {
        if (speed <= 0.0F) {
            DAYSTRIDE_PROGRESS.remove(blockEntity);
            return 0;
        }
        float total = DAYSTRIDE_PROGRESS.getOrDefault(blockEntity, 0.0F) + speed;
        int ticks = (int) total;
        float remainder = total - ticks;
        if (remainder < 1.0E-5F) {
            DAYSTRIDE_PROGRESS.remove(blockEntity);
        } else {
            DAYSTRIDE_PROGRESS.put(blockEntity, remainder);
        }
        return ticks;
    }

    public static boolean isDaytime(ServerLevel level) {
        if (level.dimensionType().hasFixedTime()) {
            return false;
        }
        return Math.floorMod(level.getDayTime(), 24000L) < 12000L;
    }

    private record NeighborEnergy(IEnergyStorage storage, int before) {
    }

    private static final class EnergySnapshot {
        private final IEnergyStorage storage;
        private final int before;
        private final List<NeighborEnergy> neighbors;

        private EnergySnapshot(IEnergyStorage storage, int before, List<NeighborEnergy> neighbors) {
            this.storage = storage;
            this.before = before;
            this.neighbors = neighbors;
        }

        @Nullable
        static EnergySnapshot capture(ServerLevel level, BlockPos pos) {
            IEnergyStorage storage = findEnergyStorage(level, pos);
            if (storage == null) {
                return null;
            }
            List<NeighborEnergy> neighbors = new ArrayList<>(Direction.values().length);
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = pos.relative(direction);
                if (!level.isLoaded(neighborPos)) {
                    continue;
                }
                IEnergyStorage neighbor = level.getCapability(
                        Capabilities.EnergyStorage.BLOCK, neighborPos, direction.getOpposite());
                if (neighbor == null) {
                    neighbor = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, null);
                }
                if (neighbor != null && neighbor != storage) {
                    neighbors.add(new NeighborEnergy(neighbor, neighbor.getEnergyStored()));
                }
            }
            return new EnergySnapshot(storage, storage.getEnergyStored(), neighbors);
        }

        void refund(BlockEntity blockEntity, float reduction) {
            if (reduction <= 0.0F) {
                return;
            }
            int consumed = this.before - this.storage.getEnergyStored();
            if (consumed <= 0) {
                return;
            }
            int neighborGain = 0;
            for (NeighborEnergy neighbor : this.neighbors) {
                int gain = neighbor.storage().getEnergyStored() - neighbor.before();
                if (gain > 0) {
                    neighborGain += gain;
                }
            }
            int internalConsumed = consumed - neighborGain;
            if (internalConsumed <= 0) {
                return;
            }
            float credit = FRUGAL_ENERGY_CREDIT.getOrDefault(blockEntity, 0.0F) + internalConsumed * reduction;
            int refund = (int) credit;
            float remainder = credit - refund;
            if (refund > 0) {
                int accepted = this.storage.receiveEnergy(refund, false);
                if (accepted <= 0) {
                    remainder = 0.0F;
                }
            }
            if (remainder < 1.0E-5F) {
                FRUGAL_ENERGY_CREDIT.remove(blockEntity);
            } else {
                FRUGAL_ENERGY_CREDIT.put(blockEntity, remainder);
            }
        }

        @Nullable
        private static IEnergyStorage findEnergyStorage(ServerLevel level, BlockPos pos) {
            IEnergyStorage fallback = null;
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
            if (storage != null) {
                if (storage.canReceive()) {
                    return storage;
                }
                fallback = storage;
            }
            for (Direction direction : Direction.values()) {
                storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
                if (storage != null) {
                    if (storage.canReceive()) {
                        return storage;
                    }
                    if (fallback == null) {
                        fallback = storage;
                    }
                }
            }
            return fallback;
        }
    }
}
