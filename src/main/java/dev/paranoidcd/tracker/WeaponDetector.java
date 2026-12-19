package dev.paranoidcd.tracker;

import dev.paranoidcd.config.Config;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class WeaponDetector {
    private static final Pattern LEGENDARY_HINTS = Pattern.compile(
            "(легендар|мифич|артефакт|способност|навык|скилл|ульт|перезаряд|кулдаун|\\bкд\\b|урон|атак|посох|клинок|коса|молот|копь|legendary|mythic|relic|ability|skill|cooldown|\\bcd\\b|damage|weapon|staff|blade|scythe|hammer)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern MENU_BLACKLIST = Pattern.compile(
            "(меню|лобби|магазин|донат|профиль|настройк|скрыть\\s+игрок|показать\\s+игрок|выбор\\s+режим|выбор\\s+сервер|навигатор|телепорт|кейс|косметик|menu|lobby|shop|store|profile|settings|hide\\s+players|show\\s+players|selector|cosmetic)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private WeaponDetector() {
    }

    public static boolean isTrackedWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        Config cfg = Config.INSTANCE;
        String key = getWeaponKey(stack);
        if (cfg.ignoredWeapons.contains(key)) {
            return false;
        }
        if (cfg.learnedWeapons.contains(key)) {
            return true;
        }

        String filter = cfg.nameFilter.trim();
        if (!filter.isEmpty() && matchesFilter(stack, filter)) {
            return true;
        }

        return switch (cfg.detectionMode) {
            case LEARNED -> false;
            case ALL_CUSTOM -> hasCustomModel(stack) && !isWearableOnly(stack);
            case SMART -> isSmartLegendary(stack);
        };
    }

    private static boolean isSmartLegendary(ItemStack stack) {
        if (!hasCustomModel(stack)) {
            return false;
        }
        if (isWearableOnly(stack) || isMenuOrLobbyItem(stack)) {
            return false;
        }
        if (stack.has(DataComponents.USE_COOLDOWN)
                || stack.has(DataComponents.WEAPON)
                || stack.has(DataComponents.PIERCING_WEAPON)
                || stack.has(DataComponents.KINETIC_WEAPON)
                || stack.has(DataComponents.UNBREAKABLE)
                || stack.has(DataComponents.MAX_DAMAGE)) {
            return true;
        }

        Item item = stack.getItem();
        if (item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || item instanceof ShieldItem
                || item instanceof FishingRodItem
                || item == Items.CARROT_ON_A_STICK
                || item == Items.WARPED_FUNGUS_ON_A_STICK
                || item == Items.GOAT_HORN
                || item == Items.BLAZE_ROD
                || item == Items.BREEZE_ROD) {
            return true;
        }

        ItemAttributeModifiers attrs = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (attrs != null) {
            for (ItemAttributeModifiers.Entry entry : attrs.modifiers()) {
                if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)
                        || entry.attribute().equals(Attributes.ATTACK_SPEED)) {
                    return true;
                }
            }
        }

        return hasLegendaryText(stack);
    }

    private static boolean isMenuOrLobbyItem(ItemStack stack) {
        if (stack.has(DataComponents.WEAPON) || stack.has(DataComponents.USE_COOLDOWN)) {
            return false;
        }
        String name = stripFormatting(stack.getHoverName().getString());
        if (MENU_BLACKLIST.matcher(name).find()) {
            return true;
        }
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            for (Component line : lore.lines()) {
                if (MENU_BLACKLIST.matcher(stripFormatting(line.getString())).find()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isWearableOnly(ItemStack stack) {
        if (!stack.has(DataComponents.EQUIPPABLE)) {
            return false;
        }
        if (stack.has(DataComponents.WEAPON) || stack.has(DataComponents.USE_COOLDOWN)) {
            return false;
        }
        ItemAttributeModifiers attrs = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (attrs != null) {
            for (ItemAttributeModifiers.Entry entry : attrs.modifiers()) {
                if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean hasLegendaryText(ItemStack stack) {
        String name = stripFormatting(stack.getHoverName().getString());
        if (LEGENDARY_HINTS.matcher(name).find()) {
            return true;
        }
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            for (Component line : lore.lines()) {
                if (LEGENDARY_HINTS.matcher(stripFormatting(line.getString())).find()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean hasCustomModel(ItemStack stack) {
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd != null && (!cmd.floats().isEmpty() || !cmd.flags().isEmpty() || !cmd.strings().isEmpty() || !cmd.colors().isEmpty())) {
            return true;
        }
        Identifier stackModel = stack.get(DataComponents.ITEM_MODEL);
        Identifier defaultModel = stack.getItem().components().get(DataComponents.ITEM_MODEL);
        return stackModel != null && !Objects.equals(stackModel, defaultModel);
    }

    private static boolean matchesFilter(ItemStack stack, String filter) {
        String name = stripFormatting(stack.getHoverName().getString()).toLowerCase(Locale.ROOT);
        StringBuilder loreText = null;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null && !lore.lines().isEmpty()) {
            loreText = new StringBuilder();
            for (Component line : lore.lines()) {
                loreText.append(stripFormatting(line.getString()).toLowerCase(Locale.ROOT)).append('\n');
            }
        }

        for (String part : filter.split(",")) {
            String token = part.trim().toLowerCase(Locale.ROOT);
            if (token.isEmpty()) continue;
            if (name.contains(token)) return true;
            if (loreText != null && loreText.indexOf(token) >= 0) return true;
        }
        return false;
    }

    public static String getWeaponKey(ItemStack stack) {
        StringBuilder sb = new StringBuilder();
        sb.append(BuiltInRegistries.ITEM.getKey(stack.getItem()));

        Identifier stackModel = stack.get(DataComponents.ITEM_MODEL);
        Identifier defaultModel = stack.getItem().components().get(DataComponents.ITEM_MODEL);
        if (stackModel != null && !Objects.equals(stackModel, defaultModel)) {
            sb.append("|m:").append(stackModel);
        }

        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd != null) {
            sb.append("|c:").append(cmd.floats()).append(':').append(cmd.strings()).append(':').append(cmd.flags());
        }

        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName != null) {
            sb.append("|n:").append(stripFormatting(customName.getString()).trim().toLowerCase(Locale.ROOT));
        }

        return sb.toString();
    }

    public static String getNormalizedName(ItemStack stack) {
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName == null) return "";
        return stripFormatting(customName.getString()).trim().toLowerCase(Locale.ROOT);
    }

    public static String stripFormatting(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}
