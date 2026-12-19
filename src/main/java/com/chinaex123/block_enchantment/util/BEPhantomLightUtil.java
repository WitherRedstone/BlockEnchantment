package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BEEffectClientCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public final class BEPhantomLightUtil {
    private BEPhantomLightUtil() {
    }

    public static boolean isTransparent(BlockGetter access, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return false;
        }
        Level level;
        if (access instanceof Level direct) {
            level = direct;
        } else if (access instanceof LevelChunk chunk) {
            level = chunk.getLevel();
        } else {
            return false;
        }
        if (level.isClientSide) {
            return BEEffectClientCache.has(level.dimension(), pos, BEEffects.PHANTOM);
        }
        if (level instanceof ServerLevel serverLevel) {
            BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(serverLevel).peek(pos);
            return entry != null
                    && entry.block() == state.getBlock()
                    && BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.PHANTOM);
        }
        return false;
    }
}
