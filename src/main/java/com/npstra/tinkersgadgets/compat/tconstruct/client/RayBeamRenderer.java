package com.npstra.tinkersgadgets.compat.tconstruct.client;

import com.npstra.tinkersgadgets.compat.tconstruct.network.MessageRayBeams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@SideOnly(Side.CLIENT)
public class RayBeamRenderer {

    private static final double LIFE_TICKS = 6.0D;
    private static final double HOLD_TICKS = 2.0D;

    private static final RayBeamRenderer INSTANCE = new RayBeamRenderer();
    private static final List<ActiveBeam> ACTIVE = new ArrayList<>();
    private static boolean registered = false;

    private RayBeamRenderer() {
    }

    public static void handlePacket(MessageRayBeams message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.skipRenderWorld) return;
        long now = mc.world.getTotalWorldTime();
        for (MessageRayBeams.Segment s : message.getSegments()) {
            if (s.width <= 0.0F || s.start.distanceTo(s.end) < 0.02D) continue;
            ACTIVE.add(new ActiveBeam(s, now));
        }
        if (!registered && !ACTIVE.isEmpty()) {
            MinecraftForge.EVENT_BUS.register(INSTANCE);
            registered = true;
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            clearAndUnregister();
            return;
        }
        float pt = event.getPartialTicks();
        double now = mc.world.getTotalWorldTime() + pt;
        Iterator<ActiveBeam> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveBeam b = it.next();
            double age = now - b.startTick;
            if (b.world != mc.world || age < 0.0D || age >= LIFE_TICKS) it.remove();
        }
        if (ACTIVE.isEmpty()) {
            clearAndUnregister();
            return;
        }

        RenderManager rm = mc.getRenderManager();
        double vx = rm.viewerPosX;
        double vy = rm.viewerPosY;
        double vz = rm.viewerPosZ;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);

        for (ActiveBeam beam : ACTIVE) {
            double age = now - beam.startTick;
            float fade = age <= HOLD_TICKS ? 1.0F
                    : (float) Math.max(0.0D, 1.0D - (age - HOLD_TICKS) / (LIFE_TICKS - HOLD_TICKS));
            float width = beam.width * (0.55F + 0.45F * fade);

            int n = beam.points.size();
            Vec3d[] pts = new Vec3d[n];
            Vec3d[] sides = new Vec3d[n];
            for (int i = 0; i < n; i++) {
                pts[i] = new Vec3d(beam.points.get(i).x - vx, beam.points.get(i).y - vy, beam.points.get(i).z - vz);
            }
            for (int i = 0; i < n; i++) {
                Vec3d prev = pts[Math.max(0, i - 1)];
                Vec3d next = pts[Math.min(n - 1, i + 1)];
                Vec3d tangent = next.subtract(prev);
                if (tangent.lengthSquared() < 1.0E-8D) continue;
                tangent = tangent.normalize();
                Vec3d toCam = new Vec3d(vx, vy, vz).subtract(beam.points.get(i));
                if (toCam.lengthSquared() < 1.0E-4D) toCam = new Vec3d(0.0D, 1.0D, 0.0D);
                Vec3d side = tangent.crossProduct(toCam);
                if (side.lengthSquared() < 1.0E-8D) {
                    side = tangent.crossProduct(new Vec3d(1.0D, 0.0D, 0.0D));
                }
                double lenSq = side.lengthSquared();
                sides[i] = lenSq < 1.0E-8D ? new Vec3d(width, 0.0D, 0.0D) : side.normalize().scale(width);
            }

            for (int i = 0; i < n - 1; i++) {
                Vec3d s0 = sides[i];
                Vec3d s1 = sides[i + 1];
                if (s0 == null) s0 = sides[Math.min(n - 1, i + 1)];
                if (s1 == null) s1 = s0;
                if (s0 == null || s1 == null) continue;
                Vec3d p0 = pts[i];
                Vec3d p1 = pts[i + 1];

                emitQuad(buffer, p0, p1, s0, s1, 3.4D, 1.0F, 0.42F, 0.08F, 0.20F * fade);
                emitQuad(buffer, p0, p1, s0, s1, 1.7D, 1.0F, 0.66F, 0.20F, 0.45F * fade);
                emitQuad(buffer, p0, p1, s0, s1, 0.6D, 1.0F, 0.96F, 0.84F, 1.0F * fade);
            }
        }

        tessellator.draw();

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.alphaFunc(516, 0.1F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                OpenGlHelper.lastBrightnessX, OpenGlHelper.lastBrightnessY);
        GlStateManager.popMatrix();
    }

    private static void emitQuad(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d s0, Vec3d s1,
                                 double scale, float r, float g, float b, float a) {
        double w0x = s0.x * scale, w0y = s0.y * scale, w0z = s0.z * scale;
        double w1x = s1.x * scale, w1y = s1.y * scale, w1z = s1.z * scale;
        buffer.pos(p0.x + w0x, p0.y + w0y, p0.z + w0z).color(r, g, b, a).endVertex();
        buffer.pos(p0.x - w0x, p0.y - w0y, p0.z - w0z).color(r, g, b, a).endVertex();
        buffer.pos(p1.x - w1x, p1.y - w1y, p1.z - w1z).color(r, g, b, a).endVertex();
        buffer.pos(p1.x + w1x, p1.y + w1y, p1.z + w1z).color(r, g, b, a).endVertex();
    }

    private static void clearAndUnregister() {
        ACTIVE.clear();
        if (registered) {
            MinecraftForge.EVENT_BUS.unregister(INSTANCE);
            registered = false;
        }
    }

    private static final class ActiveBeam {
        final List<Vec3d> points;
        final float width;
        final long startTick;
        final net.minecraft.world.World world;

        ActiveBeam(MessageRayBeams.Segment segment, long startTick) {
            this.points = new ArrayList<>();
            this.points.add(segment.start);
            this.points.add(segment.end);
            this.width = segment.width;
            this.startTick = startTick;
            this.world = Minecraft.getMinecraft().world;
        }
    }
}
