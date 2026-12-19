package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {

    @WrapOperation(
            method = "tickBlockEntities",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/entity/TickingBlockEntity;tick()V"
            )
    )
    private void BE$tickWithMachineEnchantments(TickingBlockEntity ticker, Operation<Void> original) {
        if ((Object) this instanceof ServerLevel level) {
            BEMachineEffects.tickWithEnchantments(level, ticker.getPos(), () -> original.call(ticker));
        } else {
            original.call(ticker);
        }
    }

    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("RETURN")
    )
    private void BE$applyPendingBlockTransfer(BlockPos pos, BlockState state, int flags, int recursionLeft,
                                              CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level && cir.getReturnValue()) {
            BlockEnchantmentData.applyPendingTransfer(level, pos, state);
        }
    }

    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void BE$preventIndestructibleReplace(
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
    private void BE$preventIndestructibleDestroy(
            BlockPos pos, boolean dropBlock, Entity entity, int recursionLeft, CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof ServerLevel level
                && BlockEnchantmentData.get(level).hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
            cir.setReturnValue(false);
        }
    }
}
