package dev.voidclient;

import dev.voidclient.config.ConfigManager;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.hud.HudManager;
import dev.voidclient.input.KeybindManager;
import dev.voidclient.module.combat.AnchorTrainingModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoidClient implements ClientModInitializer {
    public static final String MOD_ID = "void_client";
    public static final Logger LOGGER = LoggerFactory.getLogger("VOID");

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigManager.init();
        AnchorTrainingModule.registerCallbacks(ModuleManager.ANCHOR);

        // Event / tick system
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                KeybindManager.tick(client);
                ModuleManager.tick();
                ConfigManager.tick();
            } catch (Throwable t) {
                LOGGER.error("[VOID] tick error", t);
            }
        });

        // Render system (HUD list, training panels, toasts)
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.of(MOD_ID, "hud"), (context, tickCounter) -> {
            try {
                HudManager.render(context);
            } catch (Throwable t) {
                LOGGER.error("[VOID] HUD render error", t);
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());
        LOGGER.info("[VOID] loaded {} modules", ModuleManager.all().size());
    }
}
