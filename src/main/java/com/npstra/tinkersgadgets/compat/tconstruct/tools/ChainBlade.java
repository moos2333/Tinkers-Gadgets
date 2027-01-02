package com.npstra.tinkersgadgets.compat.tconstruct.tools;

import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityChainBlade;
import com.npstra.tinkersgadgets.compat.tconstruct.materials.ChainMaterialStats;
import com.npstra.tinkersgadgets.compat.tconstruct.modifiers.ModEfficiency;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.ChainPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.IChainBladeTrait;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.SweepContext;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.ProjectileNBT;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.tools.ranged.ProjectileCore;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChainBlade extends ProjectileCore {
    private static final Map<String, Set<Entity>> activeChainBlades = new ConcurrentHashMap<>();
    private static final UUID CUSTOM_DAMAGE_UUID = UUID.fromString("c8f7e6d5-a4b3-2910-8271-6a5b4c3d2e1f");
    private static final int CHARGE_COST = 10;
    private static final int SWEEP_COOLDOWN_BASE = 20;
    private static final float SWEEP_BASE_RADIUS = 3.5f;
    private static final float SWEEP_BASE_ANGLE = 60.0f;
    private static final float SWEEP_CHARGED_RADIUS = 4.0f;
    private static final float SWEEP_CHARGED_ANGLE = 120.0f;
    private static final float BASE_DAMAGE_RATIO = 0.7f;
    private static final int THROW_CHARGE_BASE = 20;
    private static final float CHARGE_MULTIPLIER = 2.0f;
    private static final float MIN_COMBO_MULT = 0.1f;

    public static final int MAX_CHARGE = 30;
    public static final String KEY_MAX_CHARGE = "chainMaxCharge";
    public static final String KEY_SPEED_RATE = "speedRate";
    public static final String KEY_COMBO_BONUS = "comboBonus";
    public static final String KEY_CHARGE = "chain_charge";
    public static final String KEY_MAX_BOUNCES = "maxBounces";
    public static final String KEY_BOUNCE_RANGE = "bounceRange";
    public static final String TAG_TOOL_UUID = "chain_uuid";
    private static final String TAG_SWEEP_COOLDOWN = "sweep_cooldown";

    public ChainBlade() {
        super(PartMaterialType.handle(TinkerTools.toolRod),
                PartMaterialType.head(TinkerTools.arrowHead),
                new PartMaterialType(GadgetsRegister.chain, ChainPartType.CHAIN));
        addCategory(Category.WEAPON);
        addCategory(Category.PROJECTILE);
        addCategory(Category.NO_MELEE);
        setRegistryName("chain_blade");
        setTranslationKey("tinkersgadgets.chain_blade");
    }

    @Override
    public void reduceDurabilityOnHit(ItemStack stack, EntityPlayer player, float damage) {
    }

    public static boolean isValidTarget(EntityPlayer player, Entity target) {
        if (player == null || target == null || target == player || !target.isEntityAlive() || !target.canBeAttackedWithItem()) return false;
        if (target instanceof EntityPlayer && (((EntityPlayer) target).isSpectator()
                || !player.canAttackPlayer((EntityPlayer) target))) return false;
        return !(target instanceof EntityTameable && ((EntityTameable) target).getOwner() == player);
    }

    public static boolean attackWithTraits(ItemStack weaponStack, EntityPlayer player, Entity target, Entity projectile, float customDamage) {
        if (player == null || target == null) return false;
        if (weaponStack == null || weaponStack.isEmpty() || !(weaponStack.getItem() instanceof ToolCore)) {
            target.attackEntityFrom(DamageSource.causePlayerDamage(player), customDamage);
            return true;
        }
        ToolCore tool = (ToolCore) weaponStack.getItem();
        IAttributeInstance attackAttr = player.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        double currentAttack = attackAttr.getAttributeValue();
        float cooldown = player.getCooledAttackStrength(0.5F);
        float cooldownFactor = 0.2F + cooldown * cooldown * 0.8F;
        float modifierAmount = customDamage / cooldownFactor - (float) currentAttack;
        AttributeModifier mod = new AttributeModifier(CUSTOM_DAMAGE_UUID, "chain_blade_damage", modifierAmount, 0);
        attackAttr.removeModifier(CUSTOM_DAMAGE_UUID);
        attackAttr.applyModifier(mod);
        try {
            if (projectile != null) {
                return ToolHelper.attackEntity(weaponStack, tool, player, target, projectile);
            } else {
                return ToolHelper.attackEntity(weaponStack, tool, player, target);
            }
        } finally {
            attackAttr.removeModifier(CUSTOM_DAMAGE_UUID);
        }
    }

    @Override
    public float damagePotential() {
        return 0.5f;
    }

    @Override
    public int[] getRepairParts() {
        return new int[]{1};
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity entity) {
        return true;
    }

    @Nonnull
    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.BOW;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (ToolHelper.isBroken(stack)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        if (player.isSneaking()) {
            if (isOnCooldown(stack, world)) {
                return new ActionResult<>(EnumActionResult.FAIL, stack);
            }
            performSweep(world, player, stack);
            if (!world.isRemote) {
                setCooldown(stack, world);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entityLiving, int timeLeft) {
        if (ToolHelper.isBroken(stack) || !(entityLiving instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entityLiving;
        if (player.isSneaking()) return;
        int useDuration = getMaxItemUseDuration(stack) - timeLeft;
        int chargeTime = getChargeTime(stack);
        if (useDuration < chargeTime) return;
        if (!world.isRemote) {
            String toolId = getToolId(stack);
            if (hasActive(toolId, world)) {
                return;
            }
            boolean ammoDepleted = this.getCurrentAmmo(stack) < 1;
            boolean usedAmmo = !player.capabilities.isCreativeMode && !ammoDepleted && useAmmo(stack, player);
            float progress = Math.min(1.0F, (float) useDuration / (float) chargeTime);
            float speed = 1.6F * progress;
            float inaccuracy = 0.3F * (1.0F - progress);
            shootChainBlade(world, player, stack, speed, inaccuracy, progress, toolId, usedAmmo);
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, SoundCategory.PLAYERS, 0.6F, 1.2F);
            if (ammoDepleted) {
                ToolHelper.breakTool(stack, player);
            }
        }
    }

    private void shootChainBlade(World world, EntityPlayer player, ItemStack stack, float speed, float inaccuracy, float power, String toolId, boolean usedAmmo) {
        EntityProjectileBase projectile = getProjectile(stack, stack, world, player, speed, inaccuracy, power, usedAmmo);
        if (!(projectile instanceof EntityChainBlade)) return;
        EntityChainBlade entity = (EntityChainBlade) projectile;
        entity.setToolId(toolId);
        entity.setPosition(player.posX, player.posY + player.getEyeHeight() - 0.1, player.posZ);
        Vec3d look = player.getLookVec();
        entity.motionX = look.x * speed;
        entity.motionY = look.y * speed + 0.05D;
        entity.motionZ = look.z * speed;

        double dx = entity.motionX;
        double dy = entity.motionY;
        double dz = entity.motionZ;
        if (dx == 0 && dy == 0 && dz == 0) {
            dx = 1;
        }
        entity.rotationYaw = (float) (MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
        entity.rotationPitch = (float) (-(MathHelper.atan2(dy, MathHelper.sqrt(dx * dx + dz * dz)) * (180D / Math.PI)));
        entity.prevRotationYaw = entity.rotationYaw;
        entity.prevRotationPitch = entity.rotationPitch;

        world.spawnEntity(entity);
        addActiveChainBlade(toolId, entity);
    }

    private void performSweep(World world, EntityPlayer player, ItemStack stack) {
        if (world.isRemote) return;

        if (getCurrentAmmo(stack) < 1) return;
        if (!player.capabilities.isCreativeMode) useAmmo(stack, player);

        float baseDamage = (ToolHelper.getActualAttack(stack) + 1f) * BASE_DAMAGE_RATIO;

        boolean hasCharge = consumeCharge(stack, getChargeCost(stack));
        float chargeMult = hasCharge ? CHARGE_MULTIPLIER : 1.0f;

        float radius = hasCharge ? SWEEP_CHARGED_RADIUS : SWEEP_BASE_RADIUS;
        float angle = hasCharge ? SWEEP_CHARGED_ANGLE : SWEEP_BASE_ANGLE;

        Vec3d origin = new Vec3d(player.posX, player.posY + player.getEyeHeight() * 0.5, player.posZ);
        Vec3d look = player.getLookVec();
        Vec3d rawLook2D = new Vec3d(look.x, 0, look.z);
        double rawLookLenSq = rawLook2D.lengthSquared();
        final Vec3d look2D = rawLookLenSq < 1.0E-6D ? new Vec3d(0, 0, 1) : rawLook2D.scale(1.0D / Math.sqrt(rawLookLenSq));
        final double halfAngleCos = Math.cos(Math.toRadians(angle * 0.5));

        player.spawnSweepParticles();

        AxisAlignedBB box = new AxisAlignedBB(
                origin.x - radius, origin.y - radius, origin.z - radius,
                origin.x + radius, origin.y + radius, origin.z + radius
        );
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, box,
                e -> isValidTarget(player, e));

        targets.removeIf(e -> {
            Vec3d toTarget = new Vec3d(e.posX - origin.x, e.posY + e.getEyeHeight() * 0.5 - origin.y, e.posZ - origin.z);
            if (toTarget.lengthSquared() > radius * radius) return true;
            Vec3d toTarget2D = new Vec3d(toTarget.x, 0, toTarget.z);
            double toTargetLenSq = toTarget2D.lengthSquared();
            if (toTargetLenSq < 1.0E-6D) return true;
            double cosAngle = look2D.dotProduct(toTarget2D) / Math.sqrt(toTargetLenSq);
            return cosAngle < halfAngleCos;
        });

        int count = targets.size();
        float comboBonus = getComboBonus(stack);
        float comboMult = Math.max(MIN_COMBO_MULT, 1.0f + Math.min(count * comboBonus, 1.0f));

        List<IChainBladeTrait> traits = getChainBladeTraits(stack);

        if (!targets.isEmpty()) {
            EntityLivingBase primary = targets.get(0);
            double maxDist = primary.getDistance(player);
            for (int i = 1; i < count; i++) {
                EntityLivingBase e = targets.get(i);
                double d = e.getDistance(player);
                if (d > maxDist) {
                    maxDist = d;
                    primary = e;
                }
            }
            float primaryDamage = (float) (baseDamage * (1.5 + count * 0.1)) * chargeMult * comboMult;
            primaryDamage += baseDamage * getSweepDamageBonus(traits, stack, primary, hasCharge);
            attackWithTraits(stack, player, primary, null, primaryDamage);
            float secondaryDamage = (float) (baseDamage * (0.5 + count * 0.1)) * chargeMult * comboMult;
            for (EntityLivingBase e : targets) {
                if (e == primary) continue;
                e.attackEntityFrom(DamageSource.causePlayerDamage(player),
                        secondaryDamage + baseDamage * getSweepDamageBonus(traits, stack, e, hasCharge));
            }
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, SoundCategory.PLAYERS, 0.8F, 0.8F);

        if (!traits.isEmpty()) {
            SweepContext ctx = new SweepContext(world, player, stack, targets, hasCharge);
            for (IChainBladeTrait trait : traits) {
                trait.onSweepPerformed(ctx);
            }
        }
    }

    private static float getSweepDamageBonus(List<IChainBladeTrait> traits, ItemStack stack, EntityLivingBase target, boolean charged) {
        if (traits.isEmpty()) return 0f;
        float bonus = 0f;
        for (IChainBladeTrait trait : traits) {
            bonus += trait.getSweepDamageBonus(stack, target, charged);
        }
        return bonus;
    }

    private int getChargeCost(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        int level = tag != null && tag.hasKey(ModEfficiency.KEY_EFFICIENCY_LEVEL) ? tag.getInteger(ModEfficiency.KEY_EFFICIENCY_LEVEL) : 0;
        return Math.max(1, CHARGE_COST - level * 2);
    }

    private boolean isOnCooldown(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return false;
        long remaining = tag.getLong(TAG_SWEEP_COOLDOWN) - world.getTotalWorldTime();
        return remaining > 0L && remaining <= getSweepCooldown(stack);
    }

    private void setCooldown(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setLong(TAG_SWEEP_COOLDOWN, world.getTotalWorldTime() + getSweepCooldown(stack));
    }

    private int getChargeTime(ItemStack stack) {
        float speed = getSpeedRate(stack);
        float factor = Math.max(0.1f, 1.0f + speed);
        return Math.max(1, Math.round(THROW_CHARGE_BASE / factor));
    }

    private int getSweepCooldown(ItemStack stack) {
        float speed = getSpeedRate(stack);
        float factor = Math.max(0.1f, 1.0f + speed);
        for (IChainBladeTrait trait : getChainBladeTraits(stack)) {
            factor *= trait.getSweepCooldownMultiplier(stack);
        }
        return Math.max(1, Math.round(SWEEP_COOLDOWN_BASE / factor));
    }

    private static List<IChainBladeTrait> getChainBladeTraits(ItemStack stack) {
        List<IChainBladeTrait> traits = null;
        for (ITrait trait : ToolHelper.getTraits(stack)) {
            if (trait instanceof IChainBladeTrait) {
                if (traits == null) traits = new ArrayList<>();
                traits.add((IChainBladeTrait) trait);
            }
        }
        if (traits == null) return Collections.emptyList();
        traits.sort(Comparator.comparingInt(IChainBladeTrait::getChainBladePriority));
        return traits;
    }

    private static int getCharge(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null ? tag.getInteger(KEY_CHARGE) : 0;
    }

    private boolean consumeCharge(ItemStack stack, int amount) {
        int charge = getCharge(stack);
        if (charge < amount) return false;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(KEY_CHARGE, charge - amount);
        return true;
    }

    public static void addCharge(ItemStack stack, int amount) {
        if (amount <= 0) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(KEY_CHARGE, Math.min(getMaxCharge(stack), getCharge(stack) + amount));
    }

    private int getMaxBounces(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(KEY_MAX_BOUNCES) ? tag.getInteger(KEY_MAX_BOUNCES) : 3;
    }

    private float getBounceRange(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(KEY_BOUNCE_RANGE) ? tag.getFloat(KEY_BOUNCE_RANGE) : 4.0f;
    }

    private float getSpeedRate(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(KEY_SPEED_RATE) ? tag.getFloat(KEY_SPEED_RATE) : 0.0f;
    }

    private float getComboBonus(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(KEY_COMBO_BONUS) ? tag.getFloat(KEY_COMBO_BONUS) : 0.0f;
    }

    public static int getMaxCharge(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(KEY_MAX_CHARGE) ? tag.getInteger(KEY_MAX_CHARGE) : MAX_CHARGE;
    }

    @Override
    public List<String> getInformation(ItemStack stack, boolean detailed) {
        List<String> info = super.getInformation(stack, detailed);
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag == null) return info;

        int maxBounces = toolTag.hasKey(KEY_MAX_BOUNCES) ? toolTag.getInteger(KEY_MAX_BOUNCES) : 3;
        float bounceRange = toolTag.hasKey(KEY_BOUNCE_RANGE) ? toolTag.getFloat(KEY_BOUNCE_RANGE) : 4.0f;
        float speedRate = toolTag.hasKey(KEY_SPEED_RATE) ? toolTag.getFloat(KEY_SPEED_RATE) : 0.0f;
        float comboBonus = toolTag.hasKey(KEY_COMBO_BONUS) ? toolTag.getFloat(KEY_COMBO_BONUS) : 0.0f;

        info.add(Util.translateFormatted("stat.chain.max_bounces.name",
                TextFormatting.GOLD + String.valueOf(maxBounces) + TextFormatting.RESET));
        info.add(Util.translateFormatted("stat.chain.bounce_range.name",
                TextFormatting.GOLD + String.format("%.1f", bounceRange) + "m" + TextFormatting.RESET));

        String speedSign = speedRate > 0 ? "+" : "";
        String speedPercent = String.format("%.0f", speedRate * 100.0f);
        TextFormatting speedColor = speedRate > 0 ? TextFormatting.GREEN : (speedRate < 0 ? TextFormatting.RED : TextFormatting.GRAY);
        info.add(Util.translateFormatted("stat.chain.speed_rate.name",
                speedColor + speedSign + speedPercent + "%" + TextFormatting.RESET));

        String comboSig = comboBonus > 0 ? "+" : "";
        String comboPercent = String.format("%.0f", comboBonus * 100.0f);
        TextFormatting comboColor = comboBonus > 0 ? TextFormatting.GREEN : (comboBonus < 0 ? TextFormatting.RED : TextFormatting.GRAY);
        info.add(Util.translateFormatted("stat.chain.combo_bonus.name",
                comboColor + comboSig + comboPercent + "%" + TextFormatting.RESET));

        if (detailed) {
            int charge = getCharge(stack);
            info.add(Util.translateFormatted("stat.chain.charge.tooltip",
                    TextFormatting.GOLD + String.valueOf(charge) + TextFormatting.RESET,
                    TextFormatting.GOLD + String.valueOf(getMaxCharge(stack)) + TextFormatting.RESET));
        }
        return info;
    }

    @Override
    public void addInformation(ItemStack stack, World worldIn, List<String> tooltip, net.minecraft.client.util.ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        if (flagIn.isAdvanced()) return;
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        if (toolTag == null) return;
        int charge = getCharge(stack);
        tooltip.add(Util.translateFormatted("stat.chain.charge.tooltip",
                TextFormatting.GOLD + String.valueOf(charge) + TextFormatting.RESET,
                TextFormatting.GOLD + String.valueOf(getMaxCharge(stack)) + TextFormatting.RESET));
    }

    @Override
    public ProjectileNBT buildTagData(List<Material> materials) {
        if (materials == null) {
            materials = new ArrayList<>();
        }
        ToolNBT base = buildDefaultTag(materials);
        NBTTagCompound tag = base.get();
        if (tag == null) {
            tag = new NBTTagCompound();
        }
        Material chainMat = materials.size() > 2 ? materials.get(2) : Material.UNKNOWN;
        if (chainMat == null) {
            chainMat = Material.UNKNOWN;
        }
        ChainMaterialStats stats = chainMat.getStatsOrUnknown(ChainPartType.CHAIN);
        if (stats == null) {
            stats = ChainMaterialStats.UNKNOWN;
        }
        tag.setInteger(KEY_MAX_BOUNCES, stats.maxBounces);
        tag.setFloat(KEY_BOUNCE_RANGE, stats.bounceRange);
        tag.setFloat(KEY_SPEED_RATE, stats.speedRate);
        tag.setFloat(KEY_COMBO_BONUS, stats.comboBonus);
        tag.setInteger(KEY_MAX_CHARGE, MAX_CHARGE);
        ProjectileNBT data = new ProjectileNBT(tag);
        data.accuracy = 0.9f;
        data.durability += stats.ammoBonus * 10;
        data.durability = Math.max(1, data.durability);
        data.write(tag);
        return data;
    }

    @Override
    public EntityProjectileBase getProjectile(ItemStack stack, ItemStack launcher, World world, EntityPlayer player,
                                              float speed, float inaccuracy, float power, boolean usedAmmo) {
        float baseDamage = (ToolHelper.getActualAttack(stack) + 1f) * BASE_DAMAGE_RATIO;
        int maxBounces = getMaxBounces(stack);
        float bounceRange = getBounceRange(stack);
        float comboBonus = getComboBonus(stack);
        return new EntityChainBlade(world, player, stack, speed, baseDamage,
                maxBounces, bounceRange, comboBonus);
    }

    private static String getToolId(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getTagSafe(stack);
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(tag);
        }
        String id = tag.getString(TAG_TOOL_UUID);
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            tag.setString(TAG_TOOL_UUID, id);
        }
        return id;
    }

    private static boolean hasActive(String toolId, World world) {
        Set<Entity> set = activeChainBlades.get(toolId);
        if (set == null) {
            return false;
        }
        set.removeIf(e -> !e.isEntityAlive() || e.world != world || world.getEntityByID(e.getEntityId()) != e);
        if (set.isEmpty()) {
            activeChainBlades.remove(toolId);
            return false;
        }
        return true;
    }

    public static void addActiveChainBlade(String toolId, Entity entity) {
        Set<Entity> set = activeChainBlades.computeIfAbsent(toolId, k -> new HashSet<>());
        set.add(entity);
    }

    public static void removeActiveChainBlade(String toolId, Entity entity) {
        Set<Entity> set = activeChainBlades.get(toolId);
        if (set != null) {
            set.remove(entity);
            if (set.isEmpty()) {
                activeChainBlades.remove(toolId);
            }
        }
    }
}