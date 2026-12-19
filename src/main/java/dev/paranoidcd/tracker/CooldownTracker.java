package dev.paranoidcd.tracker;

import dev.paranoidcd.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CooldownTracker {
    private static final Map<String, Long> CHAT_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<String, String> NAME_TO_KEY = new ConcurrentHashMap<>();

    private static volatile String lastUsedKey = null;
    private static volatile long lastUsedAtMs = 0L;

    private static final long USE_WINDOW_MS = 3500L;

    private static final Pattern KEYWORDS = Pattern.compile(
            "(кд|кулдаун|перезаряд|перезагруз|подожд|осталось|восстанов|доступн|нельзя\\s+использовать|через\\s+\\d|cooldown|recharge|ready\\s+in|wait\\s+\\d|remaining|left\\b|\\bcd\\b)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );
    private static final Pattern MM_SS = Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)");
    private static final Pattern MIN_SEC = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(?:мин(?:ут[ыа]?)?|м|min(?:ute)?s?|m)\\s*(\\d+(?:[.,]\\d+)?)\\s*(?:сек(?:унд[ыа]?)?|с|sec(?:ond)?s?|s)?", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern SEC_ONLY = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(?:сек(?:унд[ыа]?)?|с\\b|sec(?:ond)?s?|s\\b)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern MIN_ONLY = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(?:мин(?:ут[ыа]?)?|м\\b|min(?:ute)?s?|m\\b)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern PLAYER_CHAT = Pattern.compile("^<[^>]{1,32}>\\s");

    private static String cachedRegexSrc = "";
    private static Pattern cachedRegex = null;

    private CooldownTracker() {
    }

    public static void noteWeaponUse(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        if (!WeaponDetector.hasCustomModel(stack) && !WeaponDetector.isTrackedWeapon(stack)) return;
        String key = WeaponDetector.getWeaponKey(stack);
        lastUsedKey = key;
        lastUsedAtMs = System.currentTimeMillis();
        rememberName(stack, key);
    }

    public static void rememberName(ItemStack stack, String key) {
        String name = WeaponDetector.getNormalizedName(stack);
        if (name.length() >= 2) {
            NAME_TO_KEY.put(name, key);
        }
    }

    public static void onChatMessage(String rawText) {
        if (!Config.INSTANCE.enabled || !Config.INSTANCE.detectChatCooldown) return;
        if (rawText == null || rawText.isEmpty()) return;

        String text = WeaponDetector.stripFormatting(rawText).trim();
        if (text.isEmpty()) return;

        long durationMs = parseDurationMs(text);
        if (durationMs <= 0L) return;

        String targetKey = resolveTargetKey(text);
        if (targetKey == null) return;

        CHAT_COOLDOWNS.put(targetKey, System.currentTimeMillis() + durationMs);
        Config.learnWeapon(targetKey);
    }

    public static boolean isOnCooldown(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;

        Config cfg = Config.INSTANCE;
        if (cfg.detectVanillaCooldown) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.getCooldowns().isOnCooldown(stack)) {
                if (WeaponDetector.hasCustomModel(stack)) {
                    Config.learnWeapon(WeaponDetector.getWeaponKey(stack));
                }
                return true;
            }
        }

        if (cfg.detectChatCooldown) {
            String key = WeaponDetector.getWeaponKey(stack);
            Long expires = CHAT_COOLDOWNS.get(key);
            if (expires != null) {
                if (expires > System.currentTimeMillis()) {
                    return true;
                }
                CHAT_COOLDOWNS.remove(key, expires);
            }
        }

        return false;
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        CHAT_COOLDOWNS.entrySet().removeIf(e -> e.getValue() <= now);

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack main = player.getMainHandItem();
            if (WeaponDetector.isTrackedWeapon(main)) {
                rememberName(main, WeaponDetector.getWeaponKey(main));
            }
            ItemStack off = player.getOffhandItem();
            if (WeaponDetector.isTrackedWeapon(off)) {
                rememberName(off, WeaponDetector.getWeaponKey(off));
            }
        }
    }

    public static void clear() {
        CHAT_COOLDOWNS.clear();
        NAME_TO_KEY.clear();
        lastUsedKey = null;
        lastUsedAtMs = 0L;
    }

    private static String resolveTargetKey(String cleanText) {
        String lower = cleanText.toLowerCase(Locale.ROOT);

        String bestNameMatch = null;
        int bestLen = 0;
        for (Map.Entry<String, String> entry : NAME_TO_KEY.entrySet()) {
            String name = entry.getKey();
            if (name.length() > bestLen && lower.contains(name)) {
                bestLen = name.length();
                bestNameMatch = entry.getValue();
            }
        }
        if (bestNameMatch != null) {
            return bestNameMatch;
        }

        long now = System.currentTimeMillis();
        if (lastUsedKey != null && (now - lastUsedAtMs) <= USE_WINDOW_MS) {
            return lastUsedKey;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack main = player.getMainHandItem();
            if (WeaponDetector.isTrackedWeapon(main)) {
                return WeaponDetector.getWeaponKey(main);
            }
            ItemStack off = player.getOffhandItem();
            if (WeaponDetector.isTrackedWeapon(off)) {
                return WeaponDetector.getWeaponKey(off);
            }
        }

        return null;
    }

    static long parseDurationMs(String cleanText) {
        String custom = Config.INSTANCE.chatRegex.trim();
        if (!custom.isEmpty()) {
            Pattern p = getCustomPattern(custom);
            if (p != null) {
                Matcher m = p.matcher(cleanText);
                if (m.find() && m.groupCount() >= 1) {
                    double sec = parseDouble(m.group(1));
                    return clampDuration(sec);
                }
            }
            return 0L;
        }

        if (PLAYER_CHAT.matcher(cleanText).find()) {
            return 0L;
        }

        if (!KEYWORDS.matcher(cleanText).find()) {
            return 0L;
        }

        Matcher m = MM_SS.matcher(cleanText);
        if (m.find()) {
            double sec = parseDouble(m.group(1)) * 60.0 + parseDouble(m.group(2));
            return clampDuration(sec);
        }

        m = MIN_SEC.matcher(cleanText);
        if (m.find()) {
            double sec = parseDouble(m.group(1)) * 60.0 + parseDouble(m.group(2));
            return clampDuration(sec);
        }

        m = SEC_ONLY.matcher(cleanText);
        if (m.find()) {
            return clampDuration(parseDouble(m.group(1)));
        }

        m = MIN_ONLY.matcher(cleanText);
        if (m.find()) {
            return clampDuration(parseDouble(m.group(1)) * 60.0);
        }

        return 0L;
    }

    private static Pattern getCustomPattern(String src) {
        if (!src.equals(cachedRegexSrc)) {
            cachedRegexSrc = src;
            try {
                cachedRegex = Pattern.compile(src, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            } catch (Exception e) {
                cachedRegex = null;
            }
        }
        return cachedRegex;
    }

    private static double parseDouble(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (Exception e) {
            return 0.0;
        }
    }

    private static long clampDuration(double seconds) {
        if (seconds < 0.05 || seconds > 3600.0) return 0L;
        return Math.round(seconds * 1000.0);
    }
}
