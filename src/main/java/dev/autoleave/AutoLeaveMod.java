package dev.autoleave;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class AutoLeaveMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AutoLeave.init();

        // Клавіші з'являються в Налаштування > Керування > Клавіші > AutoLeave (там їх і біндиш).
        AutoLeave.menuKey = KeyCompat.create("key.autoleave.open_menu", GLFW.GLFW_KEY_INSERT);
        AutoLeave.toggleKey = KeyCompat.create("key.autoleave.toggle", GLFW.GLFW_KEY_UNKNOWN);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> AutoLeave.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AutoLeave.reset());
        ClientTickEvents.END_CLIENT_TICK.register(AutoLeave::tick);

        // Повідомлення, що починаються з #, обробляє мод і не відправляє на сервер.
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !Commands.handle(message));

        // Клієнтська команда /autoleave: відкриває меню (працює, навіть якщо клавіша не призначена).
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("autoleave")
                        .executes(context -> {
                            AutoLeave.openMenuPending = true;
                            return 1;
                        })
                        .then(ClientCommandManager.literal("on").executes(context -> {
                            AutoLeave.setArmed(MinecraftClient.getInstance(), true);
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(context -> {
                            AutoLeave.setArmed(MinecraftClient.getInstance(), false);
                            return 1;
                        }))));
    }
}
