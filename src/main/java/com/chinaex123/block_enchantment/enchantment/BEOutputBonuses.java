package com.chinaex123.block_enchantment.enchantment;

public final class BEOutputBonuses {

    public static final float BOUNTY_BASE_CHANCE = 0.25F;
    public static final float RICH_SMELTING_BASE_CHANCE = 0.15F;
    public static final float CHANCE_PER_LEVEL = 0.05F;

    public static float bountyChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, BOUNTY_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }

    public static float richSmeltingChance(int level) {
        return level <= 0 ? 0.0F : Math.min(1.0F, RICH_SMELTING_BASE_CHANCE + CHANCE_PER_LEVEL * (level - 1));
    }
}
