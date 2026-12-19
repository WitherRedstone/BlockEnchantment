package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public interface BEEnchantmentTags {

    /** 可以在方块附魔台附魔的附魔。 */
    TagKey<Enchantment> BLOCK_ENCHANTABLE = modTag("block_enchantable");

    /** 宝藏附魔，默认不在附魔台出现。 */
    TagKey<Enchantment> TREASURE = modTag("treasure");

    /** 本模组的诅咒附魔。 */
    TagKey<Enchantment> CURSE = modTag("curse");

    private static TagKey<Enchantment> modTag(String name) {
        return TagKey.create(Registries.ENCHANTMENT, BlockEnchantment.id(name));
    }
}
