package dev.fungus.hearts.mixin;

import dev.fungus.hearts.HeartRowClip;
import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PerspectiveProjectionMatrixBuffer.class)
abstract class ProjectionBufferMixin {
    @Inject(method = "getBuffer", at = @At("RETURN"))
    private void fungus$recordProjection(Matrix4f projection, CallbackInfoReturnable<?> cir) {
        HeartRowClip.uploaded(cir.getReturnValue(), projection);
    }
}
