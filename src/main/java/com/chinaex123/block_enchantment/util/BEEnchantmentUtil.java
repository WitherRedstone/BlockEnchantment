package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class BEEnchantmentUtil {

    public static CompoundTag saveEnchantments(ItemEnchantments enchantments) {
        CompoundTag tag = new CompoundTag();
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            holder.unwrapKey().ifPresent(key ->
                    tag.putInt(key.location().toString(), enchantments.getLevel(holder)));
        }
        return tag;
    }

    public static ItemEnchantments loadEnchantments(HolderLookup.Provider registries, CompoundTag tag) {
        HolderLookup.RegistryLookup<Enchantment> enchantmentLookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (String id : tag.getAllKeys()) {
            ResourceLocation enchantmentId = ResourceLocation.tryParse(id);
            if (enchantmentId == null) {
                continue;
            }
            enchantmentLookup.get(ResourceKey.create(Registries.ENCHANTMENT, enchantmentId))
                    .ifPresent(holder -> enchantments.set(holder, tag.getInt(id)));
        }
        return enchantments.toImmutable();
    }

    public static void applyEnchantments(ItemStack stack, ItemEnchantments enchantments) {
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            merged.set(holder, enchantments.getLevel(holder));
        }
        stack.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
        if (BEEnchantmentHelper.has(enchantments, BEEnchantments.GLOWLESS)) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        }
    }
}
