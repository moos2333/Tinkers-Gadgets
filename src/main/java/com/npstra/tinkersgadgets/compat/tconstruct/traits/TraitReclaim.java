package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import com.npstra.tinkersgadgets.compat.tconstruct.materials.FuelTankMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.HeatRayGun;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;

public class TraitReclaim extends AbstractTrait {

    private static final float FUEL_PER_MAX_HEALTH = 2.0f;
    private static final float MIN_RETURN_RATIO = 0.10f;
    private static final float MAX_RETURN_RATIO = 1.0f;
    private static final float BASE_FUEL_COST = 100f;

    private static final String TAG_TICK = "ReclaimTick";
    private static final String TAG_RAW = "ReclaimRaw";
    private static final String TAG_GIVEN = "ReclaimGiven";

    public static final String ID = "reclaim_heatraygun";

    public TraitReclaim() {
        super(ID, TextFormatting.GOLD);
    }

    @Override
    public void afterHit(ItemStack tool, EntityLivingBase player, EntityLivingBase target,
                         float damageDealt, boolean wasCritical, boolean wasHit) {
        if (!wasHit || player.world.isRemote) return;
        if (!(tool.getItem() instanceof HeatRayGun) || target.isEntityAlive()) return;

        NBTTagCompound toolTag = TagUtil.getToolTag(tool);
        NBTTagCompound itemTag = tool.getTagCompound();
        if (toolTag == null || itemTag == null) return;

        float efficiency = toolTag.hasKey(HeatRayGun.KEY_FUEL_EFFICIENCY)
                ? toolTag.getFloat(HeatRayGun.KEY_FUEL_EFFICIENCY) : 1.0f;
        efficiency = Math.max(FuelTankMaterialStats.MIN_EFFICIENCY, efficiency);
        int fuelCost = Math.max(1, (int) (BASE_FUEL_COST / efficiency));

        NBTTagCompound traitTag = TinkerUtil.getModifierTag(tool, getModifierIdentifier());
        long now = player.world.getTotalWorldTime();
        if (traitTag.getLong(TAG_TICK) != now) {
            traitTag.setLong(TAG_TICK, now);
            traitTag.setFloat(TAG_RAW, 0.0f);
            traitTag.setInteger(TAG_GIVEN, 0);
        }

        float rawTotal = traitTag.getFloat(TAG_RAW) + target.getMaxHealth() * FUEL_PER_MAX_HEALTH;
        int minReturn = Math.max(1, Math.round(fuelCost * MIN_RETURN_RATIO));
        int maxReturn = Math.max(minReturn, Math.round(fuelCost * MAX_RETURN_RATIO));
        int totalGiven = Math.min(maxReturn, Math.max(minReturn, Math.round(rawTotal)));
        int delta = totalGiven - traitTag.getInteger(TAG_GIVEN);

        traitTag.setFloat(TAG_RAW, rawTotal);
        traitTag.setInteger(TAG_GIVEN, totalGiven);
        if (delta <= 0) return;

        int maxFuel = toolTag.getInteger(HeatRayGun.KEY_MAX_FUEL);
        int fuel = itemTag.getInteger(HeatRayGun.KEY_ITEM_FUEL);
        long capped = Math.min((long) maxFuel, (long) fuel + delta);
        itemTag.setInteger(HeatRayGun.KEY_ITEM_FUEL, (int) Math.max(fuel, capped));
        tool.setTagCompound(itemTag);
    }
}
