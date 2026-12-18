package com.chinaex123.block_enchantment.block;

import com.chinaex123.block_enchantment.blockentity.BlockEnchantingTableEntity;
import com.chinaex123.block_enchantment.client.menu.BlockEnchantingTableMenu;
import com.chinaex123.block_enchantment.init.BEBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class BlockEnchantingTableBlock extends EnchantingTableBlock {
    public static final MapCodec<EnchantingTableBlock> CODEC = simpleCodec(BlockEnchantingTableBlock::new);

    public BlockEnchantingTableBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<EnchantingTableBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockEnchantingTableEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return level.isClientSide
                ? createTickerHelper(blockEntityType, BEBlockEntity.BLOCK_ENCHANTING_TABLE.get(), BlockEnchantingTableEntity::bookAnimationTick)
                : null;
    }

    @Nullable
    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BlockEnchantingTableEntity enchantingTable) {
            Component title = enchantingTable.getDisplayName();
            return new SimpleMenuProvider((containerId, inventory, player) ->
                    new BlockEnchantingTableMenu(containerId, inventory, ContainerLevelAccess.create(level, pos)), title
            );
        }
        return null;
    }
}
