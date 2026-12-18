package com.chinaex123.block_enchantment;

import com.chinaex123.block_enchantment.init.*;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(BlockEnchantment.MODID)
public class BlockEnchantment {
    public static final String MODID = "block_enchantment";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BlockEnchantment(IEventBus modEventBus, ModContainer modContainer) {
        BEBlock.register(modEventBus);
        BEBlockEntity.register(modEventBus);
        BEItem.register(modEventBus);
        BEMenuTypes.register(modEventBus);
        BECreativeModeTabs.register(modEventBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
