package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitConverge extends AbstractTrait implements IHeatRayTrait {

    public static final int CONVERGE_RAY_COUNT = 2;
    public static final float CONVERGE_RAY_DAMAGE = 0.6F;
    public static final double WAVE_AMPLITUDE = 0.5D;
    public static final double WAVE_STEP = 5.0D;

    public static final String ID = "converge_heatraygun";

    public TraitConverge() {
        super(ID, TextFormatting.AQUA);
    }

    @Override
    public int getConvergeRayCount(ItemStack stack) {
        return CONVERGE_RAY_COUNT;
    }

    public static Vec3d getWavePoint(Vec3d origin, Vec3d forward, Vec3d right, int sideSign, double distance) {
        double u = distance / WAVE_STEP;
        int segment = (int) Math.floor(u);
        double frac = u - segment;
        double startSign = (segment % 2 == 0) ? sideSign : -sideSign;
        double lateral = WAVE_AMPLITUDE * (startSign - 2.0D * startSign * frac);
        return origin.add(forward.scale(distance)).add(right.scale(lateral));
    }
}
