package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitWildfire extends AbstractTrait implements IHeatRayTrait {

    public static final int LEAP_COUNT = 1;
    public static final double LEAP_RANGE = 6.0D;
    public static final float LEAP_DAMAGE = 0.5f;

    public static final String ID = "wildfire_heatraygun";

    public TraitWildfire() {
        super(ID, TextFormatting.RED);
    }

    @Override
    public int getRayLeapCount(ItemStack stack) {
        return LEAP_COUNT;
    }
}
