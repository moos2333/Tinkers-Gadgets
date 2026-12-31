package com.npstra.tinkersgadgets.compat.tconstruct.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

public class MessageRayBeams implements IMessage {

    private static final int MAX_SEGMENTS = 64;

    private List<Segment> segments;

    public MessageRayBeams() {
        this.segments = new ArrayList<>();
    }

    public MessageRayBeams(List<Segment> segments) {
        this.segments = new ArrayList<>(segments);
    }

    public List<Segment> getSegments() {
        return segments;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int count = buf.readInt();
        if (count < 0) count = 0;
        if (count > MAX_SEGMENTS) count = MAX_SEGMENTS;
        segments = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double x1 = buf.readDouble();
            double y1 = buf.readDouble();
            double z1 = buf.readDouble();
            double x2 = buf.readDouble();
            double y2 = buf.readDouble();
            double z2 = buf.readDouble();
            float width = buf.readFloat();
            boolean muzzleFade = buf.readBoolean();
            segments.add(new Segment(new Vec3d(x1, y1, z1), new Vec3d(x2, y2, z2), width, muzzleFade));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int count = Math.min(segments.size(), MAX_SEGMENTS);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            Segment s = segments.get(i);
            buf.writeDouble(s.start.x);
            buf.writeDouble(s.start.y);
            buf.writeDouble(s.start.z);
            buf.writeDouble(s.end.x);
            buf.writeDouble(s.end.y);
            buf.writeDouble(s.end.z);
            buf.writeFloat(s.width);
            buf.writeBoolean(s.muzzleFade);
        }
    }

    public static final class Segment {
        public final Vec3d start;
        public final Vec3d end;
        public final float width;
        public final boolean muzzleFade;

        public Segment(Vec3d start, Vec3d end, float width, boolean muzzleFade) {
            this.start = start;
            this.end = end;
            this.width = width;
            this.muzzleFade = muzzleFade;
        }
    }

    public static class Handler implements IMessageHandler<MessageRayBeams, IMessage> {

        @Override
        public IMessage onMessage(MessageRayBeams message, MessageContext ctx) {
            if (ctx.side == Side.CLIENT) {
                handleOnClient(message);
            }
            return null;
        }

        @SideOnly(Side.CLIENT)
        private static void handleOnClient(MessageRayBeams message) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() ->
                    com.npstra.tinkersgadgets.compat.tconstruct.client.RayBeamRenderer.handlePacket(message));
        }
    }
}
