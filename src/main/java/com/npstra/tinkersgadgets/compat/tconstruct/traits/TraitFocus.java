package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.TagUtil;

import com.npstra.tinkersgadgets.compat.tconstruct.tools.HeatRayGun;

public class TraitFocus extends AbstractTrait {
    private static final float BONUS_PER_HEAT = 0.03f;

    public static final String ID = "focus_heatraygun";

    public TraitFocus() {
        super(ID, TextFormatting.WHITE);
    }

    @Override
    public float damage(ItemStack tool, EntityLivingBase player, EntityLivingBase target, float damage, float newDamage, boolean isCritical) {
        NBTTagCompound toolTag = TagUtil.getToolTag(tool);
        NBTTagCompound itemTag = tool.getTagCompound();
        if (toolTag == null || itemTag == null) return newDamage;
        int heatCapacity = toolTag.getInteger(HeatRayGun.KEY_HEAT_CAPACITY);
        int shotCount = itemTag.getInteger(HeatRayGun.KEY_SHOT_COUNT);
        if (heatCapacity <= 0) return newDamage;
        float bonus = Math.min(shotCount, heatCapacity) * BONUS_PER_HEAT;
        return newDamage + damage * bonus;
    }
}