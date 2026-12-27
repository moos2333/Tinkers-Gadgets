package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitPulse extends AbstractTrait implements IHeatRayTrait {

    public static final String ID = "pulse_throwingknife";
    private static final int MIN_CHARGE_TICKS = 5;

    public TraitPulse() {
        super(ID, 0xCC0000);
    }

    @Override
    public int getMinChargeTicks(ItemStack stack) {
        return MIN_CHARGE_TICKS;
    }

    @Override
    public void afterHit(ItemStack tool, EntityLivingBase player, EntityLivingBase target, float damageDealt, boolean wasCritical, boolean wasHit) {
        if (wasHit && target != null && !target.world.isRemote) {
            target.hurtResistantTime = Math.max(0, target.hurtResistantTime / 2);
        }
    }
}