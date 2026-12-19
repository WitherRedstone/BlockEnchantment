package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.util.BESorterUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {

    @Inject(method = "canPlaceItemInContainer", at = @At("HEAD"), cancellable = true)
    private static void BE$sorterCanInsert(
            Container container, ItemStack stack, int slot, @Nullable Direction direction,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!BESorterUtil.canInsert(container, slot, stack)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tryTakeInItemFromSlot", at = @At("HEAD"), cancellable = true)
    private static void BE$sorterProtectSample(
            Hopper hopper, Container container, int slot, Direction direction,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (BESorterUtil.isSampleSlot(container, slot)) {
            cir.setReturnValue(false);
        }
    }
}
