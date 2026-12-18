package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class FallingBlockMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void blockEnchantment$preventIndestructibleFall(
            BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci
    ) {
        if (BlockEnchantmentData.get(level).hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
            ci.cancel();
        }
    }
}
