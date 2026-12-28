package com.godpower;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class GodPowerClient implements ClientModInitializer {
    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.godpower." + name, InputUtil.Type.KEYSYM, code, "category.godpower"));
    }

    @Override
    public void onInitializeClient() {
        KeyBinding use = key("use", GLFW.GLFW_KEY_R);
        KeyBinding select = key("select", GLFW.GLFW_KEY_V);
        KeyBinding vanish = key("vanish", GLFW.GLFW_KEY_B);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (use.wasPressed()) ClientPlayNetworking.send(new ActionPayload(0));
            while (select.wasPressed()) ClientPlayNetworking.send(new ActionPayload(client.player.isSneaking() ? 2 : 1));
            while (vanish.wasPressed()) ClientPlayNetworking.send(new ActionPayload(3));
        });
    }
}
