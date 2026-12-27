package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitScatter extends AbstractTrait implements IHeatRayTrait {

    private static final int SCATTER_RAY_COUNT = 2;
    public static final double SCATTER_RAY_ANGLE = Math.toRadians(10.0D);
    public static final float SCATTER_RAY_DAMAGE = 0.4f;

    public static final String ID = "scatter_heatraygun";

    public TraitScatter() {
        super(ID, TextFormatting.GREEN);
    }

    @Override
    public int getScatterRayCount(ItemStack stack) {
        return SCATTER_RAY_COUNT;
    }
}
