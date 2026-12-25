package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitSwiftSweep extends AbstractTrait implements IChainBladeTrait {
    public static final String ID = "swift_sweep_chainblade";
    private static final float SWEEP_COOLDOWN_MULTIPLIER = 0.75f;

    public TraitSwiftSweep() {
        super(ID, TextFormatting.GRAY);
    }

    @Override
    public float getSweepCooldownMultiplier(ItemStack stack) {
        return SWEEP_COOLDOWN_MULTIPLIER;
    }
}
