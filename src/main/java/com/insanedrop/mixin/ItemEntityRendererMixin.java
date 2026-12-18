package com.insanedrop.mixin;

import com.insanedrop.InsaneDropClient.Config;
import com.insanedrop.InsaneDropState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla draws a dropped item by: translate up (hover + bob), rotate around Y (spin), draw.
 * We replace just that translate and rotate. When the item is on the ground we:
 *  - flat items (swords, food...): lay them flat, facing a random direction
 *  - blocks: sit them on the ground as a cube (no hover, no bob, no spin)
 * No extra drawing happens, so there is no FPS cost.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    private static final String SUBMIT =
            "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void insanedrop$captureOnGround(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((InsaneDropState) state).insanedrop$setOnGround(entity.onGround() && !entity.isInWater());
    }

    @Redirect(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void insanedrop$translate(PoseStack pose, float x, float y, float z,
                                      ItemEntityRenderState state, PoseStack p2, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!insanedrop$active(state)) {
            pose.translate(x, y, z);
            return;
        }
        AABB box = state.item.getModelBoundingBox();
        if (insanedrop$lieFlat(box)) {
            // Half the item's thickness, so it rests on top of the ground.
            float half = (float) (box.maxZ - box.minZ) / 2f;
            pose.translate(0f, half + 0.002f, 0f);
        } else {
            // Block: bottom of the model touches the ground.
            pose.translate(0f, (float) -box.minY + 0.001f, 0f);
        }
    }

    @Redirect(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V"))
    private void insanedrop$rotate(PoseStack pose, Axis axis, float angle,
                                   ItemEntityRenderState state, PoseStack p2, SubmitNodeCollector collector, CameraRenderState camera) {
        Config c = Config.get();
        if (!insanedrop$active(state)) {
            // In the air: spin like vanilla, or face a fixed direction.
            pose.rotate(axis, c.spinWhileFalling ? angle : insanedrop$yaw(state));
            return;
        }
        pose.rotate(Axis.YP, insanedrop$yaw(state));
        AABB box = state.item.getModelBoundingBox();
        if (insanedrop$lieFlat(box)) {
            // Tip the item over so it lies on its face, centered on the spot.
            pose.rotate(Axis.XP, (float) (Math.PI / 2));
            pose.translate(
                    (float) -(box.minX + box.maxX) / 2f,
                    (float) -(box.minY + box.maxY) / 2f,
                    (float) -(box.minZ + box.maxZ) / 2f);
        }
    }

    @Unique
    private static boolean insanedrop$active(ItemEntityRenderState state) {
        return Config.get().enabled && ((InsaneDropState) state).insanedrop$onGround();
    }

    /** Thin models (normal items) lie flat. Chunky models (blocks) stay upright unless "flatten blocks" is on. */
    @Unique
    private static boolean insanedrop$lieFlat(AABB box) {
        double width = Math.max(box.maxX - box.minX, box.maxY - box.minY);
        double depth = box.maxZ - box.minZ;
        boolean thin = depth <= width * 0.3;
        return thin || Config.get().flattenBlocks;
    }

    @Unique
    private static float insanedrop$yaw(ItemEntityRenderState state) {
        // bobOffset is a random number fixed per item, so each item keeps its own direction.
        return Config.get().randomRotation ? state.bobOffset * 3.0f : 0f;
    }
}
