package com.npstra.tinkersgadgets.compat.tconstruct.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;

import javax.annotation.Nonnull;

public class EntityThrowingKnife extends EntityProjectileBase {

    private static final double GRAVITY = 0.065D;
    private static final double SLOWDOWN = 0.01D;
    public static final float SPIN_SPEED = 30.0F;

    public float spin;
    public float prevSpin;
    private boolean permanentlyDefused;

    @SuppressWarnings("unused")
    public EntityThrowingKnife(World world) {
        super(world);
    }

    public EntityThrowingKnife(World world, EntityPlayer player, float speed, float inaccuracy, float power, ItemStack stack, ItemStack launchingStack) {
        super(world, player, speed, inaccuracy, power, stack, launchingStack);
        setSize(0.3f, 0.1f);
        pickupStatus = PickupStatus.ALLOWED;
    }

    public void setPermanentlyDefused(boolean value) {
        permanentlyDefused = value;
        defused = value;
    }

    @Override
    protected void init() {
        bounceOnNoDamage = false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (permanentlyDefused && !defused) {
            defused = true;
        }
        prevSpin = spin;
        if (!inGround) {
            spin += SPIN_SPEED;
        }
    }

    @Nonnull
    @Override
    public ItemStack getArrowStack() {
        return tinkerProjectile.getItemStack();
    }

    @Override
    public double getGravity() {
        return GRAVITY;
    }

    @Override
    public double getSlowdown() {
        return SLOWDOWN;
    }

    @Override
    public void onHitEntity(RayTraceResult raytraceResult) {
        super.onHitEntity(raytraceResult);
        setDead();
    }

    @Override
    protected void playHitEntitySound() {
        if (world.isRemote) return;
        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setBoolean("TG_PermanentlyDefused", permanentlyDefused);
        compound.setBoolean("TG_Defused", defused);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        permanentlyDefused = compound.getBoolean("TG_PermanentlyDefused");
        defused = compound.getBoolean("TG_Defused") || permanentlyDefused;
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeBoolean(permanentlyDefused);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        boolean pd = data.readBoolean();
        setPermanentlyDefused(pd);
    }
}