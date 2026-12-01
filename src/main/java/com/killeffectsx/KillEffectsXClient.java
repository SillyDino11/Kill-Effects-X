package com.killeffectsx;

import com.killeffectsx.gui.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KillEffectsXClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("killeffectsx");

    private static KeyBinding openSettings;

    @Override
    public void onInitializeClient() {
        KillConfig.load();

        openSettings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.killeffectsx.settings",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyBinding.Category.create(Identifier.of("killeffectsx", "main"))
        ));

        KillTracker.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSettings.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new SettingsScreen(null));
                }
            }
        });

        LOGGER.info("Kill Effects X loaded - press J in game to open settings.");
    }
}
