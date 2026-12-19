package dev.paranoidcd.mixin;

import dev.paranoidcd.render.OverlayRenderContext;
import dev.paranoidcd.tracker.CooldownTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void paranoidcd$onTick(CallbackInfo ci) {
        CooldownTracker.tick();
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void paranoidcd$onDisconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        CooldownTracker.clear();
        OverlayRenderContext.clear();
    }
}
