package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.client.menu.BlockEnchantingTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BEMenuTypes {
    DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, BlockEnchantment.MODID);

    /** 方块附魔台屏幕 */
    DeferredHolder<MenuType<?>, MenuType<BlockEnchantingTableMenu>> BLOCK_ENCHANTING_TABLE = MENU_TYPES.register("block_enchanting_table",
            () -> new MenuType<>(BlockEnchantingTableMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}
