package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.util.BEPhantomLightUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {

    private static boolean BE$phantomTransparent(BlockGetter level, BlockPos pos, Object stateBase) {
        return BEPhantomLightUtil.isTransparent(level, pos, (BlockState) stateBase);
    }

    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void BE$phantomLightBlock(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (BE$phantomTransparent(level, pos, this)) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "propagatesSkylightDown", at = @At("HEAD"), cancellable = true)
    private void BE$phantomSkylightDown(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (BE$phantomTransparent(level, pos, this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getFaceOcclusionShape", at = @At("HEAD"), cancellable = true)
    private void BE$phantomFaceOcclusion(BlockGetter level, BlockPos pos, Direction direction, CallbackInfoReturnable<VoxelShape> cir) {
        if (BE$phantomTransparent(level, pos, this)) {
            cir.setReturnValue(Shapes.empty());
        }
    }

    @Inject(method = "getOcclusionShape", at = @At("HEAD"), cancellable = true)
    private void BE$phantomOcclusion(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir) {
        if (BE$phantomTransparent(level, pos, this)) {
            cir.setReturnValue(Shapes.empty());
        }
    }

    @Inject(method = "getShadeBrightness", at = @At("HEAD"), cancellable = true)
    private void BE$phantomShadeBrightness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (BE$phantomTransparent(level, pos, this)) {
            cir.setReturnValue(1.0F);
        }
    }
}
