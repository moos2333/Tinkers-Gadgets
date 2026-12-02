package com.npstra.tinkersgadgets.compat.tconstruct.client.renderer;

import com.npstra.tinkersgadgets.compat.tconstruct.entity.EntityChainBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;

@SideOnly(Side.CLIENT)
public class RenderChainBlade extends Render<EntityChainBlade> {

    private static final ItemStack STICK = new ItemStack(net.minecraft.init.Items.STICK);
    private static final Vec3d DEFAULT_LOOK = new Vec3d(0.0D, 0.0D, 1.0D);

    private final RenderItem itemRenderer = Minecraft.getMinecraft().getRenderItem();
    private final FloatBuffer matrixBuffer = BufferUtils.createFloatBuffer(16);

    public RenderChainBlade(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityChainBlade entity, double x, double y, double z, float entityYaw, float partialTicks) {
        renderChainLine(entity, partialTicks);
        renderTool(entity, x, y, z, partialTicks);
    }

    private void renderChainLine(EntityChainBlade entity, float partialTicks) {
        if (entity.shootingEntity == null) return;
        double renderX = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double renderY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
        double renderZ = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;

        double playerX = entity.shootingEntity.lastTickPosX + (entity.shootingEntity.posX - entity.shootingEntity.lastTickPosX) * partialTicks;
        double playerY = entity.shootingEntity.lastTickPosY + (entity.shootingEntity.posY - entity.shootingEntity.lastTickPosY) * partialTicks + entity.shootingEntity.getEyeHeight() * 0.7;
        double playerZ = entity.shootingEntity.lastTickPosZ + (entity.shootingEntity.posZ - entity.shootingEntity.lastTickPosZ) * partialTicks;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.glLineWidth(2.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);

        int segments = 16;
        double offX = this.renderManager.viewerPosX;
        double offY = this.renderManager.viewerPosY;
        double offZ = this.renderManager.viewerPosZ;
        float alpha = entity.isReturning() ? 0.6F : 1.0F;

        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            double lx = playerX + (renderX - playerX) * t;
            double ly = playerY + (renderY - playerY) * t + Math.sin(t * Math.PI * 2) * 0.1;
            double lz = playerZ + (renderZ - playerZ) * t;
            buffer.pos(lx - offX, ly - offY, lz - offZ).color(0.6F, 0.6F, 0.6F, alpha).endVertex();
        }

        tessellator.draw();

        GlStateManager.glLineWidth(1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private void renderTool(EntityChainBlade entity, double x, double y, double z, float partialTicks) {
        ItemStack stack = entity.getArrowStack();
        if (stack.isEmpty()) {
            stack = STICK;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(0.6F, 0.6F, 0.6F);

        net.minecraft.entity.Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        Vec3d look = view != null ? view.getLookVec() : DEFAULT_LOOK;
        double hx = look.x;
        double hz = look.z;
        double hlen = Math.sqrt(hx * hx + hz * hz);
        if (hlen < 0.001) {
            hx = 0;
            hz = 1;
        } else {
            hx /= hlen;
            hz /= hlen;
        }

        matrixBuffer.clear();
        matrixBuffer.put((float) hx).put(0.0F).put((float) hz).put(0.0F);
        matrixBuffer.put(0.0F).put(1.0F).put(0.0F).put(0.0F);
        matrixBuffer.put((float) -hz).put(0.0F).put((float) hx).put(0.0F);
        matrixBuffer.put(0.0F).put(0.0F).put(0.0F).put(1.0F);
        matrixBuffer.flip();
        GL11.glMultMatrix(matrixBuffer);

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        itemRenderer.renderItem(stack, ItemCameraTransforms.TransformType.NONE);

        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityChainBlade entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}