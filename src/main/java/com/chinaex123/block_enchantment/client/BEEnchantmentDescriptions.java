package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.BlockEnchantment;
import com.chinaex123.block_enchantment.config.BECommonConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class BEEnchantmentDescriptions {

    public static boolean isEnabled() {
        return BECommonConfig.SHOW_ENCHANTMENT_DESCRIPTIONS.get();
    }

    @Nullable
    public static Component description(Holder<Enchantment> holder) {
        Optional<ResourceKey<Enchantment>> key = holder.unwrapKey();
        if (key.isEmpty() || !BlockEnchantment.MODID.equals(key.get().location().getNamespace())) {
            return null;
        }
        String descKey = key.get().location().toLanguageKey("enchantment") + ".desc";
        if (!I18n.exists(descKey)) {
            return null;
        }
        return Component.translatable(descKey).withStyle(ChatFormatting.DARK_GRAY);
    }

    public static void addToTooltip(List<Component> tooltip, ItemStack stack) {
        if (!isEnabled()) {
            return;
        }
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments enchanted = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (stored.isEmpty() && enchanted.isEmpty()) {
            return;
        }
        Set<ResourceKey<Enchantment>> seen = new HashSet<>();
        addEnchantments(tooltip, stored, seen);
        addEnchantments(tooltip, enchanted, seen);
    }

    private static void addEnchantments(List<Component> tooltip, ItemEnchantments enchantments,
                                        Set<ResourceKey<Enchantment>> seen) {
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            int level = enchantments.getLevel(holder);
            if (level <= 0) {
                continue;
            }
            Optional<ResourceKey<Enchantment>> key = holder.unwrapKey();
            if (key.isEmpty() || !seen.add(key.get())) {
                continue;
            }
            Component desc = description(holder);
            if (desc == null) {
                continue;
            }
            String name = Enchantment.getFullname(holder, level).getString();
            for (int i = 0; i < tooltip.size(); i++) {
                if (tooltip.get(i).getString().equals(name)) {
                    tooltip.add(i + 1, desc);
                    break;
                }
            }
        }
    }
}
