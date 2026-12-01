package com.killeffectsx;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

public class KillConfig {
    public enum Targets {
        ALL("All living things"),
        HOSTILE("Hostile mobs only"),
        PLAYERS("Players only");

        public final String label;

        Targets(String label) {
            this.label = label;
        }
    }

    /** Beacon laser color presets (RGB). */
    public static final int[] COLORS = {0x55FFFF, 0xFFFFFF, 0xFF3030, 0x40FF40, 0xFFD700, 0xB050FF, 0xFF8800};
    public static final String[] COLOR_NAMES = {"Cyan", "White", "Red", "Green", "Gold", "Purple", "Orange"};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("killeffectsx.json");
    private static KillConfig instance;

    public boolean enabled = true;
    public float intensity = 1.0f;
    public float volume = 1.0f;
    public Targets targets = Targets.ALL;
    public int colorIndex = 0;
    public boolean banMessage = true;
    public Map<WeaponType, EffectType> effects = new EnumMap<>(WeaponType.class);

    public static KillConfig get() {
        if (instance == null) load();
        return instance;
    }

    public int color() {
        return COLORS[Math.floorMod(colorIndex, COLORS.length)];
    }

    public EffectType effectFor(WeaponType w) {
        return effects.getOrDefault(w, EffectType.NONE);
    }

    public static void load() {
        KillConfig c = null;
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                c = GSON.fromJson(r, KillConfig.class);
            } catch (Exception e) {
                KillEffectsXClient.LOGGER.warn("Could not read config, using defaults", e);
            }
        }
        if (c == null) c = new KillConfig();
        EnumMap<WeaponType, EffectType> fixed = new EnumMap<>(WeaponType.class);
        if (c.effects != null) fixed.putAll(c.effects);
        c.effects = fixed;
        if (c.targets == null) c.targets = Targets.ALL;
        c.fillDefaults();
        instance = c;
        save();
    }

    private void fillDefaults() {
        effects.putIfAbsent(WeaponType.SWORD, EffectType.SOUL_RELEASE);
        effects.putIfAbsent(WeaponType.AXE, EffectType.BAN_HAMMER);
        effects.putIfAbsent(WeaponType.MACE, EffectType.TNT);
        effects.putIfAbsent(WeaponType.BOW, EffectType.FIREWORKS);
        effects.putIfAbsent(WeaponType.CROSSBOW, EffectType.BEACON_LASER);
        effects.putIfAbsent(WeaponType.TRIDENT, EffectType.LIGHTNING);
        effects.putIfAbsent(WeaponType.SPEAR, EffectType.METEOR);
        effects.putIfAbsent(WeaponType.OTHER, EffectType.NONE);
    }

    public static void save() {
        if (instance == null) return;
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(PATH)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException e) {
            KillEffectsXClient.LOGGER.warn("Could not save config", e);
        }
    }
}
