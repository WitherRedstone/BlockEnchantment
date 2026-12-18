package com.chinaex123.block_enchantment.api;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

public final class BlockEnchantmentAPI {

    public static final int EFFECT_PHASE = BEEffects.PHASE;
    public static final int EFFECT_SELFLIGHT = BEEffects.SELFLIGHT;

    public static ItemEnchantments getEnchantments(ServerLevel level, BlockPos pos) {
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(level).get(level, pos);
        return entry == null ? ItemEnchantments.EMPTY : entry.enchantments();
    }

    public static int getEnchantmentLevel(ServerLevel level, BlockPos pos, ResourceKey<Enchantment> enchantment) {
        return BEEnchantmentHelper.level(getEnchantments(level, pos), enchantment);
    }

    public static boolean hasEnchantment(ServerLevel level, BlockPos pos, ResourceKey<Enchantment> enchantment) {
        return getEnchantmentLevel(level, pos, enchantment) > 0;
    }

    public static void setEnchantments(ServerLevel level, BlockPos pos, ItemEnchantments enchantments) {
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (enchantments.isEmpty()) {
            data.remove(level, pos);
        } else {
            data.put(level, pos, level.getBlockState(pos).getBlock(), enchantments);
        }
    }

    public static void clearEnchantments(ServerLevel level, BlockPos pos) {
        BlockEnchantmentData.get(level).remove(level, pos);
    }

    public static boolean hasEffect(Level level, BlockPos pos, int effectFlag) {
        return BEEffects.has(level, pos, effectFlag);
    }

    public static boolean isEnchantableBlock(ItemStack stack) {
        return BEEnchantmentHelper.isEnchantableBlock(stack);
    }
}
