package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BECreativeModeTabs {
    DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BlockEnchantment.MODID);

    DeferredHolder<CreativeModeTab, CreativeModeTab> MOB_JAR_TAB =
            CREATIVE_MODE_TABS.register(BlockEnchantment.MODID + "_tab", () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(BEItem.BLOCK_ENCHANTING_TABLE.get()))
                    .title(Component.translatable("itemGroup." + BlockEnchantment.MODID))
                    .displayItems((parameters, output) -> addItems(output))
                    .build());

    private static void addItems(CreativeModeTab.Output output) {
        output.accept(BEItem.BLOCK_ENCHANTING_TABLE.get());
    }

    static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
