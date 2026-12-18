package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BEItem {
    DeferredRegister.Items ITEMS = DeferredRegister.createItems(BlockEnchantment.MODID);

    /** 方块附魔台 */
    DeferredItem<BlockItem> BLOCK_ENCHANTING_TABLE = ITEMS.registerItem("block_enchanting_table",
            properties -> new BlockItem(BEBlock.BLOCK_ENCHANTING_TABLE.get(), properties), new Item.Properties());

    static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
