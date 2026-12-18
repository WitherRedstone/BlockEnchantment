package com.chinaex123.block_enchantment.client.menu;

import com.chinaex123.block_enchantment.config.BECommonConfig;
import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEBlock;
import com.chinaex123.block_enchantment.init.BEEnchantmentTags;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.init.BEMenuTypes;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import net.minecraft.Util;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.EnchantingTableBlock;

import java.util.List;
import java.util.Optional;

public class BlockEnchantingTableMenu extends AbstractContainerMenu {
    private static final ResourceLocation EMPTY_SLOT_LAPIS_LAZULI = ResourceLocation.withDefaultNamespace("item/empty_slot_lapis_lazuli");
    public static final int BLOCK_ENCHANTABILITY = 15;
    public static final int MAX_BOOKSHELF_POWER = 15;

    private final Container enchantSlots = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            BlockEnchantingTableMenu.this.slotsChanged(this);
        }
    };
    private final ContainerLevelAccess access;
    private final RandomSource random = RandomSource.create();
    private final DataSlot enchantmentSeed = DataSlot.standalone();
    public final int[] costs = new int[3];
    public final int[] enchantClue = new int[]{-1, -1, -1};
    public final int[] levelClue = new int[]{-1, -1, -1};

    public BlockEnchantingTableMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL);
    }

    public BlockEnchantingTableMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(BEMenuTypes.BLOCK_ENCHANTING_TABLE.get(), containerId);
        this.access = access;

        this.addSlot(new Slot(this.enchantSlots, 0, 15, 47) {
            @Override
            public int getMaxStackSize() {
                return BEEnchantmentHelper.MAX_ENCHANT_STACK;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return isUnenchantedBlock(stack);
            }
        });
        this.addSlot(new Slot(this.enchantSlots, 1, 35, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.LAPIS_LAZULI);
            }

            @Override
            public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_SLOT_LAPIS_LAZULI);
            }
        });

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }

        for (int k = 0; k < 9; k++) {
            this.addSlot(new Slot(playerInventory, k, 8 + k * 18, 142));
        }

        this.addDataSlot(DataSlot.shared(this.costs, 0));
        this.addDataSlot(DataSlot.shared(this.costs, 1));
        this.addDataSlot(DataSlot.shared(this.costs, 2));
        this.addDataSlot(this.enchantmentSeed).set(playerInventory.player.getEnchantmentSeed());
        this.addDataSlot(DataSlot.shared(this.enchantClue, 0));
        this.addDataSlot(DataSlot.shared(this.enchantClue, 1));
        this.addDataSlot(DataSlot.shared(this.enchantClue, 2));
        this.addDataSlot(DataSlot.shared(this.levelClue, 0));
        this.addDataSlot(DataSlot.shared(this.levelClue, 1));
        this.addDataSlot(DataSlot.shared(this.levelClue, 2));
    }

    @Override
    public void slotsChanged(Container inventory) {
        if (inventory == this.enchantSlots) {
            ItemStack stack = inventory.getItem(0);
            if (isUnenchantedBlock(stack)) {
                this.access.execute((level, pos) -> {
                    IdMap<Holder<Enchantment>> idMap = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
                    float bookshelfPower = 0.0F;

                    for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
                        if (EnchantingTableBlock.isValidBookShelf(level, pos, offset)) {
                            bookshelfPower += level.getBlockState(pos.offset(offset)).getEnchantPowerBonus(level, pos.offset(offset));
                        }
                    }

                    this.random.setSeed(this.enchantmentSeed.get());
                    for (int slot = 0; slot < 3; slot++) {
                        this.costs[slot] = this.getEnchantmentCost(this.random, slot, (int) bookshelfPower);
                        this.enchantClue[slot] = -1;
                        this.levelClue[slot] = -1;
                        if (this.costs[slot] < slot + 1) {
                            this.costs[slot] = 0;
                        }
                    }

                    for (int slot = 0; slot < 3; slot++) {
                        if (this.costs[slot] > 0) {
                            List<EnchantmentInstance> list = this.getEnchantmentList(level.registryAccess(), stack, slot, this.costs[slot]);
                            if (!list.isEmpty()) {
                                EnchantmentInstance instance = list.get(this.random.nextInt(list.size()));
                                this.enchantClue[slot] = idMap.getId(instance.enchantment);
                                this.levelClue[slot] = instance.level;
                            }
                        }
                    }

                    this.broadcastChanges();
                });
            } else {
                for (int i = 0; i < 3; i++) {
                    this.costs[i] = 0;
                    this.enchantClue[i] = -1;
                    this.levelClue[i] = -1;
                }
            }
        }
    }

    private int getEnchantmentCost(RandomSource random, int slot, int power) {
        power = Math.min(power, MAX_BOOKSHELF_POWER);
        int j = random.nextInt(8) + 1 + (power >> 1) + random.nextInt(power + 1);
        if (slot == 0) {
            return Math.max(j / 3, 1);
        }
        return slot == 1 ? j * 2 / 3 + 1 : Math.max(j, power * 2);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < this.costs.length) {
            ItemStack itemstack = this.enchantSlots.getItem(0);
            ItemStack lapis = this.enchantSlots.getItem(1);
            int levelCost = id + 1;
            int totalCost = levelCost * this.getCostMultiplier();
            if ((lapis.isEmpty() || lapis.getCount() < totalCost) && !player.hasInfiniteMaterials()) {
                return false;
            }
            if (this.costs[id] <= 0
                    || itemstack.isEmpty()
                    || !isUnenchantedBlock(itemstack)
                    || (player.experienceLevel < totalCost || player.experienceLevel < this.costs[id]) && !player.getAbilities().instabuild) {
                return false;
            }

            this.access.execute((level, pos) -> {
                List<EnchantmentInstance> list = this.getEnchantmentList(level.registryAccess(), itemstack, id, this.costs[id]);
                if (!list.isEmpty()) {
                    player.onEnchantmentPerformed(itemstack, totalCost);
                    ItemStack enchanted = itemstack.copy();
                    for (EnchantmentInstance instance : list) {
                        enchanted.enchant(instance.enchantment, instance.level);
                    }
                    if (list.stream().anyMatch(instance ->
                            instance.enchantment.unwrapKey().filter(BEEnchantments.GLOWLESS::equals).isPresent())) {
                        enchanted.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
                    }
                    this.enchantSlots.setItem(0, enchanted);
                    net.neoforged.neoforge.common.CommonHooks.onPlayerEnchantItem(player, enchanted, list);

                    lapis.consume(totalCost, player);
                    if (lapis.isEmpty()) {
                        this.enchantSlots.setItem(1, ItemStack.EMPTY);
                    }

                    player.awardStat(Stats.ENCHANT_ITEM);
                    if (player instanceof ServerPlayer serverPlayer) {
                        CriteriaTriggers.ENCHANTED_ITEM.trigger(serverPlayer, enchanted, levelCost);
                    }

                    this.enchantSlots.setChanged();
                    this.enchantmentSeed.set(player.getEnchantmentSeed());
                    this.slotsChanged(this.enchantSlots);
                    level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.1F + 0.9F);
                }
            });
            return true;
        }
        Util.logAndPauseIfInIde(player.getName() + " pressed invalid button id: " + id);
        return false;
    }

    private List<EnchantmentInstance> getEnchantmentList(RegistryAccess registryAccess, ItemStack stack, int slot, int cost) {
        this.random.setSeed(this.enchantmentSeed.get() + slot);
        Optional<HolderSet.Named<Enchantment>> optional = registryAccess.registryOrThrow(Registries.ENCHANTMENT)
                .getTag(BEEnchantmentTags.BLOCK_ENCHANTABLE);
        if (optional.isEmpty()) {
            return List.of();
        }

        int enchantability = BLOCK_ENCHANTABILITY;
        int level = cost + 1 + this.random.nextInt(enchantability / 4 + 1) + this.random.nextInt(enchantability / 4 + 1);
        float variance = (this.random.nextFloat() + this.random.nextFloat() - 1.0F) * 0.15F;
        level = Mth.clamp(Math.round(level + level * variance), 1, Integer.MAX_VALUE);

        HolderSet<Enchantment> available = optional.get();
        boolean allowTreasure = BECommonConfig.ALLOW_TREASURE_ENCHANTMENTS.get();
        int minimumCost = Integer.MAX_VALUE;
        for (Holder<Enchantment> holder : available) {
            if (!allowTreasure && holder.is(BEEnchantmentTags.TREASURE)) {
                continue;
            }
            Enchantment enchantment = holder.value();
            minimumCost = Math.min(minimumCost, enchantment.getMinCost(enchantment.getMinLevel()));
        }
        if (minimumCost != Integer.MAX_VALUE) {
            level = Math.max(level, minimumCost);
        }

        List<EnchantmentInstance> candidates = this.getAvailableEnchantmentResults(level, available);
        List<EnchantmentInstance> result = Lists.newArrayList();
        if (candidates.isEmpty()) {
            return result;
        }

        int maxEnchantments = BECommonConfig.MAX_ENCHANTMENTS_PER_OPERATION.get();
        WeightedRandom.getRandomItem(this.random, candidates).ifPresent(result::add);
        while (result.size() < maxEnchantments && this.random.nextInt(50) <= level) {
            if (!result.isEmpty()) {
                EnchantmentHelper.filterCompatibleEnchantments(candidates, Util.lastOf(result));
            }
            if (candidates.isEmpty()) {
                break;
            }
            WeightedRandom.getRandomItem(this.random, candidates).ifPresent(result::add);
            level /= 2;
        }
        return result;
    }

    private List<EnchantmentInstance> getAvailableEnchantmentResults(int level, HolderSet<Enchantment> candidates) {
        List<EnchantmentInstance> result = Lists.newArrayList();
        boolean allowTreasure = BECommonConfig.ALLOW_TREASURE_ENCHANTMENTS.get();
        for (Holder<Enchantment> holder : candidates) {
            if (!allowTreasure && holder.is(BEEnchantmentTags.TREASURE)) {
                continue;
            }
            Enchantment enchantment = holder.value();
            for (int enchantmentLevel = enchantment.getMaxLevel(); enchantmentLevel >= enchantment.getMinLevel(); enchantmentLevel--) {
                if (level >= enchantment.getMinCost(enchantmentLevel) && level <= enchantment.getMaxCost(enchantmentLevel)) {
                    result.add(new EnchantmentInstance(holder, enchantmentLevel));
                    break;
                }
            }
        }
        return result;
    }

    public int getGoldCount() {
        ItemStack stack = this.enchantSlots.getItem(1);
        return stack.isEmpty() ? 0 : stack.getCount();
    }

    public int getCostMultiplier() {
        ItemStack stack = this.enchantSlots.getItem(0);
        return stack.isEmpty() ? 1 : stack.getCount();
    }

    public int getEnchantmentSeed() {
        return this.enchantmentSeed.get();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.enchantSlots));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, BEBlock.BLOCK_ENCHANTING_TABLE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(itemstack1, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index == 1) {
                if (!this.moveItemStackTo(itemstack1, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (itemstack1.is(Items.LAPIS_LAZULI)) {
                if (!this.moveItemStackTo(itemstack1, 1, 2, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.slots.getFirst().mayPlace(itemstack1)) {
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(itemstack1, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
        }
        return itemstack;
    }

    private static boolean isUnenchantedBlock(ItemStack stack) {
        return stack.getItem() instanceof BlockItem
                && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
    }
}
