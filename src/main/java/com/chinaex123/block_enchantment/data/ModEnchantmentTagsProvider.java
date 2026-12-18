package com.chinaex123.block_enchantment.data;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.init.BEEnchantmentTags;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EnchantmentTagsProvider;
import net.minecraft.tags.EnchantmentTags;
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

        // ==================== 原版 ====================
        /* 诅咒附魔 */
        tag(EnchantmentTags.CURSE);

        // ==================== 模组 ====================
        tag(BEEnchantmentTags.TREASURE)
                .add(BEEnchantments.INDESTRUCTIBLE)
                .add(BEEnchantments.GLOWLESS)
                .add(BEEnchantments.PHASE)
                .add(BEEnchantments.BOUNTY)
                .add(BEEnchantments.RICH_SMELTING)
                .add(BEEnchantments.AUTO_EJECT)
                .add(BEEnchantments.FRUGAL)
                .add(BEEnchantments.DAYSTRIDE);

        tag(BEEnchantmentTags.BLOCK_ENCHANTABLE)
                .add(BEEnchantments.INDESTRUCTIBLE)
                .add(BEEnchantments.GLOWLESS)
                .add(BEEnchantments.FIREPROOF)
                .add(BEEnchantments.BLAST_WARD)
                .add(BEEnchantments.PHASE)
                .add(BEEnchantments.BOUNTY)
                .add(BEEnchantments.RICH_SMELTING)
                .add(BEEnchantments.AUTO_EJECT)
                .add(BEEnchantments.FRUGAL)
                .add(BEEnchantments.DAYSTRIDE)
                .add(BEEnchantments.SELFLIGHT)
                .add(Enchantments.SILK_TOUCH);
    }
}
