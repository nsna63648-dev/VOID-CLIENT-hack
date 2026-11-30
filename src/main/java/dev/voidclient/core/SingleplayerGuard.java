package dev.voidclient.core;

import net.minecraft.client.MinecraftClient;

/**
 * Training modules only run in a local singleplayer world.
 * On multiplayer servers (and LAN-opened worlds) they stay inert and send nothing.
 */
public final class SingleplayerGuard {
    private SingleplayerGuard() {}

    public static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.world != null && mc.isInSingleplayer();
    }
}
