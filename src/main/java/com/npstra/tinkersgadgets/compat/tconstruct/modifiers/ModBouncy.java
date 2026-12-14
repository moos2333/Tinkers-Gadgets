package com.npstra.tinkersgadgets.compat.tconstruct.modifiers;

import com.npstra.tinkersgadgets.compat.tconstruct.tools.Boomerang;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.ChainBlade;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.modifiers.ModifierTrait;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.utils.TagUtil;

public class ModBouncy extends ModifierTrait {

    private static final int MAX_LEVEL = 3;
    private static final int POINTS_PER_LEVEL = 20;
    private static final int BOUNCES_PER_LEVEL = 3;
    private static final float RANGE_PER_POINT = 0.025F;
    private static final int POINTS_FOR_EXTRA_BOUNCE = 60;

    private static final String KEY_BASE_RANGE = "baseBounceRange";
    private static final String KEY_BASE_MAX_BOUNCES = "baseMaxBounces";
    private static final String TAG_WALL_BOUNCES = "wallBounces";

    public ModBouncy() {
        super("bouncy_boomerang", 0x7CFC00, MAX_LEVEL, POINTS_PER_LEVEL);
        addRecipeMatch(new RecipeMatch.Item(new ItemStack(Items.SLIME_BALL), 1, 1));
    }

    @Override
    public boolean canApplyCustom(ItemStack stack) {
        return stack.getItem() instanceof Boomerang
                || stack.getItem() instanceof ChainBlade;
    }

    @Override
    public void applyEffect(NBTTagCompound rootCompound, NBTTagCompound modifierTag) {
        ModifierNBT.IntegerNBT modData = ModifierNBT.readInteger(modifierTag);
        NBTTagCompound toolTag = TagUtil.getToolTag(rootCompound);
        if (toolTag.hasKey("bounceRange")) {
            applyChainBlade(toolTag, modData.current);
        } else {
            toolTag.setInteger(TAG_WALL_BOUNCES, 1 + modData.current * BOUNCES_PER_LEVEL / POINTS_PER_LEVEL);
        }
        TagUtil.setToolTag(rootCompound, toolTag);
    }

    private void applyChainBlade(NBTTagCompound toolTag, int points) {
        float baseRange = getOrStoreBaseFloat(toolTag, KEY_BASE_RANGE, "bounceRange", 4.0F);
        toolTag.setFloat("bounceRange", baseRange + points * RANGE_PER_POINT);

        int baseBounces = getOrStoreBase(toolTag, KEY_BASE_MAX_BOUNCES, "maxBounces", 3);
        toolTag.setInteger("maxBounces", baseBounces + (points >= POINTS_FOR_EXTRA_BOUNCE ? 1 : 0));
    }

    private static float getOrStoreBaseFloat(NBTTagCompound toolTag, String baseKey, String targetKey, float fallback) {
        if (toolTag.hasKey(baseKey)) {
            return toolTag.getFloat(baseKey);
        }
        float base = toolTag.hasKey(targetKey) ? toolTag.getFloat(targetKey) : fallback;
        toolTag.setFloat(baseKey, base);
        return base;
    }

    private static int getOrStoreBase(NBTTagCompound toolTag, String baseKey, String targetKey, int fallback) {
        if (toolTag.hasKey(baseKey)) {
            return toolTag.getInteger(baseKey);
        }
        int base = toolTag.hasKey(targetKey) ? toolTag.getInteger(targetKey) : fallback;
        toolTag.setInteger(baseKey, base);
        return base;
    }
}
