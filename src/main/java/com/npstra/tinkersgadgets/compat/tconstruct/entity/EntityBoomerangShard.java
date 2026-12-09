package com.npstra.tinkersgadgets.compat.tconstruct.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.Boomerang;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class EntityBoomerangShard extends EntityProjectileBase {

    private static final int MAX_ALIVE = 300;
    private static final double BASE_RETURN_SPEED = 0.4D;
    private static final double SMOOTH_FACTOR = 0.4D;
    private static final double MAX_DISTANCE_BASE = 8.0D;
    private static final double SLOW_START_FACTOR = 0.75D;
    private static final double MIN_SPEED_FACTOR = 0.5D;
    private static final double STATIC_SPEED_THRESHOLD = 0.05D;
    private static final int STATIC_TIMEOUT = 40;
    private static final double STUCK_SPEED_THRESHOLD = 0.1D;
    private static final double STUCK_DIST_THRESHOLD = 2.0D;
    private static final int STUCK_TIMEOUT = 60;
    private static final int RETURN_TIMEOUT = 100;
    private static final double RETURN_DIST_THRESHOLD = 1.2D;
    private static final double RETURN_SPEED_MULTIPLIER = 0.5D;
    private static final double PIERCING_SPEED_REDUCTION = 0.95D;
    private static final double PIERCING_MIN_SPEED = 0.25D;

    private boolean returning;
    private ItemStack renderStack = ItemStack.EMPTY;
    private String toolId = "";
    private UUID ignoreEntityId;
    private final Set<UUID> hitEntities = new HashSet<>();
    private int stuckTicks;
    private int staticTicks;
    private double totalDistanceTraveled;
    private double initialSpeed;

    private boolean piercing;
    private int pierceCount;
    private UUID shooterUuid;
    private int orphanTicks;

    public EntityBoomerangShard(World world) {
        super(world);
        setSize(0.3f, 0.1f);
    }

    public EntityBoomerangShard(World world, EntityPlayer shooter, float speed, float inaccuracy, float damage, ItemStack damageStack, ItemStack renderStack, UUID ignoreId) {
        super(world, shooter, speed, inaccuracy, 1.0f, damageStack.copy(), ItemStack.EMPTY);
        this.renderStack = renderStack.isEmpty() ? new ItemStack(Items.STICK) : renderStack.copy();
        this.ignoreEntityId = ignoreId;
        this.shooterUuid = shooter.getUniqueID();
        pickupStatus = PickupStatus.ALLOWED;
        setDamage(damage);
        this.initialSpeed = speed;
    }

    public void setToolId(String id) { this.toolId = id; }
    public void setPiercing(boolean piercing) { this.piercing = piercing; }
    public void setPierceCount(int count) { this.pierceCount = count; }

    private double getCurrentSpeed() {
        return Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
    }

    private Vec3d getShooterTargetPos() {
        return new Vec3d(shootingEntity.posX, shootingEntity.posY + shootingEntity.getEyeHeight(), shootingEntity.posZ);
    }

    private EntityDamageSource buildDamageSource() {
        Entity source = shootingEntity != null ? shootingEntity : this;
        return (EntityDamageSource) new EntityDamageSource("arrow", source).setProjectile();
    }

    private void applyShardDamage(EntityLivingBase target) {
        float dmg = (float) this.damage;
        if (dmg <= 0.0F) return;
        target.attackEntityFrom(buildDamageSource(), dmg);
    }

    @Override
    protected void init() {
        bounceOnNoDamage = false;
    }

    @Override
    public ItemStack getArrowStack() {
        return renderStack;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (!world.isRemote) resolveShooter();

        double deltaX = posX - prevPosX;
        double deltaY = posY - prevPosY;
        double deltaZ = posZ - prevPosZ;
        totalDistanceTraveled += Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);

        double maxDistance = MAX_DISTANCE_BASE * Math.min(1.0D, initialSpeed / 1.8D);
        double slowStartDistance = maxDistance * SLOW_START_FACTOR;

        if (!returning) {
            if (totalDistanceTraveled >= maxDistance) {
                returning = true;
            } else if (totalDistanceTraveled > slowStartDistance) {
                double progress = (totalDistanceTraveled - slowStartDistance) / (maxDistance - slowStartDistance);
                double speedMultiplier = 1.0D - progress * (1.0D - MIN_SPEED_FACTOR);
                motionX *= speedMultiplier;
                motionY *= speedMultiplier;
                motionZ *= speedMultiplier;
            }
        }

        if (ticksExisted > MAX_ALIVE) {
            returning = true;
        }

        if (returning && ticksExisted > MAX_ALIVE + RETURN_TIMEOUT) {
            setDead();
            return;
        }

        double currentSpeed = getCurrentSpeed();
        if (!returning && currentSpeed < STATIC_SPEED_THRESHOLD) {
            staticTicks++;
            if (staticTicks > STATIC_TIMEOUT) {
                setDead();
                return;
            }
        } else {
            staticTicks = 0;
        }

        if (returning) {
            if (shootingEntity != null && shootingEntity.world == this.world && shootingEntity.isEntityAlive()) {
                returnToShooter();
                if (isDead) return;
                double dist = getDistance(shootingEntity);
                if (currentSpeed < STUCK_SPEED_THRESHOLD && dist > STUCK_DIST_THRESHOLD) {
                    stuckTicks++;
                    if (stuckTicks > STUCK_TIMEOUT) setDead();
                } else {
                    stuckTicks = 0;
                }
            } else if (shooterUuid != null) {
                if (++orphanTicks > STUCK_TIMEOUT) setDead();
            } else {
                setDead();
            }
        }
    }

    private void resolveShooter() {
        if (shootingEntity != null || shooterUuid == null) return;
        EntityPlayer player = world.getPlayerEntityByUUID(shooterUuid);
        if (player != null) {
            shootingEntity = player;
        }
    }

    private void returnToShooter() {
        Vec3d targetPos = getShooterTargetPos();
        double dx = targetPos.x - posX;
        double dy = targetPos.y - posY;
        double dz = targetPos.z - posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > RETURN_DIST_THRESHOLD) {
            double returnSpeed = Math.max(BASE_RETURN_SPEED, initialSpeed * RETURN_SPEED_MULTIPLIER);
            double desiredX = dx / dist * returnSpeed;
            double desiredY = dy / dist * returnSpeed;
            double desiredZ = dz / dist * returnSpeed;
            motionX += (desiredX - motionX) * SMOOTH_FACTOR;
            motionY += (desiredY - motionY) * SMOOTH_FACTOR;
            motionZ += (desiredZ - motionZ) * SMOOTH_FACTOR;
        } else {
            setDead();
        }
    }

    @Override
    public void onHitBlock(RayTraceResult raytraceResult) {
        returning = true;
        stuckTicks = 0;
        inGround = false;
        arrowShake = 0;
        ticksInGround = 0;
    }

    @Override
    public void onHitEntity(RayTraceResult raytraceResult) {
        Entity entityHit = raytraceResult.entityHit;
        if (ignoreEntityId != null && ignoreEntityId.equals(entityHit.getUniqueID())) return;
        if (hitEntities.contains(entityHit.getUniqueID())) return;
        hitEntities.add(entityHit.getUniqueID());

        if (!world.isRemote && entityHit instanceof EntityLivingBase) {
            applyShardDamage((EntityLivingBase) entityHit);
            playHitEntitySound();
        }

        if (piercing && pierceCount > 0) {
            pierceCount--;
            motionX *= PIERCING_SPEED_REDUCTION;
            motionY *= PIERCING_SPEED_REDUCTION;
            motionZ *= PIERCING_SPEED_REDUCTION;
            if (pierceCount > 0 && getCurrentSpeed() >= PIERCING_MIN_SPEED) return;
        }

        returning = true;
        stuckTicks = 0;
        inGround = false;
        arrowShake = 0;
        ticksInGround = 0;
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
        if (returning) return null;
        Entity found = super.findEntityOnPath(start, end);
        if (found != null && ignoreEntityId != null && ignoreEntityId.equals(found.getUniqueID())) {
            Vec3d direction = end.subtract(start).normalize();
            Vec3d newStart = start.add(direction.scale(0.5));
            return super.findEntityOnPath(newStart, end);
        }
        return found;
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
        compound.setBoolean("TG_Piercing", piercing);
        compound.setInteger("TG_PierceCount", pierceCount);
        compound.setDouble("TG_TotalDist", totalDistanceTraveled);
        compound.setDouble("TG_InitSpeed", initialSpeed);
        compound.setString("TG_ToolId", toolId);
        if (!renderStack.isEmpty()) {
            compound.setTag("TG_Render", renderStack.serializeNBT());
        }
        if (ignoreEntityId != null) {
            compound.setUniqueId("TG_Ignore", ignoreEntityId);
        }
        if (shooterUuid != null) {
            compound.setUniqueId("TG_Shooter", shooterUuid);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        returning = compound.getBoolean("TG_Returning");
        piercing = compound.getBoolean("TG_Piercing");
        pierceCount = compound.getInteger("TG_PierceCount");
        totalDistanceTraveled = compound.getDouble("TG_TotalDist");
        initialSpeed = compound.getDouble("TG_InitSpeed");
        toolId = compound.getString("TG_ToolId");
        if (compound.hasKey("TG_Render")) {
            renderStack = new ItemStack(compound.getCompoundTag("TG_Render"));
        }
        if (compound.hasUniqueId("TG_Ignore")) {
            ignoreEntityId = compound.getUniqueId("TG_Ignore");
        }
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
        ByteBufUtils.writeItemStack(data, renderStack);
        data.writeBoolean(returning);
        data.writeBoolean(piercing);
        data.writeInt(pierceCount);
        boolean hasIgnore = ignoreEntityId != null;
        data.writeBoolean(hasIgnore);
        if (hasIgnore) {
            data.writeLong(ignoreEntityId.getMostSignificantBits());
            data.writeLong(ignoreEntityId.getLeastSignificantBits());
        }
        data.writeDouble(totalDistanceTraveled);
        data.writeDouble(initialSpeed);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        this.renderStack = ByteBufUtils.readItemStack(data);
        returning = data.readBoolean();
        piercing = data.readBoolean();
        pierceCount = data.readInt();
        if (data.readBoolean()) {
            ignoreEntityId = new UUID(data.readLong(), data.readLong());
        }
        totalDistanceTraveled = data.readDouble();
        initialSpeed = data.readDouble();
    }

    @Override
    protected void playHitEntitySound() {
        this.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));
    }
}