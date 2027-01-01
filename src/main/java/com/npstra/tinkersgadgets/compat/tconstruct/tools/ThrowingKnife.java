package com.npstra.tinkersgadgets.compat.tconstruct.tools;

import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityThrowingKnife;
import com.npstra.tinkersgadgets.compat.tconstruct.modifiers.ModRapid;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.GripPartType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.materials.ArrowShaftMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.materials.MaterialTypes;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.ProjectileNBT;
import slimeknights.tconstruct.library.tools.ranged.ProjectileCore;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import javax.annotation.Nonnull;
import java.util.List;

public class ThrowingKnife extends ProjectileCore {

    private static final int NORMAL_CHARGE = 20;
    private static final int SNEAK_CHARGE = 30;
    private static final float SPREAD_ANGLE = 15.0F;

    public ThrowingKnife() {
        super(new PartMaterialType(TinkerTools.knifeBlade, MaterialTypes.HEAD),
                new PartMaterialType(TinkerTools.arrowShaft, MaterialTypes.SHAFT),
                new PartMaterialType(GadgetsRegister.grip, GripPartType.GRIP));
        addCategory(Category.NO_MELEE, Category.PROJECTILE);
        setRegistryName("throwing_knife");
        setTranslationKey("tinkersgadgets.throwing_knife");
    }

    @Override
    public float damagePotential() {
        return 0.66f;
    }

    @Override
    public int[] getRepairParts() {
        return new int[]{0};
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
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand hand) {
        ItemStack itemStackIn = playerIn.getHeldItem(hand);
        if (ToolHelper.isBroken(itemStackIn)) {
            return ActionResult.newResult(EnumActionResult.FAIL, itemStackIn);
        }
        playerIn.setActiveHand(hand);
        return ActionResult.newResult(EnumActionResult.SUCCESS, itemStackIn);
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase player, int count) {
        if (player instanceof EntityPlayer) {
            EntityPlayer entityPlayer = (EntityPlayer) player;
            int useTime = this.getMaxItemUseDuration(stack) - count;
            int required = getChargeTime(stack, entityPlayer.isSneaking());
            if (useTime >= required) {
                EnumHand activeHand = entityPlayer.getActiveHand();
                entityPlayer.stopActiveHand();
                entityPlayer.setActiveHand(activeHand);
            }
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World worldIn, EntityLivingBase entityLiving, int timeLeft) {
        if (ToolHelper.isBroken(stack) || !(entityLiving instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entityLiving;
        boolean ammoDepleted = this.getCurrentAmmo(stack) < 1;
        int useDuration = this.getMaxItemUseDuration(stack) - timeLeft;
        boolean sneaking = player.isSneaking();
        int required = getChargeTime(stack, sneaking);
        if (useDuration < required) {
            return;
        }

        float progress = Math.min(1.0F, (float) useDuration / (float) required);
        float speed = 1.4F * progress;
        float inaccuracy = 0.5F * (1.0F - progress);
        float power = progress;

        if (!worldIn.isRemote) {
            boolean usedAmmo = !player.capabilities.isCreativeMode && !ammoDepleted && useAmmo(stack, player);
            Vec3d look = player.getLookVec();
            spawnKnife(stack, worldIn, player, speed, inaccuracy, power, look, usedAmmo);
            worldIn.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_WITCH_THROW, SoundCategory.PLAYERS, 1.0F, 1.0F);

            if (sneaking && !ammoDepleted) {
                Vec3d left = look.rotateYaw((float) Math.toRadians(-SPREAD_ANGLE));
                Vec3d right = look.rotateYaw((float) Math.toRadians(SPREAD_ANGLE));
                spawnKnife(stack, worldIn, player, speed, inaccuracy + 2.0F, power, left, false);
                spawnKnife(stack, worldIn, player, speed, inaccuracy + 2.0F, power, right, false);
            }
            if (ammoDepleted) {
                ToolHelper.breakTool(stack, player);
            }
        }
    }

    private float getRapidBonus(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(ModRapid.KEY_RAPID_BONUS) ? tag.getFloat(ModRapid.KEY_RAPID_BONUS) : 0.0f;
    }

    private int getChargeTime(ItemStack stack, boolean sneaking) {
        int base = sneaking ? SNEAK_CHARGE : NORMAL_CHARGE;
        float reduction = getRapidBonus(stack);
        return Math.max(1, Math.round(base * (1.0f - reduction)));
    }

    private void spawnKnife(ItemStack stack, World world, EntityPlayer player, float speed, float inaccuracy, float power, Vec3d direction, boolean usedAmmo) {
        EntityProjectileBase projectile = getProjectile(stack, stack, world, player, speed, inaccuracy, power, usedAmmo);
        if (!(projectile instanceof EntityThrowingKnife)) return;
        EntityThrowingKnife knife = (EntityThrowingKnife) projectile;
        knife.shoot(direction.x, direction.y, direction.z, speed, inaccuracy);
        knife.rotationYaw = (float) (Math.atan2(direction.x, direction.z) * 180.0 / Math.PI);
        knife.rotationPitch = (float) (-Math.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)) * 180.0 / Math.PI);
        knife.prevRotationYaw = knife.rotationYaw;
        knife.prevRotationPitch = knife.rotationPitch;
        world.spawnEntity(knife);
    }

    @Override
    public ProjectileNBT buildTagData(List<Material> materials) {
        ProjectileNBT data = new ProjectileNBT();
        data.head(materials.get(0).getStatsOrUnknown(MaterialTypes.HEAD));
        data.extra(materials.get(0).getStatsOrUnknown(MaterialTypes.EXTRA),
                materials.get(1).getStatsOrUnknown(MaterialTypes.EXTRA));
        ArrowShaftMaterialStats shaftStats = materials.get(1).getStatsOrUnknown(MaterialTypes.SHAFT);
        data.shafts(this, shaftStats);
        return data;
    }

    @Override
    public EntityProjectileBase getProjectile(ItemStack stack, ItemStack launcher, World world, EntityPlayer player,
                                              float speed, float inaccuracy, float power, boolean usedAmmo) {
        return new EntityThrowingKnife(world, player, speed, inaccuracy, power,
                getProjectileStack(stack, world, player, usedAmmo), launcher);
    }
}