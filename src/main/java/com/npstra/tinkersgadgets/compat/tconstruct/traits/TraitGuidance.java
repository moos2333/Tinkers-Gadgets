package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityChainBlade;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.modifiers.ModifierAspect;
import slimeknights.tconstruct.library.modifiers.ProjectileModifierTrait;

import java.util.List;

public class TraitGuidance extends ProjectileModifierTrait {

    private static final double MAX_RANGE = 12.0;
    private static final double HOMING_STRENGTH = 0.05;

    public static final String ID = "guidance_throwingknife";

    public TraitGuidance() {
        super(ID, 0x0A6E6E);
        addAspects(ModifierAspect.projectileOnly);
    }

    @Override
    public void onProjectileUpdate(EntityProjectileBase projectile, World world, ItemStack toolStack) {
        if (projectile.ticksExisted < 2) return;
        if (projectile.isDead || projectile.defused) return;
        if (projectile instanceof EntityChainBlade && ((EntityChainBlade) projectile).isReturning()) return;
        if (projectile.motionX == 0.0D && projectile.motionY == 0.0D && projectile.motionZ == 0.0D) return;

        Entity shooter = projectile.shootingEntity;
        if (!(shooter instanceof EntityLivingBase)) return;
        EntityLivingBase shooterLiving = (EntityLivingBase) shooter;
        if (!(shooterLiving instanceof EntityPlayer)) return;
        EntityPlayer shooterPlayer = (EntityPlayer) shooterLiving;

        AxisAlignedBB aabb = projectile.getEntityBoundingBox().grow(MAX_RANGE);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, aabb,
                e -> e != shooterLiving && e.isEntityAlive() && e.canBeAttackedWithItem()
                        && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator())
                        && !(e instanceof EntityPlayer && !shooterPlayer.canAttackPlayer((EntityPlayer) e))
                        && !(e instanceof EntityTameable && ((EntityTameable) e).getOwner() == shooterLiving));

        if (targets.isEmpty()) return;

        EntityLivingBase target = null;
        double minDist = Double.MAX_VALUE;
        for (EntityLivingBase e : targets) {
            double dist = projectile.getDistanceSq(e);
            if (dist < minDist) {
                minDist = dist;
                target = e;
            }
        }

        Vec3d toTarget = target.getPositionEyes(1.0F).subtract(projectile.getPositionVector());
        double dist = toTarget.length();
        if (dist < 0.5) return;

        Vec3d currentMotion = new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ);
        Vec3d desired = toTarget.normalize().scale(currentMotion.length());
        Vec3d newMotion = currentMotion.add(desired.subtract(currentMotion).scale(HOMING_STRENGTH));
        projectile.motionX = newMotion.x;
        projectile.motionY = newMotion.y;
        projectile.motionZ = newMotion.z;

        float yaw = (float) (Math.atan2(newMotion.x, newMotion.z) * 180.0 / Math.PI);
        float pitch = (float) (-Math.atan2(newMotion.y, Math.sqrt(newMotion.x * newMotion.x + newMotion.z * newMotion.z)) * 180.0 / Math.PI);
        projectile.rotationYaw = yaw;
        projectile.rotationPitch = pitch;
    }
}