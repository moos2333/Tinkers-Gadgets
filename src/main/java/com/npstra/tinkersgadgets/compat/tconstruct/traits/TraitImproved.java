package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import com.npstra.tinkersgadgets.compat.tconstruct.tools.PistolSword;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitImproved extends AbstractTrait implements IPistolShotTrait {
    public static final String ID = "improved_pistol_sword";
    private static final float NORMAL_SHOT_BONUS = 0.3f;

    public TraitImproved() {
        super(ID, TextFormatting.GRAY);
    }

    @Override
    public void onShotFired(ShotContext ctx) {
        if (ctx.ammoType != PistolSword.AMMO_NORMAL) return;
        ctx.damage += ctx.baseDamage * NORMAL_SHOT_BONUS;
    }
}
