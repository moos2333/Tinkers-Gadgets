package com.npstra.tinkersgadgets.compat.tconstruct.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.utils.TagUtil;
import com.npstra.tinkersgadgets.compat.tconstruct.materials.ChainMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.tools.ChainBlade;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class EntityChainBlade extends EntityProjectileBase {
    private static final int MAX_ALIVE = 120;
    private static final int RETURN_TIMEOUT = 200;
    private static final double GRAVITY = 0.065D;
    private static final double MAX_RETURN_SPEED = 3.5D;
    private static final float PULL_STRENGTH_HIT = 0.5f;
    private static final float PULL_STRENGTH_RETURN = 1.0f;
    private static final int STUCK_TIMEOUT = 80;
    private static final int COMBO_MAX_STACKS = 10;
    private static final double BOUNCE_SPEED_BASE = 1.2D;
    private static final double BOUNCE_SPEED_RANGE = 0.3D;
    private static final double BOUNCE_SPEED_STEP = 0.6180339887D;

    private EntityPlayer shooter;
    private UUID shooterUuid;
    private ItemStack weaponStack = ItemStack.EMPTY;
    private final Set<UUID> hitEntities = new HashSet<>();
    private int maxBounces;
    private float bounceRange;
    private float comboBonus;
    private int bounceCount;
    protected boolean returning;
    private int hitCount;
    private int totalHitCount;
    private double baseDamage;
    private String toolId = "";
    private String weaponUuid = "";
    private int stuckTicks;
    private boolean deadHandled;
    private int orphanTicks;

    public EntityChainBlade(World world) {
        super(world);
        setSize(0.3f, 0.1f);
    }

    public EntityChainBlade(World world, EntityPlayer shooter, ItemStack weapon, float speed, float damage,
                            int maxBounces, float bounceRange, float comboBonus) {
        super(world, shooter, speed, 1.0f, 1.0f, ItemStack.EMPTY, ItemStack.EMPTY);
        this.shooter = shooter;
        this.weaponStack = weapon.copy();
        this.baseDamage = damage;
        NBTTagCompound toolTag = TagUtil.getToolTag(weapon);
        if (toolTag != null) {
            if (toolTag.hasKey(ChainBlade.KEY_MAX_BOUNCES)) {
                this.maxBounces = Math.max(1, toolTag.getInteger(ChainBlade.KEY_MAX_BOUNCES));
            } else {
                this.maxBounces = Math.max(1, maxBounces);
            }
            if (toolTag.hasKey(ChainBlade.KEY_BOUNCE_RANGE)) {
                this.bounceRange = Math.max(0.5f, toolTag.getFloat(ChainBlade.KEY_BOUNCE_RANGE));
            } else {
                this.bounceRange = Math.max(0.5f, bounceRange);
            }
            if (toolTag.hasKey(ChainBlade.KEY_COMBO_BONUS)) {
                this.comboBonus = Math.max(ChainMaterialStats.MIN_COMBO_BONUS, Math.min(ChainMaterialStats.MAX_COMBO_BONUS, toolTag.getFloat(ChainBlade.KEY_COMBO_BONUS)));
            } else {
                this.comboBonus = Math.max(ChainMaterialStats.MIN_COMBO_BONUS, Math.min(ChainMaterialStats.MAX_COMBO_BONUS, comboBonus));
            }
        } else {
            this.maxBounces = Math.max(1, maxBounces);
            this.bounceRange = Math.max(0.5f, bounceRange);
            this.comboBonus = Math.max(ChainMaterialStats.MIN_COMBO_BONUS, Math.min(ChainMaterialStats.MAX_COMBO_BONUS, comboBonus));
        }
        this.shootingEntity = shooter;
        this.shooterUuid = shooter.getUniqueID();
        this.hitCount = 0;
        this.totalHitCount = 0;
        this.bounceCount = 0;
        this.returning = false;
        this.stuckTicks = 0;
        NBTTagCompound tag = weapon.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            weapon.setTagCompound(tag);
        }
        if (!tag.hasKey(ChainBlade.TAG_TOOL_UUID)) {
            tag.setString(ChainBlade.TAG_TOOL_UUID, UUID.randomUUID().toString());
        }
        this.weaponUuid = tag.getString(ChainBlade.TAG_TOOL_UUID);
        setDamage((float) damage);
    }

    public boolean isReturning() {
        return returning;
    }

    public void setToolId(String id) {
        this.toolId = id;
    }

    private double getCurrentSpeed() {
        return Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
    }

    private Vec3d getShooterTargetPos() {
        if (shooter == null) return new Vec3d(posX, posY, posZ);
        return new Vec3d(shooter.posX, shooter.posY + shooter.getEyeHeight() * 0.7, shooter.posZ);
    }

    private double calculateReturnSpeed(double distance) {
        if (distance > 8.0D) {
            return 2.4D;
        } else if (distance > 4.0D) {
            return 1.6D + (distance - 4.0D) * 0.2D;
        } else if (distance > 2.0D) {
            return 1.2D + (distance - 2.0D) * 0.2D;
        } else {
            return 0.8D + distance * 0.2D;
        }
    }

    private float calculateDamage() {
        float comboMult = 1.0f + Math.min(totalHitCount, COMBO_MAX_STACKS) * comboBonus;
        float damage = (float) (baseDamage * (1.0D + hitCount * 0.5D)) * comboMult;
        return Math.min((float) (baseDamage * 4.0D), damage);
    }

    private ItemStack resolveWeapon() {
        ItemStack actual = findActualWeapon();
        return actual.isEmpty() ? weaponStack : actual;
    }

    @Override
    public double getGravity() {
        return returning ? 0.0D : GRAVITY;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;

        resolveShooter();

        if (ticksExisted > MAX_ALIVE) {
            returning = true;
        }
        if (returning) {
            if (ticksExisted > MAX_ALIVE + RETURN_TIMEOUT) {
                setDead();
                return;
            }
            if (shooter != null && shooter.world == this.world && shooter.isEntityAlive()) {
                orphanTicks = 0;
                returnToShooter();
                if (isDead) return;
                double dist = getDistance(shooter);
                double speed = getCurrentSpeed();

                if (speed < 0.05D && dist > 3.0D) {
                    stuckTicks++;
                    if (stuckTicks > STUCK_TIMEOUT) {
                        Vec3d dir = new Vec3d(shooter.posX - posX, shooter.posY + shooter.getEyeHeight() * 0.7 - posY, shooter.posZ - posZ).normalize();
                        motionX += dir.x * 1.5D;
                        motionY += dir.y * 1.5D;
                        motionZ += dir.z * 1.5D;
                        stuckTicks = 0;
                    }
                } else {
                    stuckTicks = 0;
                }

                if (dist < 1.5D) {
                    setDead();
                }
            } else {
                if (++orphanTicks > STUCK_TIMEOUT) setDead();
            }
        }
    }

    private void resolveShooter() {
        if (shooter != null || shooterUuid == null) return;
        EntityPlayer player = world.getPlayerEntityByUUID(shooterUuid);
        if (player != null) {
            shooter = player;
            shootingEntity = player;
        } else if (++orphanTicks > STUCK_TIMEOUT) {
            shooterUuid = null;
        }
    }

    private void returnToShooter() {
        if (shooter == null || !shooter.isEntityAlive()) {
            setDead();
            return;
        }
        Vec3d target = getShooterTargetPos();
        Vec3d delta = target.subtract(new Vec3d(posX, posY, posZ));
        double dist = delta.length();

        if (dist < 1.2D) {
            setDead();
            return;
        }

        Vec3d dir = delta.normalize();
        double desiredSpeed = calculateReturnSpeed(dist);
        double currentSpeed = getCurrentSpeed();
        double smoothFactor = Math.min(0.3D, 0.1D + 0.2D / (currentSpeed + 0.1D));

        motionX += (dir.x * desiredSpeed - motionX) * smoothFactor;
        motionY += (dir.y * desiredSpeed - motionY) * smoothFactor;
        motionZ += (dir.z * desiredSpeed - motionZ) * smoothFactor;

        double newSpeed = getCurrentSpeed();
        if (newSpeed > MAX_RETURN_SPEED) {
            motionX = motionX / newSpeed * MAX_RETURN_SPEED;
            motionY = motionY / newSpeed * MAX_RETURN_SPEED;
            motionZ = motionZ / newSpeed * MAX_RETURN_SPEED;
        }

        if (!world.isRemote) {
            dealReturnDamage();
        }
    }

    private void dealReturnDamage() {
        if (shooter == null) return;
        AxisAlignedBB box = getEntityBoundingBox().grow(2.0D);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, box,
                e -> e != shooter && e.isEntityAlive() && !hitEntities.contains(e.getUniqueID())
                        && !(e instanceof EntityTameable && ((EntityTameable) e).getOwner() == shooter));
        if (targets.isEmpty()) return;
        ItemStack actual = resolveWeapon();
        for (EntityLivingBase target : targets) {
            boolean hit = ChainBlade.attackWithTraits(actual, shooter, target, this, calculateDamage());
            hitEntities.add(target.getUniqueID());
            if (hit) {
                totalHitCount++;
                pullEntityTowardsPlayer(target, shooter, PULL_STRENGTH_RETURN);
                playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 0.8F + rand.nextFloat() * 0.4F);
            }
        }
    }

    private void pullEntityTowardsPlayer(EntityLivingBase target, EntityPlayer player, float strength) {
        if (target == null || player == null || target.world.isRemote) return;
        if (target == player) return;
        double dx = player.posX - target.posX;
        double dy = (player.posY + player.getEyeHeight() * 0.5) - target.posY;
        double dz = player.posZ - target.posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 1.0D) return;
        double pullSpeed = Math.min(1.2D, strength * 1.5D);
        double speed = Math.min(pullSpeed, dist * 0.2D);
        target.motionX = dx / dist * speed;
        target.motionY = dy / dist * speed * 0.4D;
        target.motionZ = dz / dist * speed;
        target.velocityChanged = true;
        target.hurtResistantTime = 0;
    }

    @Override
    public void onHitEntity(RayTraceResult result) {
        Entity target = result.entityHit;
        if (target == shooter) return;
        UUID id = target.getUniqueID();
        if (hitEntities.contains(id)) return;
        if (!(shootingEntity instanceof EntityLivingBase)) return;

        hitCount++;
        hitEntities.add(id);

        if (!world.isRemote) {
            ItemStack actual = resolveWeapon();
            if (ChainBlade.attackWithTraits(actual, shooter, target, this, calculateDamage())) {
                totalHitCount++;
                if (target instanceof EntityLivingBase) {
                    pullEntityTowardsPlayer((EntityLivingBase) target, shooter, PULL_STRENGTH_HIT);
                }
                playHitEntitySound();
            }
        }

        if (bounceCount < maxBounces) {
            EntityLivingBase next = findNextTarget();
            if (next != null) {
                bounceCount++;
                Vec3d dir = new Vec3d(
                        next.posX - posX,
                        next.posY + next.getEyeHeight() * 0.5 - posY,
                        next.posZ - posZ
                ).normalize();
                double speed = BOUNCE_SPEED_BASE + (bounceCount * BOUNCE_SPEED_STEP % 1.0D) * BOUNCE_SPEED_RANGE;
                motionX = dir.x * speed;
                motionY = dir.y * speed + 0.1D;
                motionZ = dir.z * speed;
                velocityChanged = true;
                return;
            }
        }
        returning = true;
        velocityChanged = true;
    }

    @Nullable
    private EntityLivingBase findNextTarget() {
        if (shooter == null) return null;
        AxisAlignedBB box = new AxisAlignedBB(
                posX - bounceRange, posY - bounceRange, posZ - bounceRange,
                posX + bounceRange, posY + bounceRange, posZ + bounceRange
        );
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, box,
                e -> e != shooter && !hitEntities.contains(e.getUniqueID()) && e.isEntityAlive()
                        && !(e instanceof EntityTameable && ((EntityTameable) e).getOwner() == shooter));
        EntityLivingBase nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (EntityLivingBase target : targets) {
            double dist = target.getDistance(this);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = target;
            }
        }
        return nearest;
    }

    @Override
    public void onHitBlock(RayTraceResult result) {
        if (!returning) {
            returning = true;
            inGround = false;
            arrowShake = 0;
            ticksInGround = 0;
        } else if (shooter != null) {
            Vec3d dir = new Vec3d(shooter.posX - posX, shooter.posY + shooter.getEyeHeight() * 0.7 - posY, shooter.posZ - posZ).normalize();
            motionX += dir.x * 0.5D;
            motionY += dir.y * 0.5D;
            motionZ += dir.z * 0.5D;
        }
    }

    @Override
    public ItemStack getArrowStack() {
        return weaponStack;
    }

    private ItemStack findActualWeapon() {
        if (shooter == null || weaponUuid.isEmpty()) return ItemStack.EMPTY;
        ItemStack main = shooter.getHeldItemMainhand();
        if (!main.isEmpty() && main.getItem() instanceof ChainBlade) {
            NBTTagCompound tag = main.getTagCompound();
            if (tag != null && weaponUuid.equals(tag.getString(ChainBlade.TAG_TOOL_UUID))) {
                return main;
            }
        }
        ItemStack off = shooter.getHeldItemOffhand();
        if (!off.isEmpty() && off.getItem() instanceof ChainBlade) {
            NBTTagCompound tag = off.getTagCompound();
            if (tag != null && weaponUuid.equals(tag.getString(ChainBlade.TAG_TOOL_UUID))) {
                return off;
            }
        }
        return findInInventory(shooter);
    }

    private ItemStack findInInventory(EntityPlayer player) {
        List<ItemStack> inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack slot = inventory.get(i);
            if (slot.isEmpty() || !(slot.getItem() instanceof ChainBlade)) continue;
            NBTTagCompound tag = slot.getTagCompound();
            if (tag != null && weaponUuid.equals(tag.getString(ChainBlade.TAG_TOOL_UUID))) {
                return slot;
            }
        }
        return ItemStack.EMPTY;
    }

    private int getCharge(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        return tag.getInteger(ChainBlade.KEY_CHARGE);
    }

    private void setCharge(ItemStack stack, int value) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(ChainBlade.KEY_CHARGE, value);
    }

    @Override
    protected void onEntityHit(Entity entity) {}

    @Override
    protected void playHitEntitySound() {
        if (world.isRemote) return;
        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 0.8F + rand.nextFloat() * 0.4F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        if (!weaponStack.isEmpty()) {
            compound.setTag("TG_Weapon", weaponStack.serializeNBT());
        }
        if (shooterUuid != null) {
            compound.setUniqueId("TG_Shooter", shooterUuid);
        }
        compound.setInteger("TG_MaxBounces", maxBounces);
        compound.setFloat("TG_BounceRange", bounceRange);
        compound.setFloat("TG_ComboBonus", comboBonus);
        compound.setInteger("TG_BounceCount", bounceCount);
        compound.setBoolean("TG_Returning", returning);
        compound.setInteger("TG_HitCount", hitCount);
        compound.setInteger("TG_TotalHits", totalHitCount);
        compound.setDouble("TG_BaseDamage", baseDamage);
        compound.setString("TG_ToolId", toolId);
        compound.setString("TG_WeaponUuid", weaponUuid);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("TG_Weapon")) {
            weaponStack = new ItemStack(compound.getCompoundTag("TG_Weapon"));
        }
        if (compound.hasUniqueId("TG_Shooter")) {
            shooterUuid = compound.getUniqueId("TG_Shooter");
        }
        maxBounces = compound.getInteger("TG_MaxBounces");
        bounceRange = compound.getFloat("TG_BounceRange");
        comboBonus = compound.getFloat("TG_ComboBonus");
        bounceCount = compound.getInteger("TG_BounceCount");
        returning = compound.getBoolean("TG_Returning");
        hitCount = compound.getInteger("TG_HitCount");
        totalHitCount = compound.getInteger("TG_TotalHits");
        baseDamage = compound.getDouble("TG_BaseDamage");
        toolId = compound.getString("TG_ToolId");
        weaponUuid = compound.getString("TG_WeaponUuid");
        if (world != null && !world.isRemote && !toolId.isEmpty()) {
            ChainBlade.addActiveChainBlade(toolId, this);
        }
    }

    @Override
    public void onRemovedFromWorld() {
        if (world != null && !world.isRemote) {
            if (!toolId.isEmpty()) {
                ChainBlade.removeActiveChainBlade(toolId, this);
            }
            if (isDead && !deadHandled) {
                deadHandled = true;
                if (!weaponUuid.isEmpty() && shooter != null && totalHitCount > 0) {
                    ItemStack actual = findInInventory(shooter);
                    if (!actual.isEmpty()) {
                        int charge = getCharge(actual);
                        charge = Math.min(ChainBlade.getMaxCharge(actual), charge + totalHitCount);
                        setCharge(actual, charge);
                    }
                }
            }
        }
        super.onRemovedFromWorld();
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        ByteBufUtils.writeItemStack(data, weaponStack);
        data.writeInt(maxBounces);
        data.writeFloat(bounceRange);
        data.writeFloat(comboBonus);
        data.writeInt(bounceCount);
        data.writeBoolean(returning);
        data.writeInt(hitCount);
        data.writeInt(totalHitCount);
        data.writeDouble(baseDamage);
        ByteBufUtils.writeUTF8String(data, weaponUuid);
        boolean hasShooter = shooterUuid != null;
        data.writeBoolean(hasShooter);
        if (hasShooter) {
            data.writeLong(shooterUuid.getMostSignificantBits());
            data.writeLong(shooterUuid.getLeastSignificantBits());
        }
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        this.weaponStack = ByteBufUtils.readItemStack(data);
        if (shootingEntity instanceof EntityPlayer) {
            this.shooter = (EntityPlayer) shootingEntity;
        }
        maxBounces = data.readInt();
        bounceRange = data.readFloat();
        comboBonus = data.readFloat();
        bounceCount = data.readInt();
        returning = data.readBoolean();
        hitCount = data.readInt();
        totalHitCount = data.readInt();
        baseDamage = data.readDouble();
        weaponUuid = ByteBufUtils.readUTF8String(data);
        if (data.readBoolean()) {
            shooterUuid = new UUID(data.readLong(), data.readLong());
        }
    }
}