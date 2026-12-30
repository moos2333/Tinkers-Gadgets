package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitConverge extends AbstractTrait implements IHeatRayTrait {

    public static final int CONVERGE_RAY_COUNT = 2;
    public static final double CONVERGE_DISTANCE = 8.0D;
    public static final double CONVERGE_OFFSET = 0.6D;
    public static final float CONVERGE_DAMAGE = 0.25f;

    public static final String ID = "converge_heatraygun";

    public TraitConverge() {
        super(ID, TextFormatting.AQUA);
    }

    @Override
    public int getConvergeRayCount(ItemStack stack) {
        return CONVERGE_RAY_COUNT;
    }
}
