package dev.autoleave;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Supplier;

/**
 * Єдине вікно мода: вкладка AutoLeave і вкладка Друзі. Чорна або сіра тема, без затемнення екрана,
 * щоб гру було видно. Складається зі стандартних віджетів, тому однаково працює на 1.21.4 і 1.21.11.
 */
public class AutoLeaveScreen extends Screen {
    private static final int PW = 300;
    private static final int PH = 256;
    private static final int PER_PAGE = 6;

    private int tab, page, px, py;
    private ButtonWidget toggleBtn;
    private TextFieldWidget cmdField, friendField;

    public AutoLeaveScreen() {
        super(Text.literal("AutoLeave"));
    }

    // ---------- Кольори теми ----------
    private int panelBg() { return AutoLeave.cfg.theme == 0 ? 0xF2101012 : 0xF22B2E33; }
    private int titleBg() { return AutoLeave.cfg.theme == 0 ? 0xFF18181B : 0xFF353940; }
    private int border() { return AutoLeave.cfg.theme == 0 ? 0xFF2E2E33 : 0xFF4C5159; }
    private static final int TEXT = 0xFFE6E6E6;
    private static final int MUTED = 0xFF8D939B;

    @Override
    protected void init() {
        Config cfg = AutoLeave.cfg;
        px = (width - PW) / 2;
        py = Math.max(4, (height - PH) / 2);
        int x = px + 8, w = PW - 16;

        tabButton(0, "AutoLeave", x, py + 28, 96);
        tabButton(1, "Друзі (" + cfg.friends.size() + ")", x + 98, py + 28, 96);
        addDrawableChild(ButtonWidget.builder(themeLabel(), b -> {
            cfg.theme = 1 - cfg.theme;
            cfg.save();
            b.setMessage(themeLabel());
        }).dimensions(px + PW - 8 - 62, py + 4, 62, 16).build());

        if (tab == 0) initMain(cfg, x, w);
        else initFriends(cfg, x, w);
    }

    private Text themeLabel() {
        return Text.literal(AutoLeave.cfg.theme == 0 ? "Чорна" : "Сіра");
    }

    private void tabButton(int index, String label, int x, int y, int w) {
        ButtonWidget b = ButtonWidget.builder(Text.literal(label), bb -> {
            tab = index;
            page = 0;
            clearAndInit();
        }).dimensions(x, y, w, 20).build();
        b.active = tab != index;
        addDrawableChild(b);
    }

    // ---------- Вкладка AutoLeave ----------

    private void initMain(Config cfg, int x, int w) {
        toggleBtn = addDrawableChild(ButtonWidget.builder(toggleText(), b -> {
            AutoLeave.setArmed(MinecraftClient.getInstance(), !AutoLeave.armed);
            b.setMessage(toggleText());
        }).dimensions(x, py + 54, w, 22).build());

        // Радіус 0-50.
        int rx = px + PW - 8 - 118;
        small(rx, py + 106, 28, "-5", () -> cfg.radius = Math.max(0, cfg.radius - 5));
        small(rx + 30, py + 106, 28, "-1", () -> cfg.radius = Math.max(0, cfg.radius - 1));
        small(rx + 60, py + 106, 28, "+1", () -> cfg.radius = Math.min(50, cfg.radius + 1));
        small(rx + 90, py + 106, 28, "+5", () -> cfg.radius = Math.min(50, cfg.radius + 5));

        // Команда.
        cmdField = new TextFieldWidget(textRenderer, px + PW - 8 - 190, py + 132, 190, 18, Text.literal("Команда"));
        cmdField.setMaxLength(100);
        cmdField.setText(cfg.command);
        cmdField.setChangedListener(s -> cfg.command = s);
        addDrawableChild(cmdField);

        // Інтервал сканування.
        small(px + PW - 8 - 54, py + 158, 26, "-", () -> cfg.scanTicks = Config.step(Config.INTERVALS, cfg.scanTicks, -1));
        small(px + PW - 8 - 26, py + 158, 26, "+", () -> cfg.scanTicks = Config.step(Config.INTERVALS, cfg.scanTicks, 1));

        // Затримка і рандомізація.
        int dx = px + PW - 8 - 96;
        toggle(dx, py + 184, 96, () -> Text.literal("Рандом: " + (cfg.randomDelay ? "ВКЛ" : "ВИКЛ")),
                () -> cfg.randomDelay = !cfg.randomDelay);
        small(dx - 28, py + 184, 26, "+", () -> cfg.delayMs = Config.step(Config.DELAYS, cfg.delayMs, 1));
        small(dx - 56, py + 184, 26, "-", () -> cfg.delayMs = Config.step(Config.DELAYS, cfg.delayMs, -1));

        // Три перемикачі.
        toggle(x, py + 210, 92, () -> Text.literal("Дист.: " + (cfg.use3d ? "3D" : "2D")),
                () -> cfg.use3d = !cfg.use3d);
        toggle(x + 96, py + 210, 92, () -> Text.literal("Тімейти: " + (cfg.ignoreTeam ? "ігнор" : "рахувати")),
                () -> cfg.ignoreTeam = !cfg.ignoreTeam);
        toggle(x + 192, py + 210, 92, () -> Text.literal("Сповіщ.: " + (cfg.notify ? "ВКЛ" : "ВИКЛ")),
                () -> cfg.notify = !cfg.notify);
    }

    private Text toggleText() {
        return Text.literal(AutoLeave.armed ? "AutoLeave: УВІМКНЕНО (натисни, щоб вимкнути)"
                : "AutoLeave: ВИМКНЕНО (натисни, щоб увімкнути)");
    }

    // ---------- Вкладка Друзі ----------

    private void initFriends(Config cfg, int x, int w) {
        friendField = new TextFieldWidget(textRenderer, x, py + 54, w - 78, 18, Text.literal("Нік"));
        friendField.setMaxLength(20);
        addDrawableChild(friendField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Додати"), b -> {
            if (cfg.addFriend(friendField.getText())) clearAndInit();
        }).dimensions(x + w - 74, py + 53, 74, 20).build());

        List<String> list = cfg.friends;
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= list.size()) break;
            final String name = list.get(idx);
            addDrawableChild(ButtonWidget.builder(Text.literal("×"), b -> {
                cfg.removeFriend(name);
                clearAndInit();
            }).dimensions(x + w - 22, py + 94 + i * 22, 22, 18).build());
        }
        int pagY = py + 94 + PER_PAGE * 22 + 4;
        ButtonWidget prev = ButtonWidget.builder(Text.literal("<"), b -> {
            page--;
            clearAndInit();
        }).dimensions(x, pagY, 24, 18).build();
        prev.active = page > 0;
        addDrawableChild(prev);
        ButtonWidget next = ButtonWidget.builder(Text.literal(">"), b -> {
            page++;
            clearAndInit();
        }).dimensions(x + 26, pagY, 24, 18).build();
        next.active = page < pages - 1;
        addDrawableChild(next);
    }

    // ---------- Допоміжні кнопки ----------

    private void small(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            action.run();
            AutoLeave.cfg.save();
        }).dimensions(x, y, w, 20).build());
    }

    private void toggle(int x, int y, int w, Supplier<Text> label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(label.get(), b -> {
            action.run();
            AutoLeave.cfg.save();
            b.setMessage(label.get());
        }).dimensions(x, y, w, 20).build());
    }

    // ---------- Малювання ----------

    /** Без затемнення і розмиття: гру навколо вікна видно. */
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config cfg = AutoLeave.cfg;

        ctx.fill(px - 1, py - 1, px + PW + 1, py + PH + 1, border());
        ctx.fill(px, py, px + PW, py + PH, panelBg());
        ctx.fill(px, py, px + PW, py + 24, titleBg());

        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawText(textRenderer, "AutoLeave", px + 10, py + 8, TEXT, true);
        ctx.drawText(textRenderer, "● " + AutoLeave.statusText(), px + 10 + textRenderer.getWidth("AutoLeave") + 10,
                py + 8, AutoLeave.statusColor(), true);

        if (tab == 0) {
            ctx.drawText(textRenderer, "Клавіші: Налаштування > Керування > AutoLeave", px + 10, py + 84, MUTED, true);
            ctx.drawText(textRenderer, "Радіус: " + cfg.radius + " м" + (cfg.radius == 0 ? " (вимкнено)" : ""),
                    px + 10, py + 112, TEXT, true);
            ctx.drawText(textRenderer, "Команда:", px + 10, py + 137, TEXT, true);
            ctx.drawText(textRenderer, "Інтервал: " + cfg.scanTicks * 50 + " мс", px + 10, py + 164, TEXT, true);
            ctx.drawText(textRenderer, "Затримка: " + cfg.delayMs + " мс", px + 10, py + 190, TEXT, true);
            ctx.drawText(textRenderer, "Спрацював, вимкнувся. Клавіша вмикає знову.", px + 10, py + PH - 12, MUTED, true);
        } else {
            List<String> list = cfg.friends;
            ctx.drawText(textRenderer, "Нік друга або в чаті: #friends add нік", px + 10, py + 78, MUTED, true);
            for (int i = 0; i < PER_PAGE; i++) {
                int idx = page * PER_PAGE + i;
                if (idx >= list.size()) break;
                ctx.drawText(textRenderer, list.get(idx), px + 12, py + 99 + i * 22, TEXT, true);
            }
            if (list.isEmpty()) ctx.drawText(textRenderer, "Список порожній", px + 12, py + 99, MUTED, true);
            int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
            ctx.drawText(textRenderer, "Стор. " + (page + 1) + "/" + pages, px + 62, py + 94 + PER_PAGE * 22 + 9, MUTED, true);
            ctx.drawText(textRenderer, "Друзі не запускають AutoLeave.", px + 10, py + PH - 12, MUTED, true);
        }
    }

    public void tick() {
        if (toggleBtn != null) toggleBtn.setMessage(toggleText());
    }

    public void removed() {
        AutoLeave.cfg.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
