package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.client.gui.BlockEnchantingTableRenderer;
import com.chinaex123.block_enchantment.client.gui.BlockEnchantingTableScreen;
import com.chinaex123.block_enchantment.init.BEBlockEntity;
import com.chinaex123.block_enchantment.init.BEMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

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
}
