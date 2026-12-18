package com.chinaex123.block_enchantment.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class BEEnchantmentHelper {

    public static boolean has(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.unwrapKey().filter(key::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }

    public static boolean has(ItemStack stack, ResourceKey<Enchantment> key) {
        return has(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), key);
    }
}
