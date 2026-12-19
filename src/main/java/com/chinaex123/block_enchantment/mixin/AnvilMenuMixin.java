package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEEnchantmentTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Shadow
    @Final
    private DataSlot cost;

    @Unique
    private int BE$stackMultiplier = 1;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void BE$prepareStackCost(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack base = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
        ItemStack addition = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
        if (BEEnchantmentHelper.isOverAnvilEnchantLimit(base, addition)) {
            menu.getSlot(AnvilMenu.RESULT_SLOT).set(ItemStack.EMPTY);
            this.cost.set(0);
            this.BE$stackMultiplier = 1;
            ci.cancel();
            return;
        }
        this.BE$stackMultiplier = BEEnchantmentHelper.isStackedAnvilEnchant(base, addition)
                ? base.getCount()
                : 1;
    }

    @WrapOperation(
            method = "createResult",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getCount()I")
    )
    private int BE$treatStackAsSingleForCost(ItemStack stack, Operation<Integer> original) {
        int count = original.call(stack);
        if (this.BE$stackMultiplier > 1 && count > 1) {
            AnvilMenu menu = (AnvilMenu) (Object) this;
            if (stack == menu.getSlot(AnvilMenu.INPUT_SLOT).getItem()) {
                return 1;
            }
        }
        return count;
    }

    @WrapOperation(
            method = "createResult",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;supportsEnchantment(Lnet/minecraft/core/Holder;)Z"
            )
    )
    private boolean BE$allowVanillaBookOnBlock(ItemStack stack, Holder<Enchantment> enchantment, Operation<Boolean> original) {
        if (original.call(stack, enchantment)) {
            return true;
        }
        return BEEnchantmentHelper.isEnchantableBlock(stack)
                && enchantment.is(BEEnchantmentTags.BLOCK_ENCHANTABLE);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void BE$applyStackCostMultiplier(CallbackInfo ci) {
        int multiplier = this.BE$stackMultiplier;
        this.BE$stackMultiplier = 1;
        if (multiplier <= 1) {
            return;
        }
        AnvilMenu menu = (AnvilMenu) (Object) this;
        if (!menu.getSlot(AnvilMenu.RESULT_SLOT).hasItem()) {
            return;
        }
        int baseCost = this.cost.get();
        if (baseCost <= 0) {
            return;
        }
        this.cost.set(baseCost * multiplier);
        menu.broadcastChanges();
    }
}
