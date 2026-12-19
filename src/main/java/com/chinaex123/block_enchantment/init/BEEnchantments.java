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
    /** 三倍爆破：附魔 TNT 的爆炸半径变为三倍。 */
    ResourceKey<Enchantment> TRIPLE_BLAST = key("triple_blast");
    /** 存料：附魔方块使用的资源有概率不被消耗。 */
    ResourceKey<Enchantment> CONSERVATION = key("conservation");
    /** 日充：附魔方块可利用太阳能充能或运转。 */
    ResourceKey<Enchantment> SOLAR_CHARGE = key("solar_charge");
    /** 共生：在附魔方块上种植作物时，不定时推进一次生长进程。 */
    ResourceKey<Enchantment> SYMBIOSIS = key("symbiosis");
    /** 自明：附魔方块会发出最高等级的光。 */
    ResourceKey<Enchantment> SELFLIGHT = key("selflight");
    /** 自输出：附魔方块产物自动弹出到相邻容器。 */
    ResourceKey<Enchantment> AUTO_EJECT = key("auto_eject");
    /** 节能：附魔方块消耗的燃料或 FE 降低。 */
    ResourceKey<Enchantment> FRUGAL = key("frugal");
    /** 昼行：附魔方块在白天运转加速，夜晚效果减弱。 */
    ResourceKey<Enchantment> DAYSTRIDE = key("daystride");
    /** 吸附：附魔方块容器吸引附近的掉落物进入自身。 */
    ResourceKey<Enchantment> MAGNET = key("magnet");
    /** 分拣：附魔方块容器只接收与左上角第一格相同类型的物品。 */
    ResourceKey<Enchantment> SORTER = key("sorter");
    /** 锁存：附魔方块容器被破坏时内部物品保存在掉落物中。 */
    ResourceKey<Enchantment> RETENTION = key("retention");
    /** 增产：附魔方块产出时有概率额外产出。 */
    ResourceKey<Enchantment> BOUNTY = key("bounty");

    // ==================== 宝藏 ====================
    /** 不毁：附魔方块完全无法被破坏。 */
    ResourceKey<Enchantment> INDESTRUCTIBLE = key("indestructible");
    /** 消光：移除附魔方块的光效。 */
    ResourceKey<Enchantment> GLOWLESS = key("glowless");
    /** 穿行：只有玩家可以穿过附魔方块。 */
    ResourceKey<Enchantment> PHASE = key("phase");
    /** 富熔炼：附魔方块产出时有概率三倍产出。 */
    ResourceKey<Enchantment> RICH_SMELTING = key("rich_smelting");
    /** 幻影：附魔方块对不持有当前方块的玩家不可见。 */
    ResourceKey<Enchantment> PHANTOM = key("phantom");

    // ==================== 诅咒 ====================
    /** 诡雷：靠近附魔方块后，触发 TNT 爆炸。 */
    ResourceKey<Enchantment> BOOBY_TRAP = key("booby_trap");
    /** 爆裂：破坏附魔方块后，触发 TNT 爆炸。 */
    ResourceKey<Enchantment> BLASTING = key("blasting");
    /** 崩解：破坏附魔方块后，对周围生物施加随机负面效果。 */
    ResourceKey<Enchantment> COLLAPSE = key("collapse");
    /** 乱序：破坏附魔方块后，使挖掘者随机传送。 */
    ResourceKey<Enchantment> SCRAMBLE = key("scramble");
    /** 饥饿：附魔方块会缓慢消耗附近玩家的饱食度。 */
    ResourceKey<Enchantment> HUNGER = key("hunger");
    /** 征税：玩家经过附魔方块时扣除少量经验值。 */
    ResourceKey<Enchantment> TOLL = key("toll");

    static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, BlockEnchantment.id(name));
    }
}
