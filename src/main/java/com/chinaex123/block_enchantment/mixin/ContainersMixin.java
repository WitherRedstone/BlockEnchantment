package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.util.BERetentionUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Containers.class)
public abstract class ContainersMixin {

    @Inject(
            method = "dropContents(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/Container;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void BE$retainContents(Level level, BlockPos pos, Container inventory, CallbackInfo ci) {
        if (level instanceof ServerLevel server && BERetentionUtil.capture(server, pos, inventory)) {
            ci.cancel();
        }
    }
}
