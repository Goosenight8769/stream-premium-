package com.extremesaturation.mixin;

import com.extremesaturation.ExtremeSaturationClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every frame, Minecraft rebuilds its list of screen effects in GameRenderer.update().
 * We add our saturation effect to the end of that list. Minecraft caches the loaded
 * effect, so this costs nothing extra beyond drawing the effect itself.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "update", at = @At("RETURN"))
    private void extremesaturation$addEffect(DeltaTracker deltaTracker, CallbackInfo ci) {
        Identifier effect = ExtremeSaturationClient.currentEffect();
        if (effect != null) {
            ((GameRenderer) (Object) this).getRequestedPostEffects().add(effect);
        }
    }
}
