package com.chinaex123.block_enchantment.event;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.network.BENetwork;
import com.chinaex123.block_enchantment.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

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
        restoreRetainedContents(level, event.getPos(), stack);
    }

    private static void restoreRetainedContents(ServerLevel level, BlockPos pos, ItemStack stack) {
        CompoundTag contents = BERetentionUtil.read(stack);
        if (contents == null) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof Container container) {
            BERetentionUtil.restore(container, contents, level.registryAccess());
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
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        Player player = event.getPlayer();
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (!player.isCreative()
                && data.hasEnchantment(level, pos, BEEnchantments.INDESTRUCTIBLE)) {
            event.setCanceled(true);
            return;
        }
        BlockEnchantmentData.Entry entry = data.get(level, pos);
        if (entry != null) {
            if (!event.isCanceled()) {
                BECurseUtil.onBlockBroken(level, pos, player, event.getState().getBlock(), entry.enchantments());
            }
            int thornsLevel = BEEnchantmentHelper.level(entry.enchantments(), Enchantments.THORNS);
            if (thornsLevel > 0) {
                BEBlockEffectUtil.hurtWithThorns(level, player, thornsLevel);
            }
            if (player.isCreative()) {
                int fireAspectLevel = BEEnchantmentHelper.level(entry.enchantments(), Enchantments.FIRE_ASPECT);
                if (fireAspectLevel > 0) {
                    BEBlockEffectUtil.igniteAround(level, pos, fireAspectLevel);
                }
            } else if (BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.RETENTION)
                    && level.getBlockState(pos).canHarvestBlock(level, pos, player)) {
                BERetentionUtil.arm(level, pos);
            }
        }
        if (player.isCreative()) {
            data.remove(level, pos);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockEnchantmentData.Entry entry = BlockEnchantmentData.get(level).get(level, pos);
        if (entry == null) {
            return;
        }
        int thornsLevel = BEEnchantmentHelper.level(entry.enchantments(), Enchantments.THORNS);
        if (thornsLevel > 0) {
            BEBlockEffectUtil.hurtWithThorns(level, player, thornsLevel);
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
        CompoundTag retained = BERetentionUtil.takePending(level, pos);
        int fireAspectLevel = BEEnchantmentHelper.level(entry.enchantments(), Enchantments.FIRE_ASPECT);
        if (fireAspectLevel > 0) {
            BEBlockEffectUtil.igniteAround(level, pos, fireAspectLevel);
        }
        ItemStack tool = event.getTool();
        boolean preserve = BEEnchantmentHelper.has(entry.enchantments(), Enchantments.SILK_TOUCH)
                || (!tool.isEmpty() && BEEnchantmentHelper.has(tool, Enchantments.SILK_TOUCH));
        if (preserve) {
            ItemStack dropped = new ItemStack(state.getBlock());
            if (!dropped.isEmpty()) {
                BEEnchantmentUtil.applyEnchantments(dropped, entry.enchantments());
                if (retained != null) {
                    BERetentionUtil.attach(dropped, retained);
                }
                List<ItemEntity> drops = event.getDrops();
                drops.clear();
                drops.add(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, dropped));
                event.setDroppedExperience(0);
            }
        } else if (retained != null) {
            for (ItemEntity drop : event.getDrops()) {
                ItemStack stack = drop.getItem();
                if (stack.getItem() == state.getBlock().asItem()) {
                    ItemStack updated = stack.copy();
                    BERetentionUtil.attach(updated, retained);
                    drop.setItem(updated);
                    break;
                }
            }
        }
        data.remove(level, pos);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated() || event.isCanceled()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState original = event.getState();
        BlockState target = event.getFinalState();
        if (target == null || target.getBlock() == original.getBlock()) {
            target = original.getBlock().getToolModifiedState(
                    original, event.getContext(), event.getItemAbility(), true);
        }
        if (target == null || target.getBlock() == original.getBlock()) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        BlockEnchantmentData.Entry entry = data.peek(event.getPos());
        if (entry == null || entry.block() != original.getBlock()) {
            return;
        }
        BlockEnchantmentData.queueTransfer(level, event.getPos(), target.getBlock(), entry.enchantments());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BEMagnetUtil.tick(level);
            BERetentionUtil.prune(level);
            BlockEnchantmentData.prunePendingTransfers(level);
            BESolarChargeUtil.tick(level);
            BESymbiosisUtil.tick(level);
            BECurseUtil.tick(level);
        }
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
            if (level.getBlockState(pos).getBlock() instanceof TntBlock) {
                continue;
            }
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
