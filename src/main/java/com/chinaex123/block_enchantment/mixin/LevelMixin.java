package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void blockEnchantment$preventIndestructibleReplace(
            BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof ServerLevel level
                && BlockEnchantmentData.get(level).hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)
                && level.getBlockState(pos).getBlock() != state.getBlock()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void blockEnchantment$preventIndestructibleDestroy(
            BlockPos pos, boolean dropBlock, Entity entity, int recursionLeft, CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof ServerLevel level
                && BlockEnchantmentData.get(level).hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
            cir.setReturnValue(false);
        }
    }
}
