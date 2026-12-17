package com.creeperclient.mixin;

import com.creeperclient.combat.ZoomModule;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hook del Zoom. Desde Minecraft 26.1 el campo de vision lo calcula Camera#calculateFov (devuelve float);
 * GameRenderer#getFov ya no existe con ese papel, por eso el hook antiguo no hacia nada.
 *
 * Sin "require = 0": si Minecraft cambia o renombra el metodo, el juego avisa al arrancar con el error del mixin
 * en vez de dejar un Zoom "activado" que no hace nada.
 */
@Mixin(Camera.class)
public abstract class CameraFovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void creeperclient$zoomFov(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ZoomModule.applyFov(cir.getReturnValueF()));
    }
}
