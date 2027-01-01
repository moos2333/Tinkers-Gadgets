package com.npstra.tinkersgadgets.compat.tconstruct.client;

import com.npstra.tinkersgadgets.compat.tconstruct.network.MessageRayBeams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public class ParticleRayBeam extends Particle {

    private static final double LIFE_TICKS = 6.0D;
    private static final double HOLD_TICKS = 2.0D;
    private static final double MUZZLE_FADE_LENGTH = 0.5D;
    private static final float MUZZLE_START_ALPHA = 0.25F;
    private static final double[] COS8 = new double[8];
    private static final double[] SIN8 = new double[8];

    static {
        for (int i = 0; i < 8; i++) {
            double angle = i * (Math.PI / 4.0D);
            COS8[i] = Math.cos(angle);
            SIN8[i] = Math.sin(angle);
        }
    }

    private final List<MessageRayBeams.Segment> segments;
    private final long startTick;

    public ParticleRayBeam(World world, List<MessageRayBeams.Segment> source, long startTick) {
        super(world, source.get(0).start.x, source.get(0).start.y, source.get(0).start.z);
        this.startTick = startTick;
        this.segments = new ArrayList<>(source.size());
        double sumX = 0.0D, sumY = 0.0D, sumZ = 0.0D;
        for (MessageRayBeams.Segment s : source) {
            if (!(s.width > 0.0F) || s.width > 8.0F || s.start.distanceTo(s.end) < 0.02D) continue;
            this.segments.add(s);
            sumX += (s.start.x + s.end.x) * 0.5D;
            sumY += (s.start.y + s.end.y) * 0.5D;
            sumZ += (s.start.z + s.end.z) * 0.5D;
        }
        if (!this.segments.isEmpty()) {
            double inv = 1.0D / this.segments.size();
            this.setPosition(sumX * inv, sumY * inv, sumZ * inv);
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
        }
        this.particleGravity = 0.0F;
        this.canCollide = false;
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;
        this.particleMaxAge = (int) LIFE_TICKS;
        this.setSize(0.0F, 0.0F);
    }

    public boolean isEmpty() {
        return segments.isEmpty();
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    @Override
    public boolean shouldDisableDepth() {
        return true;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (Minecraft.getMinecraft().world != this.world
                || this.world.getTotalWorldTime() - this.startTick >= LIFE_TICKS) {
            setExpired();
        }
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entityIn, float partialTicks,
                               float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        if (segments.isEmpty()) return;
        double now = this.world.getTotalWorldTime() + partialTicks;
        double age = now - this.startTick;
        if (age < 0.0D || age >= LIFE_TICKS) return;

        TextureAtlasSprite sprite = RayBeamRenderer.getBeamSprite();
        float u = sprite.getInterpolatedU(8.0D);
        float v = sprite.getInterpolatedV(8.0D);
        double vx = interpPosX;
        double vy = interpPosY;
        double vz = interpPosZ;

        boolean prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean prevCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int prevShade = GL11.glGetInteger(GL11.GL_SHADE_MODEL);
        int prevSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int prevDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int prevSrcA = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int prevDstA = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

        Tessellator tessellator = Tessellator.getInstance();
        tessellator.draw();
        boolean batchOpen = false;
        try {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            GlStateManager.disableCull();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
            batchOpen = true;

            float uFade = age <= HOLD_TICKS ? 0.0F
                    : (float) Math.min(1.0D, (age - HOLD_TICKS) / (LIFE_TICKS - HOLD_TICKS));
            float fade = 1.0F - uFade * uFade * (3.0F - 2.0F * uFade);

            for (MessageRayBeams.Segment seg : segments) {
                float width = seg.width * (0.55F + 0.45F * fade);
                Vec3d p0 = new Vec3d(seg.start.x - vx, seg.start.y - vy, seg.start.z - vz);
                Vec3d p1 = new Vec3d(seg.end.x - vx, seg.end.y - vy, seg.end.z - vz);
                Vec3d axis = p1.subtract(p0);
                if (axis.lengthSquared() < 1.0E-8D) continue;
                axis = axis.normalize();
                Vec3d upRef = Math.abs(axis.y) > 0.95D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
                Vec3d uVec = axis.crossProduct(upRef).normalize();
                Vec3d vVec = axis.crossProduct(uVec).normalize();

                emitBeamShell(buffer, p0, p1, uVec, vVec, u, v, width * 3.4F,
                        1.0F, 0.38F, 0.06F, 0.10F * fade, seg.muzzleFade);
                emitBeamShell(buffer, p0, p1, uVec, vVec, u, v, width * 1.7F,
                        1.0F, 0.64F, 0.18F, 0.28F * fade, seg.muzzleFade);
                emitBeamShell(buffer, p0, p1, uVec, vVec, u, v, width * 0.55F,
                        1.0F, 0.95F, 0.82F, 0.55F * fade, seg.muzzleFade);
            }

            tessellator.draw();
            batchOpen = false;
        } finally {
            if (batchOpen) {
                tessellator.draw();
            }
            GlStateManager.tryBlendFuncSeparate(prevSrcRgb, prevDstRgb, prevSrcA, prevDstA);
            if (prevBlend) GlStateManager.enableBlend();
            else GlStateManager.disableBlend();
            if (prevCull) GlStateManager.enableCull();
            else GlStateManager.disableCull();
            GlStateManager.shadeModel(prevShade);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        }
    }

    private static void emitBeamShell(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d u, Vec3d v,
                                      float texU, float texV, float radius,
                                      float r, float g, float b, float alpha, boolean muzzleFade) {
        if (!muzzleFade) {
            emitTubeShell(buffer, p0, p1, u, v, texU, texV, radius, r, g, b, alpha, alpha);
            return;
        }
        Vec3d delta = p1.subtract(p0);
        double length = delta.length();
        double t = length > 1.0E-4D ? Math.min(1.0D, MUZZLE_FADE_LENGTH / length) : 1.0D;
        Vec3d mid = p0.add(delta.scale(t));
        emitTubeShell(buffer, p0, mid, u, v, texU, texV, radius, r, g, b, alpha * MUZZLE_START_ALPHA, alpha);
        if (t < 1.0D) {
            emitTubeShell(buffer, mid, p1, u, v, texU, texV, radius, r, g, b, alpha, alpha);
        }
    }

    private static void emitTubeShell(BufferBuilder buffer, Vec3d p0, Vec3d p1, Vec3d u, Vec3d v,
                                      float texU, float texV, float radius,
                                      float r, float g, float b, float alphaStart, float alphaEnd) {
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

            buffer.pos(ax0, ay0, az0).tex(texU, texV).color(r, g, b, alphaStart).lightmap(240, 240).endVertex();
            buffer.pos(ax1, ay1, az1).tex(texU, texV).color(r, g, b, alphaStart).lightmap(240, 240).endVertex();
            buffer.pos(bx1, by1, bz1).tex(texU, texV).color(r, g, b, alphaEnd).lightmap(240, 240).endVertex();
            buffer.pos(bx0, by0, bz0).tex(texU, texV).color(r, g, b, alphaEnd).lightmap(240, 240).endVertex();
        }
    }
}
