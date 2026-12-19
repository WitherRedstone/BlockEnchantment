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

        // ==================== 宝藏 ====================
        register(context, BEEnchantments.INDESTRUCTIBLE, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 12, 50, 24,
                coloredDescription(BEEnchantments.INDESTRUCTIBLE, 0xFF00BB)));
        register(context, BEEnchantments.GLOWLESS, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.GLOWLESS, 0xFFAA00)));
        register(context, BEEnchantments.PHASE, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 10, 50, 12,
                coloredDescription(BEEnchantments.PHASE, 0xFFAA00)));
        register(context, BEEnchantments.RICH_SMELTING, BEEnchantmentBuilders.leveled(blocks, 3, 4, 15, 8, 50, 0, 12,
                coloredDescription(BEEnchantments.RICH_SMELTING, 0xFFAA00)));
        register(context, BEEnchantments.PHANTOM, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 10, 50, 12,
                coloredDescription(BEEnchantments.PHANTOM, 0xFFAA00)));

        // ==================== 常见 ====================
        register(context, BEEnchantments.FIREPROOF, BEEnchantmentBuilders.singleLevel(blocks, 8, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.FIREPROOF, 0xFFFF55)));
        register(context, BEEnchantments.BLAST_WARD, BEEnchantmentBuilders.singleLevel(blocks, 8, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.BLAST_WARD, 0xFFFF55)));
        register(context, BEEnchantments.CONSERVATION, BEEnchantmentBuilders.leveled(blocks, 6, 5, 10, 5, 50, 0, 8,
                coloredDescription(BEEnchantments.CONSERVATION, 0xFF55FF)));
        register(context, BEEnchantments.SELFLIGHT, BEEnchantmentBuilders.singleLevel(blocks, 6, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.SELFLIGHT, 0xFF55FF)));
        register(context, BEEnchantments.DAYSTRIDE, BEEnchantmentBuilders.leveled(blocks, 6, 4, 12, 6, 50, 0, 12,
                coloredDescription(BEEnchantments.DAYSTRIDE, 0xFF55FF)));
        register(context, BEEnchantments.MAGNET, BEEnchantmentBuilders.leveled(blocks, 6, 3, 10, 5, 50, 0, 8,
                coloredDescription(BEEnchantments.MAGNET, 0xFF55FF)));
        register(context, BEEnchantments.SORTER, BEEnchantmentBuilders.singleLevel(blocks, 6, 1, 10, 50, 12,
                coloredDescription(BEEnchantments.SORTER, 0xFF55FF)));
        register(context, BEEnchantments.RETENTION, BEEnchantmentBuilders.singleLevel(blocks, 6, 1, 10, 50, 12,
                coloredDescription(BEEnchantments.RETENTION, 0xFF55FF)));
        register(context, BEEnchantments.BOUNTY, BEEnchantmentBuilders.leveled(blocks, 6, 5, 10, 5, 50, 0, 8,
                coloredDescription(BEEnchantments.BOUNTY, 0xFF55FF)));
        register(context, BEEnchantments.TRIPLE_BLAST, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.TRIPLE_BLAST, 0xFFAA00)));
        register(context, BEEnchantments.SOLAR_CHARGE, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 8, 50, 8,
                coloredDescription(BEEnchantments.SOLAR_CHARGE, 0xFFAA00)));
        register(context, BEEnchantments.SYMBIOSIS, BEEnchantmentBuilders.leveled(blocks, 3, 4, 10, 5, 50, 0, 8,
                coloredDescription(BEEnchantments.SYMBIOSIS, 0xFFAA00)));
        register(context, BEEnchantments.AUTO_EJECT, BEEnchantmentBuilders.singleLevel(blocks, 3, 1, 10, 50, 12,
                coloredDescription(BEEnchantments.AUTO_EJECT, 0xFFAA00)));
        register(context, BEEnchantments.FRUGAL, BEEnchantmentBuilders.leveled(blocks, 3, 5, 10, 5, 50, 0, 8,
                coloredDescription(BEEnchantments.FRUGAL, 0xFFAA00)));

        // ==================== 诅咒 ====================
        register(context, BEEnchantments.BOOBY_TRAP, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.BOOBY_TRAP, 0xFF5555)));
        register(context, BEEnchantments.BLASTING, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.BLASTING, 0xFF5555)));
        register(context, BEEnchantments.COLLAPSE, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.COLLAPSE, 0xFF5555)));
        register(context, BEEnchantments.SCRAMBLE, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.SCRAMBLE, 0xFF5555)));
        register(context, BEEnchantments.HUNGER, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.HUNGER, 0xFF5555)));
        register(context, BEEnchantments.TOLL, BEEnchantmentBuilders.singleLevel(blocks, 1, 1, 20, 50, 16,
                coloredDescription(BEEnchantments.TOLL, 0xFF5555)));
    }

    private static Component coloredDescription(ResourceKey<Enchantment> key, int rgb) {
        return Component.translatable(key.location().toLanguageKey("enchantment")).withStyle(style -> style.withColor(rgb));
    }

    private static void register(BootstrapContext<Enchantment> context, ResourceKey<Enchantment> key, Enchantment enchantment) {
        context.register(key, enchantment);
    }
}
