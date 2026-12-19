package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.util.BEEnergySnapshot;
import com.chinaex123.block_enchantment.util.BEMachineInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;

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

    private static final Map<BlockEntity, Float> TICK_PROGRESS = new WeakHashMap<>();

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
        if (bountyLevel <= 0 && richLevel <= 0 && !autoEject
                && frugalLevel <= 0 && daystrideLevel <= 0 && efficiencyLevel <= 0) {
            tick.run();
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity.isRemoved()) {
            tick.run();
            return;
        }

        boolean needsInventory = bountyLevel > 0 || richLevel > 0 || autoEject;
        BEMachineInventory inventory = needsInventory
                ? BEMachineInventory.of(level, pos, blockEntity)
                : null;
        if (inventory != null && (bountyLevel > 0 || richLevel > 0)) {
            inventory.capture();
        }
        BEEnergySnapshot energy = frugalLevel > 0 ? BEEnergySnapshot.capture(level, pos) : null;
        if (frugalLevel <= 0) {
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

        tick.run();
        for (int i = 0; i < extraTicks && !blockEntity.isRemoved(); i++) {
            tick.run();
        }

        if (blockEntity.isRemoved()) {
            TICK_PROGRESS.remove(blockEntity);
            BEEnergySnapshot.clear(blockEntity);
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
}
