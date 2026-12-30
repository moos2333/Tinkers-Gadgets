package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitSteady extends AbstractTrait implements IHeatRayTrait {

    public static final int OVERHEAT_REDUCTION_TICKS = 40;

    public static final String ID = "steady_heatraygun";

    public TraitSteady() {
        super(ID, TextFormatting.YELLOW);
    }

    @Override
    public int getOverheatCooldownReduction(ItemStack stack) {
        return OVERHEAT_REDUCTION_TICKS;
    }
}
