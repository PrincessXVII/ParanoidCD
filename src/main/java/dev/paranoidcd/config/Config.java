package dev.paranoidcd.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public class Config {
    public enum DetectionMode {
        SMART("Smart"),
        LEARNED("Learned"),
        ALL_CUSTOM("All Custom");

        public final String label;

        DetectionMode(String label) {
            this.label = label;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("paranoidcd.json");

    public static Config INSTANCE = new Config();

    public boolean enabled = true;
    public float cooldownOpacity = 0.45f;
    public float readyOpacity = 0.30f;
    public boolean showReadyOverlay = true;
    public boolean renderInHands = true;
    public boolean renderInGui = true;
    public boolean renderInWorld = true;
    public boolean detectVanillaCooldown = true;
    public boolean detectChatCooldown = true;
    public DetectionMode detectionMode = DetectionMode.SMART;
    public String nameFilter = "";
    public String chatRegex = "";
    public Set<String> learnedWeapons = new LinkedHashSet<>();
    public Set<String> ignoredWeapons = new LinkedHashSet<>();

    public static void load() {
        if (Files.exists(PATH)) {
            try {
                String json = Files.readString(PATH);
                Config loaded = GSON.fromJson(json, Config.class);
                if (loaded != null) {
                    loaded.clamp();
                    INSTANCE = loaded;
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        INSTANCE = new Config();
        save();
    }

    public static void save() {
        INSTANCE.clamp();
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(INSTANCE));
        } catch (IOException ignored) {
        }
    }

    public static void learnWeapon(String key) {
        if (key == null || key.isEmpty()) return;
        if (INSTANCE.ignoredWeapons.contains(key)) return;
        if (INSTANCE.learnedWeapons.add(key)) {
            save();
        }
    }

    public static boolean toggleHeldWeapon(String key, boolean currentlyTracked) {
        if (key == null || key.isEmpty()) return false;
        if (currentlyTracked) {
            INSTANCE.learnedWeapons.remove(key);
            INSTANCE.ignoredWeapons.add(key);
            save();
            return false;
        } else {
            INSTANCE.ignoredWeapons.remove(key);
            INSTANCE.learnedWeapons.add(key);
            save();
            return true;
        }
    }

    private void clamp() {
        cooldownOpacity = Math.max(0.0f, Math.min(1.0f, cooldownOpacity));
        readyOpacity = Math.max(0.0f, Math.min(1.0f, readyOpacity));
        if (detectionMode == null) detectionMode = DetectionMode.SMART;
        if (nameFilter == null) nameFilter = "";
        if (chatRegex == null) chatRegex = "";
        if (learnedWeapons == null) learnedWeapons = new LinkedHashSet<>();
        if (ignoredWeapons == null) ignoredWeapons = new LinkedHashSet<>();
    }
}
