package com.chinaex123.block_enchantment.init;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

public interface BEEnchantments {

    // ==================== 常见 ====================
    /** 防火：附魔方块不会被火焰烧毁。 */
    ResourceKey<Enchantment> FIREPROOF = key("fireproof");
    /** 抗爆：附魔方块不会被爆炸破坏。 */
    ResourceKey<Enchantment> BLAST_WARD = key("blast_ward");
    /** 自明：附魔方块会发出最高等级的光。 */
    ResourceKey<Enchantment> SELFLIGHT = key("selflight");

    // ==================== 宝藏 ====================
    /** 不毁：附魔方块完全无法被破坏。 */
    ResourceKey<Enchantment> INDESTRUCTIBLE = key("indestructible");
    /** 消光：移除附魔方块的光效。 */
    ResourceKey<Enchantment> GLOWLESS = key("glowless");
    /** 穿行：只有玩家可以穿过附魔方块。 */
    ResourceKey<Enchantment> PHASE = key("phase");
    /** 增产：附魔方块产出时有概率额外产出。 */
    ResourceKey<Enchantment> BOUNTY = key("bounty");
    /** 富熔炼：附魔方块产出时有概率三倍产出。 */
    ResourceKey<Enchantment> RICH_SMELTING = key("rich_smelting");

    static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, BlockEnchantment.id(name));
    }
}
