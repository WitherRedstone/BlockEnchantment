package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.util.access.BELightEngineAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightEngine.class)
public abstract class LightEngineMixin implements BELightEngineAccess {

    @Final
    @Shadow
    protected LightChunkGetter chunkSource;

    @Override
    public LightChunkGetter BE$chunkSource() {
        return this.chunkSource;
    }

    @Inject(method = "hasDifferentLightProperties", at = @At("HEAD"), cancellable = true)
    private static void BE$selflightDiff(BlockGetter getter, BlockPos pos, BlockState oldState, BlockState newState, CallbackInfoReturnable<Boolean> cir) {
        if (getter instanceof Level level && BEEffects.has(level, pos, BEEffects.SELFLIGHT)) {
            cir.setReturnValue(true);
        }
    }
}
