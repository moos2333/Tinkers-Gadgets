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
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(7425);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(4, DefaultVertexFormats.POSITION_COLOR);

        for (ActiveBeam beam : ACTIVE) {
            double age = now - beam.startTick;
            float fade = age <= HOLD_TICKS ? 1.0F
                    : (float) Math.max(0.0D, 1.0D - (age - HOLD_TICKS) / (LIFE_TICKS - HOLD_TICKS));
            float width = beam.width * (0.55F + 0.45F * fade);

            int n = beam.points.size();
            Vec3d[] pts = new Vec3d[n];
            for (int i = 0; i < n; i++) {
                pts[i] = new Vec3d(beam.points.get(i).x - vx, beam.points.get(i).y - vy, beam.points.get(i).z - vz);
            }

            for (int i = 0; i < n - 1; i++) {
                Vec3d p0 = pts[i];
                Vec3d p1 = pts[i + 1];
                Vec3d axis = p1.subtract(p0);
                if (axis.lengthSquared() < 1.0E-8D) continue;
                axis = axis.normalize();
                Vec3d mid = p0.add(p1).scale(0.5D);
                Vec3d side = axis.crossProduct(mid.scale(-1.0D));
                if (side.lengthSquared() < 1.0E-4D) {
                    Vec3d upRef = Math.abs(axis.y) > 0.95D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
                    side = axis.crossProduct(upRef);
                }
                if (side.lengthSquared() < 1.0E-8D) continue;
                side = side.normalize();

                emitGradientLayer(buffer, p0, p1, side, width * 3.4F, 0.4F,
                        1.0F, 0.40F, 0.07F, 0.14F * fade);
                emitGradientLayer(buffer, p0, p1, side, width * 1.7F, 0.5F,
                        1.0F, 0.65F, 0.18F, 0.22F * fade);
                emitGradientLayer(buffer, p0, p1, side, width * 0.55F, 0.65F,
                        1.0F, 0.96F, 0.85F, 0.8F * fade);
            }
        }

        tessellator.draw();

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.shadeModel(7424);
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

    private static void emitGradientLayer(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d d, float halfW,
                                          float coreFrac, float r, float g, float b, float alpha) {
        float[] offsets = {-1.0F, -coreFrac, coreFrac, 1.0F};
        float[] alphas = {0.0F, alpha, alpha, 0.0F};
        for (int k = 0; k < 3; k++) {
            float a0 = offsets[k] * halfW;
            float a1 = offsets[k + 1] * halfW;
            float c0 = alphas[k];
            float c1 = alphas[k + 1];
            buffer.pos(p0.x + d.x * a0, p0.y + d.y * a0, p0.z + d.z * a0).color(r, g, b, c0).endVertex();
            buffer.pos(p0.x + d.x * a1, p0.y + d.y * a1, p0.z + d.z * a1).color(r, g, b, c1).endVertex();
            buffer.pos(p1.x + d.x * a1, p1.y + d.y * a1, p1.z + d.z * a1).color(r, g, b, c1).endVertex();
            buffer.pos(p0.x + d.x * a0, p0.y + d.y * a0, p0.z + d.z * a0).color(r, g, b, c0).endVertex();
            buffer.pos(p1.x + d.x * a1, p1.y + d.y * a1, p1.z + d.z * a1).color(r, g, b, c1).endVertex();
            buffer.pos(p1.x + d.x * a0, p1.y + d.y * a0, p1.z + d.z * a0).color(r, g, b, c0).endVertex();
        }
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
