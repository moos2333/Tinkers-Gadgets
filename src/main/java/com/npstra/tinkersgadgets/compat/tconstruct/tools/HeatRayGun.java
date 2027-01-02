package com.npstra.tinkersgadgets.compat.tconstruct.tools;

import com.npstra.tinkersgadgets.compat.tconstruct.parts.FuelTankPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.HeatRayEmitterPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.materials.FuelTankMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.materials.HeatRayEmitterMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.IHeatRayTrait;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.TraitConverge;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.TraitDiffraction;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.TraitScatter;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.TraitWildfire;
import com.npstra.tinkersgadgets.compat.tconstruct.network.MessageRayBeams;
import com.npstra.tinkersgadgets.compat.tconstruct.network.RayBeamNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.TinkerToolCore;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class HeatRayGun extends TinkerToolCore {
    public static final String KEY_MAX_FUEL = "maxFuel";
    public static final String KEY_HEAT_CAPACITY = "heatCapacity";
    public static final String KEY_CHARGE_TIME = "chargeTime";
    public static final String KEY_POWER_MULTIPLIER = "powerMultiplier";
    public static final String KEY_FUEL_EFFICIENCY = "fuelEfficiency";
    public static final String KEY_ITEM_FUEL = "Fuel";
    public static final String KEY_SHOT_COUNT = "ShotCount";
    public static final String KEY_OVERHEAT_END = "OverheatEndTick";
    private static final UUID DAMAGE_BONUS_UUID = UUID.fromString("b8f6d5f0-8d5a-11e6-ae22-56b6b6499612");
    private static final int BASE_FUEL_PER_SHOT = 100;
    private static final int MAX_RANGE = 16;
    private static final int CHARGE_TICKS_LOWER_BOUND = 10;
    private static final float MAX_RAY_DAMAGE_DECAY = 0.75f;
    private static final int MAX_RAY_BOUNCES = 1;
    private static final int MAX_RAY_SCATTER = 2;
    private static final int MAX_RAY_LEAPS = 2;
    private static final int MAX_RAY_CONVERGE = 2;
    private static final float MAX_MISS_FUEL_REFUND_RATIO = 0.5F;
    private static final int BASE_OVERHEAT_TICKS = 100;
    private static final int MIN_OVERHEAT_TICKS = 20;
    private static final double RAY_BOUNCE_OFFSET = 0.05D;
    private static final double MUZZLE_SIDE_OFFSET = 0.42D;
    private static final double MUZZLE_DOWN_OFFSET = 0.06D;
    private static final double MUZZLE_FORWARD_OFFSET = 0.72D;
    private static final float BEAM_WIDTH = 0.07F;

    public HeatRayGun() {
        super(PartMaterialType.handle(TinkerTools.toughToolRod),
                PartMaterialType.head(TinkerTools.largePlate),
                new PartMaterialType(GadgetsRegister.fuelTank, FuelTankPartType.FUEL_TANK),
                new PartMaterialType(GadgetsRegister.heatRayEmitter, HeatRayEmitterPartType.HEAT_RAY_EMITTER));
        addCategory(Category.NO_MELEE);
        setRegistryName("heat_ray_gun");
        setTranslationKey("tinkersgadgets.heat_ray_gun");
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity entity) {
        return true;
    }

    @Override
    public List<String> getInformation(ItemStack stack, boolean detailed) {
        List<String> info = super.getInformation(stack, detailed);
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag == null) return info;
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) itemTag = new NBTTagCompound();
        int maxFuel = toolTag.hasKey(KEY_MAX_FUEL) ? toolTag.getInteger(KEY_MAX_FUEL) : 10000;
        int threshold = toolTag.hasKey(KEY_HEAT_CAPACITY) ? toolTag.getInteger(KEY_HEAT_CAPACITY) : 10;
        float efficiency = toolTag.hasKey(KEY_FUEL_EFFICIENCY) ? toolTag.getFloat(KEY_FUEL_EFFICIENCY) : 1.0f;
        float power = toolTag.hasKey(KEY_POWER_MULTIPLIER) ? toolTag.getFloat(KEY_POWER_MULTIPLIER) : 1.0f;
        int chargeTicks = getChargeTicks(stack);

        int effPercent = Math.round((efficiency - 1.0f) * 100.0f);
        info.add(Util.translateFormatted("stat.fuel_tank.efficiency.name", formatPercentBonus(effPercent) + TextFormatting.RESET));
        int powPercent = Math.round((power - 1.0f) * 100.0f);
        info.add(Util.translateFormatted("stat.heat_ray_emitter.power.name", formatPercentBonus(powPercent) + TextFormatting.RESET));
        float chargeTimeSec = Math.max(1, chargeTicks) / 20.0f;
        int chargePercent = Math.round((1.5f / chargeTimeSec - 1.0f) * 100.0f);
        info.add(Util.translateFormatted("stat.heat_ray_emitter.charge_time.name", formatPercentBonus(chargePercent) + TextFormatting.RESET));

        if (detailed) {
            addFuelHeatInfo(info, null, itemTag, maxFuel, threshold);
        }
        return info;
    }

    private static String formatPercentBonus(int percent) {
        if (percent > 0) return TextFormatting.GREEN + "+" + percent + "%";
        if (percent < 0) return TextFormatting.RED + String.valueOf(percent) + "%";
        return TextFormatting.GRAY + "+0%";
    }

    @Override
    public void addInformation(ItemStack stack, World worldIn, List<String> tooltip, net.minecraft.client.util.ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag == null) return;
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) itemTag = new NBTTagCompound();
        int maxFuel = toolTag.hasKey(KEY_MAX_FUEL) ? toolTag.getInteger(KEY_MAX_FUEL) : 10000;
        int threshold = toolTag.hasKey(KEY_HEAT_CAPACITY) ? toolTag.getInteger(KEY_HEAT_CAPACITY) : 10;
        addFuelHeatInfo(tooltip, worldIn, itemTag, maxFuel, threshold);
    }

    private void addFuelHeatInfo(List<String> lines, World world, NBTTagCompound itemTag, int maxFuel, int threshold) {
        int fuel = Math.max(0, itemTag.hasKey(KEY_ITEM_FUEL) ? itemTag.getInteger(KEY_ITEM_FUEL) : 0);
        int shots = itemTag.hasKey(KEY_SHOT_COUNT) ? itemTag.getInteger(KEY_SHOT_COUNT) : 0;
        long now = world != null ? world.getTotalWorldTime() : -1L;
        long remaining = itemTag.getLong(KEY_OVERHEAT_END) - now;
        boolean overheating = now >= 0L && remaining > 0L && remaining <= 200L;
        TextFormatting heatColor = overheating ? TextFormatting.RED : TextFormatting.GOLD;
        int shownShots = overheating ? threshold : shots;
        lines.add(Util.translateFormatted("stat.heat_ray_gun.fuel",
                TextFormatting.GOLD + String.valueOf(fuel) + TextFormatting.RESET,
                TextFormatting.GOLD + String.valueOf(maxFuel) + TextFormatting.RESET));
        lines.add(Util.translateFormatted("stat.heat_ray_gun.heat",
                heatColor + String.valueOf(shownShots) + TextFormatting.RESET,
                TextFormatting.GOLD + String.valueOf(threshold) + TextFormatting.RESET));
        if (overheating) {
            lines.add(Util.translateFormatted("stat.heat_ray_gun.overheated",
                    TextFormatting.RED + String.valueOf((remaining + 19L) / 20L) + TextFormatting.RESET));
        }
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Nonnull
    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.BOW;
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack stack = playerIn.getHeldItem(handIn);
        if (ToolHelper.isBroken(stack)) return new ActionResult<>(EnumActionResult.FAIL, stack);
        NBTTagCompound itemTag = stack.getTagCompound();
        if (!worldIn.isRemote && (itemTag == null || !itemTag.hasKey(KEY_ITEM_FUEL))) {
            if (itemTag == null) itemTag = new NBTTagCompound();
            itemTag.setInteger(KEY_ITEM_FUEL, 0);
            itemTag.setInteger(KEY_SHOT_COUNT, 0);
            stack.setTagCompound(itemTag);
        }
        playerIn.setActiveHand(handIn);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase player, int count) {
        if (player instanceof EntityPlayer) {
            EntityPlayer entityPlayer = (EntityPlayer) player;
            if (entityPlayer.isSneaking()) {
                int useTime = this.getMaxItemUseDuration(stack) - count;
                if (useTime % 20 == 0 && useTime > 0) reloadFuel(entityPlayer.world, entityPlayer, stack, true);
            } else {
                int useTime = this.getMaxItemUseDuration(stack) - count;
                int chargeTicks = getChargeTicks(stack);
                if (useTime >= chargeTicks) {
                    EnumHand activeHand = entityPlayer.getActiveHand();
                    entityPlayer.stopActiveHand();
                    entityPlayer.setActiveHand(activeHand);
                }
            }
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World worldIn, EntityLivingBase entityLiving, int timeLeft) {
        if (entityLiving instanceof EntityPlayer && !worldIn.isRemote) {
            EntityPlayer player = (EntityPlayer) entityLiving;
            if (player.isSneaking()) return;
            int useDuration = getMaxItemUseDuration(stack) - timeLeft;
            int chargeTicks = getChargeTicks(stack);
            if (useDuration < chargeTicks) return;
            if (checkOverheat(stack, player)) {
                spawnFailSmoke(worldIn, player);
                return;
            }
            int fuel = getFuel(stack);
            int fuelCost = getFuelCost(stack);
            if (fuel < fuelCost) {
                if (reloadFuel(worldIn, player, stack, false)) {
                    fuel = getFuel(stack);
                }
            }
            if (fuel < fuelCost) {
                player.world.playSound(null, player.posX, player.posY, player.posZ,
                        SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
                spawnFailSmoke(worldIn, player);
                return;
            }
            setFuel(stack, fuel - fuelCost);
            shootRay(worldIn, player, stack);
            incrementShotCount(stack, player);
        }
    }

    private int getChargeTicks(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag != null && toolTag.hasKey(KEY_CHARGE_TIME)) {
            int chargeTicks = toolTag.getInteger(KEY_CHARGE_TIME);
            int lowerBound = CHARGE_TICKS_LOWER_BOUND;
            for (IHeatRayTrait trait : getHeatRayTraits(stack)) {
                lowerBound = Math.min(lowerBound, trait.getMinChargeTicks(stack));
            }
            return Math.max(lowerBound, chargeTicks);
        }
        return 30;
    }

    private static List<IHeatRayTrait> getHeatRayTraits(ItemStack stack) {
        List<IHeatRayTrait> traits = null;
        for (ITrait trait : ToolHelper.getTraits(stack)) {
            if (trait instanceof IHeatRayTrait) {
                if (traits == null) traits = new ArrayList<>();
                traits.add((IHeatRayTrait) trait);
            }
        }
        return traits != null ? traits : Collections.emptyList();
    }

    private float getPowerMultiplier(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag != null && toolTag.hasKey(KEY_POWER_MULTIPLIER)) return toolTag.getFloat(KEY_POWER_MULTIPLIER);
        return 1.0f;
    }

    private int getMaxFuel(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag != null && toolTag.hasKey(KEY_MAX_FUEL)) {
            return toolTag.getInteger(KEY_MAX_FUEL);
        }
        return 10000;
    }

    private void clampFuel(ItemStack stack) {
        int maxFuel = getMaxFuel(stack);
        if (getFuel(stack) > maxFuel) {
            setFuel(stack, maxFuel);
        }
    }

    private int getOverheatThreshold(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag != null && toolTag.hasKey(KEY_HEAT_CAPACITY)) {
            int threshold = toolTag.getInteger(KEY_HEAT_CAPACITY);
            return threshold > 0 ? threshold : 10;
        }
        return 10;
    }

    private float getFuelEfficiency(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag != null && toolTag.hasKey(KEY_FUEL_EFFICIENCY)) return toolTag.getFloat(KEY_FUEL_EFFICIENCY);
        return 1.0f;
    }

    private int getFuelCost(ItemStack stack) {
        float efficiency = Math.max(FuelTankMaterialStats.MIN_EFFICIENCY, getFuelEfficiency(stack));
        return Math.max(1, (int) (BASE_FUEL_PER_SHOT / efficiency));
    }

    private boolean reloadFuel(World world, EntityPlayer player, ItemStack stack, boolean stopHandOnFullOrFail) {
        if (!world.isRemote) {
            clampFuel(stack);
        }
        int currentFuel = getFuel(stack);
        int maxFuel = getMaxFuel(stack);
        if (currentFuel >= maxFuel) {
            if (stopHandOnFullOrFail) player.stopActiveHand();
            return false;
        }
        int gap = maxFuel - currentFuel;
        int bestSlot = -1;
        int bestBurnTime = 0;
        boolean bestFits = false;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack candidate = player.inventory.getStackInSlot(i);
            if (candidate.isEmpty()) continue;
            int burnTime = TileEntityFurnace.getItemBurnTime(candidate);
            if (burnTime <= 0) continue;
            boolean fits = burnTime >= gap;
            if (bestSlot < 0 || (fits && !bestFits)
                    || (fits == bestFits && (fits ? burnTime < bestBurnTime : burnTime > bestBurnTime))) {
                bestSlot = i;
                bestBurnTime = burnTime;
                bestFits = fits;
            }
        }
        if (bestSlot < 0) {
            if (stopHandOnFullOrFail) player.stopActiveHand();
            return false;
        }
        ItemStack invStack = player.inventory.getStackInSlot(bestSlot);
        if (invStack.isEmpty()) {
            if (stopHandOnFullOrFail) player.stopActiveHand();
            return false;
        }
        int newFuel = (int) Math.min((long) currentFuel + bestBurnTime, (long) maxFuel);
        if (!world.isRemote) {
            if (!player.capabilities.isCreativeMode) {
                ItemStack remainder = invStack.copy();
                remainder.shrink(1);
                ItemStack container = invStack.getItem().getContainerItem(invStack);
                if (remainder.isEmpty()) {
                    player.inventory.setInventorySlotContents(bestSlot, container);
                } else {
                    player.inventory.setInventorySlotContents(bestSlot, remainder);
                    if (!container.isEmpty() && !player.inventory.addItemStackToInventory(container)) {
                        player.dropItem(container, false);
                    }
                }
            }
            setFuel(stack, newFuel);
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.8F, 1.2F);
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.FLAME, false,
                        player.posX, player.posY + 0.75D, player.posZ, 8,
                        0.5D, 0.75D, 0.5D, 0.05D);
            }
        }
        if (newFuel >= maxFuel && stopHandOnFullOrFail) {
            player.stopActiveHand();
        }
        return true;
    }

    private void shootRay(World world, EntityPlayer player, ItemStack stack) {
        float beamRadius = TraitDiffraction.onShotFired(stack, world);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0F,
                TraitDiffraction.getSoundPitch(beamRadius));
        List<IHeatRayTrait> heatTraits = getHeatRayTraits(stack);
        int bounceCount = 0;
        for (IHeatRayTrait trait : heatTraits) {
            bounceCount += trait.getRayBounceCount(stack);
        }
        bounceCount = Math.min(bounceCount, MAX_RAY_BOUNCES);
        int scatterCount = 0;
        for (IHeatRayTrait trait : heatTraits) {
            scatterCount += trait.getScatterRayCount(stack);
        }
        scatterCount = Math.min(scatterCount, MAX_RAY_SCATTER);
        float power = getPowerMultiplier(stack);
        float baseDamage = ToolHelper.getActualAttack(stack) + 1f;
        if (scatterCount > 0) baseDamage *= TraitScatter.SCATTER_RAY_DAMAGE;

        int convergeCount = 0;
        for (IHeatRayTrait trait : heatTraits) {
            convergeCount += trait.getConvergeRayCount(stack);
        }
        convergeCount = Math.min(convergeCount, MAX_RAY_CONVERGE);

        List<MessageRayBeams.Segment> beamSegments = new ArrayList<>();
        Set<EntityLivingBase> shotDamaged = Collections.newSetFromMap(new IdentityHashMap<EntityLivingBase, Boolean>());
        Vec3d eyeOrigin = player.getPositionEyes(1.0F);
        Vec3d lookDir = player.getLookVec().normalize();
        Vec3d muzzlePos = getMuzzlePos(player);
        Vec3d aimPoint = findAimPoint(world, player, eyeOrigin, lookDir, beamRadius);
        Vec3d toAim = aimPoint.subtract(muzzlePos);
        Vec3d muzzleDir = toAim.lengthSquared() > 1.0E-4D && toAim.dotProduct(lookDir) > 0.0D
                ? toAim.normalize() : lookDir;
        if (convergeCount > 0) {
            Vec3d forward = muzzleDir;
            Vec3d right = forward.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D));
            right = right.lengthSquared() < 1.0E-4D ? new Vec3d(1.0D, 0.0D, 0.0D) : right.normalize();
            for (int i = 0; i < convergeCount; i++) {
                int sideSign = (i % 2 == 0) ? 1 : -1;
                for (int segIndex = 0; ; segIndex++) {
                    double t0 = segIndex * TraitConverge.WAVE_STEP;
                    if (t0 >= MAX_RANGE) break;
                    double t1 = Math.min(MAX_RANGE, t0 + TraitConverge.WAVE_STEP);
                    Vec3d segStart = TraitConverge.getWavePoint(muzzlePos, forward, right, sideSign, t0);
                    Vec3d segEnd = TraitConverge.getWavePoint(muzzlePos, forward, right, sideSign, t1);
                    Vec3d segDelta = segEnd.subtract(segStart);
                    double segLen = segDelta.length();
                    if (segLen < 0.01D) break;
                    RaySegmentResult result = fireRaySegment(world, player, stack, segStart, segDelta.scale(1.0D / segLen),
                            baseDamage * TraitConverge.CONVERGE_RAY_DAMAGE, power, heatTraits, null, beamRadius, segLen, beamSegments, segIndex == 0, null, shotDamaged);
                    if (!result.reachedEnd) break;
                }
            }
        } else {
            Vec3d segOrigin = muzzlePos;
            Vec3d segDir = muzzleDir;
            for (int bounce = 0; ; bounce++) {
                RaySegmentResult result = fireRaySegment(world, player, stack, segOrigin, segDir, baseDamage, power, heatTraits, null, beamRadius, 0.0D, beamSegments, bounce == 0, null, shotDamaged);
                RayTraceResult hitBlock = result.blockHit;
                if (bounce >= bounceCount || hitBlock == null || hitBlock.typeOfHit != RayTraceResult.Type.BLOCK) break;
                Vec3d normal = new Vec3d(hitBlock.sideHit.getDirectionVec());
                segDir = segDir.subtract(normal.scale(2.0D * segDir.dotProduct(normal))).normalize();
                segOrigin = hitBlock.hitVec.add(normal.scale(RAY_BOUNCE_OFFSET));
            }
        }
        for (int i = 0; i < scatterCount; i++) {
            int side = (i % 2 == 0) ? 1 : -1;
            double cos = Math.cos(side * TraitScatter.SCATTER_RAY_ANGLE);
            double sin = Math.sin(side * TraitScatter.SCATTER_RAY_ANGLE);
            Vec3d spreadDir = new Vec3d(muzzleDir.x * cos - muzzleDir.z * sin, muzzleDir.y, muzzleDir.x * sin + muzzleDir.z * cos).normalize();
            fireRaySegment(world, player, stack, muzzlePos, spreadDir, baseDamage, power,
                    Collections.emptyList(), null, 0.0F, 0.0D, beamSegments, true, null, shotDamaged);
        }
        RayBeamNetwork.sendWorldBeams(beamSegments, world, muzzlePos);
        if (shotDamaged.isEmpty()) {
            float refundRatio = 0.0F;
            for (IHeatRayTrait trait : heatTraits) {
                refundRatio += trait.getMissedShotFuelRefundRatio(stack);
            }
            refundRatio = Math.min(MAX_MISS_FUEL_REFUND_RATIO, refundRatio);
            if (refundRatio > 0.0F) {
                int refund = Math.max(1, Math.round(getFuelCost(stack) * refundRatio));
                setFuel(stack, Math.min(getMaxFuel(stack), getFuel(stack) + refund));
            }
        }
    }

    private static Vec3d getMuzzlePos(EntityPlayer player) {
        Vec3d forward = player.getLookVec().normalize();
        double yawRad = Math.toRadians(player.rotationYaw);
        Vec3d right = new Vec3d(-Math.cos(yawRad), 0.0D, -Math.sin(yawRad));
        Vec3d up = right.crossProduct(forward).normalize();
        EnumHand hand = player.getActiveHand();
        EnumHandSide side = hand == EnumHand.OFF_HAND ? player.getPrimaryHand().opposite() : player.getPrimaryHand();
        double sideSign = side == EnumHandSide.RIGHT ? 1.0D : -1.0D;
        return player.getPositionEyes(1.0F)
                .add(right.scale(MUZZLE_SIDE_OFFSET * sideSign))
                .subtract(up.scale(MUZZLE_DOWN_OFFSET))
                .add(forward.scale(MUZZLE_FORWARD_OFFSET));
    }

    private static Vec3d findAimPoint(World world, EntityPlayer player, Vec3d origin, Vec3d dir, float beamRadius) {
        Vec3d nominalEnd = origin.add(dir.scale(MAX_RANGE));
        RayTraceResult hitBlock = world.rayTraceBlocks(origin, nominalEnd, false, true, false);
        Vec3d rayEnd = hitBlock != null ? hitBlock.hitVec : nominalEnd;
        AxisAlignedBB checkBox = new AxisAlignedBB(origin, rayEnd).grow(0.5D + beamRadius);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, checkBox,
                e -> isValidTarget(player, e, null));
        Vec3d aimPoint = rayEnd;
        double closestSq = origin.squareDistanceTo(rayEnd);
        for (EntityLivingBase target : targets) {
            AxisAlignedBB entityBox = target.getEntityBoundingBox().grow(0.3D + beamRadius);
            RayTraceResult entityHit = entityBox.calculateIntercept(origin, rayEnd);
            if (entityHit == null) continue;
            double distSq = origin.squareDistanceTo(entityHit.hitVec);
            if (distSq < closestSq) {
                closestSq = distSq;
                aimPoint = target.getPositionVector().add(0.0D, target.height * 0.5D, 0.0D);
            }
        }
        return aimPoint;
    }

    private static final class RaySegmentResult {
        final RayTraceResult blockHit;
        final boolean reachedEnd;
        final List<EntityLivingBase> damagedTargets;

        RaySegmentResult(RayTraceResult blockHit, boolean reachedEnd, List<EntityLivingBase> damagedTargets) {
            this.blockHit = blockHit;
            this.reachedEnd = reachedEnd;
            this.damagedTargets = damagedTargets != null ? damagedTargets : Collections.<EntityLivingBase>emptyList();
        }
    }

    private RaySegmentResult fireRaySegment(World world, EntityPlayer player, ItemStack stack,
                                            Vec3d origin, Vec3d dir, float baseDamage, float power,
                                            List<IHeatRayTrait> heatTraits, EntityLivingBase excludedTarget,
                                            float extraRadius, double maxLength,
                                            List<MessageRayBeams.Segment> visuals, boolean muzzleFade,
                                            Set<EntityLivingBase> extraExclusions,
                                            Set<EntityLivingBase> shotDamaged) {
        double limit = maxLength > 0.0D ? Math.min(maxLength, MAX_RANGE) : MAX_RANGE;
        Vec3d nominalEnd = origin.add(dir.scale(limit));
        RayTraceResult hitBlock = world.rayTraceBlocks(origin, nominalEnd, false, true, false);
        Vec3d rayEnd = hitBlock != null ? hitBlock.hitVec : nominalEnd;
        AxisAlignedBB checkBox = new AxisAlignedBB(origin, rayEnd).grow(0.5D + extraRadius);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, checkBox,
                e -> isValidTarget(player, e, excludedTarget) && (extraExclusions == null || !extraExclusions.contains(e)));
        List<EntityLivingBase> hitTargets = new ArrayList<>();
        List<Double> hitDistances = new ArrayList<>();
        List<Vec3d> hitPoints = new ArrayList<>();
        for (EntityLivingBase target : targets) {
            AxisAlignedBB entityBox = target.getEntityBoundingBox().grow(0.3D + extraRadius);
            RayTraceResult entityHit = entityBox.calculateIntercept(origin, rayEnd);
            if (entityHit == null) continue;
            if (extraRadius > 0.0F && !TraitDiffraction.isBeamClear(world, origin, target)) continue;
            double distSq = origin.squareDistanceTo(entityHit.hitVec);
            int insertIdx = 0;
            while (insertIdx < hitDistances.size() && hitDistances.get(insertIdx) <= distSq) insertIdx++;
            hitDistances.add(insertIdx, distSq);
            hitTargets.add(insertIdx, target);
            hitPoints.add(insertIdx, entityHit.hitVec);
        }
        int maxTargets = 1;
        for (IHeatRayTrait trait : heatTraits) {
            maxTargets = Math.max(maxTargets, trait.getMaxRayTargets(stack));
        }
        int hitCount = Math.min(hitTargets.size(), maxTargets);
        Vec3d beamEnd = hitCount > 0 ? hitPoints.get(hitCount - 1) : rayEnd;
        if (extraRadius > 0.0F) {
            TraitDiffraction.spawnWideBeamParticles(world, origin, beamEnd, extraRadius);
        }
        if (visuals != null) {
            visuals.add(new MessageRayBeams.Segment(origin, beamEnd, BEAM_WIDTH, muzzleFade));
        }
        IAttributeInstance attackAttr = player.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        double currentAttack = attackAttr.getAttributeValue();
        List<EntityLivingBase> damagedTargets = new ArrayList<>();
        List<EntityLivingBase> burningDamagedTargets = new ArrayList<>();
        for (int i = 0; i < hitCount; i++) {
            EntityLivingBase target = hitTargets.get(i);
            boolean wasOnFire = target.isBurning();
            float damage = baseDamage * 2.0f * power;
            float decay = 0f;
            for (IHeatRayTrait trait : heatTraits) {
                decay += trait.getRayDamageDecay(stack, i);
            }
            damage *= 1.0f - Math.min(MAX_RAY_DAMAGE_DECAY, decay);
            float cooldown = player.getCooledAttackStrength(0.5F);
            float cooldownFactor = 0.2F + cooldown * cooldown * 0.8F;
            float modifierAmount = (float)(damage / cooldownFactor - currentAttack);
            AttributeModifier damageMod = new AttributeModifier(DAMAGE_BONUS_UUID, "HeatRay damage bonus", modifierAmount, 0);
            attackAttr.removeModifier(damageMod);
            attackAttr.applyModifier(damageMod);
            boolean attacked;
            try {
                attacked = ToolHelper.attackEntity(stack, this, player, target);
            } finally {
                attackAttr.removeModifier(damageMod);
            }
            if (!attacked) continue;
            target.setFire(4);
            damagedTargets.add(target);
            if (wasOnFire) burningDamagedTargets.add(target);
            if (shotDamaged != null) shotDamaged.add(target);
            world.playSound(null, target.posX, target.posY, target.posZ,
                    SoundEvents.ENTITY_PLAYER_HURT_ON_FIRE, SoundCategory.PLAYERS, 0.7F, 0.9F);
        }
        int leapCount = 0;
        for (IHeatRayTrait trait : heatTraits) {
            leapCount += trait.getRayLeapCount(stack);
        }
        leapCount = Math.min(leapCount, MAX_RAY_LEAPS);
        if (leapCount > 0 && !burningDamagedTargets.isEmpty() && !world.isRemote) {
            Set<EntityLivingBase> excluded = shotDamaged != null
                    ? shotDamaged
                    : Collections.newSetFromMap(new IdentityHashMap<EntityLivingBase, Boolean>());
            excluded.addAll(damagedTargets);
            List<EntityLivingBase> sourcePool = burningDamagedTargets;
            for (int leap = 0; leap < leapCount && !sourcePool.isEmpty(); leap++) {
                EntityLivingBase source = sourcePool.get(sourcePool.size() - 1);
                if (source == null || source.getEntityBoundingBox() == null) break;
                EntityLivingBase leapTarget = findWildfireLeapTarget(world, player, source, excluded);
                if (leapTarget == null) break;
                Vec3d leapOrigin = source.getPositionVector().add(0.0D, source.height * 0.5D, 0.0D);
                Vec3d leapDelta = leapTarget.getPositionVector().add(0.0D, leapTarget.height * 0.5D, 0.0D).subtract(leapOrigin);
                double leapDistSq = leapDelta.lengthSquared();
                if (leapDistSq < 1.0E-4D) break;
                double leapDist = Math.sqrt(leapDistSq);
                RaySegmentResult leapResult = fireRaySegment(world, player, stack, leapOrigin, leapDelta.scale(1.0D / leapDist),
                        baseDamage * TraitWildfire.getLeapDamageFactor(leap), power, Collections.emptyList(), source,
                        0.0F, leapDist + 1.0D, visuals, false, excluded, excluded);
                sourcePool = leapResult.damagedTargets;
            }
        }
        return new RaySegmentResult(hitCount > 0 ? null : hitBlock, hitBlock == null && hitCount == 0, damagedTargets);
    }

    private static EntityLivingBase findWildfireLeapTarget(World world, EntityPlayer player, EntityLivingBase source,
                                                           Set<EntityLivingBase> excluded) {
        if (world == null || player == null || source == null || source.getEntityBoundingBox() == null) return null;
        double maxLeapDistSq = TraitWildfire.LEAP_RANGE * TraitWildfire.LEAP_RANGE;
        List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class,
                source.getEntityBoundingBox().grow(TraitWildfire.LEAP_RANGE),
                e -> e != source && (excluded == null || !excluded.contains(e)) && isValidTarget(player, e, source));
        EntityLivingBase leapTarget = null;
        double nearestSq = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            if (candidate == null) continue;
            double distSq = source.getDistanceSq(candidate);
            if (distSq < nearestSq && distSq <= maxLeapDistSq) {
                nearestSq = distSq;
                leapTarget = candidate;
            }
        }
        return leapTarget;
    }

    private static boolean isValidTarget(EntityPlayer player, EntityLivingBase target, EntityLivingBase excluded) {
        if (target == player || target == excluded || !target.isEntityAlive() || !target.canBeAttackedWithItem()) return false;
        if (target instanceof EntityPlayer && (((EntityPlayer) target).isSpectator()
                || !player.canAttackPlayer((EntityPlayer) target))) return false;
        return !(target instanceof EntityTameable && ((EntityTameable) target).getOwner() == player);
    }

    private void spawnFailSmoke(World world, EntityPlayer player) {
        if (!(world instanceof WorldServer)) return;
        WorldServer server = (WorldServer) world;
        Vec3d muzzlePos = getMuzzlePos(player);
        server.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, false,
                muzzlePos.x, muzzlePos.y, muzzlePos.z, 4,
                0.25D, 0.25D, 0.25D, 0.02D);
    }

    private boolean checkOverheat(ItemStack stack, EntityPlayer player) {
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) return false;
        long overheatEnd = itemTag.getLong(KEY_OVERHEAT_END);
        long currentTime = player.world.getTotalWorldTime();
        if (overheatEnd - currentTime > 200L) {
            itemTag.removeTag(KEY_OVERHEAT_END);
            setShotCount(stack, 0);
            return false;
        }
        if (currentTime < overheatEnd) return true;
        if (itemTag.hasKey(KEY_OVERHEAT_END)) {
            itemTag.removeTag(KEY_OVERHEAT_END);
            setShotCount(stack, 0);
        }
        return false;
    }

    private void incrementShotCount(ItemStack stack, EntityPlayer player) {
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) itemTag = new NBTTagCompound();
        int shots = itemTag.getInteger(KEY_SHOT_COUNT);
        shots++;
        int threshold = getOverheatThreshold(stack);
        if (shots >= threshold) {
            int reduction = 0;
            for (IHeatRayTrait trait : getHeatRayTraits(stack)) {
                reduction += trait.getOverheatCooldownReduction(stack);
            }
            long cooldown = Math.max(MIN_OVERHEAT_TICKS, BASE_OVERHEAT_TICKS - reduction);
            itemTag.setLong(KEY_OVERHEAT_END, player.world.getTotalWorldTime() + cooldown);
            itemTag.setInteger(KEY_SHOT_COUNT, 0);
            player.world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 0.5F);
            if (player.world instanceof WorldServer) {
                ((WorldServer) player.world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, false,
                        player.posX, player.posY + 0.75D, player.posZ, 8, 0.5D, 0.75D, 0.5D, 0.1D);
            }
        } else {
            itemTag.setInteger(KEY_SHOT_COUNT, shots);
        }
        stack.setTagCompound(itemTag);
    }

    private void setShotCount(ItemStack stack, int count) {
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) itemTag = new NBTTagCompound();
        itemTag.setInteger(KEY_SHOT_COUNT, count);
        stack.setTagCompound(itemTag);
    }

    private int getFuel(ItemStack stack) {
        NBTTagCompound itemTag = stack.getTagCompound();
        return itemTag != null ? itemTag.getInteger(KEY_ITEM_FUEL) : 0;
    }

    private void setFuel(ItemStack stack, int fuel) {
        NBTTagCompound itemTag = stack.getTagCompound();
        if (itemTag == null) itemTag = new NBTTagCompound();
        itemTag.setInteger(KEY_ITEM_FUEL, fuel);
        stack.setTagCompound(itemTag);
    }

    @Override
    public float damagePotential() {
        return 1.0f;
    }

    @Override
    public double attackSpeed() {
        return 1.0d;
    }

    @Override
    public ToolNBT buildTagData(List<Material> materials) {
        ToolNBT data = buildDefaultTag(materials);
        data.attack += 1f;
        NBTTagCompound tag = data.get();
        if (materials.size() > 2) {
            Material fuelMat = materials.get(2);
            FuelTankMaterialStats fuelStats = fuelMat.getStatsOrUnknown(FuelTankPartType.FUEL_TANK);
            if (fuelStats != FuelTankMaterialStats.UNKNOWN) {
                tag.setInteger(KEY_MAX_FUEL, fuelStats.maxFuel);
                tag.setInteger(KEY_HEAT_CAPACITY, fuelStats.heatCapacity);
                tag.setFloat(KEY_FUEL_EFFICIENCY, fuelStats.efficiency);
            }
        }
        if (materials.size() > 3) {
            Material emitterMat = materials.get(3);
            HeatRayEmitterMaterialStats emitterStats = emitterMat.getStatsOrUnknown(HeatRayEmitterPartType.HEAT_RAY_EMITTER);
            if (emitterStats != HeatRayEmitterMaterialStats.UNKNOWN) {
                int chargeTicks = Math.max(10, (int)(emitterStats.chargeTime * 20));
                tag.setInteger(KEY_CHARGE_TIME, chargeTicks);
                tag.setFloat(KEY_POWER_MULTIPLIER, emitterStats.power);
            }
        }
        if (!tag.hasKey(KEY_MAX_FUEL)) tag.setInteger(KEY_MAX_FUEL, 10000);
        if (!tag.hasKey(KEY_HEAT_CAPACITY)) tag.setInteger(KEY_HEAT_CAPACITY, 10);
        if (!tag.hasKey(KEY_FUEL_EFFICIENCY)) tag.setFloat(KEY_FUEL_EFFICIENCY, 1.0f);
        if (!tag.hasKey(KEY_CHARGE_TIME)) tag.setInteger(KEY_CHARGE_TIME, 30);
        if (!tag.hasKey(KEY_POWER_MULTIPLIER)) tag.setFloat(KEY_POWER_MULTIPLIER, 1.0f);
        return new ToolNBT(tag);
    }
}