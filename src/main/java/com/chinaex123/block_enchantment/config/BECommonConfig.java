package com.chinaex123.block_enchantment.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BECommonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_ENCHANTMENTS_PER_OPERATION;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("通用配置").push("Common Config");
        MAX_ENCHANTMENTS_PER_OPERATION = builder
                .comment("单次附魔台操作中，一个方块最多可获得的附魔数量。")
                .comment("Maximum number of enchantments one block can receive from a single enchanting table operation.")
                .defineInRange("maxEnchantmentsPerOperation", 2, 1, 64);
        builder.pop();

        SPEC = builder.build();
    }
}
