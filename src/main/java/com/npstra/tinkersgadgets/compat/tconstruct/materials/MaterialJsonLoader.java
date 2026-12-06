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
            IMaterialStats stats = part.factory.create(json);
            List<ITrait> fileTraits = readTraits(json, traits);
            Material material = TinkerRegistry.getMaterial(id);
            Entry entry = new Entry(id, part, stats, fileTraits, file);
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
        if (material.hasStats(entry.part.statType)) {
            LOGGER.debug("Skipping {}: {} already has {} stats", entry.file.getName(), entry.id, entry.part.statType);
            return;
        }
        TinkerRegistry.addMaterialStats(material, entry.stats);
        if (!material.hasStats(entry.part.statType)) {
            LOGGER.warn("Stats {} from {} were rejected for {}", entry.part.statType, entry.file.getName(), entry.id);
            return;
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
        LOGGER.info("Applied {} stats from {} to {}", entry.part.statType, entry.file.getName(), entry.id);
    }

    private static JsonElement requireNumber(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new JsonParseException("Missing or invalid number: " + key);
        }
        return element;
    }

    private static int readInt(JsonObject json, String key, int min, int max) {
        double value = requireNumber(json, key).getAsDouble();
        if (!Double.isFinite(value) || value != Math.rint(value)) {
            throw new JsonParseException(key + " must be a finite integer");
        }
        if (value < min || value > max) {
            throw new JsonParseException(key + " must be between " + min + " and " + max);
        }
        return (int) value;
    }

    private static float readFloat(JsonObject json, String key, float min, float max) {
        double value = requireNumber(json, key).getAsDouble();
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new JsonParseException(key + " must be between " + min + " and " + max);
        }
        return (float) value;
    }

    @FunctionalInterface
    private interface StatFactory {
        IMaterialStats create(JsonObject json) throws JsonParseException;
    }

    private enum Part {
        CLASP("clasp", ConnectorPartType.CONNECTOR, json -> new ConnectorMaterialStats()),
        GRIP("grip", GripPartType.GRIP, json -> new GripMaterialStats()),
        FUEL_TANK("fuel_tank", FuelTankPartType.FUEL_TANK, json -> new FuelTankMaterialStats(
                readInt(json, "maxFuel", 1, 1000000),
                readInt(json, "heatCapacity", 1, 100000),
                readFloat(json, "efficiency", 0.1f, 2.0f))),
        HEAT_RAY_EMITTER("heat_ray_emitter", HeatRayEmitterPartType.HEAT_RAY_EMITTER, json -> new HeatRayEmitterMaterialStats(
                readFloat(json, "chargeTime", 0.05f, 3600.0f),
                readFloat(json, "power", 0.01f, 100.0f))),
        CHAIN("chain", ChainPartType.CHAIN, json -> new ChainMaterialStats(
                readInt(json, "maxBounces", 0, 100),
                readFloat(json, "bounceRange", 0.0f, 100.0f),
                readInt(json, "ammoBonus", -10000, 10000),
                readFloat(json, "speedRate", -100.0f, 100.0f),
                readFloat(json, "comboBonus", -100.0f, 100.0f))),
        BARREL("barrel", GunBarrelPartType.GUN_BARREL, json -> new GunBarrelMaterialStats(
                readInt(json, "ammoBonus", -10000, 10000),
                readFloat(json, "rangedDamage", 0.01f, 100.0f),
                readInt(json, "durabilityBonus", -100000, 100000)));

        private final String folder;
        private final String statType;
        private final StatFactory factory;

        Part(String folder, String statType, StatFactory factory) {
            this.folder = folder;
            this.statType = statType;
            this.factory = factory;
        }
    }

    private static final class Entry {
        private final String id;
        private final Part part;
        private final IMaterialStats stats;
        private final List<ITrait> traits;
        private final File file;

        private Entry(String id, Part part, IMaterialStats stats, List<ITrait> traits, File file) {
            this.id = id;
            this.part = part;
            this.stats = stats;
            this.traits = traits;
            this.file = file;
        }
    }
}
