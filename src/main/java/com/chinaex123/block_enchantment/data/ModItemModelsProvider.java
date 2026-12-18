package com.chinaex123.block_enchantment.data;

import com.chinaex123.block_enchantment.BlockEnchantment;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelsProvider extends ItemModelProvider {
    public ModItemModelsProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, BlockEnchantment.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        this.withExistingParent("block_enchanting_table", BlockEnchantment.id("block/block_enchanting_table"));
    }
}
