package com.insanedrop.mixin;

import com.insanedrop.InsaneDropState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements InsaneDropState {
    @Unique
    private boolean insanedrop$onGround;

    @Override
    public boolean insanedrop$onGround() {
        return insanedrop$onGround;
    }

    @Override
    public void insanedrop$setOnGround(boolean onGround) {
        this.insanedrop$onGround = onGround;
    }
}
