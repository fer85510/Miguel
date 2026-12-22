package net.he;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class HackingEverything implements ClientModInitializer {

    private static KeyBinding openConfig;

    @Override
    public void onInitializeClient() {
        SwapConfig.load();

        openConfig = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.he_account_swapper.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "category.he_account_swapper"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openConfig.wasPressed()) {
                client.setScreen(SwapConfigScreen.create(client.currentScreen));
            }
        });
    }
}
