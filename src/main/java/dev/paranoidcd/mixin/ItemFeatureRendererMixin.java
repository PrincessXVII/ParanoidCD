package dev.paranoidcd.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.paranoidcd.render.OverlayPipeline;
import dev.paranoidcd.render.OverlayRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Mixin(ItemFeatureRenderer.class)
public class ItemFeatureRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void paranoidcd$onRenderTail(
            SubmitNodeCollection collection,
            MultiBufferSource.BufferSource bufferSource,
            OutlineBufferSource outlineBufferSource,
            CallbackInfo ci
    ) {
        List<SubmitNodeStorage.ItemSubmit> submits = collection.getItemSubmits();
        if (submits.isEmpty()) return;

        List<SubmitNodeStorage.ItemSubmit> overlayed = null;
        int[] colors = null;
        int count = 0;

        for (SubmitNodeStorage.ItemSubmit submit : submits) {
            int color = OverlayRenderContext.take(submit);
            if (color != 0 && !submit.quads().isEmpty()) {
                if (overlayed == null) {
                    overlayed = new ArrayList<>();
                    colors = new int[submits.size()];
                }
                overlayed.add(submit);
                colors[count++] = color;
            }
        }

        if (overlayed == null) return;

        Set<RenderType> flushed = new LinkedHashSet<>();
        for (SubmitNodeStorage.ItemSubmit submit : overlayed) {
            if (flushed.add(submit.renderType())) {
                bufferSource.endBatch(submit.renderType());
            }
        }

        VertexConsumer consumer = bufferSource.getBuffer(OverlayPipeline.OVERLAY_RENDER_TYPE);
        for (int i = 0; i < count; i++) {
            SubmitNodeStorage.ItemSubmit submit = overlayed.get(i);
            OverlayPipeline.renderQuads(submit.pose(), consumer, submit.quads(), colors[i]);
        }
        bufferSource.endBatch(OverlayPipeline.OVERLAY_RENDER_TYPE);
    }
}
