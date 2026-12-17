package com.creeperclient.hud;

import com.creeperclient.optimization.FullBrightModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;

public final class EffectsModule extends TextHudModule {
    private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

    public EffectsModule() {
        super("effects", "Potion Effects", "Efectos de pocion activos y su duracion restante.", false, false, 0.80f, 0.02f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        List<String> out = new ArrayList<>();
        if (mc.player != null) {
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                if (FullBrightModule.isOurEffect(effect)) {
                    continue;
                }
                String name = effect.getEffect().value().getDisplayName().getString();
                int amp = effect.getAmplifier();
                String level = amp >= 0 && amp < ROMAN.length ? ROMAN[amp] : " " + (amp + 1);
                out.add(name + level + " " + duration(effect));
            }
        }
        if (out.isEmpty()) {
            out.add(editing ? "Speed II 1:30" : "No effects");
        }
        return out;
    }

    private static String duration(MobEffectInstance effect) {
        if (effect.isInfiniteDuration()) {
            return "**:**";
        }
        int totalSeconds = Math.max(0, effect.getDuration() / 20);
        return (totalSeconds / 60) + ":" + String.format("%02d", totalSeconds % 60);
    }
}
