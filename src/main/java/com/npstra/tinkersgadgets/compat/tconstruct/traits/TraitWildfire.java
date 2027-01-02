package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitWildfire extends AbstractTrait implements IHeatRayTrait {

    public static final int LEAP_COUNT = 2;
    public static final double LEAP_RANGE = 6.0D;
    public static final float LEAP_DAMAGE_FIRST = 0.5F;
    public static final float LEAP_DAMAGE_SECOND = 0.25F;

    public static final String ID = "wildfire_heatraygun";

    public TraitWildfire() {
        super(ID, TextFormatting.RED);
    }

    @Override
    public int getRayLeapCount(ItemStack stack) {
        return LEAP_COUNT;
    }

    public static float getLeapDamageFactor(int leapIndex) {
        return leapIndex <= 0 ? LEAP_DAMAGE_FIRST : LEAP_DAMAGE_SECOND;
    }
}
