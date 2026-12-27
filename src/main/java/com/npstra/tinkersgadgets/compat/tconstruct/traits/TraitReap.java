package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import com.npstra.tinkersgadgets.compat.tconstruct.tools.ChainBlade;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitReap extends AbstractTrait implements IChainBladeTrait {
    public static final String ID = "reap_chainblade";
    private static final int CHARGE_PER_KILL = 5;

    public TraitReap() {
        super(ID, TextFormatting.GOLD);
    }

    @Override
    public void onSweepPerformed(SweepContext ctx) {
        int kills = 0;
        for (EntityLivingBase target : ctx.targets) {
            if (!target.isEntityAlive()) kills++;
        }
        if (kills > 0) {
            ChainBlade.addCharge(ctx.stack, kills * CHARGE_PER_KILL);
        }
    }
}
