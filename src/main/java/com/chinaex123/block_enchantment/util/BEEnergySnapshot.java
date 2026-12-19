package com.chinaex123.block_enchantment.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class BEEnergySnapshot {
    private static final Map<BlockEntity, Float> ENERGY_CREDIT = new WeakHashMap<>();

    private final IEnergyStorage storage;
    private final int before;
    private final List<NeighborEnergy> neighbors;

    private BEEnergySnapshot(IEnergyStorage storage, int before, List<NeighborEnergy> neighbors) {
        this.storage = storage;
        this.before = before;
        this.neighbors = neighbors;
    }

    public static void clear(BlockEntity blockEntity) {
        ENERGY_CREDIT.remove(blockEntity);
    }

    @Nullable
    public static BEEnergySnapshot capture(ServerLevel level, BlockPos pos) {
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
        return new BEEnergySnapshot(storage, storage.getEnergyStored(), neighbors);
    }

    public void refund(BlockEntity blockEntity, float reduction) {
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
        float credit = ENERGY_CREDIT.getOrDefault(blockEntity, 0.0F) + internalConsumed * reduction;
        int refund = (int) credit;
        float remainder = credit - refund;
        if (refund > 0) {
            int accepted = this.storage.receiveEnergy(refund, false);
            if (accepted <= 0) {
                remainder = 0.0F;
            }
        }
        if (remainder < 1.0E-5F) {
            ENERGY_CREDIT.remove(blockEntity);
        } else {
            ENERGY_CREDIT.put(blockEntity, remainder);
        }
    }

    public static int charge(ServerLevel level, BlockPos pos, int amount) {
        if (amount <= 0) {
            return 0;
        }
        IEnergyStorage storage = findReceivableStorage(level, pos);
        if (storage == null) {
            return 0;
        }
        return storage.receiveEnergy(amount, false);
    }

    @Nullable
    private static IEnergyStorage findReceivableStorage(ServerLevel level, BlockPos pos) {
        IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (storage != null && storage.canReceive()) {
            return storage;
        }
        for (Direction direction : Direction.values()) {
            storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
            if (storage != null && storage.canReceive()) {
                return storage;
            }
        }
        return null;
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

    private record NeighborEnergy(IEnergyStorage storage, int before) {
    }
}
