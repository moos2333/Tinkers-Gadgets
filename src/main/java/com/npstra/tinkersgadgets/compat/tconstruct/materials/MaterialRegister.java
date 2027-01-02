package com.npstra.tinkersgadgets.compat.tconstruct.materials;

import com.npstra.tinkersgadgets.Config;
import com.npstra.tinkersgadgets.compat.tconstruct.traits.TraitsRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.tools.TinkerTraits;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.npstra.tinkersgadgets.compat.tconstruct.parts.ChainPartType.CHAIN;
import static com.npstra.tinkersgadgets.compat.tconstruct.parts.ConnectorPartType.CONNECTOR;
import static com.npstra.tinkersgadgets.compat.tconstruct.parts.FuelTankPartType.FUEL_TANK;
import static com.npstra.tinkersgadgets.compat.tconstruct.parts.GripPartType.GRIP;
import static com.npstra.tinkersgadgets.compat.tconstruct.parts.GunBarrelPartType.GUN_BARREL;
import static com.npstra.tinkersgadgets.compat.tconstruct.parts.HeatRayEmitterPartType.HEAT_RAY_EMITTER;

public class MaterialRegister {

    private static final MaterialDef[] MATERIALS = {
            new MaterialDef("glass", 0xD1F2EB, new ItemStack(Blocks.GLASS), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new FuelTankMaterialStats(4000, 10, 0.8f))
                    .stat(new HeatRayEmitterMaterialStats(1.0f, 0.6f))
                    .stat(new GunBarrelMaterialStats(-3, 1.1f, 0))
                    .trait(TraitsRegistry.FRACTURE, CONNECTOR)
                    .trait(TraitsRegistry.FOCUS, FUEL_TANK)
                    .trait(TraitsRegistry.DIFFRACTION, HEAT_RAY_EMITTER),

            new MaterialDef("popped_chorus", 0xb78db7, new ItemStack(Items.CHORUS_FRUIT_POPPED), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(10000, 12, 1.0f))
                    .stat(new HeatRayEmitterMaterialStats(1.5f, 0.95f))
                    .stat(new ChainMaterialStats(2, 2.0f, 0, 0.0f, 0.04f))
                    .stat(new GunBarrelMaterialStats(0, 1.1f, 0))
                    .trait(TraitsRegistry.PIERCING, CONNECTOR, HEAT_RAY_EMITTER)
                    .trait(TinkerTraits.enderference, CONNECTOR, GRIP, HEAT_RAY_EMITTER, CHAIN, GUN_BARREL, FUEL_TANK)
                    .trait(TraitsRegistry.ECHO, GRIP, CHAIN, GUN_BARREL, FUEL_TANK),

            new MaterialDef("nether_quartz", 0xe5dfd6, new ItemStack(Items.QUARTZ), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(20000, 10, 1.0f))
                    .stat(new ChainMaterialStats(1, 1.0f, 0, 0.0f, 0.03f))
                    .stat(new GunBarrelMaterialStats(-2, 1.0f, 0))
                    .stat(new HeatRayEmitterMaterialStats(2.0f, 1.5f))
                    .trait(TraitsRegistry.TRAUMA),

            new MaterialDef("shulker_shell", 0x976997, new ItemStack(Items.SHULKER_SHELL), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(4000, 20, 1.0f))
                    .stat(new GunBarrelMaterialStats(2, 1.2f, 0))
                    .stat(new ChainMaterialStats(1, 3.0f, 0, 0.0f, 0.04f))
                    .trait(TraitsRegistry.COLLECTION, CONNECTOR)
                    .trait(TraitsRegistry.SNIPING, CONNECTOR, GUN_BARREL, GRIP, FUEL_TANK, CHAIN)
                    .trait(TinkerTraits.enderference, CONNECTOR, GRIP, FUEL_TANK, GUN_BARREL, CHAIN),

            new MaterialDef("leather", 0xC76A43, new ItemStack(Items.LEATHER), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new ChainMaterialStats(2, 2.0f, 0, -0.25f, 0.0f)),

            new MaterialDef("redstone", 0xCC0000, new ItemStack(Items.REDSTONE), Material.VALUE_Shard)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(8000, 8, 1.0f))
                    .stat(new HeatRayEmitterMaterialStats(0.5f, 0.5f))
                    .stat(new ChainMaterialStats(1, 1.5f, 0, 1.0f, -0.01f))
                    .stat(new GunBarrelMaterialStats(-1, 0.9f, 0))
                    .trait(TraitsRegistry.INTERACT, CONNECTOR)
                    .trait(TraitsRegistry.PULSE, GRIP, HEAT_RAY_EMITTER, CHAIN, CONNECTOR, GUN_BARREL, FUEL_TANK)
                    .trait(TraitsRegistry.BURST, GUN_BARREL),

            new MaterialDef("enderpearl", 0x0A6E6E, new ItemStack(Items.ENDER_PEARL), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new ChainMaterialStats(1, 1.0f, 0, 0.0f, 0.1f))
                    .stat(new FuelTankMaterialStats(8000, 10, 1.2f))
                    .stat(new HeatRayEmitterMaterialStats(1.75f, 1.25f))
                    .stat(new GunBarrelMaterialStats(0, 1.2f, 0))
                    .trait(TinkerTraits.enderference, CONNECTOR, GRIP, CHAIN, HEAT_RAY_EMITTER, FUEL_TANK, GUN_BARREL)
                    .trait(TraitsRegistry.BURST, CONNECTOR, CHAIN, HEAT_RAY_EMITTER, FUEL_TANK, GUN_BARREL)
                    .trait(TraitsRegistry.GUIDANCE, GRIP),

            new MaterialDef("wool", 0xBFB5B5, new ItemStack(Blocks.WOOL), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new ChainMaterialStats(3, 2.5f, 0, -0.35f, 0.0f)),

            new MaterialDef("prismarine_crystals", 0x5FCDCD, new ItemStack(Items.PRISMARINE_CRYSTALS), Material.VALUE_Ingot)
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(5000, 8, 0.95f))
                    .stat(new ChainMaterialStats(3, 4.5f, 0, 0.25f, 0.02f))
                    .stat(new GunBarrelMaterialStats(0, 1.2f, 0))
                    .stat(new HeatRayEmitterMaterialStats(1.5f, 0.9f))
                    .trait(TraitsRegistry.SHATTER, CONNECTOR)
                    .trait(TraitsRegistry.CONDENSATION, FUEL_TANK)
                    .trait(TraitsRegistry.VORTEX, GRIP, GUN_BARREL, CONNECTOR, HEAT_RAY_EMITTER, CHAIN),

            new MaterialDef("brick", 0xb75a40, new ItemStack(Items.BRICK), Material.VALUE_Ingot)
                    .stat(new FuelTankMaterialStats(5000, 8, 0.9f))
                    .stat(new GunBarrelMaterialStats(-1, 0.85f, 0))
                    .stat(new ChainMaterialStats(1, 1.5f, 0, -0.25f, 0f))
                    .trait(TraitsRegistry.TEMPER, FUEL_TANK)
                    .trait(TraitsRegistry.REAP, CHAIN),

            new MaterialDef("netherbrick", 0x49282e, new ItemStack(Items.NETHERBRICK), Material.VALUE_Ingot)
                    .stat(new FuelTankMaterialStats(10000, 15, 1.0f))
                    .stat(new GunBarrelMaterialStats(0, 0.95f, 0))
                    .stat(new ChainMaterialStats(1, 1.0f, 0, -0.25f, 0f))
                    .trait(TraitsRegistry.PRESSURIZED, FUEL_TANK, GUN_BARREL)
                    .trait(TraitsRegistry.EXECUTE, CHAIN),
    };

    private static final MaterialDef[] PATCHES = {
            new MaterialDef("slime")
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(3000, 18, 0.7f))
                    .stat(new ChainMaterialStats(5, 3.0f, 35, 0.0f, 0.0f))
                    .stat(new GunBarrelMaterialStats(3, 0.8f, 350))
                    .stat(new HeatRayEmitterMaterialStats(1.75f, 1.0f))
                    .trait(TraitsRegistry.BOUNCING, CONNECTOR)
                    .trait(TraitsRegistry.REBOUND, GRIP)
                    .trait(TraitsRegistry.CONDUCTION, FUEL_TANK, CHAIN, GUN_BARREL)
                    .trait(TraitsRegistry.SCATTER, HEAT_RAY_EMITTER),

            new MaterialDef("blueslime")
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(2000, 12, 1.3f))
                    .stat(new ChainMaterialStats(4, 5.0f, 20, 0.0f, 0.0f))
                    .stat(new GunBarrelMaterialStats(4, 0.75f, 200))
                    .stat(new HeatRayEmitterMaterialStats(1.0f, 0.7f))
                    .trait(TraitsRegistry.DEFLECT, CONNECTOR)
                    .trait(TraitsRegistry.REBOUND, GRIP)
                    .trait(TraitsRegistry.CONDUCTION, FUEL_TANK, CHAIN, GUN_BARREL)
                    .trait(TraitsRegistry.REFRACTION, HEAT_RAY_EMITTER),

            new MaterialDef("magmaslime")
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(12000, 18, 1.2f))
                    .stat(new ChainMaterialStats(3, 3.0f, 15, 0.0f, 0.05f))
                    .stat(new HeatRayEmitterMaterialStats(1.5f, 1.4f))
                    .stat(new GunBarrelMaterialStats(1, 1.5f, 150))
                    .trait(TraitsRegistry.BOUNCING, CONNECTOR)
                    .trait(TraitsRegistry.CONDUCTION, CONNECTOR, GRIP, FUEL_TANK)
                    .trait(TraitsRegistry.REBOUND, GRIP)
                    .trait(TraitsRegistry.EBB, CHAIN)
                    .trait(TraitsRegistry.WILDFIRE, HEAT_RAY_EMITTER),

            new MaterialDef("iron")
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(10000, 10, 1.0f))
                    .stat(new ChainMaterialStats(3, 4.0f, 10, 0.0f, 0.0f))
                    .stat(new HeatRayEmitterMaterialStats(1.5f, 1.0f))
                    .stat(new GunBarrelMaterialStats(0, 1.0f, 100))
                    .trait(TraitsRegistry.INERTIA, GRIP, CONNECTOR)
                    .trait(TraitsRegistry.IMPROVED, GUN_BARREL)
                    .trait(TraitsRegistry.SWIFT, CHAIN)
                    .trait(TraitsRegistry.STEADY, FUEL_TANK)
                    .trait(TraitsRegistry.CONVERGE, HEAT_RAY_EMITTER),

            new MaterialDef("stone")
                    .stat(new FuelTankMaterialStats(1, 1, 0.01f))
                    .stat(new ChainMaterialStats(1, 1.0f, 0, -0.5f, -0.05f))
                    .stat(new GunBarrelMaterialStats(-3, 0.5f, 0))
                    .stat(new HeatRayEmitterMaterialStats(3600.0f, 0.001f)),

            new MaterialDef("cobalt")
                    .stat(new ConnectorMaterialStats())
                    .stat(new GripMaterialStats())
                    .stat(new FuelTankMaterialStats(3000, 12, 1.5f))
                    .stat(new ChainMaterialStats(4, 3.0f, 30, 0.75f, 0.01f))
                    .stat(new HeatRayEmitterMaterialStats(0.75f, 0.75f))
                    .stat(new GunBarrelMaterialStats(1, 1.15f, 300))
                    .trait(TraitsRegistry.KINETIC, CONNECTOR, GRIP, GUN_BARREL, CHAIN)
                    .trait(TraitsRegistry.RECLAIM, FUEL_TANK)
                    .trait(TraitsRegistry.RECIRCULATE, HEAT_RAY_EMITTER)
    };

    private static boolean materialsInitialized = false;
    private static Set<String> disabledMaterialSet;
    private static Set<String> disabledTraitSet;

    private static boolean isMaterialEnabled(String id) {
        return !disabledMaterialSet.contains(id);
    }

    private static boolean isTraitEnabled(String id) {
        return !disabledTraitSet.contains(id);
    }

    public static void preInit(FMLPreInitializationEvent event) {
        disabledMaterialSet = new HashSet<>(Arrays.asList(Config.disabledMaterials));
        disabledTraitSet = new HashSet<>(Arrays.asList(Config.disabledTraits));

        Material.UNKNOWN.addStats(new ConnectorMaterialStats());
        Material.UNKNOWN.addStats(new GripMaterialStats());
        Material.UNKNOWN.addStats(FuelTankMaterialStats.UNKNOWN);
        Material.UNKNOWN.addStats(HeatRayEmitterMaterialStats.UNKNOWN);
        Material.UNKNOWN.addStats(ChainMaterialStats.UNKNOWN);
        Material.UNKNOWN.addStats(GunBarrelMaterialStats.UNKNOWN);

        for (MaterialDef def : MATERIALS) {
            apply(def);
        }
        for (MaterialDef def : PATCHES) {
            apply(def);
        }
    }

    public static void loadJson(FMLPreInitializationEvent event) {
        MaterialJsonLoader.preInit(event, disabledMaterialSet, disabledTraitSet);
    }

    public static void init(FMLInitializationEvent event) {
        MaterialJsonLoader.retryPending();
        if (materialsInitialized) {
            return;
        }
        materialsInitialized = true;

        for (MaterialDef def : MATERIALS) {
            if (def.material == null) {
                continue;
            }
            if (def.grafted) {
                if (!def.material.hasItems()) {
                    def.material.addItem(def.item, 1, def.value);
                    def.material.setRepresentativeItem(def.item.getItem());
                }
            } else {
                def.material.addItem(def.item, 1, def.value);
                def.material.setRepresentativeItem(def.item.getItem());
                TinkerRegistry.integrate(def.material);
            }
        }
    }

    private static void apply(MaterialDef def) {
        Material mat;
        boolean grafted = false;
        if (def.isPatch()) {
            if (!isMaterialEnabled(def.id)) {
                return;
            }
            mat = TinkerRegistry.getMaterial(def.id);
            if (mat == Material.UNKNOWN) {
                return;
            }
        } else {
            if (!isMaterialEnabled(def.id)) {
                return;
            }
            mat = TinkerRegistry.getMaterial(def.id);
            if (mat != Material.UNKNOWN) {
                grafted = true;
            } else {
                mat = new Material(def.id, def.color, false);
                mat.setCraftable(true).setCastable(false);
                TinkerRegistry.addMaterial(mat);
                if (TinkerRegistry.getMaterial(def.id) != mat) {
                    return;
                }
            }
        }

        for (TraitDef trait : def.traits) {
            if (trait.trait == null || !isTraitEnabled(trait.trait.getIdentifier())) {
                continue;
            }
            if (trait.partTypes.length == 0) {
                mat.addTrait(trait.trait);
            } else {
                for (String partType : trait.partTypes) {
                    mat.addTrait(trait.trait, partType);
                }
            }
        }

        for (IMaterialStats stats : def.stats) {
            if (mat.getStats(stats.getIdentifier()) != null) {
                continue;
            }
            TinkerRegistry.addMaterialStats(mat, stats);
        }

        if (!def.isPatch()) {
            def.material = mat;
            def.grafted = grafted;
        }
    }

    private static final class MaterialDef {
        final String id;
        final int color;
        final ItemStack item;
        final int value;
        final List<IMaterialStats> stats = new ArrayList<>();
        final List<TraitDef> traits = new ArrayList<>();
        Material material;
        boolean grafted;

        MaterialDef(String id, int color, ItemStack item, int value) {
            this.id = id;
            this.color = color;
            this.item = item;
            this.value = value;
        }

        MaterialDef(String id) {
            this(id, 0, null, 0);
        }

        boolean isPatch() {
            return item == null;
        }

        MaterialDef stat(IMaterialStats stats) {
            this.stats.add(stats);
            return this;
        }

        MaterialDef trait(ITrait trait, String... partTypes) {
            this.traits.add(new TraitDef(trait, partTypes));
            return this;
        }
    }

    private static final class TraitDef {
        final ITrait trait;
        final String[] partTypes;

        TraitDef(ITrait trait, String... partTypes) {
            this.trait = trait;
            this.partTypes = partTypes;
        }
    }
}
