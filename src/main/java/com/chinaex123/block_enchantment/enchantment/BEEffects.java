package com.chinaex123.block_enchantment.enchantment;

import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BEEffectClientCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.Set;

public final class BEEffects {

    /** 穿行：只有玩家可以穿过附魔方块。 */
    public static final int PHASE = 1;
    /** 自明：附魔方块会发出最高等级的光。 */
    public static final int SELFLIGHT = 2;
    /** 幻影：附魔方块对不持有当前方块的玩家不可见。 */
    public static final int PHANTOM = 4;

    public static int flags(ItemEnchantments enchantments) {
        int flags = 0;
        if (BEEnchantmentHelper.has(enchantments, BEEnchantments.PHASE)) {
            flags |= PHASE;
        }
        if (BEEnchantmentHelper.has(enchantments, BEEnchantments.SELFLIGHT)) {
            flags |= SELFLIGHT;
        }
        if (BEEnchantmentHelper.has(enchantments, BEEnchantments.PHANTOM)) {
            flags |= PHANTOM;
        }
        return flags;
    }

    public static boolean has(Level level, BlockPos pos, int flag) {
        if (level instanceof ServerLevel serverLevel) {
            BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(serverLevel).get(serverLevel, pos);
            return entry != null && (flags(entry.enchantments()) & flag) != 0;
        }
        return BEEffectClientCache.has(level.dimension(), pos, flag);
    }

    public static Set<BlockPos> positions(Level level, int chunkX, int chunkZ, int flag) {
        if (level instanceof ServerLevel serverLevel) {
            return BlockEnchantmentData.get(serverLevel).positions(chunkX, chunkZ, flag);
        }
        return BEEffectClientCache.positions(level.dimension(), chunkX, chunkZ, flag);
    }
}
