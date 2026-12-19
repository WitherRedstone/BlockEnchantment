package com.chinaex123.block_enchantment.client.gui;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.client.BEEnchantmentDescriptions;
import com.chinaex123.block_enchantment.client.menu.BlockEnchantingTableMenu;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public class BlockEnchantingTableScreen extends AbstractContainerScreen<BlockEnchantingTableMenu> {
    private static final ResourceLocation BACKGROUND = BlockEnchantment.id("textures/gui/block_enchanting_table.png");
    private static final ResourceLocation[] ENCHANTMENT_NO = new ResourceLocation[]{
            BlockEnchantment.id("textures/gui/enchantment_no_1.png"),
            BlockEnchantment.id("textures/gui/enchantment_no_2.png"),
            BlockEnchantment.id("textures/gui/enchantment_no_3.png")
    };
    private static final ResourceLocation[] ENCHANTMENT_HOVERED = new ResourceLocation[]{
            BlockEnchantment.id("textures/gui/enchantment_hovered_1.png"),
            BlockEnchantment.id("textures/gui/enchantment_hovered_2.png"),
            BlockEnchantment.id("textures/gui/enchantment_hovered_3.png")
    };
    private static final int[] ENCHANTMENT_ROW_Y = new int[]{14, 34, 53};
    private static final int[] ENCHANTMENT_ROW_HEIGHT = new int[]{20, 19, 20};
    private static final ResourceLocation ENCHANTING_BOOK_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/enchanting_table_book.png");
    private static final ResourceLocation XP_ORB_TEXTURE = BlockEnchantment.id("textures/gui/xp_orb.png");
    private static final ResourceLocation XP_ORB_DISABLED_TEXTURE = BlockEnchantment.id("textures/gui/xp_orb_disabled.png");

    private final RandomSource random = RandomSource.create();
    private BookModel bookModel;
    public int time;
    public float flip;
    public float oFlip;
    public float flipT;
    public float flipA;
    public float open;
    public float oOpen;
    private ItemStack last = ItemStack.EMPTY;

    public BlockEnchantingTableScreen(BlockEnchantingTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        this.bookModel = new BookModel(this.minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.tickBook();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        guiGraphics.blit(BACKGROUND, left, top, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        this.renderBook(guiGraphics, left, top, partialTick);
        EnchantmentNames.getInstance().initSeed((long) this.menu.getEnchantmentSeed());

        int lapis = this.menu.getGoldCount();
        int costMultiplier = this.menu.getCostMultiplier();
        boolean creative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;

        for (int slot = 0; slot < 3; slot++) {
            int cost = this.menu.costs[slot];
            int actualCost = (slot + 1) * costMultiplier;
            boolean hasOffer = cost > 0 && this.menu.enchantClue[slot] != -1;
            boolean affordable = false;
            if (this.minecraft != null) {
                if (this.minecraft.player != null) {
                    affordable = hasOffer && (creative || (lapis >= actualCost
                            && this.minecraft.player.experienceLevel >= cost
                            && this.minecraft.player.experienceLevel >= actualCost));
                }
            }
            boolean hovered = this.isHovering(59, 14 + 19 * slot, 110, 19, mouseX, mouseY);

            int rowY = top + ENCHANTMENT_ROW_Y[slot];
            int rowHeight = ENCHANTMENT_ROW_HEIGHT[slot];
            if (!affordable) {
                guiGraphics.blit(ENCHANTMENT_NO[slot], left + 59, rowY, 0, 0, 110, rowHeight, 110, rowHeight);
            } else if (hovered) {
                guiGraphics.blit(ENCHANTMENT_HOVERED[slot], left + 59, rowY, 0, 0, 110, rowHeight, 110, rowHeight);
            }

            if (cost > 0) {
                int iconY = top + 15 + 19 * slot;
                guiGraphics.blit(affordable ? XP_ORB_TEXTURE : XP_ORB_DISABLED_TEXTURE,
                        left + 60, iconY, 0, 0, 16, 16, 16, 16);
                guiGraphics.drawString(this.font, String.valueOf(actualCost), left + 73, iconY + 3,
                        affordable ? 0xC8FF8F : 0x8FA57F, true);
            }

            if (hasOffer) {
                String costString = String.valueOf(cost);
                int iconExtra = Math.max(0, this.font.width(String.valueOf(actualCost)) - 5);
                int clueWidth = 86 - this.font.width(costString) - iconExtra;
                FormattedText clue = EnchantmentNames.getInstance().getRandomName(this.font, clueWidth);
                int clueColor = !affordable ? 0x342F25 : (hovered ? 0xFFFF80 : 0x685E4A);
                int costColor = affordable ? 0x80FF20 : 0x407F10;
                guiGraphics.drawWordWrap(this.font, clue, left + 80 + iconExtra, top + 16 + 19 * slot, clueWidth, clueColor);
                guiGraphics.drawString(this.font, costString, left + 80 + 86 - this.font.width(costString), top + 16 + 19 * slot + 7, costColor);
            }
        }
    }

    private void renderBook(GuiGraphics guiGraphics, int x, int y, float partialTick) {
        float f = Mth.lerp(partialTick, this.oOpen, this.open);
        float f1 = Mth.lerp(partialTick, this.oFlip, this.flip);
        Lighting.setupForEntityInInventory();
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float) x + 33.0F, (float) y + 31.0F, 100.0F);
        guiGraphics.pose().scale(-40.0F, 40.0F, 40.0F);
        guiGraphics.pose().mulPose(Axis.XP.rotationDegrees(25.0F));
        guiGraphics.pose().translate((1.0F - f) * 0.2F, (1.0F - f) * 0.1F, (1.0F - f) * 0.25F);
        float f3 = -(1.0F - f) * 90.0F - 90.0F;
        guiGraphics.pose().mulPose(Axis.YP.rotationDegrees(f3));
        guiGraphics.pose().mulPose(Axis.XP.rotationDegrees(180.0F));
        float f4 = Mth.clamp(Mth.frac(f1 + 0.25F) * 1.6F - 0.3F, 0.0F, 1.0F);
        float f5 = Mth.clamp(Mth.frac(f1 + 0.75F) * 1.6F - 0.3F, 0.0F, 1.0F);
        this.bookModel.setupAnim(0.0F, f4, f5, f);
        VertexConsumer vertexConsumer = guiGraphics.bufferSource().getBuffer(this.bookModel.renderType(ENCHANTING_BOOK_LOCATION));
        this.bookModel.renderToBuffer(guiGraphics.pose(), vertexConsumer, 15728880, OverlayTexture.NO_OVERLAY);
        guiGraphics.flush();
        guiGraphics.pose().popPose();
        Lighting.setupFor3DItems();
    }

    private void tickBook() {
        ItemStack itemStack = this.menu.getSlot(0).getItem();
        if (!ItemStack.matches(itemStack, this.last)) {
            this.last = itemStack;
            do {
                this.flipT = this.flipT + (float) (this.random.nextInt(4) - this.random.nextInt(4));
            } while (this.flip <= this.flipT + 1.0F && this.flip >= this.flipT - 1.0F);
        }

        this.time++;
        this.oFlip = this.flip;
        this.oOpen = this.open;
        boolean flag = false;

        for (int i = 0; i < 3; i++) {
            if (this.menu.costs[i] != 0) {
                flag = true;
                break;
            }
        }

        if (flag) {
            this.open += 0.2F;
        } else {
            this.open -= 0.2F;
        }

        this.open = Mth.clamp(this.open, 0.0F, 1.0F);
        float f1 = (this.flipT - this.flip) * 0.4F;
        float f = 0.2F;
        f1 = Mth.clamp(f1, -0.2F, 0.2F);
        this.flipA = this.flipA + (f1 - this.flipA) * 0.9F;
        this.flip = this.flip + this.flipA;
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        int inventoryTitleX = 5 + (44 - 5 - this.font.width(this.playerInventoryTitle)) / 2;
        int inventoryTitleY = (71 + 84 - this.font.lineHeight) / 2;
        guiGraphics.drawString(this.font, this.playerInventoryTitle, inventoryTitleX, inventoryTitleY, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        for (int slot = 0; slot < 3; slot++) {
            double dx = mouseX - (left + 60);
            double dy = mouseY - (top + 14 + 19 * slot);
            if (this.minecraft != null && this.minecraft.player != null
                    && dx >= 0.0 && dy >= 0.0 && dx < 110.0 && dy < 19.0
                    && this.menu.clickMenuButton(this.minecraft.player, slot)) {
                if (this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, slot);
                }
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        boolean creative = false;
        if (this.minecraft != null) {
            if (this.minecraft.player != null) {
                creative = this.minecraft.player.getAbilities().instabuild;
            }
        }
        int lapis = this.menu.getGoldCount();
        int costMultiplier = this.menu.getCostMultiplier();

        for (int slot = 0; slot < 3; slot++) {
            int cost = this.menu.costs[slot];
            Optional<Holder.Reference<Enchantment>> optional = null;
            if (this.minecraft.level != null) {
                optional = this.minecraft.level
                        .registryAccess()
                        .registryOrThrow(Registries.ENCHANTMENT)
                        .getHolder(this.menu.enchantClue[slot]);
            }
            int level = this.menu.levelClue[slot];
            int actualCost = (slot + 1) * costMultiplier;

            if (this.isHovering(59, 14 + 19 * slot, 110, 17, mouseX, mouseY) && cost > 0 && this.menu.enchantClue[slot] != -1) {
                List<Component> tooltip = Lists.newArrayList();
                tooltip.add(Component.translatable("container.enchant.clue", optional.isEmpty() ? "" : Enchantment.getFullname(optional.get(), level)).withStyle(ChatFormatting.WHITE));
                if (optional.isPresent() && BEEnchantmentDescriptions.isEnabled()) {
                    Component desc = BEEnchantmentDescriptions.description(optional.get());
                    if (desc != null) {
                        tooltip.add(desc);
                    }
                }
                if (!creative) {
                    tooltip.add(CommonComponents.EMPTY);
                    if (this.minecraft.player.experienceLevel < cost) {
                        tooltip.add(Component.translatable("container.enchant.level.requirement", cost).withStyle(ChatFormatting.RED));
                    } else {
                        MutableComponent lapisText = actualCost == 1
                                ? Component.translatable("container.enchant.lapis.one")
                                : Component.translatable("container.enchant.lapis.many", actualCost);
                        tooltip.add(lapisText.withStyle(lapis >= actualCost ? ChatFormatting.GRAY : ChatFormatting.RED));
                        MutableComponent levelText = actualCost == 1
                                ? Component.translatable("container.enchant.level.one")
                                : Component.translatable("container.enchant.level.many", actualCost);
                        tooltip.add(levelText.withStyle(this.minecraft.player.experienceLevel >= actualCost
                                ? ChatFormatting.GRAY : ChatFormatting.RED));
                    }
                }
                guiGraphics.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
                break;
            }
        }
    }
}
