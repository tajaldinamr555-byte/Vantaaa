package dev.vanta.mixin;

import dev.vanta.util.Projector;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies zoom and remembers the world FOV so overlays line up. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void vanta$zoom(Camera camera, float tickProgress, boolean changingFov,
                            CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        float fov = cir.getReturnValueF() / Projector.zoom;
        Projector.fov = fov;
        cir.setReturnValue(fov);
    }
}
