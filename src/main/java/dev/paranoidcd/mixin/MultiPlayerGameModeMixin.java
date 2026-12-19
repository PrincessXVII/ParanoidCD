package dev.paranoidcd.mixin;

import dev.paranoidcd.tracker.CooldownTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    @Inject(method = "useItem", at = @At("HEAD"))
    private void paranoidcd$onUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        CooldownTracker.noteWeaponUse(player.getItemInHand(hand));
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void paranoidcd$onAttack(Player player, Entity target, CallbackInfo ci) {
        CooldownTracker.noteWeaponUse(player.getMainHandItem());
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void paranoidcd$onStartDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            CooldownTracker.noteWeaponUse(player.getMainHandItem());
        }
    }
}
