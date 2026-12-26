package com.npstra.tinkersgadgets.compat.tconstruct.modifiers;

import com.npstra.tinkersgadgets.compat.tconstruct.tools.ChainBlade;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.HeatRayGun;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.PistolSword;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.modifiers.ModifierTrait;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.utils.TagUtil;

public class ModPower extends ModifierTrait {

    private static final int MAX_LEVEL = 3;
    private static final int POINTS_PER_LEVEL = 20;
    private static final float PER_LEVEL = 0.15f;
    private static final float CHAIN_PER_LEVEL = 0.02f;

    private static final String KEY_BASE = "basePower";
    private static final String KEY_BASE_COMBO = "baseComboBonus";
    private static final String KEY_BASE_PISTOL = "basePistolRanged";

    public ModPower() {
        super("power_heatraygun", 0xFF4500, MAX_LEVEL, POINTS_PER_LEVEL);
        addRecipeMatch(new RecipeMatch.Item(new ItemStack(Items.FIRE_CHARGE), 1, 1));
    }

    @Override
    public boolean canApplyCustom(ItemStack stack) {
        return stack.getItem() instanceof HeatRayGun
                || stack.getItem() instanceof ChainBlade
                || stack.getItem() instanceof PistolSword;
    }

    @Override
    public void applyEffect(NBTTagCompound rootCompound, NBTTagCompound modifierTag) {
        ModifierNBT.IntegerNBT modData = ModifierNBT.readInteger(modifierTag);
        NBTTagCompound toolTag = TagUtil.getToolTag(rootCompound);
        if (toolTag.hasKey(HeatRayGun.KEY_POWER_MULTIPLIER)) {
            apply(toolTag, modData.current, KEY_BASE, HeatRayGun.KEY_POWER_MULTIPLIER, PER_LEVEL, true);
        } else if (toolTag.hasKey(ChainBlade.KEY_COMBO_BONUS)) {
            apply(toolTag, modData.current, KEY_BASE_COMBO, ChainBlade.KEY_COMBO_BONUS, CHAIN_PER_LEVEL, false);
        } else if (toolTag.hasKey(PistolSword.KEY_BARREL_RANGED)) {
            apply(toolTag, modData.current, KEY_BASE_PISTOL, PistolSword.KEY_BARREL_RANGED, PER_LEVEL, true);
        }
        TagUtil.setToolTag(rootCompound, toolTag);
    }

    private void apply(NBTTagCompound toolTag, int points, String baseKey, String targetKey, float perLevel, boolean multiplicative) {
        float base;
        if (toolTag.hasKey(baseKey)) {
            base = toolTag.getFloat(baseKey);
        } else {
            base = toolTag.getFloat(targetKey);
            toolTag.setFloat(baseKey, base);
        }
        float perPoint = perLevel / POINTS_PER_LEVEL;
        float value = multiplicative
                ? base * (1.0f + points * perPoint)
                : base + points * perPoint;
        toolTag.setFloat(targetKey, value);
    }
}