package com.chinaex123.block_enchantment.mixin;

import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin {

    @Unique
    private static final String BE$TRIPLE_BLAST_TAG = "BETripleBlast";
    @Unique
    private static final float BE$TRIPLE_BLAST_MULTIPLIER = 3.0F;

    @ModifyConstant(method = "explode", constant = @Constant(floatValue = 4.0F))
    private float BE$tripleBlastRadius(float original) {
        PrimedTnt self = (PrimedTnt) (Object) this;
        if (self.getPersistentData().getBoolean(BE$TRIPLE_BLAST_TAG)) {
            return original * BE$TRIPLE_BLAST_MULTIPLIER;
        }
        return original;
    }
}
