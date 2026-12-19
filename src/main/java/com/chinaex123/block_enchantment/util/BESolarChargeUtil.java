package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEMachineEffects;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Set;

public final class BESolarChargeUtil {

    public static void tick(ServerLevel level) {
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.SOLAR_CHARGE);
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null || !BEMachineEffects.isSolarActive(level, pos)) {
                continue;
            }
            int charged = BEEnergySnapshot.charge(level, pos, BEMachineEffects.SOLAR_CHARGE_FE_PER_TICK);
            if (charged > 0) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity != null) {
                    blockEntity.setChanged();
                }
            }
        }
    }
}
