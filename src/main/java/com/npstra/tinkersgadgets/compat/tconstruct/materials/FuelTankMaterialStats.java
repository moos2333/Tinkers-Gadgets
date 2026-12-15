package com.npstra.tinkersgadgets.compat.tconstruct.materials;

import com.google.common.collect.ImmutableList;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.AbstractMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.FuelTankPartType;

import java.util.List;

public class FuelTankMaterialStats extends AbstractMaterialStats {
    public static final float MIN_EFFICIENCY = 0.01f;
    public static final float MAX_EFFICIENCY = 3.0f;

    public static final FuelTankMaterialStats UNKNOWN = new FuelTankMaterialStats(0, 0, 1.0f);
    public final int maxFuel;
    public final int heatCapacity;
    public final float efficiency;

    public FuelTankMaterialStats(int maxFuel, int heatCapacity, float efficiency) {
        super(FuelTankPartType.FUEL_TANK);
        this.maxFuel = maxFuel;
        this.heatCapacity = heatCapacity;
        this.efficiency = Math.max(MIN_EFFICIENCY, Math.min(MAX_EFFICIENCY, efficiency));
    }

    @Override
    public String getLocalizedName() {
        return Util.translate("item.tinkersgadgets.fuel_tank.name");
    }

    @Override
    public List<String> getLocalizedInfo() {
        int effPercent = Math.round((efficiency - 1.0f) * 100);

        return ImmutableList.of(
                Util.translateFormatted("stat.fuel_tank.max_fuel.name", TextFormatting.GOLD + String.valueOf(maxFuel) + TextFormatting.RESET),
                Util.translateFormatted("stat.fuel_tank.heat_capacity.name", TextFormatting.GOLD + String.valueOf(heatCapacity) + TextFormatting.RESET),
                Util.translateFormatted("stat.fuel_tank.efficiency.name", percentPart(effPercent) + TextFormatting.RESET)
        );
    }

    private static String percentPart(int percent) {
        String color;
        String sign;
        if (percent > 0) {
            color = TextFormatting.GREEN.toString();
            sign = "+";
        } else if (percent < 0) {
            color = TextFormatting.RED.toString();
            sign = "";
        } else {
            color = TextFormatting.GRAY.toString();
            sign = "+";
        }
        return color + sign + percent + "%";
    }

    @Override
    public List<String> getLocalizedDesc() {
        return ImmutableList.of(
                Util.translate("stat.fuel_tank.max_fuel.desc"),
                Util.translate("stat.fuel_tank.heat_capacity.desc"),
                Util.translate("stat.fuel_tank.efficiency.desc")
        );
    }
}