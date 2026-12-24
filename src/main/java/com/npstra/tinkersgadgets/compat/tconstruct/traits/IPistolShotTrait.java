package com.npstra.tinkersgadgets.compat.tconstruct.traits;

import net.minecraft.entity.EntityLivingBase;

public interface IPistolShotTrait {
    default int getShotPriority() { return 100; }

    default void onShotFired(ShotContext ctx) {}

    default boolean onShotHitEntity(ShotContext ctx, EntityLivingBase target) { return false; }

    default void onShotResolved(ShotContext ctx) {}
}
