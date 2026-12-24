package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.List;

public class ShotContext {
    public final World world;
    public final EntityPlayer player;
    public final ItemStack stack;
    public final byte ammoType;
    public final float baseDamage;
    public float damage;
    public final List<EntityLivingBase> targets;

    public ShotContext(World world, EntityPlayer player, ItemStack stack, byte ammoType, float baseDamage, float damage, List<EntityLivingBase> targets) {
        this.world = world;
        this.player = player;
        this.stack = stack;
        this.ammoType = ammoType;
        this.baseDamage = baseDamage;
        this.damage = damage;
        this.targets = targets;
    }
}
