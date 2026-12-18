package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

public interface BEEnchantments {

    /** 防火：附魔方块不会被火焰烧毁。 */
    ResourceKey<Enchantment> FIREPROOF = key("fireproof");

    // ==================== 宝藏 ====================
    /** 不毁：附魔方块完全无法被破坏。 */
    ResourceKey<Enchantment> INDESTRUCTIBLE = key("indestructible");
    /** 消光：移除附魔方块的光效。 */
    ResourceKey<Enchantment> GLOWLESS = key("glowless");

    static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, BlockEnchantment.id(name));
    }
}
