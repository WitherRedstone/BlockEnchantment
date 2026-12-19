package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.WeakHashMap;

public final class BEBlockEffectUtil {

    public static final int THORNS_COOLDOWN_TICKS = 20;

    private static final Map<LivingEntity, Long> THORNS_COOLDOWN = new WeakHashMap<>();

    public static float thornsDamage(int level) {
        return level <= 0 ? 0.0F : 1.0F + level;
    }

    public static void applyThornsContact(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive() || entity.isSpectator()) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        int thornsLevel = findTouchingThornsLevel(level, entity, data);
        if (thornsLevel > 0) {
            hurtWithThorns(level, entity, thornsLevel);
        }
    }

    public static void hurtWithThorns(ServerLevel level, LivingEntity entity, int thornsLevel) {
        if (thornsLevel <= 0 || !entity.isAlive() || entity.isSpectator()) {
            return;
        }
        long now = level.getGameTime();
        Long last = THORNS_COOLDOWN.get(entity);
        if (last != null && now - last < THORNS_COOLDOWN_TICKS) {
            return;
        }
        THORNS_COOLDOWN.put(entity, now);
        entity.hurt(level.damageSources().thorns(null), thornsDamage(thornsLevel));
    }

    private static int findTouchingThornsLevel(ServerLevel level, LivingEntity entity, BlockEnchantmentData data) {
        AABB box = entity.getBoundingBox().inflate(0.05D, 0.05D, 0.05D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        VoxelShape boxShape = Shapes.create(box);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int bestLevel = 0;
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    cursor.set(x, y, z);
                    BlockEnchantmentData.Entry entry = data.get(level, cursor);
                    if (entry == null) {
                        continue;
                    }
                    int thornsLevel = BEEnchantmentHelper.level(entry.enchantments(), Enchantments.THORNS);
                    if (thornsLevel <= bestLevel) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, cursor);
                    if (shape.isEmpty()) {
                        continue;
                    }
                    if (Shapes.joinIsNotEmpty(
                            shape.move(cursor.getX(), cursor.getY(), cursor.getZ()), boxShape, BooleanOp.AND)) {
                        bestLevel = thornsLevel;
                    }
                }
            }
        }
        return bestLevel;
    }

    public static void igniteAround(ServerLevel level, BlockPos center, int fireAspectLevel) {
        if (fireAspectLevel <= 0) {
            return;
        }
        int radius = Math.min(fireAspectLevel, 3);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    if (!BaseFireBlock.canBePlacedAt(level, cursor, Direction.UP)) {
                        continue;
                    }
                    BlockState fireState = BaseFireBlock.getState(level, cursor);
                    if (fireState.canSurvive(level, cursor)) {
                        level.setBlockAndUpdate(cursor, fireState);
                    }
                }
            }
        }
    }
}
