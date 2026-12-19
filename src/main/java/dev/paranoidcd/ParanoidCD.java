package dev.paranoidcd;

import dev.paranoidcd.config.Config;
import dev.paranoidcd.render.OverlayRenderContext;
import dev.paranoidcd.tracker.CooldownTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;

public class ParanoidCD implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                CooldownTracker.onChatMessage(message.getString());
            }
        });

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            CooldownTracker.onChatMessage(message.getString());
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClientSide()) {
                CooldownTracker.noteWeaponUse(player.getItemInHand(hand));
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) {
                CooldownTracker.noteWeaponUse(player.getItemInHand(hand));
            }
            return InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide()) {
                CooldownTracker.noteWeaponUse(player.getItemInHand(hand));
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> CooldownTracker.tick());

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CooldownTracker.clear();
            OverlayRenderContext.clear();
        });
    }
}
