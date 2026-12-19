package dev.paranoidcd.mixin;

import dev.paranoidcd.render.OverlayRenderContext;
import dev.paranoidcd.render.OverlayStateHolder;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
    @Inject(method = "updateForTopItem", at = @At("TAIL"))
    private void paranoidcd$onUpdateForTopItem(
            ItemStackRenderState state,
            ItemStack stack,
            ItemDisplayContext displayContext,
            Level level,
            ItemOwner owner,
            int seed,
            CallbackInfo ci
    ) {
        int color = OverlayRenderContext.computeOverlayColor(stack, displayContext);
        ((OverlayStateHolder) state).paranoidcd$setOverlayColor(color);
        if (color != 0) {
            state.appendModelIdentityElement(color);
        }
    }
}
