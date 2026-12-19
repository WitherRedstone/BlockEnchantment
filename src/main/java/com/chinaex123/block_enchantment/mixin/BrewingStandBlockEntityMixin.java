package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.util.access.BEBrewingStandAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin implements BEBrewingStandAccess {

    @Shadow
    int fuel;

    @Unique
    private static int BE$solarSavedFuel = -1;

    @Override
    public int BE$getFuel() {
        return this.fuel;
    }

    @Override
    public void BE$setFuel(int fuel) {
        this.fuel = fuel;
    }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void BE$solarStart(Level level, BlockPos pos, BlockState state,
                                      BrewingStandBlockEntity blockEntity, CallbackInfo ci) {
        BE$solarSavedFuel = -1;
        if (!BEMachineEffects.isSolarTickActive()) {
            return;
        }
        BEBrewingStandAccess access = (BEBrewingStandAccess) blockEntity;
        BE$solarSavedFuel = access.BE$getFuel();
        if (access.BE$getFuel() <= 0) {
            access.BE$setFuel(1);
        }
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void BE$solarStop(Level level, BlockPos pos, BlockState state,
                                     BrewingStandBlockEntity blockEntity, CallbackInfo ci) {
        if (BE$solarSavedFuel < 0) {
            return;
        }
        ((BEBrewingStandAccess) blockEntity).BE$setFuel(BE$solarSavedFuel);
        BE$solarSavedFuel = -1;
    }

    @ModifyConstant(method = "serverTick", constant = @Constant(intValue = 20))
    private static int BE$applyFrugalFuel(int original, Level level, BlockPos pos, BlockState state,
                                          BrewingStandBlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return original;
        }
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(serverLevel).get(serverLevel, pos);
        if (entry == null) {
            return original;
        }
        int frugalLevel = BEEnchantmentHelper.level(entry.enchantments(), BEEnchantments.FRUGAL);
        if (frugalLevel <= 0) {
            return original;
        }
        float reduction = BEMachineEffects.frugalReduction(frugalLevel);
        if (reduction <= 0.0F) {
            return original;
        }
        long extended = (long) Math.ceil(original / (1.0D - reduction));
        return (int) Math.clamp(original, extended, Byte.MAX_VALUE);
    }
}
