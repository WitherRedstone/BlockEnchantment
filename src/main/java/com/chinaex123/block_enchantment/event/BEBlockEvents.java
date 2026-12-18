package com.chinaex123.block_enchantment.event;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BENetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

import java.util.List;

@EventBusSubscriber(modid = BlockEnchantment.MODID)
public final class BEBlockEvents {

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) {
            return;
        }
        BlockState placed = event.getPlacedBlock();
        ItemStack stack = findPlacedStack(player, placed);
        if (stack.isEmpty()) {
            return;
        }
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (enchantments.isEmpty()) {
            data.remove(level, event.getPos());
        } else {
            data.put(level, event.getPos(), placed.getBlock(), enchantments);
        }
    }

    private static ItemStack findPlacedStack(Player player, BlockState placed) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == placed.getBlock()) {
            return mainHand;
        }
        ItemStack offHand = player.getOffhandItem();
        if (offHand.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == placed.getBlock()) {
            return offHand;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BlockEnchantmentData data = BlockEnchantmentData.get(level);
            if (!event.getPlayer().isCreative()
                    && data.hasEnchantment(level, event.getPos(), BEEnchantments.INDESTRUCTIBLE)) {
                event.setCanceled(true);
            } else if (event.getPlayer().isCreative()) {
                data.remove(level, event.getPos());
            }
        }
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        BlockEnchantmentData.Entry entry = data.peek(pos);
        if (entry == null) {
            return;
        }
        BlockState state = event.getState();
        if (entry.block() != state.getBlock()) {
            data.remove(level, pos);
            return;
        }
        ItemStack tool = event.getTool();
        boolean preserve = BEEnchantmentHelper.has(entry.enchantments(), Enchantments.SILK_TOUCH)
                || (!tool.isEmpty() && BEEnchantmentHelper.has(tool, Enchantments.SILK_TOUCH));
        if (preserve) {
            ItemStack dropped = new ItemStack(state.getBlock());
            if (!dropped.isEmpty()) {
                ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                        dropped.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                for (var holder : entry.enchantments().keySet()) {
                    enchantments.set(holder, entry.enchantments().getLevel(holder));
                }
                dropped.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
                if (BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.GLOWLESS)) {
                    dropped.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
                }
                List<ItemEntity> drops = event.getDrops();
                // 精准采集只掉方块本身：清空原版替身掉落（如石头掉圆石）及其他副产物
                drops.clear();
                drops.add(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, dropped));
                event.setDroppedExperience(0);
            }
        }
        data.remove(level, pos);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        event.getAffectedBlocks().removeIf(pos ->
                data.hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)
                        || data.hasEnchantment(level, pos, BEEnchantments.BLAST_WARD));
        for (BlockPos pos : event.getAffectedBlocks()) {
            data.remove(level, pos);
        }
    }

    @SubscribeEvent
    public static void onPistonPre(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        PistonStructureResolver resolver = event.getStructureHelper();
        if (resolver == null || !resolver.resolve()) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        for (BlockPos pos : resolver.getToPush()) {
            if (data.hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
                event.setCanceled(true);
                return;
            }
        }
        for (BlockPos pos : resolver.getToDestroy()) {
            if (data.hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BENetwork.sendFullSync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel level = player.server.getLevel(event.getTo());
            if (level != null) {
                BENetwork.sendFullSync(player, level);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BENetwork.sendFullSync(player);
        }
    }
}
