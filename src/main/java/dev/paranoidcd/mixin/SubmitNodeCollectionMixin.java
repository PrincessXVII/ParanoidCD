package dev.paranoidcd.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.paranoidcd.render.OverlayRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(SubmitNodeCollection.class)
public class SubmitNodeCollectionMixin {
    @Shadow
    @Final
    private List<SubmitNodeStorage.ItemSubmit> itemSubmits;

    @Inject(method = "submitItem", at = @At("TAIL"))
    private void paranoidcd$onSubmitItem(
            PoseStack poseStack,
            ItemDisplayContext displayContext,
            int lightCoords,
            int overlayCoords,
            int outlineColor,
            int[] tintLayers,
            List<BakedQuad> quads,
            RenderType renderType,
            ItemStackRenderState.FoilType foilType,
            CallbackInfo ci
    ) {
        int color = OverlayRenderContext.currentColor;
        if (color != 0 && !itemSubmits.isEmpty()) {
            OverlayRenderContext.put(itemSubmits.get(itemSubmits.size() - 1), color);
        }
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void paranoidcd$onClear(CallbackInfo ci) {
        OverlayRenderContext.removeAll(itemSubmits);
    }
}
