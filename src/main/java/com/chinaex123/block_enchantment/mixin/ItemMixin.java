package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public abstract class ItemMixin {

    @WrapOperation(
            method = "mineBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"
            )
    )
    private void BE$skipUnbreakingBlockDamage(
            ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot, Operation<Void> original,
            ItemStack miningStack, Level level, BlockState state, BlockPos pos, LivingEntity miningEntity
    ) {
        if (level instanceof ServerLevel serverLevel
                && BlockEnchantmentData.get(serverLevel).hasEnchantment(serverLevel, pos, Enchantments.UNBREAKING)) {
            return;
        }
        original.call(stack, amount, entity, slot);
    }
}
