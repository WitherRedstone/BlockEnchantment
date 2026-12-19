package com.chinaex123.block_enchantment.mixin;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DamageSource.class)
public abstract class DamageSourceMixin {

    @Shadow
    @Final
    private Holder<DamageType> type;

    @Shadow
    @Nullable
    private Entity causingEntity;

    @Shadow
    @Nullable
    private Entity directEntity;

    @Inject(method = "getLocalizedDeathMessage", at = @At("HEAD"), cancellable = true)
    private void BE$thornsDeathMessage(LivingEntity livingEntity, CallbackInfoReturnable<Component> cir) {
        if (this.causingEntity == null
                && this.directEntity == null
                && this.type.is(DamageTypes.THORNS)) {
            cir.setReturnValue(Component.translatable(
                    "death.attack.block_enchantment.thorns", livingEntity.getDisplayName()));
        }
    }
}
