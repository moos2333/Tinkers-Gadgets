package com.npstra.tinkersgadgets.compat.tconstruct.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.IProjectileTrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.Boomerang;
import com.npstra.tinkersgadgets.compat.tconstruct.modifiers.ModBouncy;
import com.npstra.tinkersgadgets.compat.tconstruct.modifiers.ModEfficiency;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.IBoomerangTrait;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class EntityBoomerang extends EntityProjectileBase {

    private static final int MAX_ALIVE = 600;
    private static final double BASE_RETURN_SPEED = 0.45D;
    private static final double MAX_DISTANCE_BASE = 16.0D;
    private static final double SLOW_START_FACTOR = 0.75D;
    private static final double MIN_SPEED_FACTOR = 0.5D;
    private static final double SPLIT_SPEED_FACTOR = 0.7D;
    private static final double SPLIT_ANGLE_DEG = 22.5D;
    private static final double BOUNCE_SEARCH_RADIUS = 9.0D;
    private static final double BOUNCE_SEARCH_HEIGHT = 5.0D;
    private static final int STUCK_TIMEOUT = 60;
    private static final double RETURN_DIST_THRESHOLD = 1.2D;
    private static final double STUCK_SPEED_THRESHOLD = 0.1D;
    private static final double STUCK_DIST_THRESHOLD = 2.0D;
    private static final double STALL_SPEED_THRESHOLD = 0.05D;
    private static final float SPLIT_DAMAGE_RATIO = 0.5f;
    private static final double SPLIT_SEARCH_RADIUS = 3.0D;

    private static final int DURABILITY_PER_AMMO = 10;
    private static final float REFUND_CHANCE_PER_LEVEL = 0.25f;

    private boolean returning;
    private boolean split;
    private double totalDistanceTraveled;
    private double initialSpeed;
    private int stuckTicks;
    private String toolId = "";
    private boolean consumedAmmo;
    private UUID shooterUuid;
    private int orphanTicks;
    private UUID redirectTargetId;

    private boolean piercing;
    private int pierceCount;
    private int bounceCount;
    private int initialBounceCount;
    private int wallBounceCount;
    private final Set<UUID> hitEntities = new HashSet<>();
    private boolean interactUsed;

    private int returnHitsLeft;

    private List<IBoomerangTrait> boomerangTraits;

    public EntityBoomerang(World world) {
        super(world);
    }

    public EntityBoomerang(World world, EntityPlayer player, float speed, float inaccuracy, float power, ItemStack stack, ItemStack launchingStack) {
        super(world, player, speed, inaccuracy, power, stack, launchingStack);
        setSize(0.3f, 0.1f);
        pickupStatus = PickupStatus.ALLOWED;
        this.initialSpeed = speed;
        this.shooterUuid = player.getUniqueID();
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag.hasKey(ModBouncy.KEY_WALL_BOUNCES)) {
            this.wallBounceCount = Math.max(0, toolTag.getInteger(ModBouncy.KEY_WALL_BOUNCES));
        }
    }

    public void setPiercing(boolean piercing) { this.piercing = piercing; }
    public void setPierceCount(int count) { this.pierceCount = count; }
    public void setBounceCount(int count) {
        this.bounceCount = count;
        this.initialBounceCount = count;
    }
    public boolean hasSplit() { return split; }
    public void setToolId(String id) { this.toolId = id; }
    public void setConsumedAmmo(boolean value) { this.consumedAmmo = value; }
    public int getBounceCount() { return this.bounceCount; }
    public int getInitialBounceCount() { return this.initialBounceCount; }
    public void decrementBounceCount() { this.bounceCount--; }
    public void setWallBounceCount(int count) {
        this.wallBounceCount = count;
    }
    public int getWallBounceCount() { return this.wallBounceCount; }
    public void decrementWallBounceCount() { this.wallBounceCount--; }
    public void resetBounceDistance() { this.totalDistanceTraveled = 0.0D; }
    public void resetStuckTicks() { this.stuckTicks = 0; }
    public boolean isReturning() { return this.returning; }
    public boolean isPiercing() { return this.piercing; }
    public int getPierceCount() { return this.pierceCount; }
    public void decrementPierceCount() { this.pierceCount--; }
    public boolean hasInteracted() { return this.interactUsed; }
    public void markInteracted() { this.interactUsed = true; }
    public EntityPlayer getShooterPlayer() {
        return shootingEntity instanceof EntityPlayer ? (EntityPlayer) shootingEntity : null;
    }

    private List<IBoomerangTrait> getBoomerangTraits() {
        if (boomerangTraits == null) {
            List<IBoomerangTrait> list = new ArrayList<>();
            for (IProjectileTrait trait : tinkerProjectile.getProjectileTraits()) {
                if (trait instanceof IBoomerangTrait) {
                    list.add((IBoomerangTrait) trait);
                }
            }
            list.sort(Comparator.comparingInt(IBoomerangTrait::getBoomerangPriority));
            boomerangTraits = list;
        }
        return boomerangTraits;
    }

    private void beginReturn() {
        if (returning) return;
        hitEntities.clear();
        returning = true;
        inGround = false;
        arrowShake = 0;
        ticksInGround = 0;
        returnHitsLeft = piercing ? Math.max(1, pierceCount) : 1;
    }

    private double getCurrentSpeed() {
        return Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
    }

    private Vec3d getShooterTargetPos() {
        return new Vec3d(shootingEntity.posX, shootingEntity.posY + shootingEntity.getEyeHeight(), shootingEntity.posZ);
    }

    private List<String> getMaterialIds(ItemStack toolStack) {
        NBTTagCompound root = TagUtil.getTagSafe(toolStack);
        NBTTagList materialsTagList = TagUtil.getBaseMaterialsTagList(root);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < materialsTagList.tagCount(); i++) {
            String id = materialsTagList.getStringTagAt(i);
            if (id != null && !id.isEmpty()) ids.add(id);
        }
        if (ids.size() < 3) {
            NBTTagCompound toolTag = TagUtil.getToolTag(root);
            String mat0 = toolTag.getString("Material0");
            String mat1 = toolTag.getString("Material1");
            String mat2 = toolTag.getString("Material2");
            if (!mat0.isEmpty() && !mat1.isEmpty() && !mat2.isEmpty()) {
                ids.clear();
                ids.add(mat0);
                ids.add(mat1);
                ids.add(mat2);
            }
        }
        while (ids.size() < 3) ids.add("wood");
        return ids;
    }

    public void split(EntityLivingBase target) {
        if (split || world.isRemote) return;
        EntityPlayer shooter = getShooterPlayer();
        if (shooter == null) {
            setDead();
            return;
        }
        split = true;
        ItemStack toolStack = tinkerProjectile.getItemStack();
        if (toolStack.isEmpty() || !(toolStack.getItem() instanceof ToolCore)) {
            setDead();
            return;
        }
        List<String> materialIds = getMaterialIds(toolStack);
        String blade1Id = materialIds.get(0);
        String blade2Id = materialIds.get(2);
        ItemStack renderStack1 = new ItemStack(TinkerTools.knifeBlade);
        ItemStack renderStack2 = new ItemStack(TinkerTools.knifeBlade);
        NBTTagCompound tag1 = new NBTTagCompound();
        tag1.setString("Material", blade1Id);
        renderStack1.setTagCompound(tag1);
        NBTTagCompound tag2 = new NBTTagCompound();
        tag2.setString("Material", blade2Id);
        renderStack2.setTagCompound(tag2);
        ItemStack[] renderStacks = new ItemStack[]{renderStack1, renderStack2};
        Vec3d forward = new Vec3d(motionX, motionY, motionZ).normalize();
        double speed = getCurrentSpeed() * SPLIT_SPEED_FACTOR;
        double angle = Math.toRadians(SPLIT_ANGLE_DEG);
        Vec3d rightDir = forward.rotateYaw((float) angle);
        Vec3d leftDir = forward.rotateYaw((float) -angle);

        AxisAlignedBB searchBox = new AxisAlignedBB(
                posX - SPLIT_SEARCH_RADIUS, posY - SPLIT_SEARCH_RADIUS, posZ - SPLIT_SEARCH_RADIUS,
                posX + SPLIT_SEARCH_RADIUS, posY + SPLIT_SEARCH_RADIUS, posZ + SPLIT_SEARCH_RADIUS);
        List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, searchBox,
                e -> isValidAutoTarget(e, target));

        EntityLivingBase rightTarget = null;
        EntityLivingBase leftTarget = null;
        double rightDistSq = Double.MAX_VALUE;
        double leftDistSq = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            double dx = candidate.posX - posX;
            double dz = candidate.posZ - posZ;
            double cross = forward.x * dz - forward.z * dx;
            double distSq = dx * dx + dz * dz;
            if (cross > 0) {
                if (distSq < rightDistSq) {
                    rightDistSq = distSq;
                    rightTarget = candidate;
                }
            } else if (cross < 0) {
                if (distSq < leftDistSq) {
                    leftDistSq = distSq;
                    leftTarget = candidate;
                }
            }
        }

        Vec3d rightFinal = rightTarget == null ? rightDir : new Vec3d(
                rightTarget.posX - posX,
                rightTarget.posY + rightTarget.height * 0.5 - posY,
                rightTarget.posZ - posZ
        ).normalize();

        Vec3d leftFinal = leftTarget == null ? leftDir : new Vec3d(
                leftTarget.posX - posX,
                leftTarget.posY + leftTarget.height * 0.5 - posY,
                leftTarget.posZ - posZ
        ).normalize();

        Vec3d[] directions = new Vec3d[]{rightFinal, leftFinal};
        float damage = (float) (ToolHelper.getActualDamage(toolStack, shooter) * SPLIT_DAMAGE_RATIO);
        List<IBoomerangTrait> traits = getBoomerangTraits();
        for (int i = 0; i < 2; i++) {
            Vec3d dir = directions[i];
            EntityBoomerangShard shard = new EntityBoomerangShard(world, shooter, (float) speed, 0.0f, damage, toolStack, renderStacks[i], target.getUniqueID());
            shard.setToolId(this.toolId);
            shard.setPosition(posX, posY, posZ);
            shard.motionX = dir.x * speed;
            shard.motionY = dir.y * speed;
            shard.motionZ = dir.z * speed;
            shard.rotationYaw = (float) (MathHelper.atan2(dir.z, dir.x) * (180D / Math.PI)) - 90.0F;
            shard.rotationPitch = (float) (-MathHelper.atan2(dir.y, MathHelper.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180D / Math.PI));
            for (IBoomerangTrait trait : traits) {
                trait.onBoomerangShardCreated(this, shard);
            }
            world.spawnEntity(shard);
        }
        setDead();
    }

    @Override
    protected void init() {
        bounceOnNoDamage = false;
    }

    @Override
    protected ItemStack getArrowStack() {
        return tinkerProjectile.getItemStack();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;

        double deltaX = posX - prevPosX;
        double deltaY = posY - prevPosY;
        double deltaZ = posZ - prevPosZ;
        totalDistanceTraveled += Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);

        if (!world.isRemote) {
            resolveShooter();
            for (IBoomerangTrait trait : getBoomerangTraits()) {
                trait.onBoomerangUpdate(this, world);
            }
            if (isDead) return;
        }

        double maxDistance = MAX_DISTANCE_BASE * Math.min(1.0D, initialSpeed / 1.8D);
        double slowStartDistance = maxDistance * SLOW_START_FACTOR;

        if (!returning) {
            if (totalDistanceTraveled >= maxDistance) {
                beginReturn();
            } else if (getCurrentSpeed() < STALL_SPEED_THRESHOLD) {
                beginReturn();
            } else if (totalDistanceTraveled > slowStartDistance) {
                double progress = (totalDistanceTraveled - slowStartDistance) / (maxDistance - slowStartDistance);
                double speedMultiplier = 1.0D - progress * (1.0D - MIN_SPEED_FACTOR);
                motionX *= speedMultiplier;
                motionY *= speedMultiplier;
                motionZ *= speedMultiplier;
            }
        }

        if (returning) {
            if (shootingEntity != null && shootingEntity.world == this.world && shootingEntity.isEntityAlive()) {
                orphanTicks = 0;
                returnToShooter();
                if (isDead) return;
                double dist = getDistance(shootingEntity);
                double speed = getCurrentSpeed();
                if (speed < STUCK_SPEED_THRESHOLD && dist > STUCK_DIST_THRESHOLD) {
                    stuckTicks++;
                    if (stuckTicks > STUCK_TIMEOUT) setDead();
                } else {
                    stuckTicks = 0;
                }
            } else {
                if (++orphanTicks > STUCK_TIMEOUT) setDead();
            }
        }

        if (ticksExisted > MAX_ALIVE) setDead();
    }

    private void resolveShooter() {
        if (shootingEntity != null || shooterUuid == null) return;
        EntityPlayer player = world.getPlayerEntityByUUID(shooterUuid);
        if (player != null) {
            shootingEntity = player;
        } else if (++orphanTicks > STUCK_TIMEOUT) {
            shooterUuid = null;
        }
    }

    private void returnToShooter() {
        Vec3d targetPos = getShooterTargetPos();
        Vec3d delta = targetPos.subtract(new Vec3d(posX, posY, posZ));
        double dist = delta.length();
        if (dist > RETURN_DIST_THRESHOLD) {
            Vec3d dir = delta.normalize();
            double desiredSpeed = Math.max(BASE_RETURN_SPEED, initialSpeed * 0.6D);
            double smoothFactor = 0.3D;
            motionX += (dir.x * desiredSpeed - motionX) * smoothFactor;
            motionY += (dir.y * desiredSpeed - motionY) * smoothFactor;
            motionZ += (dir.z * desiredSpeed - motionZ) * smoothFactor;
        } else {
            if (!world.isRemote && shootingEntity instanceof EntityPlayer) {
                tryRefundAmmo((EntityPlayer) shootingEntity);
            }
            setDead();
        }
    }

    private void tryRefundAmmo(EntityPlayer player) {
        if (!consumedAmmo) return;
        ItemStack stack = player.getHeldItemMainhand();
        if (!isMatchingBoomerang(stack)) {
            stack = player.getHeldItemOffhand();
            if (!isMatchingBoomerang(stack)) return;
        }
        int level = TagUtil.getToolTag(stack).getInteger(ModEfficiency.KEY_EFFICIENCY_LEVEL);
        if (level <= 0) return;
        if (rand.nextFloat() >= level * REFUND_CHANCE_PER_LEVEL) return;
        int dmg = stack.getItemDamage();
        if (dmg < DURABILITY_PER_AMMO) return;
        stack.setItemDamage(dmg - DURABILITY_PER_AMMO);
    }

    private boolean isMatchingBoomerang(ItemStack stack) {
        if (!(stack.getItem() instanceof Boomerang)) return false;
        if (toolId.isEmpty()) return true;
        return toolId.equals(Boomerang.getToolId(stack));
    }

    @Override
    public void onHitBlock(RayTraceResult raytraceResult) {
        for (IBoomerangTrait trait : getBoomerangTraits()) {
            if (trait.onBoomerangHitBlock(this, raytraceResult)) return;
        }
        if (!returning && wallBounceCount > 0) {
            bounceOffBlock(raytraceResult);
            return;
        }
        beginReturn();
    }

    private void bounceOffBlock(RayTraceResult hit) {
        if (hit.sideHit == null) {
            beginReturn();
            return;
        }
        switch (hit.sideHit.getAxis()) {
            case X:
                motionX = -motionX;
                break;
            case Y:
                motionY = -motionY;
                break;
            case Z:
                motionZ = -motionZ;
                break;
        }
        wallBounceCount--;
        resetBounceDistance();
        resetStuckTicks();
        if (!world.isRemote) {
            playSound(SoundEvents.ENTITY_SMALL_SLIME_SQUISH, 0.6F, 1.0F);
        }
    }

    @Override
    public void onHitEntity(RayTraceResult raytraceResult) {
        Entity entityHit = raytraceResult.entityHit;

        if (entityHit == shootingEntity) {
            if (!world.isRemote && shootingEntity instanceof EntityPlayer) {
                tryRefundAmmo((EntityPlayer) shootingEntity);
            }
            setDead();
            return;
        }

        if (returning) {
            if (returnHitsLeft > 0 && entityHit != shootingEntity) {
                boolean oldBounce = this.bounceOnNoDamage;
                this.bounceOnNoDamage = true;
                try {
                    super.onHitEntity(raytraceResult);
                } finally {
                    this.bounceOnNoDamage = oldBounce;
                }
                returnHitsLeft--;
            }
            return;
        }

        for (IBoomerangTrait trait : getBoomerangTraits()) {
            if (trait.onBoomerangHitEntity(this, entityHit)) return;
        }

        boolean allowRehit = redirectTargetId != null && entityHit.getUniqueID().equals(redirectTargetId);
        if (!allowRehit && hitEntities.contains(entityHit.getUniqueID())) return;

        redirectTargetId = null;
        hitEntities.add(entityHit.getUniqueID());
        if (allowRehit && entityHit instanceof EntityLivingBase) {
            entityHit.hurtResistantTime = 0;
        }

        Vec3d savedMotion = new Vec3d(motionX, motionY, motionZ);
        super.onHitEntity(raytraceResult);

        for (IBoomerangTrait trait : getBoomerangTraits()) {
            if (trait.onBoomerangAfterHitEntity(this, entityHit, savedMotion)) return;
        }

        beginReturn();
        redirectSpeedToShooter();
    }

    private void redirectSpeedToShooter() {
        if (shootingEntity != null) {
            Vec3d targetPos = getShooterTargetPos();
            double dx = targetPos.x - posX;
            double dy = targetPos.y - posY;
            double dz = targetPos.z - posZ;
            double dist = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > 0.1D) {
                double currentSpeed = getCurrentSpeed();
                motionX = dx / dist * currentSpeed;
                motionY = dy / dist * currentSpeed;
                motionZ = dz / dist * currentSpeed;
            }
        }
        stuckTicks = 0;
    }

    private boolean isValidAutoTarget(EntityLivingBase candidate, Entity excluded) {
        if (candidate == null || candidate == excluded || candidate == shootingEntity
                || !candidate.isEntityAlive() || !candidate.canBeAttackedWithItem()
                || candidate instanceof EntityArmorStand) {
            return false;
        }
        if (candidate instanceof EntityTameable && ((EntityTameable) candidate).getOwner() == shootingEntity) {
            return false;
        }
        if (candidate instanceof EntityPlayer && shootingEntity instanceof EntityPlayer) {
            EntityPlayer targetPlayer = (EntityPlayer) candidate;
            EntityPlayer shooterPlayer = (EntityPlayer) shootingEntity;
            if (targetPlayer.isSpectator() || !shooterPlayer.canAttackPlayer(targetPlayer)) {
                return false;
            }
        }
        return true;
    }

    public EntityLivingBase findNextBounceTarget(Entity currentHit) {
        AxisAlignedBB searchBox = new AxisAlignedBB(posX - BOUNCE_SEARCH_RADIUS, posY - BOUNCE_SEARCH_HEIGHT, posZ - BOUNCE_SEARCH_RADIUS,
                posX + BOUNCE_SEARCH_RADIUS, posY + BOUNCE_SEARCH_HEIGHT, posZ + BOUNCE_SEARCH_RADIUS);
        List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, searchBox,
                e -> isValidAutoTarget(e, currentHit));
        if (candidates.isEmpty()) return null;

        EntityLivingBase fresh = null;
        EntityLivingBase repeated = null;
        double freshDist = Double.MAX_VALUE;
        double repeatedDist = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            double dist = candidate.getDistanceSq(currentHit);
            if (hitEntities.contains(candidate.getUniqueID())) {
                if (dist < repeatedDist) {
                    repeatedDist = dist;
                    repeated = candidate;
                }
            } else if (dist < freshDist) {
                freshDist = dist;
                fresh = candidate;
            }
        }
        return fresh != null ? fresh : repeated;
    }

    public void redirectToTarget(Entity target) {
        redirectTargetId = target.getUniqueID();
        double dx = target.posX - posX;
        double dy = (target.posY + target.height / 2) - posY;
        double dz = target.posZ - posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > 0.1D) {
            double speed = getCurrentSpeed();
            motionX = dx / dist * speed;
            motionY = dy / dist * speed;
            motionZ = dz / dist * speed;
        }
    }

    @Override
    protected void onEntityHit(Entity entityHit) {}

    @Override
    public double getGravity() { return 0.0D; }

    @Override
    public double getSlowdown() { return 0.0D; }

    @Nullable
    @Override
    protected Entity findEntityOnPath(Vec3d start, Vec3d end) {
        if (returning) {
            if (returnHitsLeft <= 0) return null;
            return super.findEntityOnPath(start, end);
        }
        if (piercing && pierceCount <= 0) return null;
        return super.findEntityOnPath(start, end);
    }

    @Override
    public void setDead() {
        if (!world.isRemote && !toolId.isEmpty()) {
            Boomerang.removeActiveBoomerang(toolId, this);
        }
        super.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setBoolean("TG_Returning", returning);
        compound.setBoolean("TG_Split", split);
        compound.setBoolean("TG_Piercing", piercing);
        compound.setInteger("TG_PierceCount", pierceCount);
        compound.setInteger("TG_BounceCount", bounceCount);
        compound.setInteger("TG_InitBounce", initialBounceCount);
        compound.setInteger("TG_WallBounce", wallBounceCount);
        compound.setDouble("TG_TotalDist", totalDistanceTraveled);
        compound.setDouble("TG_InitSpeed", initialSpeed);
        compound.setString("TG_ToolId", toolId);
        compound.setBoolean("TG_ConsumedAmmo", consumedAmmo);
        if (shooterUuid != null) {
            compound.setUniqueId("TG_Shooter", shooterUuid);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        returning = compound.getBoolean("TG_Returning");
        split = compound.getBoolean("TG_Split");
        piercing = compound.getBoolean("TG_Piercing");
        pierceCount = compound.getInteger("TG_PierceCount");
        bounceCount = compound.getInteger("TG_BounceCount");
        initialBounceCount = compound.getInteger("TG_InitBounce");
        wallBounceCount = compound.getInteger("TG_WallBounce");
        totalDistanceTraveled = compound.getDouble("TG_TotalDist");
        initialSpeed = compound.getDouble("TG_InitSpeed");
        toolId = compound.getString("TG_ToolId");
        consumedAmmo = compound.getBoolean("TG_ConsumedAmmo");
        if (compound.hasUniqueId("TG_Shooter")) {
            shooterUuid = compound.getUniqueId("TG_Shooter");
        }
        if (world != null && !world.isRemote && !toolId.isEmpty()) {
            Boomerang.addActiveBoomerang(toolId, this);
        }
    }

    @Override
    public void onRemovedFromWorld() {
        if (world != null && !world.isRemote && !toolId.isEmpty()) {
            Boomerang.removeActiveBoomerang(toolId, this);
        }
        super.onRemovedFromWorld();
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeBoolean(returning);
        data.writeBoolean(piercing);
        data.writeInt(pierceCount);
        data.writeInt(bounceCount);
        data.writeInt(wallBounceCount);
        data.writeBoolean(split);
        data.writeDouble(totalDistanceTraveled);
        data.writeDouble(initialSpeed);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        returning = data.readBoolean();
        piercing = data.readBoolean();
        pierceCount = data.readInt();
        bounceCount = data.readInt();
        wallBounceCount = data.readInt();
        split = data.readBoolean();
        totalDistanceTraveled = data.readDouble();
        initialSpeed = data.readDouble();
    }

    @Override
    protected void playHitEntitySound() {
        if (world.isRemote) return;
        this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));
    }
}