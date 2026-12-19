package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.util.BEEnergySnapshot;
import com.chinaex123.block_enchantment.util.BEMachineInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.Map;
import java.util.WeakHashMap;

public final class BEMachineEffects {

    public static final float FRUGAL_BASE_REDUCTION = 0.35F;
    public static final float FRUGAL_REDUCTION_PER_LEVEL = 0.05F;

    public static final float DAYSTRIDE_DAY_BASE = 0.25F;
    public static final float DAYSTRIDE_DAY_PER_LEVEL = 0.05F;
    public static final float DAYSTRIDE_NIGHT_BASE = 0.05F;
    public static final float DAYSTRIDE_NIGHT_PER_LEVEL = 0.04F;

    public static final float EFFICIENCY_SPEED_PER_LEVEL = 0.20F;

    public static final float CONSERVATION_CHANCE_PER_LEVEL = 0.05F;
    public static final int SOLAR_FURNACE_BURN_TIME = 20;
    public static final int SOLAR_CHARGE_FE_PER_TICK = 10;
    public static final int SOLAR_SPEED_DIVISOR = 2;

    private static final Map<BlockEntity, Float> TICK_PROGRESS = new WeakHashMap<>();
    private static boolean solarTickActive;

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

    public static float efficiencySpeed(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, EFFICIENCY_SPEED_PER_LEVEL * level);
    }

    public static float conservationChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, CONSERVATION_CHANCE_PER_LEVEL * level);
    }

    public static boolean isSolarActive(ServerLevel level, BlockPos pos) {
        return level.dimensionType().hasSkyLight()
                && isDaytime(level)
                && level.canSeeSky(pos.above());
    }

    public static boolean isSolarTickActive() {
        return solarTickActive;
    }

    private static boolean isConservationExcluded(BlockEntity blockEntity) {
        return blockEntity instanceof HopperBlockEntity
                || blockEntity instanceof CampfireBlockEntity
                || blockEntity instanceof CrafterBlockEntity;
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
        int efficiencyLevel = BEEnchantmentHelper.level(enchantments, Enchantments.EFFICIENCY);
        int conservationLevel = BEEnchantmentHelper.level(enchantments, BEEnchantments.CONSERVATION);
        boolean hasSolarCharge = BEEnchantmentHelper.has(enchantments, BEEnchantments.SOLAR_CHARGE);
        if (bountyLevel <= 0 && richLevel <= 0 && !autoEject
                && frugalLevel <= 0 && daystrideLevel <= 0 && efficiencyLevel <= 0
                && conservationLevel <= 0 && !hasSolarCharge) {
            tick.run();
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity.isRemoved()) {
            tick.run();
            return;
        }

        boolean solarActive = hasSolarCharge && isSolarActive(level, pos);
        if (solarActive && isSolarSkipTick(level)) {
            return;
        }
        boolean conservation = conservationLevel > 0 && !isConservationExcluded(blockEntity);
        boolean needsInventory = bountyLevel > 0 || richLevel > 0 || autoEject || conservation;
        BEMachineInventory inventory = needsInventory
                ? BEMachineInventory.of(level, pos, blockEntity)
                : null;
        if (inventory != null && (bountyLevel > 0 || richLevel > 0 || conservation)) {
            inventory.capture();
        }
        boolean trackEnergy = frugalLevel > 0 || solarActive;
        BEEnergySnapshot energy = trackEnergy ? BEEnergySnapshot.capture(level, pos) : null;
        if (!trackEnergy) {
            BEEnergySnapshot.clear(blockEntity);
        }

        int extraTicks = 0;
        float tickSpeed = 0.0F;
        if (daystrideLevel > 0) {
            tickSpeed += daystrideSpeed(daystrideLevel, isDaytime(level));
        }
        if (efficiencyLevel > 0) {
            tickSpeed += efficiencySpeed(efficiencyLevel);
        }
        if (tickSpeed > 0.0F) {
            extraTicks = consumeTickProgress(blockEntity, Math.min(1.0F, tickSpeed));
        } else {
            TICK_PROGRESS.remove(blockEntity);
        }

        boolean previousSolar = solarTickActive;
        solarTickActive = solarActive;
        try {
            tick.run();
            for (int i = 0; i < extraTicks && !blockEntity.isRemoved(); i++) {
                tick.run();
            }
        } finally {
            solarTickActive = previousSolar;
        }

        if (blockEntity.isRemoved()) {
            TICK_PROGRESS.remove(blockEntity);
            BEEnergySnapshot.clear(blockEntity);
            return;
        }
        if (energy != null) {
            float reduction = solarActive ? 1.0F : frugalReduction(frugalLevel);
            energy.refund(blockEntity, reduction);
        }
        if (inventory != null) {
            boolean changed = false;
            if (conservation) {
                changed = inventory.applyConservation(level, pos, conservationChance(conservationLevel));
            }
            if (bountyLevel > 0 || richLevel > 0) {
                changed |= inventory.applyBonuses(level, pos, bountyLevel, richLevel);
            }
            if (autoEject) {
                changed |= inventory.eject(level, pos);
            }
            if (changed) {
                blockEntity.setChanged();
            }
        }
    }

    private static int consumeTickProgress(BlockEntity blockEntity, float speed) {
        if (speed <= 0.0F) {
            TICK_PROGRESS.remove(blockEntity);
            return 0;
        }
        float total = TICK_PROGRESS.getOrDefault(blockEntity, 0.0F) + speed;
        int ticks = (int) total;
        float remainder = total - ticks;
        if (remainder < 1.0E-5F) {
            TICK_PROGRESS.remove(blockEntity);
        } else {
            TICK_PROGRESS.put(blockEntity, remainder);
        }
        return ticks;
    }

    public static boolean isDaytime(ServerLevel level) {
        if (level.dimensionType().hasFixedTime()) {
            return false;
        }
        return Math.floorMod(level.getDayTime(), 24000L) < 12000L;
    }

    private static boolean isSolarSkipTick(ServerLevel level) {
        return Math.floorMod(level.getGameTime(), SOLAR_SPEED_DIVISOR) != 0L;
    }
}
