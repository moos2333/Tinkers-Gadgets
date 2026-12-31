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
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@SideOnly(Side.CLIENT)
public class RayBeamRenderer {

    private static final double LIFE_TICKS = 6.0D;
    private static final double HOLD_TICKS = 2.0D;
    private static final double MUZZLE_FADE_LENGTH = 2.5D;
    private static final int MAX_ACTIVE_BEAMS = 256;
    private static final double[] COS8 = new double[8];
    private static final double[] SIN8 = new double[8];

    static {
        for (int i = 0; i < 8; i++) {
            double angle = i * (Math.PI / 4.0D);
            COS8[i] = Math.cos(angle);
            SIN8[i] = Math.sin(angle);
        }
    }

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
            if (ACTIVE.size() >= MAX_ACTIVE_BEAMS) ACTIVE.remove(0);
            ACTIVE.add(new ActiveBeam(s, now, mc.world));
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

        boolean prevCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean prevLighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean prevAlpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean prevTexture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean prevDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int prevShadeModel = GL11.glGetInteger(GL11.GL_SHADE_MODEL);

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        try {
            buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);

            for (ActiveBeam beam : ACTIVE) {
                double age = now - beam.startTick;
                float u = age <= HOLD_TICKS ? 0.0F
                        : (float) Math.min(1.0D, (age - HOLD_TICKS) / (LIFE_TICKS - HOLD_TICKS));
                float fade = 1.0F - u * u * (3.0F - 2.0F * u);
                float width = beam.width * (0.55F + 0.45F * fade);

                Vec3d p0 = new Vec3d(beam.start.x - vx, beam.start.y - vy, beam.start.z - vz);
                Vec3d p1 = new Vec3d(beam.end.x - vx, beam.end.y - vy, beam.end.z - vz);
                Vec3d axis = p1.subtract(p0);
                if (axis.lengthSquared() < 1.0E-8D) continue;
                axis = axis.normalize();
                Vec3d upRef = Math.abs(axis.y) > 0.95D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
                Vec3d uVec = axis.crossProduct(upRef).normalize();
                Vec3d vVec = axis.crossProduct(uVec).normalize();

                emitBeamShell(buffer, p0, p1, uVec, vVec, width * 3.4F,
                        1.0F, 0.38F, 0.06F, 0.10F * fade, beam.muzzleFade);
                emitBeamShell(buffer, p0, p1, uVec, vVec, width * 1.7F,
                        1.0F, 0.64F, 0.18F, 0.28F * fade, beam.muzzleFade);
                emitBeamShell(buffer, p0, p1, uVec, vVec, width * 0.55F,
                        1.0F, 0.95F, 0.82F, 0.55F * fade, beam.muzzleFade);
            }

            tessellator.draw();
        } finally {
            if (prevDepthMask) GlStateManager.depthMask(true);
            else GlStateManager.depthMask(false);
            if (prevBlend) GlStateManager.enableBlend();
            else GlStateManager.disableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            if (prevLighting) GlStateManager.enableLighting();
            else GlStateManager.disableLighting();
            if (prevCull) GlStateManager.enableCull();
            else GlStateManager.disableCull();
            if (prevAlpha) GlStateManager.enableAlpha();
            else GlStateManager.disableAlpha();
            if (prevTexture) GlStateManager.enableTexture2D();
            else GlStateManager.disableTexture2D();
            GlStateManager.shadeModel(prevShadeModel);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                    OpenGlHelper.lastBrightnessX, OpenGlHelper.lastBrightnessY);
        }
    }

    private static void emitBeamShell(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d u, Vec3d v,
                                      float radius, float r, float g, float b, float alpha, boolean muzzleFade) {
        if (!muzzleFade) {
            emitTubeShell(buffer, p0, p1, u, v, radius, r, g, b, alpha, alpha);
            return;
        }
        Vec3d delta = p1.subtract(p0);
        double length = delta.length();
        double t = length > 1.0E-4D ? Math.min(1.0D, MUZZLE_FADE_LENGTH / length) : 1.0D;
        Vec3d mid = p0.add(delta.scale(t));
        emitTubeShell(buffer, p0, mid, u, v, radius, r, g, b, 0.0F, alpha);
        if (t < 1.0D) {
            emitTubeShell(buffer, mid, p1, u, v, radius, r, g, b, alpha, alpha);
        }
    }

    private static void emitTubeShell(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d u, Vec3d v,
                                      float radius, float r, float g, float b, float alphaStart, float alphaEnd) {
        for (int k = 0; k < 8; k++) {
            int kn = (k + 1) & 7;
            double c0x = u.x * COS8[k] + v.x * SIN8[k];
            double c0y = u.y * COS8[k] + v.y * SIN8[k];
            double c0z = u.z * COS8[k] + v.z * SIN8[k];
            double c1x = u.x * COS8[kn] + v.x * SIN8[kn];
            double c1y = u.y * COS8[kn] + v.y * SIN8[kn];
            double c1z = u.z * COS8[kn] + v.z * SIN8[kn];

            double ax0 = p0.x + c0x * radius, ay0 = p0.y + c0y * radius, az0 = p0.z + c0z * radius;
            double ax1 = p0.x + c1x * radius, ay1 = p0.y + c1y * radius, az1 = p0.z + c1z * radius;
            double bx0 = p1.x + c0x * radius, by0 = p1.y + c0y * radius, bz0 = p1.z + c0z * radius;
            double bx1 = p1.x + c1x * radius, by1 = p1.y + c1y * radius, bz1 = p1.z + c1z * radius;

            buffer.pos(ax0, ay0, az0).color(r, g, b, alphaStart).endVertex();
            buffer.pos(ax1, ay1, az1).color(r, g, b, alphaStart).endVertex();
            buffer.pos(bx1, by1, bz1).color(r, g, b, alphaEnd).endVertex();

            buffer.pos(ax0, ay0, az0).color(r, g, b, alphaStart).endVertex();
            buffer.pos(bx1, by1, bz1).color(r, g, b, alphaEnd).endVertex();
            buffer.pos(bx0, by0, bz0).color(r, g, b, alphaEnd).endVertex();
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
        final Vec3d start;
        final Vec3d end;
        final float width;
        final boolean muzzleFade;
        final long startTick;
        final World world;

        ActiveBeam(MessageRayBeams.Segment segment, long startTick, World world) {
            this.start = segment.start;
            this.end = segment.end;
            this.width = segment.width;
            this.muzzleFade = segment.muzzleFade;
            this.startTick = startTick;
            this.world = world;
        }
    }
}
