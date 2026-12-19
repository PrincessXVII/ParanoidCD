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
    public String nameFilter = "";
    public String chatRegex = "";
    public Set<String> learnedWeapons = new LinkedHashSet<>();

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
        if (INSTANCE.learnedWeapons.add(key)) {
            save();
        }
    }

    public static boolean toggleLearned(String key) {
        if (key == null || key.isEmpty()) return false;
        boolean added;
        if (INSTANCE.learnedWeapons.contains(key)) {
            INSTANCE.learnedWeapons.remove(key);
            added = false;
        } else {
            INSTANCE.learnedWeapons.add(key);
            added = true;
        }
        save();
        return added;
    }

    private void clamp() {
        cooldownOpacity = Math.max(0.0f, Math.min(1.0f, cooldownOpacity));
        readyOpacity = Math.max(0.0f, Math.min(1.0f, readyOpacity));
        if (nameFilter == null) nameFilter = "";
        if (chatRegex == null) chatRegex = "";
        if (learnedWeapons == null) learnedWeapons = new LinkedHashSet<>();
    }
}
