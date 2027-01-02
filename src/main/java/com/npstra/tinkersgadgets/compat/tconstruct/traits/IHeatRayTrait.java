package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;

public interface IHeatRayTrait {
    default int getMinChargeTicks(ItemStack stack) { return Integer.MAX_VALUE; }

    default int getMaxRayTargets(ItemStack stack) { return 0; }

    default float getRayDamageDecay(ItemStack stack, int targetIndex) { return 0f; }

    default int getRayBounceCount(ItemStack stack) { return 0; }

    default int getScatterRayCount(ItemStack stack) { return 0; }

    default int getRayLeapCount(ItemStack stack) { return 0; }

    default int getOverheatCooldownReduction(ItemStack stack) { return 0; }

    default int getConvergeRayCount(ItemStack stack) { return 0; }

    default float getMissedShotFuelRefundRatio(ItemStack stack) { return 0f; }
}
