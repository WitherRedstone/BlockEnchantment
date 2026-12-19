package com.chinaex123.block_enchantment.util;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.enchantment.BlockEnchantmentData;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class BECurseUtil {

    public static final int BOOBY_TRAP_INTERVAL_TICKS = 5;
    public static final double BOOBY_TRAP_RADIUS = 3.0D;
    public static final int BOOBY_TRAP_FUSE_TICKS = 10;

    public static final float BLASTING_POWER = 4.0F;

    public static final double COLLAPSE_RADIUS = 5.0D;
    public static final int COLLAPSE_DURATION_TICKS = 200;

    public static final double SCRAMBLE_RADIUS = 8.0D;

    public static final int HUNGER_INTERVAL_TICKS = 40;
    public static final double HUNGER_RADIUS = 5.0D;

    public static final int TOLL_INTERVAL_TICKS = 10;
    public static final int TOLL_COOLDOWN_TICKS = 60;
    public static final double TOLL_RADIUS = 3.0D;
    public static final int TOLL_XP_POINTS = 5;

    private static final Map<Registry<MobEffect>, List<Holder<MobEffect>>> HARMFUL_EFFECT_CACHE = new WeakHashMap<>();
    private static final Map<ServerLevel, List<PendingBreak>> PENDING_BREAKS = new WeakHashMap<>();
    private static final Map<Player, Long> TOLL_COOLDOWN = new WeakHashMap<>();

    private record PendingBreak(BlockPos pos, Block originalBlock, UUID playerId,
                                boolean blasting, boolean collapse, boolean scramble) {
    }

    public static void onBlockBroken(ServerLevel level, BlockPos pos, Player player,
                                     Block originalBlock, ItemEnchantments enchantments) {
        boolean blasting = BEEnchantmentHelper.has(enchantments, BEEnchantments.BLASTING);
        boolean collapse = BEEnchantmentHelper.has(enchantments, BEEnchantments.COLLAPSE);
        boolean scramble = BEEnchantmentHelper.has(enchantments, BEEnchantments.SCRAMBLE);
        if (!blasting && !collapse && !scramble) {
            return;
        }
        PENDING_BREAKS.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new PendingBreak(pos.immutable(), originalBlock, player.getUUID(),
                        blasting, collapse, scramble));
    }

    public static void tick(ServerLevel level) {
        processPendingBreaks(level);
        scanBoobyTraps(level);
        scanHunger(level);
        scanToll(level);
    }

    private static void processPendingBreaks(ServerLevel level) {
        List<PendingBreak> pending = PENDING_BREAKS.remove(level);
        if (pending == null) {
            return;
        }
        for (PendingBreak action : pending) {
            if (level.getBlockState(action.pos()).getBlock() == action.originalBlock()) {
                continue;
            }
            if (action.collapse()) {
                applyCollapse(level, action.pos());
            }
            if (action.scramble()) {
                scramblePlayer(level, action.playerId());
            }
            if (action.blasting()) {
                level.explode(null,
                        action.pos().getX() + 0.5D, action.pos().getY() + 0.5D, action.pos().getZ() + 0.5D,
                        BLASTING_POWER, Level.ExplosionInteraction.TNT);
            }
        }
    }

    private static void scanBoobyTraps(ServerLevel level) {
        if (level.getGameTime() % BOOBY_TRAP_INTERVAL_TICKS != 0L) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.BOOBY_TRAP);
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null || !BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.BOOBY_TRAP)) {
                continue;
            }
            List<LivingEntity> entities = level.getEntitiesOfClass(
                    LivingEntity.class, around(pos, BOOBY_TRAP_RADIUS),
                    entity -> entity.isAlive() && !entity.isSpectator());
            if (entities.isEmpty()) {
                continue;
            }
            triggerBoobyTrap(level, data, pos);
        }
    }

    private static void triggerBoobyTrap(ServerLevel level, BlockEnchantmentData data, BlockPos pos) {
        data.remove(level, pos);
        level.removeBlock(pos, false);
        PrimedTnt tnt = new PrimedTnt(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, null);
        tnt.setFuse(BOOBY_TRAP_FUSE_TICKS);
        level.addFreshEntity(tnt);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private static void applyCollapse(ServerLevel level, BlockPos pos) {
        List<Holder<MobEffect>> effects = harmfulEffects(level);
        if (effects.isEmpty()) {
            return;
        }
        List<LivingEntity> entities = level.getEntitiesOfClass(
                LivingEntity.class, around(pos, COLLAPSE_RADIUS),
                entity -> entity.isAlive() && !entity.isSpectator());
        for (LivingEntity entity : entities) {
            Holder<MobEffect> effect = effects.get(level.random.nextInt(effects.size()));
            MobEffect mobEffect = effect.value();
            if (mobEffect.isInstantenous()) {
                // 即时类效果（如瞬间伤害）只结算一次，避免按持续时间逐刻触发
                mobEffect.applyInstantenousEffect(null, null, entity, 0, 1.0D);
            } else {
                entity.addEffect(new MobEffectInstance(effect, COLLAPSE_DURATION_TICKS, 0), null);
            }
        }
    }

    private static List<Holder<MobEffect>> harmfulEffects(ServerLevel level) {
        Registry<MobEffect> registry = level.registryAccess().registryOrThrow(Registries.MOB_EFFECT);
        return HARMFUL_EFFECT_CACHE.computeIfAbsent(registry, reg -> reg.holders()
                .filter(holder -> holder.value().getCategory() == MobEffectCategory.HARMFUL)
                .map(holder -> (Holder<MobEffect>) holder)
                .toList());
    }

    private static void scramblePlayer(ServerLevel level, UUID playerId) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
        if (player == null || player.level() != level || !player.isAlive() || player.isSpectator()) {
            return;
        }
        int maxY = level.getMinBuildHeight() + level.getLogicalHeight() - 1;
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = player.getX() + (level.random.nextDouble() - 0.5D) * 2.0D * SCRAMBLE_RADIUS;
            double z = player.getZ() + (level.random.nextDouble() - 0.5D) * 2.0D * SCRAMBLE_RADIUS;
            double y = Mth.clamp(player.getY() + (double) (level.random.nextInt(17) - 8),
                    level.getMinBuildHeight(), maxY);
            Vec3 oldPos = player.position();
            if (player.randomTeleport(x, y, z, true)) {
                level.gameEvent(GameEvent.TELEPORT, oldPos, GameEvent.Context.of(player));
                player.resetFallDistance();
                break;
            }
        }
    }

    private static void scanHunger(ServerLevel level) {
        if (level.getGameTime() % HUNGER_INTERVAL_TICKS != 0L) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.HUNGER);
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null || !BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.HUNGER)) {
                continue;
            }
            List<Player> players = level.getEntitiesOfClass(
                    Player.class, around(pos, HUNGER_RADIUS),
                    player -> !player.isSpectator());
            for (Player player : players) {
                FoodData food = player.getFoodData();
                if (food.getFoodLevel() <= 0) {
                    continue;
                }
                int nextFood = food.getFoodLevel() - 1;
                food.setFoodLevel(nextFood);
                if (food.getSaturationLevel() > (float) nextFood) {
                    food.setSaturation((float) nextFood);
                }
            }
        }
    }

    private static void scanToll(ServerLevel level) {
        if (level.getGameTime() % TOLL_INTERVAL_TICKS != 0L) {
            return;
        }
        BlockEnchantmentData data = BlockEnchantmentData.get(level);
        if (data.isEmpty()) {
            return;
        }
        Set<BlockPos> positions = data.positionsWith(BEEnchantments.TOLL);
        if (positions.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEnchantmentData.Entry entry = data.get(level, pos);
            if (entry == null || !BEEnchantmentHelper.has(entry.enchantments(), BEEnchantments.TOLL)) {
                continue;
            }
            List<Player> players = level.getEntitiesOfClass(
                    Player.class, around(pos, TOLL_RADIUS),
                    player -> !player.isSpectator());
            for (Player player : players) {
                Long last = TOLL_COOLDOWN.get(player);
                if (last != null && now - last < TOLL_COOLDOWN_TICKS) {
                    continue;
                }
                if (player.experienceLevel <= 0 && player.experienceProgress <= 0.0F && player.totalExperience <= 0) {
                    continue;
                }
                player.giveExperiencePoints(-TOLL_XP_POINTS);
                TOLL_COOLDOWN.put(player, now);
            }
        }
    }

    private static AABB around(BlockPos pos, double radius) {
        return new AABB(pos).inflate(radius);
    }
}
