package com.npstra.tinkersgadgets.compat.tconstruct.client;

import com.npstra.tinkersgadgets.compat.tconstruct.network.MessageRayBeams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RayBeamRenderer {

    private static final ResourceLocation SPRITE_LOCATION =
            new ResourceLocation("tinkersgadgets", "blocks/ray_beam_white");
    private static final String SPRITE_NAME = SPRITE_LOCATION.toString();
    private static TextureAtlasSprite beamSprite;
    private static boolean initialized;

    private RayBeamRenderer() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        MinecraftForge.EVENT_BUS.register(new SpriteRegistration());
    }

    public static void handlePacket(MessageRayBeams message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.skipRenderWorld || message.getSegments().isEmpty()) return;
        ParticleRayBeam beam = new ParticleRayBeam(mc.world, message.getSegments(), mc.world.getTotalWorldTime());
        if (beam.isEmpty()) return;
        mc.effectRenderer.addEffect(beam);
    }

    public static TextureAtlasSprite getBeamSprite() {
        if (beamSprite == null) {
            TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
            beamSprite = map.getAtlasSprite(SPRITE_NAME);
        }
        return beamSprite;
    }

    private static final class SpriteRegistration {

        @SubscribeEvent
        public void onTextureStitchPre(TextureStitchEvent.Pre event) {
            if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
                beamSprite = event.getMap().registerSprite(SPRITE_LOCATION);
            }
        }
    }
}
