package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public interface BEEnchantmentTags {

    /** 可以在方块附魔台附魔的附魔。 */
    TagKey<Enchantment> BLOCK_ENCHANTABLE = modTag("block_enchantable");

    private static TagKey<Enchantment> modTag(String name) {
        return TagKey.create(Registries.ENCHANTMENT, BlockEnchantment.id(name));
    }
}
