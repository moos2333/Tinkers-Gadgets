package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitAfterburn extends AbstractTrait implements IHeatRayTrait {

    private static final int AFTERBURN_SECONDS = 3;

    public static final String ID = "afterburn_heatraygun";

    public TraitAfterburn() {
        super(ID, TextFormatting.RED);
    }

    @Override
    public int getAfterburnSeconds(ItemStack stack) {
        return AFTERBURN_SECONDS;
    }
}
