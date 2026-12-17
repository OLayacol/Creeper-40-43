package com.creeperclient.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;

import java.util.List;

/** Informacion real de la conexion actual. No adivina el modo de juego del servidor. */
public final class ServerInfoModule extends TextHudModule {
    public ServerInfoModule() {
        super("serverinfo", "Server Info", "Direccion del servidor y jugadores conectados.", Category.SERVER, true, false, 0.80f, 0.20f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        if (mc.level == null) {
            return List.of(editing ? "play.example.com" : "Not in game");
        }
        ServerData server = mc.getCurrentServer();
        ClientPacketListener connection = mc.getConnection();
        String address = server == null ? "Singleplayer" : server.ip;
        int players = connection == null ? 0 : connection.getOnlinePlayers().size();
        return List.of(address, "Players: " + players);
    }
}
