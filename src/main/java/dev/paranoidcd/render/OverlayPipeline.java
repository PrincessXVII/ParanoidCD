package dev.paranoidcd.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.util.List;

public final class OverlayPipeline {
    public static final RenderPipeline OVERLAY_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("paranoidcd", "pipeline/cooldown_overlay"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withDepthTestFunction(DepthTestFunction.EQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withColorWrite(true, false)
                    .build()
    );

    public static final RenderType OVERLAY_RENDER_TYPE = RenderType.create(
            "paranoidcd_overlay",
            RenderSetup.builder(OVERLAY_PIPELINE).createRenderSetup()
    );

    private OverlayPipeline() {
    }

    public static void renderQuads(PoseStack.Pose pose, VertexConsumer consumer, List<BakedQuad> quads, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        Matrix4f mat = pose.pose();

        for (BakedQuad quad : quads) {
            for (int i = 0; i < 4; i++) {
                Vector3fc pos = quad.position(i);
                consumer.addVertex(mat, pos.x(), pos.y(), pos.z()).setColor(r, g, b, a);
            }
        }
    }
}
