package com.npstra.tinkersgadgets.compat.tconstruct.network;

import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;

public class RayBeamNetwork {

    private static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel("tinkersgadgets");

    public static void init() {
        INSTANCE.registerMessage(MessageRayBeams.Handler.class, MessageRayBeams.class, 0, Side.CLIENT);
    }

    public static void sendWorldBeams(List<MessageRayBeams.Segment> segments, World world, Vec3d center) {
        if (world.isRemote || segments.isEmpty()) return;
        INSTANCE.sendToAllAround(new MessageRayBeams(segments), new NetworkRegistry.TargetPoint(
                world.provider.getDimension(), center.x, center.y, center.z, 64.0D));
    }
}
