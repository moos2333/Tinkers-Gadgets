package com.npstra.tinkersgadgets.compat.tconstruct.modifiers;

import com.npstra.tinkersgadgets.Config;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.common.ModelRegisterUtil;
import slimeknights.tconstruct.tools.TinkerModifiers;

public class ModifierRegister {
    private static ModCapacity CAPACITY;
    private static ModRapid RAPID;
    private static ModPower POWER;
    private static ModEfficiency EFFICIENCY;
    private static ModBouncy BOUNCY;

    public static void preInit(FMLPreInitializationEvent event) {
        if (Config.enableCapacity) {
            CAPACITY = new ModCapacity();
        }
        if (Config.enableRapid) {
            RAPID = new ModRapid();
        }
        if (Config.enablePower) {
            POWER = new ModPower();
        }
        if (Config.enableEfficiency) {
            EFFICIENCY = new ModEfficiency();
        }
        if (Config.enableBouncy) {
            BOUNCY = new ModBouncy();
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModifierModels() {
        if (!Config.enableModifierOverlays) {
            return;
        }
        registerVanillaOverlay(TinkerModifiers.modDiamond, "diamond");
        registerVanillaOverlay(TinkerModifiers.modSharpness, "sharpness");
        registerVanillaOverlay(TinkerModifiers.modReinforced, "reinforced");
        registerVanillaOverlay(TinkerModifiers.modEmerald, "emerald");
        registerVanillaOverlay(TinkerModifiers.modHaste, "haste");
        registerVanillaOverlay(TinkerModifiers.modLuck, "luck");
        registerVanillaOverlay(TinkerModifiers.modFiery, "fiery");
        registerVanillaOverlay(TinkerModifiers.modBeheading, "beheading");
        registerVanillaOverlay(TinkerModifiers.modNecrotic, "necrotic");
        registerVanillaOverlay(TinkerModifiers.modBaneOfArthopods, "bane_of_arthopods");
        registerVanillaOverlay(TinkerModifiers.modKnockback, "knockback");
        registerVanillaOverlay(TinkerModifiers.modSmite, "smite");
        registerVanillaOverlay(TinkerModifiers.modWebbed, "webbed");
    }

    @SideOnly(Side.CLIENT)
    private static void registerVanillaOverlay(slimeknights.tconstruct.library.modifiers.IModifier mod, String name) {
        if (mod != null) {
            ModelRegisterUtil.registerModifierModel(mod,
                    new ResourceLocation(com.npstra.tinkersgadgets.TinkersGadgets.MOD_ID, "models/item/modifiers/" + name));
        }
    }
}
