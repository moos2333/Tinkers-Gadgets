package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class TraitImproved extends AbstractTrait {
    public static final String ID = "improved_pistol_sword";
    private static final float NORMAL_SHOT_BONUS = 0.3f;

    public TraitImproved() {
        super(ID, TextFormatting.GRAY);
    }

    public static float normalShotBonus(ItemStack stack) {
        if (!TinkerUtil.hasTrait(TagUtil.getTagSafe(stack), ID)) {
            return 0.0f;
        }
        ToolNBT data = new ToolNBT(TagUtil.getToolTag(stack));
        return (float) data.attack * NORMAL_SHOT_BONUS;
    }
}
