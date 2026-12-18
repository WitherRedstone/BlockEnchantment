package com.chinaex123.block_enchantment.mixin;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin {

    @Unique
    private static final String ENCHANTMENTS_TAG = "BEEnchantments";

    @Inject(method = "fall", at = @At("RETURN"))
    private static void BE$captureEnchantments(
            Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<FallingBlockEntity> cir
    ) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        FallingBlockEntity entity = cir.getReturnValue();
        BlockEnchantmentData data = BlockEnchantmentData.get(serverLevel);
        BlockEnchantmentData.Entry entry = data.peek(pos);
        if (entry == null || entry.block() != state.getBlock()) {
            return;
        }
        CompoundTag tag = BlockEnchantmentData.saveEnchantments(entry.enchantments());
        if (!tag.isEmpty()) {
            entity.getPersistentData().put(ENCHANTMENTS_TAG, tag);
        }
        data.remove(serverLevel, pos);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
            )
    )
    private boolean BE$placeWithEnchantments(Level level, BlockPos pos, BlockState state, int flags) {
        boolean placed = level.setBlock(pos, state, flags);
        if (placed && level instanceof ServerLevel serverLevel) {
            FallingBlockEntity self = (FallingBlockEntity) (Object) this;
            BlockEnchantmentData.Entry entry = BE$readEnchantments(serverLevel, self, state.getBlock());
            if (entry != null) {
                BlockEnchantmentData.get(serverLevel).put(serverLevel, pos, entry.block(), entry.enchantments());
                self.getPersistentData().remove(ENCHANTMENTS_TAG);
            }
        }
        return placed;
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/item/FallingBlockEntity;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"
            )
    )
    private ItemEntity BE$dropWithEnchantments(FallingBlockEntity self, ItemLike item) {
        ItemStack stack = new ItemStack(item);
        if (!stack.isEmpty() && self.level() instanceof ServerLevel serverLevel) {
            BlockEnchantmentData.Entry entry = BE$readEnchantments(serverLevel, self, self.getBlockState().getBlock());
            if (entry != null) {
                ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                        stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                for (Holder<Enchantment> holder : entry.enchantments().keySet()) {
                    enchantments.set(holder, entry.enchantments().getLevel(holder));
                }
                stack.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
                if (BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.GLOWLESS)) {
                    stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
                }
            }
        }
        return self.spawnAtLocation(stack);
    }

    @Unique
    @Nullable
    private static BlockEnchantmentData.Entry BE$readEnchantments(
            ServerLevel level, FallingBlockEntity entity, Block block
    ) {
        CompoundTag tag = entity.getPersistentData().getCompound(ENCHANTMENTS_TAG);
        if (tag.isEmpty()) {
            return null;
        }
        ItemEnchantments enchantments = BlockEnchantmentData.loadEnchantments(level.registryAccess(), tag);
        if (enchantments.isEmpty()) {
            return null;
        }
        return new BlockEnchantmentData.Entry(block, enchantments);
    }
}
