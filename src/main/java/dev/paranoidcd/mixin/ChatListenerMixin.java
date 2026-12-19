package dev.paranoidcd.mixin;

import com.mojang.authlib.GameProfile;
import dev.paranoidcd.tracker.CooldownTracker;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
public class ChatListenerMixin {
    @Inject(method = "handleSystemMessage", at = @At("HEAD"))
    private void paranoidcd$onSystemMessage(Component message, boolean overlay, CallbackInfo ci) {
        if (!overlay) {
            CooldownTracker.onChatMessage(message.getString());
        }
    }

    @Inject(method = "handleDisguisedChatMessage", at = @At("HEAD"))
    private void paranoidcd$onDisguisedChat(Component message, ChatType.Bound bound, CallbackInfo ci) {
        CooldownTracker.onChatMessage(message.getString());
    }

    @Inject(method = "handlePlayerChatMessage", at = @At("HEAD"))
    private void paranoidcd$onPlayerChat(PlayerChatMessage message, GameProfile profile, ChatType.Bound bound, CallbackInfo ci) {
        CooldownTracker.onChatMessage(message.decoratedContent().getString());
    }
}
