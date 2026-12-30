package com.npstra.tinkersgadgets.compat.tconstruct.tools;

import com.npstra.tinkersgadgets.compat.tconstruct.materials.GunBarrelMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.GunBarrelPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.IPistolShotTrait;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.ShotContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.TinkerToolCore;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

public class PistolSword extends TinkerToolCore {

    public static final int BASE_CAPACITY = 6;
    public static final byte AMMO_EMPTY = 0;
    public static final byte AMMO_POISON = 1;
    public static final byte AMMO_PIERCE = 2;
    public static final byte AMMO_NORMAL = 3;
    public static final byte AMMO_FROST = 4;
    public static final byte AMMO_DRAGON = 5;

    public static final double BURST_RADIUS = 1.0;

    public static final double RANGE = 12.0;
    public static final float PIERCE_RATIO = 0.4f;
    public static final float POISON_RANGED_BONUS = 1.5f;
    public static final float FROST_RANGED_BONUS = 1.5f;
    public static final float DRAGON_DAMAGE_RATIO = 0.6f;
    public static final int PENDING_DEBUFF_TICKS = 60;
    public static final int DRAGON_FIRE_SECONDS = 5;
    public static final int SHOT_COOLDOWN = 20;
    public static final double MAX_SPEED_RATIO = 2.0;

    private static final float LIFESTEAL_HEAL_BASE = 2.0f;
    private static final float LIFESTEAL_HEAL_UNDEAD = 1.0f;

    private static final Item RELOAD_MATERIAL_NORMAL = Items.IRON_NUGGET;
    private static final Item RELOAD_MATERIAL_POISON = Items.SPIDER_EYE;
    private static final Item RELOAD_MATERIAL_PIERCE = Items.PRISMARINE_SHARD;
    private static final Item RELOAD_MATERIAL_FROST = Items.SNOWBALL;
    private static final Item RELOAD_MATERIAL_DRAGON = Items.FIRE_CHARGE;

    public static final String KEY_MAX_AMMO = "pistolSwordMaxAmmo";
    public static final String KEY_AMMO = "pistolSwordAmmo";

    private static final String KEY_PENDING = "pistolSwordPending";
    public static final String KEY_BARREL_AMMO = "gunBarrelAmmo";
    public static final String KEY_BARREL_RANGED = "gunBarrelRanged";

    private static final byte[] EMPTY_AMMO = new byte[0];

    public PistolSword() {
        super(PartMaterialType.handle(TinkerTools.toolRod),
                PartMaterialType.head(TinkerTools.swordBlade),
                new PartMaterialType(GadgetsRegister.gunBarrel, GunBarrelPartType.GUN_BARREL));
        addCategory(Category.WEAPON);
        setRegistryName("pistol_sword");
        setTranslationKey("tinkersgadgets.pistol_sword");
    }

    @Override
    public float damagePotential() {
        return 1.1f;
    }

    @Override
    public double attackSpeed() {
        return 1.4d;
    }

    @Override
    public float damageCutoff() {
        return 18.0f;
    }

    @Override
    public int[] getRepairParts() {
        return new int[]{1};
    }

    @Nonnull
    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 0;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity entity) {
        if (ToolHelper.isBroken(stack) || player.world.isRemote) return true;
        if (!(entity instanceof EntityLivingBase)) return false;
        EntityLivingBase primary = (EntityLivingBase) entity;

        boolean readyToCollect = player.getCooledAttackStrength(0.5F) > 0.9F;

        float baseDamage = ToolHelper.getActualAttack(stack) + 1f;
        float rangedMult = getRangedMultiplier(stack);

        byte pending = getPending(stack);
        boolean shotBonus = pending != AMMO_EMPTY && rangedMult > 1.0f;

        float meleeDamage = shotBonus ? baseDamage * rangedMult : baseDamage;
        if (!ChainBlade.attackWithTraits(stack, player, primary, null, meleeDamage)) {
            return false;
        }

        if (pending != AMMO_EMPTY) {
            clearPending(stack);
            if (pending == AMMO_POISON) {
                float healAmount = primary.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD
                        ? LIFESTEAL_HEAL_UNDEAD : LIFESTEAL_HEAL_BASE;
                player.heal(healAmount);
            } else if (pending == AMMO_PIERCE) {
                float pierceDamage = baseDamage * PIERCE_RATIO;
                if (shotBonus) {
                    pierceDamage *= rangedMult;
                }
                primary.hurtResistantTime = 0;
                primary.attackEntityFrom(buildPierceDamage(player), pierceDamage);
            } else if (pending == AMMO_FROST) {
                primary.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, PENDING_DEBUFF_TICKS, 0));
                primary.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, PENDING_DEBUFF_TICKS, 0));
            } else if (pending == AMMO_DRAGON) {
                primary.setFire(DRAGON_FIRE_SECONDS);
            }
            performBurst(stack, player, primary, meleeDamage);
        }

        if (readyToCollect && !ToolHelper.isBroken(stack)) {
            collectAmmo(stack, determineAmmoType(primary));
        }

        return true;
    }

    private void performBurst(ItemStack stack, EntityPlayer player, EntityLivingBase primary, float baseDamage) {
        AxisAlignedBB box = primary.getEntityBoundingBox().grow(BURST_RADIUS);
        List<EntityLivingBase> nearby = player.world.getEntitiesWithinAABB(EntityLivingBase.class, box,
                e -> e != player && e != primary && e.isEntityAlive()
                        && !(e instanceof EntityPlayer && (((EntityPlayer) e).isSpectator()
                                || !player.canAttackPlayer((EntityPlayer) e)))
                        && !(e instanceof EntityTameable && ((EntityTameable) e).getOwner() == player));
        if (nearby.isEmpty()) return;
        for (EntityLivingBase target : nearby) {
            ChainBlade.attackWithTraits(stack, player, target, null, baseDamage);
        }
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (ToolHelper.isBroken(stack)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        if (player.isSneaking()) {
            if (world.isRemote) {
                return new ActionResult<>(EnumActionResult.SUCCESS, stack);
            }
            return reload(stack, player, world);
        }
        if (player.getCooldownTracker().hasCooldown(stack.getItem())) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }

        byte[] ammo = getAmmo(stack);

        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }

        if (ammo.length == 0) {
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.8F, 1.2F);
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }

        byte fired = ammo[0];
        setAmmo(stack, Arrays.copyOfRange(ammo, 1, ammo.length));
        if (hand == EnumHand.MAIN_HAND) {
            setPending(stack, fired);
        }
        fireShot(world, player, stack, fired);
        player.getCooldownTracker().setCooldown(stack.getItem(), getShotCooldown(stack));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private int getShotCooldown(ItemStack stack) {
        double baseSpeed = attackSpeed();
        double currentSpeed = ToolHelper.getActualAttackSpeed(stack);
        double ratio = Math.max(0.1D, Math.min(currentSpeed / baseSpeed, MAX_SPEED_RATIO));
        return (int) Math.max(SHOT_COOLDOWN / MAX_SPEED_RATIO, Math.round(SHOT_COOLDOWN / ratio));
    }

    private void fireShot(World world, EntityPlayer player, ItemStack stack, byte fired) {
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.5F, 1.8F);
        spawnMuzzleParticles(world, player);

        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        Vec3d end = eye.add(look.scale(RANGE));

        RayTraceResult blockHit = world.rayTraceBlocks(eye, end, false, true, false);
        if (blockHit != null) end = blockHit.hitVec;

        List<EntityLivingBase> targets = findHits(world, player, eye, end);

        float baseDamage = ToolHelper.getActualAttack(stack) + 1f;

        List<IPistolShotTrait> traits = getShotTraits(stack);
        ShotContext ctx = new ShotContext(world, player, stack, fired,
                baseDamage, baseDamage * getRangedMultiplier(stack), targets);
        for (IPistolShotTrait trait : traits) {
            trait.onShotFired(ctx);
        }

        applyAmmoEffect(ctx, traits);

        for (IPistolShotTrait trait : traits) {
            trait.onShotResolved(ctx);
        }
    }

    private static List<IPistolShotTrait> getShotTraits(ItemStack stack) {
        List<IPistolShotTrait> traits = null;
        for (ITrait trait : ToolHelper.getTraits(stack)) {
            if (trait instanceof IPistolShotTrait) {
                if (traits == null) traits = new ArrayList<>();
                traits.add((IPistolShotTrait) trait);
            }
        }
        if (traits == null) return Collections.emptyList();
        traits.sort(Comparator.comparingInt(IPistolShotTrait::getShotPriority));
        return traits;
    }

    private static boolean dispatchShotHit(List<IPistolShotTrait> traits, ShotContext ctx, EntityLivingBase target) {
        for (IPistolShotTrait trait : traits) {
            if (trait.onShotHitEntity(ctx, target)) return true;
        }
        return false;
    }

    private void applyAmmoEffect(ShotContext ctx, List<IPistolShotTrait> traits) {
        if (ctx.targets.isEmpty()) return;
        List<EntityLivingBase> affected = ctx.ammoType == AMMO_DRAGON ? ctx.targets : ctx.targets.subList(0, 1);
        for (EntityLivingBase target : affected) {
            if (dispatchShotHit(traits, ctx, target)) continue;
            float damage = ctx.damage;
            if (ctx.ammoType == AMMO_POISON && !target.isEntityUndead()) {
                damage *= POISON_RANGED_BONUS;
            } else if (ctx.ammoType == AMMO_FROST && target.isImmuneToFire()) {
                damage *= FROST_RANGED_BONUS;
            }
            if (ctx.ammoType == AMMO_PIERCE || ctx.ammoType == AMMO_DRAGON) {
                target.hurtResistantTime = 0;
            }
            if (ctx.ammoType == AMMO_PIERCE) {
                target.attackEntityFrom(buildPierceDamage(ctx.player), damage);
            } else if (ctx.ammoType == AMMO_DRAGON) {
                if (ChainBlade.attackWithTraits(ctx.stack, ctx.player, target, null, damage * DRAGON_DAMAGE_RATIO)) {
                    target.setFire(DRAGON_FIRE_SECONDS);
                }
            } else {
                ChainBlade.attackWithTraits(ctx.stack, ctx.player, target, null, damage);
            }
            spawnHitParticles(ctx.world, target, ctx.ammoType);
        }
    }

    private List<EntityLivingBase> findHits(World world, EntityPlayer player, Vec3d eye, Vec3d end) {
        AxisAlignedBB box = new AxisAlignedBB(eye, end).grow(0.5);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, box,
                e -> e != player && e.isEntityAlive()
                        && !(e instanceof EntityPlayer && (((EntityPlayer) e).isSpectator()
                                || !player.canAttackPlayer((EntityPlayer) e))));

        TreeMap<Double, EntityLivingBase> hits = new TreeMap<>();
        for (EntityLivingBase target : targets) {
            RayTraceResult result = target.getEntityBoundingBox().grow(0.3).calculateIntercept(eye, end);
            if (result == null) continue;
            double dist = result.hitVec.squareDistanceTo(eye);
            while (hits.containsKey(dist)) dist += 1.0E-7D;
            hits.put(dist, target);
        }
        return new ArrayList<>(hits.values());
    }

    private void spawnMuzzleParticles(World world, EntityPlayer player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        Vec3d muzzle = eye.add(look.scale(1.2));
        spawnServerParticles(world, EnumParticleTypes.SMOKE_NORMAL,
                muzzle.x, muzzle.y, muzzle.z, 6, 0.15D, 0.15D, 0.15D, 0.02D);
    }

    private static final float POISON_COLOR_R = 0.0F;
    private static final float POISON_COLOR_G = 0.3F;
    private static final float POISON_COLOR_B = 0.0F;

    private void spawnHitParticles(World world, EntityLivingBase target, byte ammoType) {
        double cx = target.posX;
        double cy = target.posY + target.height * 0.5D;
        double cz = target.posZ;
        if (ammoType == AMMO_POISON) {
            for (int i = 0; i < 10; i++) {
                double px = cx + (world.rand.nextDouble() - 0.5D) * target.width * 0.8D;
                double py = cy + (world.rand.nextDouble() - 0.5D) * target.height * 0.5D;
                double pz = cz + (world.rand.nextDouble() - 0.5D) * target.width * 0.8D;
                spawnServerParticles(world, EnumParticleTypes.SPELL_MOB, px, py, pz, 0,
                        POISON_COLOR_R, POISON_COLOR_G, POISON_COLOR_B, 1.0D);
            }
            return;
        }
        spawnServerParticles(world, particleFor(ammoType), cx, cy, cz, 10,
                target.width * 0.4D, target.height * 0.3D, target.width * 0.4D, hitSpeedFor(ammoType));
    }

    private static double hitSpeedFor(byte ammoType) {
        switch (ammoType) {
            case AMMO_DRAGON: return 0.01D;
            case AMMO_FROST: return 0.05D;
            default: return 0.08D;
        }
    }

    private static void spawnServerParticles(World world, EnumParticleTypes type, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double speed) {
        if (!(world instanceof WorldServer)) return;
        ((WorldServer) world).spawnParticle(type, false, x, y, z, count, spreadX, spreadY, spreadZ, speed);
    }

    private static EnumParticleTypes particleFor(byte ammoType) {
        switch (ammoType) {
            case AMMO_POISON: return EnumParticleTypes.SPELL_MOB;
            case AMMO_PIERCE: return EnumParticleTypes.CRIT_MAGIC;
            case AMMO_FROST: return EnumParticleTypes.SNOWBALL;
            case AMMO_DRAGON: return EnumParticleTypes.FLAME;
            default: return EnumParticleTypes.CRIT;
        }
    }

    private byte determineAmmoType(EntityLivingBase target) {
        EnumCreatureAttribute attr = target.getCreatureAttribute();
        if (attr == EnumCreatureAttribute.UNDEAD) return AMMO_POISON;
        if (attr == EnumCreatureAttribute.ARTHROPOD) return AMMO_PIERCE;
        return AMMO_NORMAL;
    }

    private void collectAmmo(ItemStack stack, byte type) {
        byte[] current = getAmmo(stack);
        int capacity = getCapacity(stack);
        if (current.length >= capacity) {
            if (type != AMMO_NORMAL && current.length > 0 && current[0] == AMMO_NORMAL) {
                byte[] modified = Arrays.copyOf(current, current.length);
                modified[0] = type;
                setAmmo(stack, modified);
            }
            return;
        }
        byte[] newAmmo = new byte[current.length + 1];
        newAmmo[0] = type;
        System.arraycopy(current, 0, newAmmo, 1, current.length);
        setAmmo(stack, newAmmo);
    }

    private ActionResult<ItemStack> reload(ItemStack stack, EntityPlayer player, World world) {
        int capacity = getCapacity(stack);
        int loaded = 0;
        while (getAmmo(stack).length < capacity) {
            int powderSlot = findItem(player, Items.GUNPOWDER);
            if (powderSlot < 0) break;
            int materialSlot = findReloadMaterial(player);
            if (materialSlot < 0) break;
            Item material = player.inventory.mainInventory.get(materialSlot).getItem();
            player.inventory.decrStackSize(powderSlot, 1);
            player.inventory.decrStackSize(materialSlot, 1);
            collectAmmo(stack, ammoTypeOf(material));
            loaded++;
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.5F, 1.4F);
        }
        if (loaded == 0) {
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.8F, 1.2F);
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static int findItem(EntityPlayer player, Item item) {
        NonNullList<ItemStack> inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack slot = inventory.get(i);
            if (!slot.isEmpty() && slot.getItem() == item) return i;
        }
        return -1;
    }

    private static int findReloadMaterial(EntityPlayer player) {
        NonNullList<ItemStack> inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack slot = inventory.get(i);
            if (slot.isEmpty()) continue;
            Item item = slot.getItem();
            if (item == RELOAD_MATERIAL_NORMAL || item == RELOAD_MATERIAL_POISON || item == RELOAD_MATERIAL_PIERCE
                    || item == RELOAD_MATERIAL_FROST || item == RELOAD_MATERIAL_DRAGON) {
                return i;
            }
        }
        return -1;
    }

    private static byte ammoTypeOf(Item item) {
        if (item == RELOAD_MATERIAL_POISON) return AMMO_POISON;
        if (item == RELOAD_MATERIAL_PIERCE) return AMMO_PIERCE;
        if (item == RELOAD_MATERIAL_FROST) return AMMO_FROST;
        if (item == RELOAD_MATERIAL_DRAGON) return AMMO_DRAGON;
        return AMMO_NORMAL;
    }

    private byte[] getAmmo(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(KEY_AMMO)) return EMPTY_AMMO;
        return tag.getByteArray(KEY_AMMO);
    }

    private void setAmmo(ItemStack stack, byte[] ammo) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setByteArray(KEY_AMMO, ammo);
    }

    private byte getPending(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(KEY_PENDING)) return AMMO_EMPTY;
        return tag.getByte(KEY_PENDING);
    }

    private void setPending(ItemStack stack, byte value) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setByte(KEY_PENDING, value);
    }

    private void clearPending(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) tag.removeTag(KEY_PENDING);
    }

    public static int getCapacity(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        if (tag.hasKey(KEY_MAX_AMMO)) {
            return Math.max(0, tag.getInteger(KEY_MAX_AMMO));
        }
        int barrelBonus = tag.hasKey(KEY_BARREL_AMMO) ? tag.getInteger(KEY_BARREL_AMMO) : 0;
        return Math.max(0, BASE_CAPACITY + barrelBonus);
    }

    public static float getRangedMultiplier(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag.hasKey(KEY_BARREL_RANGED) ? tag.getFloat(KEY_BARREL_RANGED) : 1.0f;
    }

    @Override
    public ToolNBT buildTagData(List<Material> materials) {
        ToolNBT data = buildDefaultTag(materials);
        NBTTagCompound tag = data.get();

        Material barrelMat = materials.size() > 2 ? materials.get(2) : Material.UNKNOWN;
        if (barrelMat == null) barrelMat = Material.UNKNOWN;
        GunBarrelMaterialStats stats = barrelMat.getStatsOrUnknown(GunBarrelPartType.GUN_BARREL);
        if (stats == null) stats = GunBarrelMaterialStats.UNKNOWN;

        int baseDurability = tag.getInteger("Durability");
        tag.setInteger("Durability", baseDurability + stats.durabilityBonus);
        tag.setInteger(KEY_BARREL_AMMO, stats.ammoBonus);
        tag.setFloat(KEY_BARREL_RANGED, stats.rangedDamage);
        tag.setInteger(KEY_MAX_AMMO, BASE_CAPACITY + stats.ammoBonus);

        return new ToolNBT(tag);
    }

    @Override
    public List<String> getInformation(ItemStack stack, boolean detailed) {
        List<String> info = super.getInformation(stack, detailed);
        int percent = Math.round(getRangedMultiplier(stack) * 100.0f);
        TextFormatting color = percent >= 100 ? TextFormatting.GREEN : TextFormatting.RED;
        info.add(Util.translateFormatted("stat.gun_barrel.damage.name",
                color + String.valueOf(percent) + "%" + TextFormatting.RESET));
        return info;
    }

    @Override
    public void addInformation(ItemStack stack, World worldIn, List<String> tooltip, net.minecraft.client.util.ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        tooltip.add(buildAmmoTooltip(stack));
    }

    private String buildAmmoTooltip(ItemStack stack) {
        byte[] ammo = getAmmo(stack);
        int capacity = getCapacity(stack);
        StringBuilder sb = new StringBuilder();
        sb.append(Util.translate("stat.pistol_sword.ammo.name"));
        for (int i = 0; i < capacity; i++) {
            sb.append(i < ammo.length ? colorFor(ammo[i]) : TextFormatting.DARK_GRAY);
            sb.append("▮");
        }
        sb.append(TextFormatting.RESET);
        return sb.toString();
    }

    private static String colorFor(byte ammoType) {
        switch (ammoType) {
            case AMMO_POISON: return TextFormatting.DARK_GREEN.toString();
            case AMMO_PIERCE: return TextFormatting.RED.toString();
            case AMMO_NORMAL: return TextFormatting.YELLOW.toString();
            case AMMO_FROST: return TextFormatting.AQUA.toString();
            case AMMO_DRAGON: return TextFormatting.GOLD.toString();
            default: return TextFormatting.GRAY.toString();
        }
    }

    private static DamageSource buildPierceDamage(EntityPlayer player) {
        return new EntityDamageSource("pistol_sword.pierce", player).setDamageBypassesArmor();
    }
}