package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public interface BEItemTags {

    /** 可被本模组附魔作用的方块物品。 */
    TagKey<Item> ENCHANTABLE_BLOCKS = modTag("enchantable_blocks");

    private static TagKey<Item> modTag(String name) {
        return TagKey.create(Registries.ITEM, BlockEnchantment.id(name));
    }
}
