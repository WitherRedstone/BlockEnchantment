package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin {

    @ModifyConstant(method = "serverTick", constant = @Constant(intValue = 20))
    private static int BE$applyFrugalFuel(int original, Level level, BlockPos pos, BlockState state,
                                          BrewingStandBlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return original;
        }
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(serverLevel).get(serverLevel, pos);
        if (entry == null) {
            return original;
        }
        int frugalLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.FRUGAL);
        if (frugalLevel <= 0) {
            return original;
        }
        float reduction = BEMachineEffects.frugalReduction(frugalLevel);
        if (reduction <= 0.0F) {
            return original;
        }
        long extended = (long) Math.ceil(original / (1.0D - reduction));
        return (int) Math.clamp(original, extended, Byte.MAX_VALUE);
    }
}
