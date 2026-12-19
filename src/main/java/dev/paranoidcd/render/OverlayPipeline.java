package dev.paranoidcd.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class OverlayPipeline {
    public static final RenderPipeline OVERLAY_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("paranoidcd", "pipeline/cooldown_overlay"))
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader(Identifier.fromNamespaceAndPath("paranoidcd", "core/cooldown_overlay"))
                    .withSampler("Sampler0")
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthBias(-1.0f, -1.0f)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withColorWrite(true, false)
                    .build()
    );

    private static final Map<Identifier, RenderType> RENDER_TYPES = new ConcurrentHashMap<>();

    private OverlayPipeline() {
    }

    public static void init() {
    }

    public static RenderType getRenderType(Identifier atlas) {
        return RENDER_TYPES.computeIfAbsent(atlas, id -> RenderType.create(
                "paranoidcd_overlay_" + id.getPath(),
                RenderSetup.builder(OVERLAY_PIPELINE)
                        .withTexture("Sampler0", id)
                        .createRenderSetup()
        ));
    }

    public static void renderQuad(PoseStack.Pose pose, VertexConsumer consumer, BakedQuad quad, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        Matrix4f mat = pose.pose();

        for (int i = 0; i < 4; i++) {
            Vector3fc pos = quad.position(i);
            long uv = quad.packedUV(i);
            consumer.addVertex(mat, pos.x(), pos.y(), pos.z())
                    .setUv(UVPair.unpackU(uv), UVPair.unpackV(uv))
                    .setColor(r, g, b, a);
        }
    }
}
