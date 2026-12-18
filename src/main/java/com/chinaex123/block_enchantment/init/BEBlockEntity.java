package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.blockentity.BlockEnchantingTableEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface BEBlockEntity {
    DeferredRegister<BlockEntityType<?>> BLOCKS = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlockEnchantment.MODID);

    /** 方块附魔台 */
    DeferredHolder<BlockEntityType<?>, BlockEntityType<BlockEnchantingTableEntity>> BLOCK_ENCHANTING_TABLE = BLOCKS.register("block_enchanting_table",
            () -> BlockEntityType.Builder.of(BlockEnchantingTableEntity::new, BEBlock.BLOCK_ENCHANTING_TABLE.get()).build(null));

    static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
