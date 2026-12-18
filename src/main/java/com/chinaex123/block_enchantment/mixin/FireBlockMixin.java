package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
    @Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
    private void blockEnchantment$checkBurnOut(Level level, BlockPos pos, int chance, RandomSource random, int age, Direction face, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel
                && BlockEnchantmentData.get(serverLevel).protectsFromFire(serverLevel, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "canCatchFire", at = @At("HEAD"), cancellable = true)
    private void blockEnchantment$canCatchFire(BlockGetter level, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof ServerLevel serverLevel
                && BlockEnchantmentData.get(serverLevel).protectsFromFire(serverLevel, pos)) {
            cir.setReturnValue(false);
        }
    }
}
