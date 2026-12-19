package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.client.gui.BlockEnchantingTableRenderer;
import com.chinaex123.block_enchantment.client.gui.BlockEnchantingTableScreen;
import com.chinaex123.block_enchantment.init.BEBlockEntity;
import com.chinaex123.block_enchantment.init.BEMenuTypes;
import com.chinaex123.block_enchantment.network.BEEffectClientCache;
import com.chinaex123.block_enchantment.network.BEGlowClientCache;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = BlockEnchantment.MODID, value = Dist.CLIENT)
public final class BEClientEvents {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(BEMenuTypes.BLOCK_ENCHANTING_TABLE.get(), BlockEnchantingTableScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BEBlockEntity.BLOCK_ENCHANTING_TABLE.get(), BlockEnchantingTableRenderer::new);
    }

    @SubscribeEvent
    public static void renderBlockGlow(RenderLevelStageEvent event) {
        BEBlockGlowRenderer.render(event);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        BEPhaseState.tick();
        BEPhantomState.tick();
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        BEEnchantmentDescriptions.addToTooltip(event.getToolTip(), event.getItemStack());
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BEGlowClientCache.clear();
        BEEffectClientCache.clear();
        BEPhaseState.clear();
        BEPhantomState.clear();
    }
}
