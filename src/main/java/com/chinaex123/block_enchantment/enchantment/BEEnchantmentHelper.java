package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEItemTags;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class BEEnchantmentHelper {

    public static final int MAX_ENCHANT_STACK = 4;

    public static boolean isEnchantableBlock(ItemStack stack) {
        return !stack.isEmpty() && stack.is(BEItemTags.ENCHANTABLE_BLOCKS);
    }

    public static boolean has(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.unwrapKey().filter(key::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }

    public static int level(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.unwrapKey().filter(key::equals).isPresent()) {
                return enchantments.getLevel(holder);
            }
        }
        return 0;
    }

    public static boolean has(ItemStack stack, ResourceKey<Enchantment> key) {
        return has(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), key);
    }
}
