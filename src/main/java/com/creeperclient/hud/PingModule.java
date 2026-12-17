package com.creeperclient.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;

public final class PingModule extends TextHudModule {
    public PingModule() {
        super("ping", "Ping", "Latencia con el servidor, segun la lista de jugadores del servidor.", false, false, 0.01f, 0.30f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        ClientPacketListener connection = mc.getConnection();
        if (mc.player == null || connection == null) {
            return List.of("-- ms");
        }
        PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
        if (info == null) {
            return List.of("-- ms");
        }
        return List.of(info.getLatency() + " ms");
    }
}
