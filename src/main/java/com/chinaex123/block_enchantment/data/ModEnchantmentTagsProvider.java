package com.chinaex123.block_enchantment.data;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.init.BEEnchantmentTags;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EnchantmentTagsProvider;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModEnchantmentTagsProvider extends EnchantmentTagsProvider {
    public ModEnchantmentTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                      @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, BlockEnchantment.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {

        // ==================== 模组 ====================
        tag(BEEnchantmentTags.TREASURE)
                .add(BEEnchantments.INDESTRUCTIBLE)
                .add(BEEnchantments.GLOWLESS)
                .add(BEEnchantments.PHASE)
                .add(BEEnchantments.RICH_SMELTING)
                .add(BEEnchantments.PHANTOM);

        tag(BEEnchantmentTags.CURSE)
                .add(BEEnchantments.BOOBY_TRAP)
                .add(BEEnchantments.BLASTING)
                .add(BEEnchantments.COLLAPSE)
                .add(BEEnchantments.SCRAMBLE)
                .add(BEEnchantments.HUNGER)
                .add(BEEnchantments.TOLL);

        tag(BEEnchantmentTags.BLOCK_ENCHANTABLE)
                // ==================== 宝藏 ====================
                .add(BEEnchantments.INDESTRUCTIBLE)
                .add(BEEnchantments.GLOWLESS)
                .add(BEEnchantments.PHASE)
                .add(BEEnchantments.RICH_SMELTING)
                // ==================== 常见 ====================
                .add(BEEnchantments.FIREPROOF)
                .add(BEEnchantments.BLAST_WARD)
                .add(BEEnchantments.TRIPLE_BLAST)
                .add(BEEnchantments.CONSERVATION)
                .add(BEEnchantments.SOLAR_CHARGE)
                .add(BEEnchantments.SYMBIOSIS)
                .add(BEEnchantments.PHANTOM)
                .add(BEEnchantments.BOUNTY)
                .add(BEEnchantments.AUTO_EJECT)
                .add(BEEnchantments.FRUGAL)
                .add(BEEnchantments.DAYSTRIDE)
                .add(BEEnchantments.SELFLIGHT)
                .add(BEEnchantments.MAGNET)
                .add(BEEnchantments.SORTER)
                .add(BEEnchantments.RETENTION)
                // ==================== 诅咒 ====================
                .add(BEEnchantments.BOOBY_TRAP)
                .add(BEEnchantments.BLASTING)
                .add(BEEnchantments.COLLAPSE)
                .add(BEEnchantments.SCRAMBLE)
                .add(BEEnchantments.HUNGER)
                .add(BEEnchantments.TOLL)
                // ==================== 原版 ====================
                .add(Enchantments.EFFICIENCY)
                .add(Enchantments.UNBREAKING)
                .add(Enchantments.THORNS)
                .add(Enchantments.FIRE_ASPECT)
                .add(Enchantments.SILK_TOUCH);
    }
}
