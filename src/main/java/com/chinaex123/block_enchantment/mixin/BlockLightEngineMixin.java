package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.util.access.BELightEngineAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineMixin {

    @Unique
    private LightChunkGetter BE$chunkSource() {
        return ((BELightEngineAccess) this).BE$chunkSource();
    }

    @Inject(method = "getEmission", at = @At("RETURN"), cancellable = true)
    private void BE$selflightEmission(long pos, BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 0 && !state.isAir()
                && this.BE$chunkSource().getLevel() instanceof Level level
                && BEEffects.has(level, BlockPos.of(pos), BEEffects.SELFLIGHT)) {
            cir.setReturnValue(15);
        }
    }

    @Inject(method = "propagateLightSources", at = @At("TAIL"))
    private void BE$propagateSelflight(ChunkPos chunkPos, CallbackInfo ci) {
        if (this.BE$chunkSource().getLevel() instanceof Level level) {
            for (BlockPos pos : BEEffects.positions(level, chunkPos.x, chunkPos.z, BEEffects.SELFLIGHT)) {
                level.getLightEngine().checkBlock(pos);
            }
        }
    }
}
