package dev.paranoidcd.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.paranoidcd.render.OverlayRenderContext;
import dev.paranoidcd.render.OverlayStateHolder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
public class ItemStackRenderStateMixin implements OverlayStateHolder {
    @Unique
    private int paranoidcd$overlayColor;

    @Unique
    private int paranoidcd$prevColor;

    @Override
    public int paranoidcd$getOverlayColor() {
        return paranoidcd$overlayColor;
    }

    @Override
    public void paranoidcd$setOverlayColor(int color) {
        this.paranoidcd$overlayColor = color;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void paranoidcd$onClear(CallbackInfo ci) {
        this.paranoidcd$overlayColor = 0;
    }

    @Inject(method = "submit", at = @At("HEAD"))
    private void paranoidcd$onSubmitHead(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int outlineColor, CallbackInfo ci) {
        this.paranoidcd$prevColor = OverlayRenderContext.currentColor;
        OverlayRenderContext.currentColor = this.paranoidcd$overlayColor;
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void paranoidcd$onSubmitReturn(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int outlineColor, CallbackInfo ci) {
        OverlayRenderContext.currentColor = this.paranoidcd$prevColor;
    }
}
