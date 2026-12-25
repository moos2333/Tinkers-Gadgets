package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;

public interface IChainBladeTrait {
    default int getChainBladePriority() { return 100; }

    default float getSweepCooldownMultiplier(ItemStack stack) { return 1.0f; }

    default void onSweepPerformed(SweepContext ctx) {}
}
