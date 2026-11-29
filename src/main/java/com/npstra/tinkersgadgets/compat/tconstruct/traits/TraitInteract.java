package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import slimeknights.tconstruct.library.modifiers.ModifierAspect;
import slimeknights.tconstruct.library.modifiers.ProjectileModifierTrait;
import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityBoomerang;

public class TraitInteract extends ProjectileModifierTrait implements IBoomerangTrait {

    public static final String ID = "interact_boomerang";

    public TraitInteract() {
        super(ID, 0xCC0000);
        addAspects(ModifierAspect.projectileOnly);
    }

    @Override
    public boolean onBoomerangHitBlock(EntityBoomerang boomerang, RayTraceResult hit) {
        if (boomerang.world.isRemote) return false;
        if (boomerang.isReturning()) return false;
        if (boomerang.hasInteracted()) return false;
        if (hit.sideHit == null) return false;
        EntityPlayer player = boomerang.getShooterPlayer();
        if (player == null) return false;
        BlockPos pos = hit.getBlockPos();
        IBlockState state = boomerang.world.getBlockState(pos);
        if (state.getBlock().isAir(state, boomerang.world, pos)) return false;
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(
                player, EnumHand.MAIN_HAND, pos, hit.sideHit, hit.hitVec);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled() || event.getUseBlock() == Event.Result.DENY) return false;

        boolean activated = state.getBlock().onBlockActivated(boomerang.world, pos, state, player,
                EnumHand.MAIN_HAND, hit.sideHit,
                (float) hit.hitVec.x - pos.getX(),
                (float) hit.hitVec.y - pos.getY(),
                (float) hit.hitVec.z - pos.getZ());
        if (activated) {
            boomerang.markInteracted();
        }
        return false;
    }
}