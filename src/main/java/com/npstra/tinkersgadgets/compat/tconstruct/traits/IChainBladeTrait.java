package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

public interface IChainBladeTrait {
    default int getChainBladePriority() { return 100; }

    default float getSweepCooldownMultiplier(ItemStack stack) { return 1.0f; }

    default float getSweepDamageBonus(ItemStack stack, EntityLivingBase target, boolean charged) { return 0f; }

    default void onSweepPerformed(SweepContext ctx) {}
}
