package com.npstra.tinkersgadgets.compat.tconstruct.materials;

import com.google.common.collect.ImmutableList;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.AbstractMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.ChainPartType;

import java.util.List;

public class ChainMaterialStats extends AbstractMaterialStats {
    public static final int MIN_MAX_BOUNCES = 1;
    public static final int MAX_MAX_BOUNCES = 10;
    public static final float MIN_BOUNCE_RANGE = 1.0f;
    public static final float MAX_BOUNCE_RANGE = 6.0f;
    public static final int MIN_AMMO_BONUS = -999;
    public static final int MAX_AMMO_BONUS = 999;
    public static final float MIN_SPEED_RATE = -0.99f;
    public static final float MAX_SPEED_RATE = 1.0f;
    public static final float MIN_COMBO_BONUS = -0.09f;
    public static final float MAX_COMBO_BONUS = 0.1f;

    public static final ChainMaterialStats UNKNOWN = new ChainMaterialStats(3, 4.0f, 0, 0.0f, 0.0f);
    public final int maxBounces;
    public final float bounceRange;
    public final int ammoBonus;
    public final float speedRate;
    public final float comboBonus;

    public ChainMaterialStats(int maxBounces, float bounceRange, int ammoBonus, float speedRate, float comboBonus) {
        super(ChainPartType.CHAIN);
        this.maxBounces = Math.max(MIN_MAX_BOUNCES, Math.min(MAX_MAX_BOUNCES, maxBounces));
        this.bounceRange = Math.max(MIN_BOUNCE_RANGE, Math.min(MAX_BOUNCE_RANGE, bounceRange));
        this.ammoBonus = Math.max(MIN_AMMO_BONUS, Math.min(MAX_AMMO_BONUS, ammoBonus));
        this.speedRate = Math.max(MIN_SPEED_RATE, Math.min(MAX_SPEED_RATE, speedRate));
        this.comboBonus = Math.max(MIN_COMBO_BONUS, Math.min(MAX_COMBO_BONUS, comboBonus));
    }

    @Override
    public String getLocalizedName() {
        return Util.translate("item.tinkersgadgets.chain.name");
    }

    private String formatPercent(String locKey, float value) {
        String sign = value > 0 ? "+" : "";
        String percent = String.format("%.0f", value * 100.0f);
        TextFormatting color = value > 0 ? TextFormatting.GREEN : (value < 0 ? TextFormatting.RED : TextFormatting.GRAY);
        return Util.translateFormatted(locKey, color + sign + percent + "%" + TextFormatting.RESET);
    }

    @Override
    public List<String> getLocalizedInfo() {
        String ammoColor = ammoBonus == 0 ? TextFormatting.GRAY.toString()
                : (ammoBonus > 0 ? TextFormatting.GREEN.toString() : TextFormatting.RED.toString());
        String ammoSign = ammoBonus > 0 ? "+" : "";
        return ImmutableList.of(
                Util.translateFormatted("stat.chain.max_bounces.name", TextFormatting.GOLD + String.valueOf(maxBounces) + TextFormatting.RESET),
                Util.translateFormatted("stat.chain.bounce_range.name", TextFormatting.GOLD + String.format("%.1f", bounceRange) + "m" + TextFormatting.RESET),
                formatPercent("stat.chain.speed_rate.name", speedRate),
                formatPercent("stat.chain.combo_bonus.name", comboBonus),
                Util.translateFormatted("stat.chain.ammo_bonus.name", ammoColor + ammoSign + ammoBonus + TextFormatting.RESET)
        );
    }

    @Override
    public List<String> getLocalizedDesc() {
        return ImmutableList.of(
                Util.translate("stat.chain.max_bounces.desc"),
                Util.translate("stat.chain.bounce_range.desc"),
                Util.translate("stat.chain.speed_rate.desc"),
                Util.translate("stat.chain.combo_bonus.desc"),
                Util.translate("stat.chain.ammo_bonus.desc")
        );
    }
}