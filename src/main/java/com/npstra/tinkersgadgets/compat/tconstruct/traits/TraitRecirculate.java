package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitRecirculate extends AbstractTrait implements IHeatRayTrait {

    public static final float REFUND_RATIO = 0.5F;
    public static final String ID = "recirculate_heatraygun";

    public TraitRecirculate() {
        super(ID, TextFormatting.BLUE);
    }

    @Override
    public float getMissedShotFuelRefundRatio(ItemStack stack) {
        return REFUND_RATIO;
    }
}
