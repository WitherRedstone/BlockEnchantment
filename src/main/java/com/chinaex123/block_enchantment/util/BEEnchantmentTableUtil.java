package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.config.BECommonConfig;
import com.chinaex123.block_enchantment.init.BEEnchantmentTags;
import com.google.common.collect.Lists;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Optional;

public final class BEEnchantmentTableUtil {

    public static final int BLOCK_ENCHANTABILITY = 15;
    public static final int MAX_BOOKSHELF_POWER = 15;

    public static boolean isUnenchantedBlock(ItemStack stack) {
        return stack.getItem() instanceof BlockItem
                && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
    }

    public static int getEnchantmentCost(RandomSource random, int slot, int power) {
        power = Math.min(power, MAX_BOOKSHELF_POWER);
        int j = random.nextInt(8) + 1 + (power >> 1) + random.nextInt(power + 1);
        if (slot == 0) {
            return Math.max(j / 3, 1);
        }
        return slot == 1 ? j * 2 / 3 + 1 : Math.max(j, power * 2);
    }

    public static List<EnchantmentInstance> getEnchantmentList(
            RandomSource random, long enchantmentSeed, RegistryAccess registryAccess, int slot, int cost
    ) {
        random.setSeed(enchantmentSeed + slot);
        Optional<HolderSet.Named<Enchantment>> optional = registryAccess.registryOrThrow(Registries.ENCHANTMENT)
                .getTag(BEEnchantmentTags.BLOCK_ENCHANTABLE);
        if (optional.isEmpty()) {
            return List.of();
        }

        int enchantability = BLOCK_ENCHANTABILITY;
        int level = cost + 1 + random.nextInt(enchantability / 4 + 1) + random.nextInt(enchantability / 4 + 1);
        float variance = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;
        level = Mth.clamp(Math.round(level + level * variance), 1, Integer.MAX_VALUE);

        HolderSet<Enchantment> available = optional.get();
        boolean allowTreasure = BECommonConfig.ALLOW_TREASURE_ENCHANTMENTS.get();
        int minimumCost = Integer.MAX_VALUE;
        for (Holder<Enchantment> holder : available) {
            if (!allowTreasure && holder.is(BEEnchantmentTags.TREASURE)) {
                continue;
            }
            Enchantment enchantment = holder.value();
            minimumCost = Math.min(minimumCost, enchantment.getMinCost(enchantment.getMinLevel()));
        }
        if (minimumCost != Integer.MAX_VALUE) {
            level = Math.max(level, minimumCost);
        }

        List<EnchantmentInstance> candidates = getAvailableEnchantmentResults(level, available, allowTreasure);
        List<EnchantmentInstance> result = Lists.newArrayList();
        if (candidates.isEmpty()) {
            return result;
        }

        int maxEnchantments = BECommonConfig.MAX_ENCHANTMENTS_PER_OPERATION.get();
        WeightedRandom.getRandomItem(random, candidates).ifPresent(result::add);
        while (result.size() < maxEnchantments && random.nextInt(50) <= level) {
            if (!result.isEmpty()) {
                EnchantmentHelper.filterCompatibleEnchantments(candidates, Util.lastOf(result));
            }
            if (candidates.isEmpty()) {
                break;
            }
            WeightedRandom.getRandomItem(random, candidates).ifPresent(result::add);
            level /= 2;
        }
        return result;
    }

    private static List<EnchantmentInstance> getAvailableEnchantmentResults(
            int level, HolderSet<Enchantment> candidates, boolean allowTreasure
    ) {
        List<EnchantmentInstance> result = Lists.newArrayList();
        for (Holder<Enchantment> holder : candidates) {
            if (!allowTreasure && holder.is(BEEnchantmentTags.TREASURE)) {
                continue;
            }
            Enchantment enchantment = holder.value();
            for (int enchantmentLevel = enchantment.getMaxLevel(); enchantmentLevel >= enchantment.getMinLevel(); enchantmentLevel--) {
                if (level >= enchantment.getMinCost(enchantmentLevel) && level <= enchantment.getMaxCost(enchantmentLevel)) {
                    result.add(new EnchantmentInstance(holder, enchantmentLevel));
                    break;
                }
            }
        }
        return result;
    }
}
