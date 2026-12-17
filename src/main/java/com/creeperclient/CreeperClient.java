
package com.creeperclient;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.gui.CreeperMenuScreen;
import com.creeperclient.gui.HudEditorScreen;
import com.creeperclient.hud.HudModule;
import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import com.creeperclient.utilities.Mc;
import com.creeperclient.utilities.Metrics;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class CreeperClient implements ClientModInitializer {

    public static final String MOD_ID = "creeperclient";

    public static KeyMapping keyMenu;
    public static KeyMapping keyZoom;
    public static KeyMapping keyHudEditor;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {

        // Initialize configuration
        ConfigManager.init();

        // Initialize all modules
        ModuleManager.init();

        // Load saved configuration
        ConfigManager.loadActive();

        // Register key category
        KeyMapping.Category category =
                KeyMapping.Category.register(id("main"));

        // U - Open and close main menu
        keyMenu = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.creeperclient.menu",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_U,
                        category
                )
        );

        // C - Zoom
        keyZoom = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.creeperclient.zoom",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_C,
                        category
                )
        );

        // Right Shift - HUD Editor
        keyHudEditor = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.creeperclient.hudeditor",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_RSHIFT,
                        category
                )
        );

        // Client tick events
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            // Main menu
            while (keyMenu.consumeClick()) {

                if (Mc.screen() instanceof CreeperMenuScreen menu) {

                    // Close using the screen's normal close behavior
                    menu.onClose();

                } else if (Mc.screen() == null) {

                    // Open menu
                    Mc.setScreen(new CreeperMenuScreen());
                }
            }

            // HUD Editor
            while (keyHudEditor.consumeClick()) {

                if (Mc.screen() == null && client.player != null) {

                    Mc.setScreen(new HudEditorScreen());
                }
            }

            // Update modules
            ModuleManager.tick(client);

            // Update configuration
            ConfigManager.tick();
        });

        // Register HUD rendering before chat
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                id("hud"),
                CreeperClient::renderHud
        );

        // Save configuration when Minecraft closes
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {

            ConfigManager.save();

            ModuleManager.shutdown();
        });
    }

    // HUD rendering
    private static void renderHud(
            GuiGraphicsExtractor graphics,
            net.minecraft.client.DeltaTracker deltaTracker
    ) {

        Minecraft mc = Minecraft.getInstance();

        // Update metrics
        Metrics.onFrame(mc);

        // Do not render if the player is missing or HUD is hidden
        if (Mc.hideGui() || mc.player == null) {
            return;
        }

        // Render enabled HUD modules
        for (Module module : ModuleManager.all()) {

            if (module.enabled() && module instanceof HudModule hud) {

                hud.render(graphics, mc, false);
            }
        }
    }
}
