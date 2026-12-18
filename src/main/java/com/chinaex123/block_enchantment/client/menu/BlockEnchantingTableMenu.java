package com.chinaex123.block_enchantment.client.menu;

import com.chinaex123.block_enchantment.enchantment.BEEnchantmentHelper;
import com.chinaex123.block_enchantment.init.BEBlock;
import com.chinaex123.block_enchantment.init.BEEnchantments;
import com.chinaex123.block_enchantment.init.BEMenuTypes;
import com.chinaex123.block_enchantment.util.BEEnchantmentTableUtil;
import com.mojang.datafixers.util.Pair;
import net.minecraft.Util;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.EnchantingTableBlock;

import java.util.List;

public class BlockEnchantingTableMenu extends AbstractContainerMenu {
    private static final ResourceLocation EMPTY_SLOT_LAPIS_LAZULI = ResourceLocation.withDefaultNamespace("item/empty_slot_lapis_lazuli");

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
                return BEEnchantmentTableUtil.isUnenchantedBlock(stack);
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
            if (BEEnchantmentTableUtil.isUnenchantedBlock(stack)) {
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
                        this.costs[slot] = BEEnchantmentTableUtil.getEnchantmentCost(this.random, slot, (int) bookshelfPower);
                        this.enchantClue[slot] = -1;
                        this.levelClue[slot] = -1;
                        if (this.costs[slot] < slot + 1) {
                            this.costs[slot] = 0;
                        }
                    }

                    for (int slot = 0; slot < 3; slot++) {
                        if (this.costs[slot] > 0) {
                            List<EnchantmentInstance> list = BEEnchantmentTableUtil.getEnchantmentList(
                                    this.random, this.enchantmentSeed.get(), level.registryAccess(), slot, this.costs[slot]);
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
                    || !BEEnchantmentTableUtil.isUnenchantedBlock(itemstack)
                    || (player.experienceLevel < totalCost || player.experienceLevel < this.costs[id]) && !player.getAbilities().instabuild) {
                return false;
            }

            this.access.execute((level, pos) -> {
                List<EnchantmentInstance> list = BEEnchantmentTableUtil.getEnchantmentList(
                        this.random, this.enchantmentSeed.get(), level.registryAccess(), id, this.costs[id]);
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
}
