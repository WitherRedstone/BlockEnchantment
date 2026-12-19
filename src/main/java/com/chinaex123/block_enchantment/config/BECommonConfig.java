package com.chinaex123.block_enchantment.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BECommonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_ENCHANTMENTS_PER_OPERATION;
    public static final ModConfigSpec.BooleanValue ALLOW_TREASURE_ENCHANTMENTS;
    public static final ModConfigSpec.BooleanValue SHOW_ENCHANTMENT_DESCRIPTIONS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("通用配置").push("Common Config");
        MAX_ENCHANTMENTS_PER_OPERATION = builder
                .comment("单次附魔台操作中，一个方块最多可获得的附魔数量。")
                .comment("Maximum number of enchantments one block can receive from a single enchanting table operation.")
                .defineInRange("maxEnchantmentsPerOperation", 2, 1, 64);
        ALLOW_TREASURE_ENCHANTMENTS = builder
                .comment("是否允许宝藏附魔出现在方块附魔台中。")
                .comment("Whether treasure enchantments can appear in the block enchanting table.")
                .define("allowTreasureEnchantments", false);
        SHOW_ENCHANTMENT_DESCRIPTIONS = builder
                .comment("是否在附魔台选项提示与物品提示中显示附魔的 .desc 说明。")
                .comment("Whether to show enchantment descriptions from .desc keys in the enchanting table tooltip and item tooltips.")
                .define("showEnchantmentDescriptions", true);
        builder.pop();

        SPEC = builder.build();
    }
}
