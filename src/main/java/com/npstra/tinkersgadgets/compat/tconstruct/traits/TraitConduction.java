package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.TagUtil;

public class TraitConduction extends AbstractTrait {

    private static final int MAX_STACKS = 5;
    private static final float BONUS_PER_STACK = 0.10f;
    private static final int BURN_INTERVAL = 20;
    private static final int DECAY_INTERVAL = 100;
    private static final long RESET_THRESHOLD = 200;

    private static final String KEY_STACKS = "conduction_stacks";
    private static final String KEY_LAST_CHANGE = "conduction_last_change";

    public static final String ID = "conduction";

    public TraitConduction() {
        super(ID, TextFormatting.GOLD);
    }

    @Override
    public float damage(ItemStack tool, EntityLivingBase player, EntityLivingBase target,
                        float damage, float newDamage, boolean isCritical) {
        if (player == null) return newDamage;
        int stacks = TagUtil.getToolTag(tool).getInteger(KEY_STACKS);
        if (stacks <= 0) return newDamage;
        return newDamage + damage * stacks * BONUS_PER_STACK;
    }

    @Override
    public void onUpdate(ItemStack tool, World world, Entity entity, int itemSlot, boolean isSelected) {
        if (world.isRemote) return;
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        if (!isSelected && player.getHeldItemOffhand() != tool) return;
        NBTTagCompound tag = TagUtil.getToolTag(tool);
        int stacks = tag.getInteger(KEY_STACKS);
        long now = world.getTotalWorldTime();
        long lastChange = tag.getLong(KEY_LAST_CHANGE);

        if (lastChange == 0 || now - lastChange > RESET_THRESHOLD) {
            tag.setLong(KEY_LAST_CHANGE, now);
            TagUtil.setToolTag(tool, tag);
            return;
        }

        long elapsed = now - lastChange;

        if (player.isBurning()) {
            long gained = elapsed / BURN_INTERVAL;
            if (gained <= 0) return;
            stacks = (int) Math.min(MAX_STACKS, stacks + gained);
            tag.setInteger(KEY_STACKS, stacks);
            tag.setLong(KEY_LAST_CHANGE, now);
            TagUtil.setToolTag(tool, tag);
        } else {
            if (stacks <= 0) return;
            long lost = elapsed / DECAY_INTERVAL;
            if (lost <= 0) return;
            stacks = (int) Math.max(0, stacks - lost);
            tag.setInteger(KEY_STACKS, stacks);
            tag.setLong(KEY_LAST_CHANGE, now);
            TagUtil.setToolTag(tool, tag);
        }
    }
}
