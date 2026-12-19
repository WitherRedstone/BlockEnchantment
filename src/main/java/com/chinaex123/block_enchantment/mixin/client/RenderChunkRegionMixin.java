package com.chinaex123.block_enchantment.mixin.client;

import com.chinaex123.block_enchantment.client.BEPhantomState;
import com.chinaex123.block_enchantment.client.BEPhaseState;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderChunkRegion.class)
public abstract class RenderChunkRegionMixin {

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void BE$hideOccupiedPhase(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (BEPhaseState.isHidden(pos) || BEPhantomState.isHidden(pos)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
