package dev.paranoidcd.render;

import dev.paranoidcd.config.Config;
import dev.paranoidcd.tracker.CooldownTracker;
import dev.paranoidcd.tracker.WeaponDetector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class OverlayRenderContext {
    private static final int RED_RGB = 0xFF2424;
    private static final int GREEN_RGB = 0x24FF48;

    public static int currentColor = 0;

    private static final Map<SubmitNodeStorage.ItemSubmit, Integer> SUBMIT_COLORS = new IdentityHashMap<>();

    private OverlayRenderContext() {
    }

    public static int computeOverlayColor(ItemStack stack, ItemDisplayContext ctx) {
        Config cfg = Config.INSTANCE;
        if (!cfg.enabled || !shouldRenderInContext(ctx, cfg)) {
            return 0;
        }

        if (CooldownTracker.isOnCooldown(stack)) {
            if (WeaponDetector.hasCustomModel(stack) || WeaponDetector.isTrackedWeapon(stack)) {
                int alpha = Math.round(cfg.cooldownOpacity * 255.0f);
                if (alpha <= 0) return 0;
                return (alpha << 24) | RED_RGB;
            }
            return 0;
        }

        if (!WeaponDetector.isTrackedWeapon(stack)) {
            return 0;
        }

        if (cfg.showReadyOverlay) {
            int alpha = Math.round(cfg.readyOpacity * 255.0f);
            if (alpha <= 0) return 0;
            return (alpha << 24) | GREEN_RGB;
        }

        return 0;
    }

    private static boolean shouldRenderInContext(ItemDisplayContext ctx, Config cfg) {
        if (ctx == null) return false;
        return switch (ctx) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND,
                 THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> cfg.renderInHands;
            case GUI -> cfg.renderInGui;
            case GROUND, FIXED -> cfg.renderInWorld;
            default -> false;
        };
    }

    public static void put(SubmitNodeStorage.ItemSubmit submit, int color) {
        if (color != 0 && submit != null) {
            SUBMIT_COLORS.put(submit, color);
        }
    }

    public static int take(SubmitNodeStorage.ItemSubmit submit) {
        Integer c = SUBMIT_COLORS.remove(submit);
        return c != null ? c : 0;
    }

    public static void removeAll(List<SubmitNodeStorage.ItemSubmit> submits) {
        if (SUBMIT_COLORS.isEmpty() || submits.isEmpty()) return;
        for (SubmitNodeStorage.ItemSubmit s : submits) {
            SUBMIT_COLORS.remove(s);
        }
    }

    public static void clear() {
        SUBMIT_COLORS.clear();
    }
}
