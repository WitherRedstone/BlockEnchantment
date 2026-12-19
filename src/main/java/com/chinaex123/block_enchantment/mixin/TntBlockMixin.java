package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TntBlock.class)
public abstract class TntBlockMixin {

    @Unique
    private static final String BE$TRIPLE_BLAST_TAG = "BETripleBlast";

    @Redirect(
            method = {
                    "explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V",
                    "wasExploded(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Explosion;)V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private static boolean BE$markTripleBlastTnt(Level level, Entity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof PrimedTnt) {
            BlockPos pos = BlockPos.containing(entity.getX(), entity.getY(), entity.getZ());
            BlockEnchantmentData data = BlockEnchantmentData.get(serverLevel);
            BlockEnchantmentData.Entry entry = data.peek(pos);
            if (entry != null && entry.block() instanceof TntBlock) {
                if (BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.TRIPLE_BLAST)) {
                    entity.getPersistentData().putBoolean(BE$TRIPLE_BLAST_TAG, true);
                }
                data.remove(serverLevel, pos);
            }
        }
        return level.addFreshEntity(entity);
    }
}
