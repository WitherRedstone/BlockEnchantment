package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Inject(
            method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("RETURN")
    )
    private void BE$limitEnchantStack(
            int containerId, Inventory playerInventory, ContainerLevelAccess access, CallbackInfo ci
    ) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        this.BE$wrapInputSlot(menu, AnvilMenu.INPUT_SLOT);
        this.BE$wrapInputSlot(menu, AnvilMenu.ADDITIONAL_SLOT);
    }

    @Unique
    private void BE$wrapInputSlot(AbstractContainerMenu menu, int menuSlotIndex) {
        Slot original = menu.getSlot(menuSlotIndex);
        Slot limited = new Slot(original.container, original.getSlotIndex(), original.x, original.y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return original.mayPlace(stack);
            }

            @Override
            public int getMaxStackSize() {
                return BEEnchantmentHelper.isEnchantableBlock(this.getItem())
                        ? BEEnchantmentHelper.MAX_ENCHANT_STACK
                        : super.getMaxStackSize();
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                int max = super.getMaxStackSize(stack);
                return BEEnchantmentHelper.isEnchantableBlock(stack)
                        ? Math.min(max, BEEnchantmentHelper.MAX_ENCHANT_STACK)
                        : max;
            }
        };
        limited.index = original.index;
        menu.slots.set(menuSlotIndex, limited);
    }
}
