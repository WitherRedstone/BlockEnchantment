package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collections;
import java.util.Set;

public final class BESymbiosisUtil {

    public static final int TICK_INTERVAL = 20;
    public static final float BASE_CHANCE = 0.25F;
    public static final float CHANCE_PER_LEVEL = 0.05F;

    public static float chance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % TICK_INTERVAL != 0L) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.SYMBIOSIS);
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null) {
                continue;
            }
            int symLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.SYMBIOSIS);
            if (symLevel <= 0) {
                continue;
            }
            BlockPos cropPos = pos.above();
            if (!level.isLoaded(cropPos)) {
                continue;
            }
            BlockState cropState = level.getBlockState(cropPos);
            if (!(cropState.getBlock() instanceof BonemealableBlock growable)) {
                continue;
            }
            if (!growable.isValidBonemealTarget(level, cropPos, cropState)) {
                continue;
            }
            if (level.random.nextFloat() >= chance(symLevel)) {
                continue;
            }
            if (advanceGrowth(level, cropPos, cropState)) {
                sendGrowthParticles(level, cropPos);
            }
        }
    }

    public static boolean advanceGrowth(ServerLevel level, BlockPos cropPos, BlockState cropState) {
        if (cropState.getBlock() instanceof PitcherCropBlock) {
            return advancePitcher(level, cropPos, cropState);
        }
        IntegerProperty ageProperty = findAgeProperty(cropState);
        if (ageProperty == null) {
            return false;
        }
        int age = cropState.getValue(ageProperty);
        int maxAge = maxAge(cropState, ageProperty);
        if (age >= maxAge) {
            return false;
        }
        level.setBlock(cropPos, cropState.setValue(ageProperty, age + 1), Block.UPDATE_CLIENTS);
        return true;
    }

    private static IntegerProperty findAgeProperty(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty integerProperty && "age".equals(property.getName())) {
                return integerProperty;
            }
        }
        return null;
    }

    private static int maxAge(BlockState state, IntegerProperty ageProperty) {
        if (state.getBlock() instanceof CropBlock cropBlock) {
            return cropBlock.getMaxAge();
        }
        return Collections.max(ageProperty.getPossibleValues());
    }

    private static boolean advancePitcher(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos lowerPos = pos;
        BlockState lowerState = state;
        if (state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            lowerPos = pos.below();
            lowerState = level.getBlockState(lowerPos);
            if (!(lowerState.getBlock() instanceof PitcherCropBlock)
                    || lowerState.getValue(DoublePlantBlock.HALF) != DoubleBlockHalf.LOWER) {
                return false;
            }
        }
        int age = lowerState.getValue(PitcherCropBlock.AGE);
        if (age >= PitcherCropBlock.MAX_AGE) {
            return false;
        }
        int nextAge = age + 1;
        BlockState nextLower = lowerState.setValue(PitcherCropBlock.AGE, nextAge);
        if (nextAge >= 3) {
            BlockPos upperPos = lowerPos.above();
            BlockState upperState = level.getBlockState(upperPos);
            if (!upperState.isAir() && !(upperState.getBlock() instanceof PitcherCropBlock)) {
                return false;
            }
            level.setBlock(lowerPos, nextLower, Block.UPDATE_CLIENTS);
            level.setBlock(upperPos, nextLower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 3);
        } else {
            level.setBlock(lowerPos, nextLower, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static void sendGrowthParticles(ServerLevel level, BlockPos cropPos) {
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                cropPos.getX() + 0.5D, cropPos.getY() + 0.5D, cropPos.getZ() + 0.5D,
                8, 0.4D, 0.4D, 0.4D, 0.0D);
    }
}
