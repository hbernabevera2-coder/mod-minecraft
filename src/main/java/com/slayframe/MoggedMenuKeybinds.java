package com.slayframe;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MoggedMenuKeybinds {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    private static KeyBinding openMenuKey;

    private MoggedMenuKeybinds() {}

    public static void register() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.slayframe.menu",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_M,
                        KeyBinding.Category.MISC
                )
        );
        LOG.info("SlayFrame menu key registered (M)");

        ClientTickEvents.END_CLIENT_TICK.register(MoggedMenuKeybinds::onClientTick);
    }

    private static void onClientTick(MinecraftClient client) {
        if (client == null || client.currentScreen instanceof ChatScreen) {
            return;
        }
        while (openMenuKey.wasPressed()) {
            SlayFrameClient.openMenuScreen();
        }
    }
}
