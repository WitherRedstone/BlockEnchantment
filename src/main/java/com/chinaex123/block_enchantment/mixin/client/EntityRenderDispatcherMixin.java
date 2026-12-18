package com.chinaex123.block_enchantment.mixin.client;

import com.chinaex123.block_enchantment.client.BEPhaseState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void BE$preserveHandLight(Entity entity, float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (entity != Minecraft.getInstance().player) {
            return;
        }

        boolean inPhase = BEPhaseState.isHidden(entity.blockPosition())
                || BEPhaseState.isHidden(BlockPos.containing(entity.getEyePosition(partialTick)));

        if (inPhase) {
            cir.setReturnValue(BEPhaseState.handLight());
        } else {
            BEPhaseState.rememberHandLight(cir.getReturnValue());
        }
    }
}
