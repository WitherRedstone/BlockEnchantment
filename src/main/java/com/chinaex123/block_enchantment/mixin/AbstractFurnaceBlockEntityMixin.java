package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {

    @Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void BE$applyFrugal(ItemStack fuel, CallbackInfoReturnable<Integer> cir) {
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
