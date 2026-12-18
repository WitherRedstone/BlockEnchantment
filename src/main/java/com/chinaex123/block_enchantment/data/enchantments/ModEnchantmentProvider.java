package com.chinaex123.block_enchantment.data.enchantments;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.init.BEItemTags;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public final class ModEnchantmentProvider {
    public static final RegistrySetBuilder DATA_BUILDER = new RegistrySetBuilder().add(Registries.ENCHANTMENT, ModEnchantmentProvider::bootstrap);

    private static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<Item> items = context.lookup(Registries.ITEM);
        HolderSet<Item> blocks = items.getOrThrow(BEItemTags.ENCHANTABLE_BLOCKS);

        register(context, BEEnchantments.INDESTRUCTIBLE, BEEnchantmentBuilders.singleLevel(blocks, 4, 1, 12, 50, 24,
                coloredDescription(BEEnchantments.INDESTRUCTIBLE, 0xFFAA00)));
        register(context, BEEnchantments.GLOWLESS, BEEnchantmentBuilders.singleLevel(blocks, 8, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.GLOWLESS, 0xFFFF55)));
        register(context, BEEnchantments.FIREPROOF, BEEnchantmentBuilders.singleLevel(blocks, 8, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.FIREPROOF, 0xFFFF55)));
    }

    private static Component coloredDescription(ResourceKey<Enchantment> key, int rgb) {
        return Component.translatable(key.location().toLanguageKey("enchantment")).withStyle(style -> style.withColor(rgb));
    }

    private static void register(BootstrapContext<Enchantment> context, ResourceKey<Enchantment> key, Enchantment enchantment) {
        context.register(key, enchantment);
    }
}
