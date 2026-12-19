package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEffects;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.util.BEBlockEffectUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Shadow
    private EntityDimensions dimensions;

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)

    private void BE$keepIndestructibleItem(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (reason == Entity.RemovalReason.KILLED
                && self instanceof ItemEntity item
                && BEEnchantmentHelper.has(item.getItem(), BEEnchantments.INDESTRUCTIBLE)) {
            ci.cancel();
        }
    }

    @Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
    private void BE$keepIndestructibleItemFromVoid(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ItemEntity item
                && BEEnchantmentHelper.has(item.getItem(), BEEnchantments.INDESTRUCTIBLE)) {
            ci.cancel();
        }
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void BE$thornsContactDamage(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof LivingEntity living) {
            BEBlockEffectUtil.applyThornsContact(living);
        }
    }

    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void BE$phaseNoSuffocate(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player) || self.noPhysics) {
            return;
        }
        Level level = self.level();
        float f = this.dimensions.width() * 0.8F;
        AABB aabb = AABB.ofSize(self.getEyePosition(), (double) f, 1.0E-6, (double) f);
        boolean inWall = BlockPos.betweenClosedStream(aabb).anyMatch(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.isSuffocating(level, pos)
                    || BEEffects.has(level, pos, BEEffects.PHASE)) {
                return false;
            }
            return Shapes.joinIsNotEmpty(
                    state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()),
                    Shapes.create(aabb), BooleanOp.AND);
        });
        cir.setReturnValue(inWall);
    }
}
