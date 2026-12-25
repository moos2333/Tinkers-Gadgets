package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.List;

public class SweepContext {
    public final World world;
    public final EntityPlayer player;
    public final ItemStack stack;
    public final List<EntityLivingBase> targets;
    public final boolean charged;

    public SweepContext(World world, EntityPlayer player, ItemStack stack, List<EntityLivingBase> targets, boolean charged) {
        this.world = world;
        this.player = player;
        this.stack = stack;
        this.targets = targets;
        this.charged = charged;
    }
}
