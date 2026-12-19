package dev.paranoidcd.tracker;

import dev.paranoidcd.config.Config;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;

import java.util.Locale;
import java.util.Objects;

public final class WeaponDetector {
    private WeaponDetector() {
    }

    public static boolean isTrackedWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        Config cfg = Config.INSTANCE;
        boolean customModel = hasCustomModel(stack);
        String filter = cfg.nameFilter.trim();

        if (!filter.isEmpty()) {
            boolean nameMatch = matchesFilter(stack, filter);
            if (cfg.customModelOnly) {
                return customModel || nameMatch;
            }
            return nameMatch;
        }

        return cfg.customModelOnly && customModel;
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
