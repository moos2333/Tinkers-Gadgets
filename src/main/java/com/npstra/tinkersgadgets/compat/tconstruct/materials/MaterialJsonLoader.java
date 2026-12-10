package com.npstra.tinkersgadgets.compat.tconstruct.materials;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.npstra.tinkersgadgets.Tags;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.ChainPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.ConnectorPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.FuelTankPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.GripPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.GunBarrelPartType;
import com.npstra.tinkersgadgets.compat.tconstruct.parts.HeatRayEmitterPartType;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.traits.ITrait;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class MaterialJsonLoader {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_ID);
    private static final JsonParser PARSER = new JsonParser();
    private static final Pattern MATERIAL_ID = Pattern.compile("[A-Za-z0-9_.-]+");
    private static final List<Entry> PENDING = new ArrayList<>();
    private static boolean loaded;

    private MaterialJsonLoader() {
    }

    public static void preInit(FMLPreInitializationEvent event, Set<String> disabledMaterials,
                               Set<String> disabledTraits) {
        if (loaded) {
            return;
        }
        loaded = true;
        File root = new File(event.getModConfigurationDirectory(), Tags.MOD_ID + "/materials");
        if (!root.isDirectory()) {
            return;
        }
        Map<Part, File[]> filesByPart = new LinkedHashMap<>();
        for (Part part : Part.values()) {
            File dir = new File(root, part.folder);
            if (!dir.isDirectory()) {
                continue;
            }
            File[] files = dir.listFiles(MaterialJsonLoader::isJsonFile);
            if (files != null && files.length > 0) {
                filesByPart.put(part, files);
            }
        }
        if (filesByPart.isEmpty()) {
            return;
        }
        Map<String, ITrait> traits = collectTraits(disabledTraits);
        for (Map.Entry<Part, File[]> group : filesByPart.entrySet()) {
            for (File file : group.getValue()) {
                read(file, group.getKey(), disabledMaterials, traits);
            }
        }
    }

    public static void retryPending() {
        if (PENDING.isEmpty()) {
            return;
        }
        List<Entry> entries = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Entry entry : entries) {
            Material material = TinkerRegistry.getMaterial(entry.id);
            if (material == Material.UNKNOWN) {
                LOGGER.warn("Material {} from {} is still unknown, skipping", entry.id, entry.file.getName());
                continue;
            }
            apply(material, entry);
        }
    }

    private static boolean isJsonFile(File file) {
        return file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".json");
    }

    private static Map<String, ITrait> collectTraits(Set<String> disabledTraits) {
        Map<String, ITrait> traits = new HashMap<>();
        for (IModifier modifier : TinkerRegistry.getAllModifiers()) {
            if (modifier instanceof ITrait) {
                ITrait trait = (ITrait) modifier;
                if (!disabledTraits.contains(trait.getIdentifier())) {
                    traits.put(trait.getIdentifier(), trait);
                }
            }
        }
        return traits;
    }

    private static void read(File file, Part part, Set<String> disabledMaterials, Map<String, ITrait> traits) {
        String name = file.getName();
        String id = name.substring(0, name.length() - 5);
        if (!MATERIAL_ID.matcher(id).matches()) {
            LOGGER.warn("Invalid material id in file name: {}", name);
            return;
        }
        if (disabledMaterials.contains(id)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            JsonElement parsed = PARSER.parse(reader);
            if (!parsed.isJsonObject()) {
                throw new JsonParseException("Expected a JSON object");
            }
            JsonObject json = parsed.getAsJsonObject();
            List<ITrait> fileTraits = readTraits(json, traits);
            Entry entry = new Entry(id, part, json, fileTraits, file);
            Material material = TinkerRegistry.getMaterial(id);
            if (material == Material.UNKNOWN) {
                PENDING.add(entry);
                LOGGER.info("Deferring {} stats for {} from {}", part.statType, id, name);
            } else {
                apply(material, entry);
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read material JSON {}: {}", name, e.getMessage());
        }
    }

    private static List<ITrait> readTraits(JsonObject json, Map<String, ITrait> lookup) {
        JsonElement element = json.get("traits");
        if (element == null) {
            return Collections.emptyList();
        }
        if (!element.isJsonArray()) {
            throw new JsonParseException("traits must be an array");
        }
        List<ITrait> traits = new ArrayList<>();
        for (JsonElement item : element.getAsJsonArray()) {
            if (!item.isJsonPrimitive()) {
                throw new JsonParseException("traits must contain strings");
            }
            String id = item.getAsString();
            ITrait trait = lookup.get(id);
            if (trait == null) {
                trait = TinkerRegistry.getTrait(id);
            }
            if (trait == null) {
                LOGGER.warn("Unknown trait id: {}", id);
                continue;
            }
            boolean duplicate = false;
            for (ITrait existing : traits) {
                if (existing.getIdentifier().equals(trait.getIdentifier())) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                traits.add(trait);
            }
        }
        return traits;
    }

    private static void apply(Material material, Entry entry) {
        IMaterialStats base = material.getStats(entry.part.statType);
        if (base == null || !entry.part.defaultStats.getClass().isInstance(base)) {
            base = entry.part.defaultStats;
        }
        IMaterialStats stats;
        try {
            stats = entry.part.factory.create(entry.json, base);
        } catch (JsonParseException e) {
            LOGGER.warn("Could not apply material JSON {}: {}", entry.file.getName(), e.getMessage());
            return;
        }
        boolean overwrite = material.hasStats(entry.part.statType);
        if (overwrite) {
            material.addStats(stats);
        } else {
            TinkerRegistry.addMaterialStats(material, stats);
            if (!material.hasStats(entry.part.statType)) {
                LOGGER.warn("Stats {} from {} were rejected for {}", entry.part.statType, entry.file.getName(), entry.id);
                return;
            }
        }
        for (ITrait trait : entry.traits) {
            boolean present = false;
            for (ITrait existing : material.getAllTraitsForStats(entry.part.statType)) {
                if (existing.getIdentifier().equals(trait.getIdentifier())) {
                    present = true;
                    break;
                }
            }
            if (!present) {
                material.addTrait(trait, entry.part.statType);
            }
        }
        LOGGER.info("{} {} stats from {} to {}", overwrite ? "Overrode" : "Applied",
                entry.part.statType, entry.file.getName(), entry.id);
    }

    private static JsonElement requireNumber(JsonElement element, String key) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new JsonParseException("Missing or invalid number: " + key);
        }
        return element;
    }

    private static int readInt(JsonObject json, String key, int min, int max, int fallback) {
        JsonElement element = json.get(key);
        if (element == null) {
            return fallback;
        }
        double value = requireNumber(element, key).getAsDouble();
        if (!Double.isFinite(value) || value != Math.rint(value)) {
            throw new JsonParseException(key + " must be a finite integer");
        }
        if (value < min || value > max) {
            throw new JsonParseException(key + " must be between " + min + " and " + max);
        }
        return (int) value;
    }

    private static float readFloat(JsonObject json, String key, float min, float max, float fallback) {
        JsonElement element = json.get(key);
        if (element == null) {
            return fallback;
        }
        double value = requireNumber(element, key).getAsDouble();
        if (!Double.isFinite(value)) {
            throw new JsonParseException(key + " must be a finite number");
        }
        float parsed = (float) value;
        if (parsed < min || parsed > max) {
            throw new JsonParseException(key + " must be between " + min + " and " + max);
        }
        return parsed;
    }

    @FunctionalInterface
    private interface StatFactory {
        IMaterialStats create(JsonObject json, IMaterialStats base) throws JsonParseException;
    }

    private enum Part {
        CLASP("clasp", ConnectorPartType.CONNECTOR, new ConnectorMaterialStats(),
                (json, base) -> new ConnectorMaterialStats()),
        GRIP("grip", GripPartType.GRIP, new GripMaterialStats(),
                (json, base) -> new GripMaterialStats()),
        FUEL_TANK("fuel_tank", FuelTankPartType.FUEL_TANK, FuelTankMaterialStats.UNKNOWN, (json, base) -> {
            FuelTankMaterialStats old = (FuelTankMaterialStats) base;
            return new FuelTankMaterialStats(
                    readInt(json, "maxFuel", 1, 1000000, old.maxFuel),
                    readInt(json, "heatCapacity", 1, 100000, old.heatCapacity),
                    readFloat(json, "efficiency", FuelTankMaterialStats.MIN_EFFICIENCY,
                            FuelTankMaterialStats.MAX_EFFICIENCY, old.efficiency));
        }),
        HEAT_RAY_EMITTER("heat_ray_emitter", HeatRayEmitterPartType.HEAT_RAY_EMITTER,
                HeatRayEmitterMaterialStats.UNKNOWN, (json, base) -> {
            HeatRayEmitterMaterialStats old = (HeatRayEmitterMaterialStats) base;
            return new HeatRayEmitterMaterialStats(
                    readFloat(json, "chargeTime", HeatRayEmitterMaterialStats.MIN_CHARGE_TIME,
                            HeatRayEmitterMaterialStats.MAX_CHARGE_TIME, old.chargeTime),
                    readFloat(json, "power", HeatRayEmitterMaterialStats.MIN_POWER,
                            HeatRayEmitterMaterialStats.MAX_POWER, old.power));
        }),
        CHAIN("chain", ChainPartType.CHAIN, ChainMaterialStats.UNKNOWN, (json, base) -> {
            ChainMaterialStats old = (ChainMaterialStats) base;
            return new ChainMaterialStats(
                    readInt(json, "maxBounces", ChainMaterialStats.MIN_MAX_BOUNCES,
                            ChainMaterialStats.MAX_MAX_BOUNCES, old.maxBounces),
                    readFloat(json, "bounceRange", ChainMaterialStats.MIN_BOUNCE_RANGE,
                            ChainMaterialStats.MAX_BOUNCE_RANGE, old.bounceRange),
                    readInt(json, "ammoBonus", ChainMaterialStats.MIN_AMMO_BONUS,
                            ChainMaterialStats.MAX_AMMO_BONUS, old.ammoBonus),
                    readFloat(json, "speedRate", ChainMaterialStats.MIN_SPEED_RATE,
                            ChainMaterialStats.MAX_SPEED_RATE, old.speedRate),
                    readFloat(json, "comboBonus", ChainMaterialStats.MIN_COMBO_BONUS,
                            ChainMaterialStats.MAX_COMBO_BONUS, old.comboBonus));
        }),
        BARREL("barrel", GunBarrelPartType.GUN_BARREL, GunBarrelMaterialStats.UNKNOWN, (json, base) -> {
            GunBarrelMaterialStats old = (GunBarrelMaterialStats) base;
            return new GunBarrelMaterialStats(
                    readInt(json, "ammoBonus", GunBarrelMaterialStats.MIN_AMMO_BONUS,
                            GunBarrelMaterialStats.MAX_AMMO_BONUS, old.ammoBonus),
                    readFloat(json, "rangedDamage", GunBarrelMaterialStats.MIN_RANGED_DAMAGE,
                            GunBarrelMaterialStats.MAX_RANGED_DAMAGE, old.rangedDamage),
                    readInt(json, "durabilityBonus", GunBarrelMaterialStats.MIN_DURABILITY_BONUS,
                            GunBarrelMaterialStats.MAX_DURABILITY_BONUS, old.durabilityBonus));
        });

        private final String folder;
        private final String statType;
        private final IMaterialStats defaultStats;
        private final StatFactory factory;

        Part(String folder, String statType, IMaterialStats defaultStats, StatFactory factory) {
            this.folder = folder;
            this.statType = statType;
            this.defaultStats = defaultStats;
            this.factory = factory;
        }
    }

    private static final class Entry {
        private final String id;
        private final Part part;
        private final JsonObject json;
        private final List<ITrait> traits;
        private final File file;

        private Entry(String id, Part part, JsonObject json, List<ITrait> traits, File file) {
            this.id = id;
            this.part = part;
            this.json = json;
            this.traits = traits;
            this.file = file;
        }
    }
}
