package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;

public class TraitDiffraction extends AbstractTrait {

    public static final int MAX_STACKS = 6;
    public static final float RADIUS_PER_STACK = 0.1F;
    public static final float MAX_EXTRA_RADIUS = MAX_STACKS * RADIUS_PER_STACK;

    private static final int DECAY_INTERVAL = 30;
    private static final String KEY_STACKS = "diffraction_stacks";
    private static final String KEY_LAST_SHOT = "diffraction_last_shot";

    public static final String ID = "diffraction_heatraygun";

    public TraitDiffraction() {
        super(ID, TextFormatting.LIGHT_PURPLE);
    }

    public static float onShotFired(ItemStack stack, World world) {
        if (world.isRemote) return 0.0F;
        if (!TinkerUtil.hasTrait(TagUtil.getTagSafe(stack), ID)) return 0.0F;
        long now = world.getTotalWorldTime();
        int stacks = getStacks(stack, now);
        float extraRadius = getExtraRadius(stacks);
        setStacks(stack, Math.min(MAX_STACKS, stacks + 1), now);
        return extraRadius;
    }

    public static float getSoundPitch(float extraRadius) {
        if (extraRadius <= 0.0F) return 1.0F;
        float ratio = Math.min(1.0F, extraRadius / MAX_EXTRA_RADIUS);
        return 1.0F - 0.3F * ratio;
    }

    public static boolean isBeamClear(World world, Vec3d origin, EntityLivingBase target) {
        Vec3d center = target.getPositionVector().add(0.0D, target.height * 0.5D, 0.0D);
        RayTraceResult hit = world.rayTraceBlocks(origin, center, false, true, false);
        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK;
    }

    public static void spawnWideBeamParticles(World world, Vec3d from, Vec3d to, float extraRadius) {
        if (!(world instanceof WorldServer) || extraRadius <= 0.0F) return;
        WorldServer server = (WorldServer) world;
        Vec3d delta = to.subtract(from);
        double distance = delta.length();
        if (distance < 0.05D) return;
        Vec3d axis = delta.normalize();
        Vec3d upRef = Math.abs(axis.y) > 0.95D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
        Vec3d u = axis.crossProduct(upRef).normalize();
        Vec3d v = axis.crossProduct(u).normalize();
        double strandRadius = extraRadius * 1.05D;
        double phase = server.rand.nextDouble() * Math.PI * 2.0D;
        int strandSteps = Math.max(1, (int) Math.floor(distance / 2.2D));
        for (int i = 0; i <= strandSteps; i++) {
            double along = i * 2.2D;
            Vec3d center = from.add(axis.scale(along));
            for (int s = 0; s < 2; s++) {
                double angle = phase + along * 1.1D + s * Math.PI;
                double cos = Math.cos(angle) * strandRadius;
                double sin = Math.sin(angle) * strandRadius;
                spawnExactFlame(server,
                        center.x + u.x * cos + v.x * sin,
                        center.y + u.y * cos + v.y * sin,
                        center.z + u.z * cos + v.z * sin);
            }
        }
    }

    private static void spawnExactFlame(WorldServer server, double x, double y, double z) {
        server.spawnParticle(EnumParticleTypes.FLAME, false, x, y, z,
                0, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static float getExtraRadius(int stacks) {
        if (stacks <= 0) return 0.0F;
        return Math.min(MAX_EXTRA_RADIUS, stacks * RADIUS_PER_STACK);
    }

    private static int getStacks(ItemStack stack, long now) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        if (tag == null) return 0;
        int stacks = tag.getInteger(KEY_STACKS);
        long lastShot = tag.getLong(KEY_LAST_SHOT);
        if (stacks <= 0 || lastShot <= 0) return stacks;
        long elapsed = now - lastShot;
        int decayed = (int) (elapsed / DECAY_INTERVAL);
        if (decayed <= 0) return stacks;
        stacks = Math.max(0, stacks - decayed);
        tag.setInteger(KEY_STACKS, stacks);
        tag.setLong(KEY_LAST_SHOT, lastShot + (long) decayed * DECAY_INTERVAL);
        TagUtil.setToolTag(stack, tag);
        return stacks;
    }

    private static void setStacks(ItemStack stack, int stacks, long now) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        if (tag == null) return;
        tag.setInteger(KEY_STACKS, stacks);
        tag.setLong(KEY_LAST_SHOT, now);
        TagUtil.setToolTag(stack, tag);
    }
}
