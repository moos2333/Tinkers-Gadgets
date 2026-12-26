package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitExecute extends AbstractTrait implements IChainBladeTrait {
    public static final String ID = "execute_chainblade";
    private static final float HEALTH_THRESHOLD_MID = 0.5f;
    private static final float HEALTH_THRESHOLD_LOW = 0.25f;
    private static final float BONUS_BASE = 0.5f;
    private static final float BONUS_MID_EXTRA = 0.5f;
    private static final float BONUS_LOW_EXTRA = 1.0f;

    public TraitExecute() {
        super(ID, TextFormatting.DARK_RED);
    }

    @Override
    public float getSweepDamageBonus(ItemStack stack, EntityLivingBase target, boolean charged) {
        float maxHealth = target.getMaxHealth();
        if (maxHealth <= 0f) return BONUS_BASE;
        float healthPct = target.getHealth() / maxHealth;
        if (healthPct <= HEALTH_THRESHOLD_LOW) return BONUS_BASE + BONUS_LOW_EXTRA;
        if (healthPct <= HEALTH_THRESHOLD_MID) return BONUS_BASE + BONUS_MID_EXTRA;
        return BONUS_BASE;
    }
}
