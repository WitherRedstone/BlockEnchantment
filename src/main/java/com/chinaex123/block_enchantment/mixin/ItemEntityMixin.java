package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    @Shadow
    public abstract ItemStack getItem();

    @Shadow
    public abstract void setUnlimitedLifetime();

    @Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
    private void BE$fireImmune(CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = this.getItem();
        if (BEEnchantmentHelper.has(stack, BEEnchantments.FIREPROOF)
                || BEEnchantmentHelper.has(stack, BEEnchantments.INDESTRUCTIBLE)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void BE$hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (BEEnchantmentHelper.has(this.getItem(), BEEnchantments.INDESTRUCTIBLE)
                || (source.is(DamageTypeTags.IS_EXPLOSION)
                && BEEnchantmentHelper.has(this.getItem(), BEEnchantments.BLAST_WARD))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void BE$tick(CallbackInfo ci) {
        if (BEEnchantmentHelper.has(this.getItem(), BEEnchantments.INDESTRUCTIBLE)) {
            this.setUnlimitedLifetime();
        }
    }
}
