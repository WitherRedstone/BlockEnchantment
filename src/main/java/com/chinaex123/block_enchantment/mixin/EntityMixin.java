package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void blockEnchantment$keepIndestructibleItem(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (reason == Entity.RemovalReason.KILLED
                && self instanceof ItemEntity item
                && BEEnchantmentHelper.has(item.getItem(), BEEnchantments.INDESTRUCTIBLE)) {
            ci.cancel();
        }
    }

    @Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
    private void blockEnchantment$keepIndestructibleItemFromVoid(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ItemEntity item
                && BEEnchantmentHelper.has(item.getItem(), BEEnchantments.INDESTRUCTIBLE)) {
            ci.cancel();
        }
    }
}
