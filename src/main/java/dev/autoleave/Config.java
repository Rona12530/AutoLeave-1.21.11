package dev.autoleave;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Налаштування: config/autoleave.json. Пишеться на диск лише при змінах. Клавіші задаються в Керуванні гри. */
public class Config {
    /** Радіус, 0 = вимкнено, макс. 50 блоків. */
    public int radius = 45;
    public String command = "/hub";
    /** true = справжня відстань у просторі (висота теж), false = лише по горизонталі. */
    public boolean use3d = true;
    /** Раз на скільки тіків сканувати (1 тік = 50 мс). */
    public int scanTicks = 2;
    public int delayMs = 0;
    /** Випадкова затримка: від 50% до 150% від заданої. */
    public boolean randomDelay = false;
    public boolean ignoreTeam = true;
    public boolean notify = true;
    /** 0 = чорна, 1 = сіра. */
    public int theme = 0;
    public List<String> friends = new ArrayList<>();

    public transient Set<String> friendSet = new HashSet<>();

    public static final int[] INTERVALS = {1, 2, 3, 4, 5, 10, 20};
    public static final int[] DELAYS = {0, 50, 100, 150, 200, 300, 500, 750, 1000, 1500, 2000};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("autoleave.json");
    }

    public static Config load() {
        Path p = path();
        if (Files.exists(p)) {
            try {
                Config c = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), Config.class);
                if (c != null) {
                    c.fix();
                    return c;
                }
            } catch (Exception e) {
                try {
                    Files.move(p, p.resolveSibling("autoleave.json.bad"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                }
            }
        }
        Config c = new Config();
        c.fix();
        c.save();
        return c;
    }

    /** Приводить значення до допустимих і будує швидкий набір друзів. */
    private void fix() {
        radius = Math.max(0, Math.min(50, radius));
        scanTicks = Math.max(1, Math.min(20, scanTicks));
        delayMs = Math.max(0, Math.min(5000, delayMs));
        theme = theme == 1 ? 1 : 0;
        if (command == null) command = "";
        if (friends == null) friends = new ArrayList<>();
        friendSet = new HashSet<>();
        for (String f : friends) friendSet.add(f.toLowerCase(Locale.ROOT));
    }

    public void save() {
        try {
            Path p = path();
            Path tmp = p.resolveSibling("autoleave.json.tmp");
            Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
            Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    public boolean isFriend(String name) {
        return !friendSet.isEmpty() && friendSet.contains(name.toLowerCase(Locale.ROOT));
    }

    public boolean addFriend(String name) {
        String n = name == null ? "" : name.trim();
        if (!n.matches("[A-Za-z0-9_.]{1,20}")) return false;
        if (!friendSet.add(n.toLowerCase(Locale.ROOT))) return false;
        friends.add(n);
        save();
        return true;
    }

    public boolean removeFriend(String name) {
        String n = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        if (!friendSet.remove(n)) return false;
        friends.removeIf(f -> f.equalsIgnoreCase(n));
        save();
        return true;
    }

    /** Наступне (dir = 1) або попереднє (dir = -1) значення зі списку. */
    public static int step(int[] values, int current, int dir) {
        int idx = 0;
        int best = Integer.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            int d = Math.abs(values[i] - current);
            if (d < best) {
                best = d;
                idx = i;
            }
        }
        idx = Math.max(0, Math.min(values.length - 1, idx + dir));
        return values[idx];
    }
}
