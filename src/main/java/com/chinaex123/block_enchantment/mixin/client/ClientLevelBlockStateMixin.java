package com.chinaex123.block_enchantment.mixin.client;

import com.chinaex123.block_enchantment.client.BEPhaseState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class ClientLevelBlockStateMixin {

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void BE$hidePhaseBlocks(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if ((Object) this instanceof ClientLevel && BEPhaseState.isHidden(pos)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
