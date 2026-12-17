package com.creeperclient.optimization;

import com.creeperclient.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Full Bright con un efecto de vision nocturna aplicado solo en el cliente (el servidor no lo conoce).
 * Si el jugador ya tiene vision nocturna real, no se toca. Al desactivar solo se quita el efecto propio.
 */
public final class FullBrightModule extends Module {
    private static boolean applied;
    private LocalPlayer appliedTo;

    public FullBrightModule() {
        super("fullbright", "Full Bright", "Ilumina todo con una vision nocturna local, sin afectar al servidor.", Category.MECHANIC, true, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (appliedTo != null && appliedTo != player) {
            applied = false; // cambio de mundo o reconexion: el efecto propio ya no existe
            appliedTo = null;
        }
        if (!enabled() || player == null) {
            return;
        }
        if (!player.hasEffect(MobEffects.NIGHT_VISION)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
            applied = true;
            appliedTo = player;
        }
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        if (Minecraft.getInstance().player == null) {
            return "ARMED - waiting for a world";
        }
        return applied ? "ACTIVE - night vision applied" : "ACTIVE - using real night vision";
    }

    @Override
    protected void onDisable() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (applied && player != null) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
        applied = false;
        appliedTo = null;
    }

    /** Para que el HUD de efectos no muestre el efecto que aplica este modulo. */
    public static boolean isOurEffect(MobEffectInstance effect) {
        return applied && effect.getEffect().equals(MobEffects.NIGHT_VISION) && effect.isInfiniteDuration();
    }
}
