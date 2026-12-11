package dev.autoleave;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Formatting;

import java.util.Locale;

/** Чат-команди з решіткою: #friends add/remove/list, #autoleave menu/on/off. Решта повідомлень іде як є. */
public final class Commands {
    private Commands() {
    }

    /** true = повідомлення оброблено і в чат сервера не йде. */
    public static boolean handle(String message) {
        if (message == null || message.isEmpty() || message.charAt(0) != '#') return false;
        if (AutoLeave.cfg == null) return false;
        String[] a = message.trim().split("\\s+");
        String head = a[0].toLowerCase(Locale.ROOT);
        MinecraftClient mc = MinecraftClient.getInstance();

        if (head.equals("#friends")) {
            String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
            switch (sub) {
                case "add":
                    if (a.length < 3) AutoLeave.chat(mc, "[AutoLeave] Використання: #friends add нік", Formatting.RED);
                    else if (AutoLeave.cfg.addFriend(a[2])) AutoLeave.chat(mc, "[AutoLeave] Друга додано: " + a[2], Formatting.GREEN);
                    else AutoLeave.chat(mc, "[AutoLeave] Не додано (невірний нік або вже в списку): " + a[2], Formatting.RED);
                    return true;
                case "remove":
                case "del":
                case "rm":
                    if (a.length < 3) AutoLeave.chat(mc, "[AutoLeave] Використання: #friends remove нік", Formatting.RED);
                    else if (AutoLeave.cfg.removeFriend(a[2])) AutoLeave.chat(mc, "[AutoLeave] Друга прибрано: " + a[2], Formatting.GRAY);
                    else AutoLeave.chat(mc, "[AutoLeave] Такого друга немає: " + a[2], Formatting.RED);
                    return true;
                case "list":
                    AutoLeave.chat(mc, "[AutoLeave] Друзі (" + AutoLeave.cfg.friends.size() + "): "
                            + (AutoLeave.cfg.friends.isEmpty() ? "порожньо" : String.join(", ", AutoLeave.cfg.friends)), Formatting.AQUA);
                    return true;
                default:
                    AutoLeave.chat(mc, "[AutoLeave] #friends add нік | remove нік | list", Formatting.RED);
                    return true;
            }
        }
        if (head.equals("#autoleave")) {
            String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
            switch (sub) {
                case "on":
                    AutoLeave.setArmed(mc, true);
                    return true;
                case "off":
                    AutoLeave.setArmed(mc, false);
                    return true;
                case "menu":
                    AutoLeave.openMenuPending = true;
                    return true;
                default:
                    AutoLeave.chat(mc, "[AutoLeave] #autoleave menu | on | off. Зараз: " + AutoLeave.statusText(), Formatting.AQUA);
                    return true;
            }
        }
        return false;
    }
}
