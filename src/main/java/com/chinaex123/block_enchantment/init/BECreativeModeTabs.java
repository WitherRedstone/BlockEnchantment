package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BECreativeModeTabs {

    DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BlockEnchantment.MODID);

    DeferredHolder<CreativeModeTab, CreativeModeTab> BLOCK_ENCHANTING_TAB =
            CREATIVE_MODE_TABS.register(BlockEnchantment.MODID + "_tab", () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(BEItem.BLOCK_ENCHANTING_TABLE.get()))
                    .title(Component.translatable("itemGroup." + BlockEnchantment.MODID))
                    .displayItems(BECreativeModeTabs::addItems)
                    .build());

    private static void addItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        output.accept(BEItem.BLOCK_ENCHANTING_TABLE.get());

        // ==================== 宝藏 ====================
        addEnchantmentBook(parameters, output, BEEnchantments.INDESTRUCTIBLE);
        addEnchantmentBook(parameters, output, BEEnchantments.GLOWLESS);
        addEnchantmentBook(parameters, output, BEEnchantments.PHASE);
        addEnchantmentBook(parameters, output, BEEnchantments.RICH_SMELTING);
        addEnchantmentBook(parameters, output, BEEnchantments.PHANTOM);

        // ==================== 常见 ====================
        addEnchantmentBook(parameters, output, BEEnchantments.FIREPROOF);
        addEnchantmentBook(parameters, output, BEEnchantments.BLAST_WARD);
        addEnchantmentBook(parameters, output, BEEnchantments.TRIPLE_BLAST);
        addEnchantmentBook(parameters, output, BEEnchantments.CONSERVATION);
        addEnchantmentBook(parameters, output, BEEnchantments.SOLAR_CHARGE);
        addEnchantmentBook(parameters, output, BEEnchantments.SYMBIOSIS);
        addEnchantmentBook(parameters, output, BEEnchantments.SELFLIGHT);
        addEnchantmentBook(parameters, output, BEEnchantments.BOUNTY);
        addEnchantmentBook(parameters, output, BEEnchantments.AUTO_EJECT);
        addEnchantmentBook(parameters, output, BEEnchantments.FRUGAL);
        addEnchantmentBook(parameters, output, BEEnchantments.DAYSTRIDE);
        addEnchantmentBook(parameters, output, BEEnchantments.MAGNET);
        addEnchantmentBook(parameters, output, BEEnchantments.SORTER);
        addEnchantmentBook(parameters, output, BEEnchantments.RETENTION);

        // ==================== 诅咒 ====================
        addEnchantmentBook(parameters, output, BEEnchantments.BOOBY_TRAP);
        addEnchantmentBook(parameters, output, BEEnchantments.BLASTING);
        addEnchantmentBook(parameters, output, BEEnchantments.COLLAPSE);
        addEnchantmentBook(parameters, output, BEEnchantments.SCRAMBLE);
        addEnchantmentBook(parameters, output, BEEnchantments.HUNGER);
        addEnchantmentBook(parameters, output, BEEnchantments.TOLL);

        // ==================== 原版 ====================
        addEnchantmentBook(parameters, output, Enchantments.EFFICIENCY);
        addEnchantmentBook(parameters, output, Enchantments.UNBREAKING);
        addEnchantmentBook(parameters, output, Enchantments.THORNS);
        addEnchantmentBook(parameters, output, Enchantments.FIRE_ASPECT);
    }

    private static void addEnchantmentBook(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output, ResourceKey<Enchantment> key) {
        parameters.holders()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(key)
                .ifPresent(holder -> {
                    for (int level = 1; level <= holder.value().getMaxLevel(); level++) {
                        output.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(holder, level)));
                    }
                });
    }

    static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
