package dev.autoleave;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Уся логіка. Сканує список гравців, які сервер вже передав клієнту (це 360 градусів, крізь стіни,
 * включно з невидимками), тож нічого не залежить від видимості чи броні.
 * Вимкнений AutoLeave не сканує взагалі.
 */
public final class AutoLeave {
    public static Config cfg;
    public static KeyBinding menuKey;
    public static KeyBinding toggleKey;
    public static boolean armed;
    /** Хто останній спрацював, наприклад "Nick · 23 м". Порожньо, якщо ще ні. */
    public static String lastFired = "";
    /** Меню відкриється на найближчому тіку, коли закриється чат (команди #autoleave menu і /autoleave). */
    public static boolean openMenuPending;

    private static int tickCounter;
    private static int joinNoticeTicks;
    private static long fireAtMs;
    private static String fireCommand = "";

    private AutoLeave() {
    }

    public static void init() {
        cfg = Config.load();
    }

    /** Вихід із сервера: AutoLeave вимкнений. */
    public static void reset() {
        armed = false;
        lastFired = "";
        fireAtMs = 0;
        tickCounter = 0;
        joinNoticeTicks = 0;
    }

    /** Вхід на сервер: AutoLeave вимкнений, через ~3 с в чаті з'являється підтвердження, що мод працює. */
    public static void onJoin() {
        reset();
        joinNoticeTicks = 60;
    }

    public static void setArmed(MinecraftClient mc, boolean on) {
        if (on) {
            if (cfg.command.trim().isEmpty()) {
                chat(mc, "[AutoLeave] Спершу впиши команду в меню.", Formatting.RED);
                return;
            }
            if (cfg.radius <= 0) {
                chat(mc, "[AutoLeave] Радіус 0, нема що сканувати. Збільш радіус.", Formatting.RED);
                return;
            }
        }
        armed = on;
        fireAtMs = 0;
        tickCounter = cfg.scanTicks;
        if (on) lastFired = "";
        if (cfg.notify) {
            beep(mc, on ? 1.3f : 0.8f);
            chat(mc, on ? "[AutoLeave] Увімкнено, радіус " + cfg.radius + " м." : "[AutoLeave] Вимкнено.",
                    on ? Formatting.GREEN : Formatting.GRAY);
        }
    }

    /** Раз на клієнтський тік. */
    public static void tick(MinecraftClient mc) {
        // Натискання клавіш витягуємо завжди, щоб не накопичувались поки гравець не в світі.
        boolean openMenu = false, toggle = false;
        if (menuKey != null) while (menuKey.wasPressed()) openMenu = true;
        if (toggleKey != null) while (toggleKey.wasPressed()) toggle = true;

        if (cfg == null || mc.player == null || mc.world == null) return;

        if (joinNoticeTicks > 0 && --joinNoticeTicks == 0) {
            chat(mc, "[AutoLeave] Мод працює. Меню: /autoleave або клавіша з Налаштування > Керування > AutoLeave.",
                    Formatting.AQUA);
        }
        if ((openMenu || openMenuPending) && mc.currentScreen == null) {
            openMenuPending = false;
            mc.setScreen(new AutoLeaveScreen());
        }
        if (toggle) setArmed(mc, !armed);

        if (fireAtMs != 0) {
            if (System.currentTimeMillis() >= fireAtMs) {
                fireAtMs = 0;
                send(mc, fireCommand);
            }
            return;
        }
        if (!armed || cfg.radius <= 0) return;
        if (++tickCounter < cfg.scanTicks) return;
        tickCounter = 0;
        scan(mc);
    }

    private static void scan(MinecraftClient mc) {
        List<AbstractClientPlayerEntity> list = mc.world.getPlayers();
        ClientPlayerEntity me = mc.player;
        boolean d3 = cfg.use3d;
        double mx = me.getX(), my = me.getEyeY(), mz = me.getZ();
        double r2 = (double) cfg.radius * cfg.radius;

        for (int i = 0; i < list.size(); i++) {
            AbstractClientPlayerEntity p = list.get(i);
            if (p == me) continue;
            // Відстань до найближчої точки хітбокса, а не до центру: надійніше для великих і швидких цілей.
            Box b = p.getBoundingBox();
            double dx = Math.max(Math.max(b.minX - mx, 0), mx - b.maxX);
            double dz = Math.max(Math.max(b.minZ - mz, 0), mz - b.maxZ);
            double d2 = dx * dx + dz * dz;
            if (d3) {
                double dy = Math.max(Math.max(b.minY - my, 0), my - b.maxY);
                d2 += dy * dy;
            }
            if (d2 > r2) continue;
            if (cfg.ignoreTeam && p.isTeammate(me)) continue;
            // Ім'я дивимось лише в тих, хто вже в радіусі.
            String name = p.getName().getString();
            if (cfg.isFriend(name)) continue;
            trigger(mc, name, Math.sqrt(d2));
            return;
        }
    }

    private static void trigger(MinecraftClient mc, String who, double dist) {
        armed = false;
        lastFired = who + " · " + (int) Math.round(dist) + " м";
        long delay = cfg.delayMs;
        if (delay > 0 && cfg.randomDelay) {
            delay = Math.round(delay * (0.5 + ThreadLocalRandom.current().nextDouble()));
        }
        String cmd = cfg.command.trim();
        if (delay > 0) {
            fireAtMs = System.currentTimeMillis() + delay;
            fireCommand = cmd;
        } else {
            send(mc, cmd);
        }
        if (cfg.notify) {
            beep(mc, 1.5f);
            chat(mc, "[AutoLeave] Спрацював: " + lastFired + (delay > 0 ? ", команда через " + delay + " мс" : "")
                    + ". Вимкнено, клавіша вмикає знову.", Formatting.YELLOW);
        }
    }

    private static void send(MinecraftClient mc, String cmd) {
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        if (h == null) return;
        String c = cmd.startsWith("/") ? cmd.substring(1).trim() : cmd.trim();
        if (!c.isEmpty()) h.sendChatCommand(c);
    }

    public static void chat(MinecraftClient mc, String text, Formatting color) {
        mc.inGameHud.getChatHud().addMessage(Text.literal(text).formatted(color));
    }

    private static void beep(MinecraftClient mc, float pitch) {
        mc.getSoundManager().play(PositionedSoundInstance.master(
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, pitch, 0.8f));
    }

    public static String statusText() {
        if (armed) return cfg.radius <= 0 ? "ВКЛ · радіус 0" : "ВКЛ · сканує";
        return lastFired.isEmpty() ? "ВИМК." : "СПРАЦЮВАВ: " + lastFired;
    }

    public static int statusColor() {
        if (armed) return 0xFF4CD964;
        return lastFired.isEmpty() ? 0xFFFF5F57 : 0xFFFFC857;
    }
}
