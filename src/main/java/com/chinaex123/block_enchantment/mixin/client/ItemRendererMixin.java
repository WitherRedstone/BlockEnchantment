package com.chinaex123.block_enchantment.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/BlockEntityWithoutLevelRenderer;renderByItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"
            )
    )
    private void BE$glintEntityRenderedBlockItem(BlockEntityWithoutLevelRenderer renderer, ItemStack stack,
                                                 ItemDisplayContext displayContext, PoseStack poseStack,
                                                 MultiBufferSource bufferSource, int packedLight, int packedOverlay,
                                                 Operation<Void> original) {
        if (stack.getItem() instanceof BlockItem && stack.hasFoil()) {
            MultiBufferSource glintSource = type -> VertexMultiConsumer.create(
                    bufferSource.getBuffer(RenderType.glint()), bufferSource.getBuffer(type));
            original.call(renderer, stack, displayContext, poseStack, glintSource, packedLight, packedOverlay);
            return;
        }
        original.call(renderer, stack, displayContext, poseStack, bufferSource, packedLight, packedOverlay);
    }
}
