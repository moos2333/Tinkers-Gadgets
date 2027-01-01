package com.npstra.tinkersgadgets.compat.tconstruct.tools;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nonnull;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.materials.HeadMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.materials.MaterialTypes;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.ProjectileNBT;
import slimeknights.tconstruct.library.tools.ranged.ProjectileCore;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;
import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityBoomerang;
import com.npstra.tinkersgadgets.compat.tconstruct.modifiers.ModRapid;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.ConnectorPartType;

public class Boomerang extends ProjectileCore {

    public static final String KEY_MAX_ACTIVE = "maxActiveBoomerangs";
    private static final String TAG_TOOL_UUID = "tool_uuid";

    private static final Map<String, Set<Entity>> activeBoomerangs = new ConcurrentHashMap<>();

    public Boomerang() {
        super(new PartMaterialType(TinkerTools.knifeBlade, MaterialTypes.HEAD),
                new PartMaterialType(GadgetsRegister.connector, ConnectorPartType.CONNECTOR),
                new PartMaterialType(TinkerTools.knifeBlade, MaterialTypes.HEAD));
        addCategory(Category.NO_MELEE, Category.PROJECTILE);
        setRegistryName("tinkersgadgets", "boomerang");
        setTranslationKey("tinkersgadgets.boomerang");
    }

    @Override
    public float damagePotential() {
        return 1.0f;
    }

    @Override
    public int[] getRepairParts() {
        return new int[]{0, 2};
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
        if (playerIn.getCooldownTracker().hasCooldown(itemStackIn.getItem())) {
            return ActionResult.newResult(EnumActionResult.FAIL, itemStackIn);
        }
        playerIn.setActiveHand(hand);
        return ActionResult.newResult(EnumActionResult.SUCCESS, itemStackIn);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World worldIn, net.minecraft.entity.EntityLivingBase entityLiving, int timeLeft) {
        if (ToolHelper.isBroken(stack) || !(entityLiving instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entityLiving;
        boolean ammoDepleted = this.getCurrentAmmo(stack) < 1;
        int useDuration = this.getMaxItemUseDuration(stack) - timeLeft;
        int chargeTime = getChargeTime(stack);
        float progress = Math.min(1.0F, (float) useDuration / (float) chargeTime);
        if (progress < 0.1F) {
            progress = 0.1F;
        }
        if (!worldIn.isRemote) {
            String toolId = getToolId(stack);
            if (countActive(toolId, worldIn) >= getMaxActive(stack)) {
                return;
            }
            boolean usedAmmo = !player.capabilities.isCreativeMode && !ammoDepleted && useAmmo(stack, player);
            EntityProjectileBase projectile = getProjectile(stack, stack, worldIn, player, 1.8F * progress, 0.5F * (1 - progress), progress, usedAmmo);
            if (projectile instanceof EntityBoomerang) {
                EntityBoomerang boomerang = (EntityBoomerang) projectile;
                boomerang.setToolId(toolId);
                boomerang.setConsumedAmmo(usedAmmo);
                addActiveBoomerang(toolId, boomerang);
            }
            worldIn.spawnEntity(projectile);
            worldIn.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_WITCH_THROW, SoundCategory.PLAYERS, 1.0F, 0.8F + worldIn.rand.nextFloat() * 0.4F);
            player.getCooldownTracker().setCooldown(stack.getItem(), getCooldown(stack));
            if (ammoDepleted) {
                ToolHelper.breakTool(stack, player);
            }
        }
    }

    private float getRapidBonus(ItemStack stack) {
        NBTTagCompound tag = TagUtil.getToolTag(stack);
        return tag != null && tag.hasKey(ModRapid.KEY_RAPID_BONUS) ? tag.getFloat(ModRapid.KEY_RAPID_BONUS) : 0.0f;
    }

    private int getChargeTime(ItemStack stack) {
        float reduction = getRapidBonus(stack);
        return Math.max(1, Math.round(20.0F * (1.0f - reduction)));
    }

    private int getCooldown(ItemStack stack) {
        float reduction = getRapidBonus(stack);
        return Math.max(1, Math.round(5.0F * (1.0f - reduction)));
    }

    private int getMaxActive(ItemStack stack) {
        NBTTagCompound toolTag = TagUtil.getToolTag(stack);
        return toolTag.hasKey(KEY_MAX_ACTIVE) ? toolTag.getInteger(KEY_MAX_ACTIVE) : 1;
    }

    @Override
    public ProjectileNBT buildTagData(List<Material> materials) {
        ProjectileNBT data = new ProjectileNBT();
        HeadMaterialStats head0 = materials.get(0).getStatsOrUnknown(MaterialTypes.HEAD);
        HeadMaterialStats head2 = materials.get(2).getStatsOrUnknown(MaterialTypes.HEAD);
        data.head(head0, head2);
        data.extra(materials.get(0).getStatsOrUnknown(MaterialTypes.EXTRA),
                materials.get(1).getStatsOrUnknown(MaterialTypes.EXTRA),
                materials.get(2).getStatsOrUnknown(MaterialTypes.EXTRA));
        data.accuracy = 0.95f;
        data.harvestLevel = Math.max(head0.harvestLevel, head2.harvestLevel);
        return data;
    }

    @Override
    public EntityProjectileBase getProjectile(ItemStack stack, ItemStack launcher, World world, EntityPlayer player, float speed, float inaccuracy, float power, boolean usedAmmo) {
        inaccuracy *= ProjectileNBT.from(stack).accuracy;
        return new EntityBoomerang(world, player, speed, inaccuracy, power, getProjectileStack(stack, world, player, usedAmmo), launcher);
    }

    public static String getToolId(ItemStack stack) {
        NBTTagCompound root = TagUtil.getTagSafe(stack);
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(root);
        }
        String id = root.getString(TAG_TOOL_UUID);
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            root.setString(TAG_TOOL_UUID, id);
        }
        return id;
    }

    private static int countActive(String toolId, World world) {
        Set<Entity> set = activeBoomerangs.get(toolId);
        if (set == null) {
            return 0;
        }
        set.removeIf(e -> !e.isEntityAlive() || e.world != world || world.getEntityByID(e.getEntityId()) != e);
        if (set.isEmpty()) {
            activeBoomerangs.remove(toolId);
            return 0;
        }
        return set.size();
    }

    public static void addActiveBoomerang(String toolId, Entity entity) {
        Set<Entity> set = activeBoomerangs.computeIfAbsent(toolId, k -> new HashSet<>());
        set.add(entity);
    }

    public static void removeActiveBoomerang(String toolId, Entity entity) {
        Set<Entity> set = activeBoomerangs.get(toolId);
        if (set != null) {
            set.remove(entity);
            if (set.isEmpty()) {
                activeBoomerangs.remove(toolId);
            }
        }
    }
}