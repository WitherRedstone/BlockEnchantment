package com.chinaex123.block_enchantment.util.access;

import net.minecraft.world.item.ItemStack;

public interface BEAbstractFurnaceAccess {
    ItemStack BE$getFuelStack();

    void BE$setFuelStack(ItemStack stack);
}
