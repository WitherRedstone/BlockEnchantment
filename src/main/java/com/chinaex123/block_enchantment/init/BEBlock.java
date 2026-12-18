package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.block.BlockEnchantingTableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BEBlock {
    DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BlockEnchantment.MODID);

    DeferredBlock<BlockEnchantingTableBlock> BLOCK_ENCHANTING_TABLE = BLOCKS.registerBlock("block_enchanting_table",
            BlockEnchantingTableBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE));

    static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
