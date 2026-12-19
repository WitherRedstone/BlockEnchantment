package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.util.access.BEAbstractFurnaceAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin implements BEAbstractFurnaceAccess {

    @Shadow
    protected NonNullList<ItemStack> items;

    @Unique
    private static boolean BE$solarFuelInserted;

    @Override
    public ItemStack BE$getFuelStack() {
        return this.items.get(1);
    }

    @Override
    public void BE$setFuelStack(ItemStack stack) {
        this.items.set(1, stack);
    }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void BE$insertSolarFuel(Level level, BlockPos pos, BlockState state,
                                          AbstractFurnaceBlockEntity blockEntity, CallbackInfo ci) {
        BE$solarFuelInserted = false;
        if (!BEMachineEffects.isSolarTickActive()) {
            return;
        }
        BEAbstractFurnaceAccess access = (BEAbstractFurnaceAccess) blockEntity;
        if (access.BE$getFuelStack().isEmpty()) {
            access.BE$setFuelStack(new ItemStack(Items.COAL));
            BE$solarFuelInserted = true;
        }
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void BE$removeSolarFuel(Level level, BlockPos pos, BlockState state,
                                          AbstractFurnaceBlockEntity blockEntity, CallbackInfo ci) {
        if (!BE$solarFuelInserted) {
            return;
        }
        BE$solarFuelInserted = false;
        ((BEAbstractFurnaceAccess) blockEntity).BE$setFuelStack(ItemStack.EMPTY);
    }

    @WrapOperation(
            method = "serverTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"
            )
    )
    private static void BE$solarSaveFuel(ItemStack stack, int amount, Operation<Void> original) {
        if (!BEMachineEffects.isSolarTickActive()) {
            original.call(stack, amount);
        }
    }

    @WrapOperation(
            method = "serverTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hasCraftingRemainingItem()Z"
            )
    )
    private static boolean BE$solarSkipFuelRemainder(ItemStack stack, Operation<Boolean> original) {
        return !BEMachineEffects.isSolarTickActive() && original.call(stack);
    }

    @Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void BE$applyBurnEnchantments(ItemStack fuel, CallbackInfoReturnable<Integer> cir) {
        if (BEMachineEffects.isSolarTickActive()) {
            cir.setReturnValue(BEMachineEffects.SOLAR_FURNACE_BURN_TIME);
            return;
        }
        int burnTime = cir.getReturnValue();
        if (burnTime <= 0) {
            return;
        }
        AbstractFurnaceBlockEntity self = (AbstractFurnaceBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(serverLevel)
                .get(serverLevel, self.getBlockPos());
        if (entry == null) {
            return;
        }
        int frugalLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.FRUGAL);
        if (frugalLevel <= 0) {
            return;
        }
        float reduction = BEMachineEffects.frugalReduction(frugalLevel);
        if (reduction <= 0.0F) {
            return;
        }
        int extended = (int) Math.ceil(burnTime / (1.0D - reduction));
        cir.setReturnValue(Math.max(burnTime, extended));
    }
}
