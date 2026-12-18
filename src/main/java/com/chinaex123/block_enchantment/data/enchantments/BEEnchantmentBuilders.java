package com.chinaex123.block_enchantment.data.enchantments;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Map;

public final class BEEnchantmentBuilders {

    private static final int DEFAULT_MIN_COST = 1;
    private static final int DEFAULT_MAX_COST = 50;
    private static final int DEFAULT_ANVIL_COST = 4;

    public static Enchantment singleLevel(HolderSet<Item> blocks, int weight, Component description) {
        return singleLevel(blocks, weight, 1, DEFAULT_MIN_COST, DEFAULT_MAX_COST, DEFAULT_ANVIL_COST, description);
    }


    public static Enchantment singleLevel(HolderSet<Item> blocks, int weight, int maxLevel,
                                          int minCost, int maxCost, int anvilCost,
                                          Component description) {
        return leveled(blocks, weight, maxLevel, minCost, 0, maxCost, 0, anvilCost, description);
    }

    public static Enchantment leveled(HolderSet<Item> blocks, int weight, int maxLevel,
                                      int minCost, int minCostPerLevel,
                                      int maxCost, int maxCostPerLevel,
                                      int anvilCost, Component description) {
        Enchantment.EnchantmentDefinition definition = Enchantment.definition(
                blocks,
                blocks,
                weight,
                maxLevel,
                Enchantment.dynamicCost(minCost, minCostPerLevel),
                Enchantment.dynamicCost(maxCost, maxCostPerLevel),
                anvilCost,
                EquipmentSlotGroup.MAINHAND
        );
        return new Enchantment(description, definition, HolderSet.empty(), DataComponentMap.builder().build());
    }
}
