package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitRefraction extends AbstractTrait implements IHeatRayTrait {

    private static final int RAY_BOUNCES = 1;

    public static final String ID = "refraction_heatraygun";

    public TraitRefraction() {
        super(ID, TextFormatting.BLUE);
    }

    @Override
    public int getRayBounceCount(ItemStack stack) {
        return RAY_BOUNCES;
    }
}
