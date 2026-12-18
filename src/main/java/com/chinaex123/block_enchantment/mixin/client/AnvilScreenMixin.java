package com.chinaex123.block_enchantment.mixin.client;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {

    @Unique
    private static final int BE$ANVIL_IMAGE_WIDTH = 176;
    @Unique
    private static final ResourceLocation BE$ANVIL_BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/container/anvil.png");

    @Inject(method = "renderLabels", at = @At("TAIL"))
    private void BE$renderAnvilText(GuiGraphics guiGraphics, int mouseX, int mouseY, CallbackInfo ci) {
        AnvilMenu menu = ((AnvilScreen) (Object) this).getMenu();
        ItemStack base = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
        ItemStack addition = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
        if (BEEnchantmentHelper.isOverAnvilEnchantLimit(base, addition)) {
            Component message = Component.translatable("container.block_enchantment.anvil.too_many_blocks");
            Font font = Minecraft.getInstance().font;
            int x = BE$ANVIL_IMAGE_WIDTH - 8 - font.width(message) - 2;
            guiGraphics.fill(x - 2, 67, BE$ANVIL_IMAGE_WIDTH - 8, 79, 1325400064);
            guiGraphics.drawString(font, message, x, 69, 16736352);
            return;
        }
        if (!BEEnchantmentHelper.isStackedAnvilEnchant(base, addition)) {
            return;
        }
        int cost = menu.getCost();
        if (cost < 40 || !menu.getSlot(AnvilMenu.RESULT_SLOT).hasItem()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.getAbilities().instabuild) {
            return;
        }
        Font font = minecraft.font;
        Component oldText = Component.translatable("container.repair.expensive");
        int oldX = BE$ANVIL_IMAGE_WIDTH - 8 - font.width(oldText) - 2;
        guiGraphics.blit(BE$ANVIL_BACKGROUND, oldX - 2, 67, oldX - 2, 67,
                BE$ANVIL_IMAGE_WIDTH - 8 - (oldX - 2), 12, 256, 256);
        Component costText = Component.translatable("container.repair.cost", cost);
        int x = BE$ANVIL_IMAGE_WIDTH - 8 - font.width(costText) - 2;
        boolean canAfford = menu.getSlot(AnvilMenu.RESULT_SLOT).mayPickup(minecraft.player);
        int color = canAfford ? 8453920 : 16736352;
        guiGraphics.fill(x - 2, 67, BE$ANVIL_IMAGE_WIDTH - 8, 79, 1325400064);
        guiGraphics.drawString(font, costText, x, 69, color);
    }
}
