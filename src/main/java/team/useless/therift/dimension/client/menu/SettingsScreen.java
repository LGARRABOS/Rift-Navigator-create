package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.lwjgl.glfw.GLFW;

/**
 * Settings of the mod (asked by the team, 1 January 2027), opened from the title screen, the pause menu and the mod list. The options come from the
 * config specs ({@link Settings}); their names and help from {@code tools/make_settings.py}. A section missing from {@link #PAGES} goes to the last
 * page. On someone else's server, the server options are only shown: its config files decide.
 */
public final class SettingsScreen extends FrameScreen {
    private static final String KEY = "settings.therift.";
    private static final Map<String, List<String>> PAGES = new LinkedHashMap<>();
    /** Lists whose possible values are known: one button per value instead of a text. */
    private static final Map<String, List<String>> CHOICES = Map.of("gaze.closed", List.of("forest", "crystal", "abyss"));
    private static final float LEFT = 470, TOP = 168, RIGHT = 1860, BOTTOM = 950, RAIL = 60, CONTROL = 380;

    static {
        PAGES.put("screen", List.of("menu"));
        PAGES.put("adventure", List.of("town", "invasions", "dungeons", "gaze"));
        PAGES.put("world", List.of("noFlight", "theRift", "storms"));
        PAGES.put("creatures", List.of("monsters", "whales", "gear"));
        PAGES.put("jumps", List.of("jumps", "cost", "charge"));
        PAGES.put("rifts", List.of("rifts", "passage", "shipwreck", "naturalRifts"));
        PAGES.put("machines", List.of("machines", "charger", "flywheel"));
        PAGES.put("server", List.of("crashIsland", "protection", "debug"));
    }

    private static String lastPage = "screen";

    private final Screen parent;
    private final Settings settings = new Settings();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> heights = new LinkedHashMap<>();
    private String page = lastPage;
    private float scroll, toScroll, length;
    private boolean dragging, failed;
    /** Row chosen with the keyboard, or under the mouse. */
    private Settings.Option focus, hovered;
    private boolean keyboard;
    /** Text being typed: Minecraft's box does the work, this screen draws it. */
    private EditBox box;
    private Settings.Option edited;
    /** Button held down: repeated. */
    private Runnable held;
    private long nextRepeat;

    public SettingsScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    // ------------------------------------------------------------------ texts

    private static Component tr(String key, Object... values) {
        return Component.translatable(KEY + key, values);
    }

    /** "averageMinutes" becomes "Average minutes". */
    private static String plain(String key) {
        final String words = key.substring(key.lastIndexOf('.') + 1).replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase(java.util.Locale.ROOT);
        return words.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + words.substring(1);
    }

    private static Component name(Settings.Option option) {
        final String key = KEY + "option." + option.id();
        return I18n.exists(key) ? Component.translatable(key) : Component.literal(plain(option.key()));
    }

    private static Component help(Settings.Option option) {
        final String key = KEY + "option." + option.id() + ".help";
        if (I18n.exists(key)) {
            return Component.translatable(key);
        }
        final String comment = option.spec().getComment();
        // the last lines written by NeoForge repeat the default value and the range
        return Component.literal(comment == null ? "" : comment.lines().filter(line -> !line.trim().startsWith("Default:") && !line.trim().startsWith("Range:"))
                .collect(Collectors.joining(" ")).trim());
    }

    private static Component section(String section) {
        return I18n.exists(KEY + "section." + section) ? tr("section." + section) : Component.literal(plain(section));
    }

    private static String unit(Settings.Option option) {
        final String key = KEY + "option." + option.id() + ".unit";
        return I18n.exists(key) ? I18n.get(key) : "";
    }

    private static boolean percent(Settings.Option option) {
        return unit(option).equals("percent");
    }

    /** Number as shown, without its unit; a share is shown in percent. */
    private static String number(Settings.Option option, Object value) {
        BigDecimal n = new BigDecimal(value.toString());
        if (percent(option)) {
            n = n.movePointRight(2);
        }
        n = n.round(new MathContext(10)).stripTrailingZeros();
        return n.signum() == 0 ? "0" : n.toPlainString();
    }

    private static String withUnit(Settings.Option option, Object value) {
        final String unit = unit(option);
        return number(option, value) + (unit.isEmpty() ? "" : " " + I18n.get(KEY + "unit." + unit));
    }

    private String shown(Settings.Option option, Object value) {
        if (value instanceof Boolean on) {
            return I18n.get(KEY + (on ? "on" : "off"));
        }
        if (value instanceof Number) {
            return withUnit(option, value);
        }
        if (value instanceof List<?> list) {
            final boolean choices = CHOICES.containsKey(option.id());
            return list.isEmpty() ? I18n.get(KEY + "none")
                    : list.stream().map(o -> choices ? I18n.get(KEY + "choice." + o) : o.toString()).collect(Collectors.joining(", "));
        }
        return String.valueOf(value);
    }

    // ------------------------------------------------------------------ pages

    private static String pageOf(Settings.Option option) {
        return PAGES.entrySet().stream().filter(e -> e.getValue().contains(option.section())).map(Map.Entry::getKey).findFirst().orElse("server");
    }

    /** Options of a page, in the order of its sections. */
    private List<Settings.Option> options(String of) {
        final List<String> order = PAGES.get(of);
        return settings.options.stream().filter(o -> pageOf(o).equals(of))
                .sorted(java.util.Comparator.comparingInt(o -> order.contains(o.section()) ? order.indexOf(o.section()) : order.size())).toList();
    }

    private void open(String to) {
        commit();
        if (!to.equals(page)) {
            page = lastPage = to;
            scroll = toScroll = 0;
            focus = null;
            minecraft.getNarrator().sayNow(tr("page." + to));
        }
    }

    // ------------------------------------------------------------------ changes

    private void set(Settings.Option option, Object value) {
        failed = false;
        settings.set(option, value);
    }

    private void toggle(Settings.Option option) {
        set(option, !(Boolean) settings.get(option));
        click();
        tell(option);
    }

    private void choose(Settings.Option option, String choice) {
        final List<String> order = CHOICES.get(option.id());
        final List<Object> list = new ArrayList<>((List<?>) settings.get(option));
        if (!list.remove(choice)) {
            list.add(choice);
        }
        set(option, order.stream().filter(list::contains).toList());
        click();
        tell(option);
    }

    /** One notch up or down; the notch grows with the value, ten times more with Shift. */
    private void step(Settings.Option option, int way) {
        final Number old = (Number) settings.get(option);
        final boolean whole = !(old instanceof Double);
        final BigDecimal value = new BigDecimal(old.toString()).movePointRight(percent(option) ? 2 : 0);
        final double size = Math.abs(value.doubleValue()) - (way * value.signum() < 0 ? 1e-9 : 0);
        double notch = size < 0.2 ? 0.01 : size < 2 ? 0.1 : size < 10 ? 0.5 : size < 50 ? 1 : size < 100 ? 5 : Math.pow(10, Math.floor(Math.log10(size)) - 1);
        if (whole) {
            notch = Math.max(1, notch);
        }
        if (hasShiftDown()) {
            notch *= 10;
        }
        final BigDecimal n = BigDecimal.valueOf(notch);
        BigDecimal count = value.divide(n, 0, way > 0 ? RoundingMode.FLOOR : RoundingMode.CEILING).add(BigDecimal.valueOf(way));
        set(option, typed(old, count.multiply(n).movePointLeft(percent(option) ? 2 : 0)));
    }

    private static Object typed(Object like, BigDecimal value) {
        if (like instanceof Integer) {
            return (int) Mth.clamp(value.doubleValue(), Integer.MIN_VALUE, Integer.MAX_VALUE);
        }
        return like instanceof Long ? (Object) value.longValue() : (Object) value.doubleValue();
    }

    private void tell(Settings.Option option) {
        minecraft.getNarrator().sayNow(name(option).copy().append(" : " + shown(option, settings.get(option))));
    }

    private void edit(Settings.Option option) {
        commit();
        final Object value = settings.get(option);
        box = new EditBox(font, 0, 0, 10000, 20, name(option));
        box.setMaxLength(4000);
        box.setValue(value instanceof Number ? number(option, value)
                : value instanceof List<?> list ? list.stream().map(Object::toString).collect(Collectors.joining(", ")) : value.toString());
        box.setFocused(true);
        box.moveCursorToEnd(false);
        box.setHighlightPos(0);
        edited = option;
        click();
    }

    /** What has been typed, or null if it cannot be used. */
    private Object typed() {
        final Object old = settings.get(edited);
        final String text = box.getValue().trim();
        if (old instanceof Number) {
            try {
                // at most ten digits: "1e999999999" would freeze the game
                return text.length() > 20 || text.toLowerCase(java.util.Locale.ROOT).contains("e") ? null
                        : typed(old, new BigDecimal(text.replace(',', '.').replaceAll("[\\s\\u00a0\\u202f%]", "")).movePointLeft(percent(edited) ? 2 : 0));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        final Object value = old instanceof List<?> ? Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList() : text;
        return edited.spec().test(value) ? value : null;
    }

    /** End of typing: kept if it can be used. */
    private void commit() {
        if (edited != null) {
            final Object value = typed();
            if (value != null) {
                set(edited, value);
                tell(edited);
            }
            edited = null;
            box = null;
        }
    }

    private void leave(boolean save) {
        if (save) {
            commit();
            if (!settings.save()) {
                failed = true;
                return;
            }
        }
        // the choice of title screen shows at once
        minecraft.setScreen(parent instanceof TitleScreen ? new TitleScreen() : parent);
    }

    /** Escape saves, as in Minecraft's options. */
    @Override
    public void onClose() {
        leave(true);
    }

    // ------------------------------------------------------------------ mouse and keyboard

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        keyboard = false;
        if (button != 0) {
            return false;
        }
        final double mx = mouseX(), my = mouseY();
        for (Hit hit : List.copyOf(hits)) {
            if (hit.at(mx, my)) {
                hit.action().run();
                return true;
            }
        }
        commit();
        return true;
    }

    @Override
    public void mouseMoved(double x, double y) {
        keyboard = false;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        held = null;
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        toScroll = Mth.clamp(toScroll - (float) vertical * 110 * s, 0, maxScroll());
        return true;
    }

    private float maxScroll() {
        return Math.max(0, length - (BOTTOM - TOP) * s);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return box != null && box.charTyped(c, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (box != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                edited = null;
                box = null;
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commit();
                click();
            } else if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
                focus = edited;
                commit();
                move(key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_TAB && hasShiftDown() ? -1 : 1);
            } else {
                box.keyPressed(key, scan, modifiers);
            }
            return true;
        }
        final List<String> pages = List.copyOf(PAGES.keySet());
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> onClose();
            case GLFW.GLFW_KEY_DOWN -> move(1);
            case GLFW.GLFW_KEY_UP -> move(-1);
            case GLFW.GLFW_KEY_TAB -> move(hasShiftDown() ? -1 : 1);
            case GLFW.GLFW_KEY_PAGE_DOWN -> open(pages.get(Math.floorMod(pages.indexOf(page) + 1, pages.size())));
            case GLFW.GLFW_KEY_PAGE_UP -> open(pages.get(Math.floorMod(pages.indexOf(page) - 1, pages.size())));
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
                if (usable() && settings.get(focus) instanceof Number) {
                    step(focus, key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
                    tell(focus);
                } else if (usable() && settings.get(focus) instanceof Boolean) {
                    toggle(focus);
                }
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (usable()) {
                    if (settings.get(focus) instanceof Boolean) {
                        toggle(focus);
                    } else {
                        edit(focus);
                    }
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean usable() {
        return focus != null && settings.editable(focus);
    }

    private void move(int way) {
        final List<Settings.Option> rows = options(page);
        if (rows.isEmpty()) {
            return;
        }
        keyboard = true;
        final int at = focus == null ? way > 0 ? -1 : rows.size() : rows.indexOf(focus);
        focus = rows.get(Mth.clamp(at + way, 0, rows.size() - 1));
        // kept in view
        float y = 0;
        for (Settings.Option row : rows) {
            final float h = heights.getOrDefault(row.id(), 0f);
            if (row == focus) {
                toScroll = Math.min(Math.max(toScroll, y + h + 24 * s - (BOTTOM - TOP) * s), y);
            }
            y += h;
        }
        toScroll = Mth.clamp(toScroll, 0, maxScroll());
        tell(focus);
    }

    // ------------------------------------------------------------------ drawing

    private float x(float x) {
        return (ww - W * s) / 2 + x * s;
    }

    private float y(float y) {
        return (wh - H * s) / 2 + y * s;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        g = graphics;
        measure();
        final double now = Util.getMillis() / 1000.0;
        final float passed = (float) Math.min(0.1, now - time);
        time = now;
        if (held != null && Util.getMillis() >= nextRepeat) {
            nextRepeat = Util.getMillis() + 60;
            held.run();
        }
        toScroll = Mth.clamp(toScroll, 0, maxScroll());
        scroll = dragging ? toScroll : Mth.lerp(1 - (float) Math.exp(-passed * 18), scroll, toScroll);
        hits.clear();
        hovered = null;
        begin();
        sky(0, 0);
        head();
        rail();
        rows();
        foot();
        end();
    }

    private void head() {
        text(title(getTitle()), x(RAIL), y(48), 5, 0xFFF0C8, DARK, 0);
        final boolean client = page.equals("screen");
        final String mode = client ? "client" : settings.mode.name().toLowerCase(java.util.Locale.ROOT);
        final String files = options(page).stream().map(o -> "config/" + o.file().getFileName()).distinct().collect(Collectors.joining(", "));
        final Component line = tr("mode." + mode, files);
        final float k = px(2), from = Math.max(x(LEFT), x(RAIL) + font.width(title(getTitle())) * px(5) + 40 * s), middle = y(48) + 7.5f * px(5);
        final List<FormattedCharSequence> lines = font.split(line, (int) Math.max(60, (x(RIGHT) - from) / k));
        for (int i = 0; i < lines.size(); i++) {
            text(lines.get(i), from, middle + (i - lines.size() / 2f) * 10 * k, 2, mode.equals("remote") ? GOLD : SOFT, DARK, 0);
        }
    }

    private void rail() {
        final double mx = mouseX(), my = mouseY();
        float top = TOP, size = 3;
        while (size > 1 && widest() * px(size) > 326 * s) {
            size--;
        }
        for (String id : PAGES.keySet()) {
            final Hit hit = new Hit(x(RAIL), y(top), 370 * s, 66 * s, () -> {
                open(id);
                click();
            });
            hits.add(hit);
            final boolean on = id.equals(page), over = hit.at(mx, my);
            panel(hit.x(), hit.y(), hit.w(), hit.h(), on ? 0.98f : 0.75f, on ? GOLD : over ? BRASS : 0x786096);
            if (on) {
                final BufferBuilder buffer = colors();
                box(buffer, hit.x() + 8 * s, hit.y() + 14 * s, Math.max(2, Math.round(5 * s)), hit.h() - 28 * s, GOLD, 255);
                BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
            text(title(tr("page." + id)), hit.x() + 30 * s, hit.y() + hit.h() / 2 - 5.5f * px(size), size, on || over ? 0xFFF6FF : 0xB29ED6, DARK, 0);
            // a dot where something waits to be saved
            if (options(id).stream().anyMatch(settings::changed)) {
                dot(hit.x() + hit.w() - 18 * s, hit.y() + 18 * s);
            }
            top += 78;
        }
    }

    private void dot(float cx, float cy) {
        final BufferBuilder buffer = colors();
        final float r = Math.max(2, Math.round(5 * s));
        box(buffer, Math.round(cx - r), Math.round(cy - r), 2 * r, 2 * r, PINK, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Longest page name: all are written in the same size. */
    private int widest() {
        return PAGES.keySet().stream().mapToInt(id -> font.width(title(tr("page." + id)))).max().orElse(0);
    }

    private void rows() {
        final float left = x(LEFT), top = y(TOP), w = (RIGHT - LEFT) * s, h = (BOTTOM - TOP) * s;
        panel(left, top, w, h, 0.82f, 0x786096);
        final float edge = Math.max(2, 6 * s);
        RenderSystem.enableScissor((int) left, (int) (wh - top - h + edge), (int) Math.ceil(w), (int) (h - 2 * edge));
        final boolean inside = mouseX() >= left && mouseX() < left + w && mouseY() >= top && mouseY() < top + h;
        float at = top - scroll + 14 * s;
        final float from = at;
        String section = "";
        for (Settings.Option option : options(page)) {
            final float start = at;
            if (!option.section().equals(section)) {
                section = option.section();
                at += 22 * s;
                text(title(section(section)), left + 34 * s, at, 3, GOLD, DARK, 0);
                at += 12 * px(3) + 10 * s;
                line(left + 34 * s, at - 4 * s, w - 90 * s);
            }
            at += row(option, left, at, w, inside, top, h);
            heights.put(option.id(), at - start);
        }
        length = at - from + 40 * s;
        RenderSystem.disableScissor();
        if (maxScroll() > 0) {
            final float bar = Math.max(40 * s, h * h / length), room = h - 24 * s - bar, bx = left + w - 26 * s, bw = Math.max(4, Math.round(10 * s));
            final Hit track = new Hit(bx - 10 * s, top, 36 * s, h, () -> dragging = true);
            hits.add(0, track);
            if (dragging) {
                toScroll = Mth.clamp((float) (mouseY() - top - 12 * s - bar / 2) / room, 0, 1) * maxScroll();
            }
            final BufferBuilder buffer = colors();
            box(buffer, bx, top + 12 * s, bw, h - 24 * s, 0x140826, 255);
            box(buffer, bx, top + 12 * s + room * scroll / maxScroll(), bw, bar, dragging || track.at(mouseX(), mouseY()) ? GOLD : 0x8A6CC0, 255);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    /** Draws an option and returns its height. */
    private float row(Settings.Option option, float left, float at, float w, boolean inside, float top, float high) {
        final Object value = settings.get(option);
        final boolean editable = settings.editable(option), wide = !(value instanceof Boolean) && !(value instanceof Number) && !color(value);
        final float k = px(2), pad = 16 * s, textX = left + 34 * s, end = left + w - 60 * s, control = CONTROL * s;
        final float room = wide ? end - textX : end - control - 110 * s - textX;
        final List<FormattedCharSequence> names = font.split(name(option), (int) (room / px(3)));
        final List<FormattedCharSequence> lines = font.split(help(option), (int) (room / k));
        final float texts = names.size() * 10 * px(3) + lines.size() * 10 * k + (lines.isEmpty() ? 0 : 2 * s), field = Math.max(46 * s, 13 * k);
        final float h = pad * 2 + (wide ? texts + 10 * s + field : Math.max(texts, field));
        if (at > top + high || at + h < top) {
            return h;
        }
        final double mx = mouseX(), my = mouseY();
        final boolean over = inside && !dragging && mx >= left && mx < left + w - 40 * s && my >= at && my < at + h;
        if (over) {
            hovered = option;
        }
        if (over || keyboard && option == focus || option == edited) {
            final BufferBuilder buffer = colors();
            box(buffer, left + 12 * s, at, w - 56 * s, h, 0x8E5AD0, keyboard && option == focus ? 90 : 46);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        if (settings.changed(option)) {
            dot(left + 21 * s, at + pad + 4 * px(3));
        }
        float ty = wide ? at + pad : at + (h - texts) / 2;
        for (FormattedCharSequence line : names) {
            text(line, textX, ty, 3, editable ? 0xFFF6FF : 0xCFC2E4, DARK, 0);
            ty += 10 * px(3);
        }
        ty += 2 * s;
        for (FormattedCharSequence line : lines) {
            text(line, textX, ty, 2, SOFT, DARK, 0);
            ty += 10 * k;
        }
        final float cx = end - control, cy = wide ? at + h - pad - field : at + (h - field) / 2;
        if (value instanceof Boolean on) {
            button(option, cx, cy, control, field, tr(on ? "on" : "off"), on, () -> toggle(option), inside);
        } else if (value instanceof Number) {
            button(option, cx, cy, field, field, Component.literal("-"), false, () -> hold(() -> step(option, -1)), inside);
            final float middle = control - 2 * field - 12 * s;
            final String full = withUnit(option, value);
            field(option, cx + field + 6 * s, cy, middle, field, font.width(full) * k > middle - 28 * s ? number(option, value) : full, 0.5f, inside);
            button(option, end - field, cy, field, field, Component.literal("+"), false, () -> hold(() -> step(option, 1)), inside);
        } else if (CHOICES.containsKey(option.id()) && value instanceof List<?> list) {
            final List<String> choices = CHOICES.get(option.id());
            final float one = (end - textX - 12 * s * (choices.size() - 1)) / choices.size();
            for (int i = 0; i < choices.size(); i++) {
                final String choice = choices.get(i);
                button(option, textX + i * (one + 12 * s), cy, one, field, tr("choice." + choice), list.contains(choice), () -> choose(option, choice), inside);
            }
        } else {
            field(option, wide ? textX : cx, cy, wide ? end - textX : control, field, shown(option, value), wide ? 0 : 0.5f, inside);
            if (color(value)) {
                final BufferBuilder buffer = colors();
                box(buffer, cx + 10 * s, cy + 10 * s, field - 20 * s, field - 20 * s, Integer.parseInt(((String) value).trim().substring(1), 16), 255);
                BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
        }
        if (editable && !settings.isDefault(option)) {
            final float rx = wide ? end - field : cx - field - 18 * s, ry = wide ? at + pad - 4 * s : cy;
            button(option, rx, ry, field, field, null, false, () -> {
                commit();
                set(option, option.spec().getDefault());
                click();
                tell(option);
            }, inside);
            arrow(rx + field / 2, ry + field / 2);
        }
        return h;
    }

    private static boolean color(Object value) {
        return value instanceof String text && text.trim().matches("#[0-9a-fA-F]{6}");
    }

    private void hold(Runnable action) {
        commit();
        action.run();
        click();
        held = action;
        nextRepeat = Util.getMillis() + 400;
    }

    /** Arrow turning back: default value. */
    private void arrow(float cx, float cy) {
        final String[] drawing = {"..X....", ".XX....", "XXXXXX.", ".XX...X", "..X...X", "......X", ".XXXXX."};
        final float p = px(2) / (px(2) > 3 ? 1.5f : 1), x = Math.round(cx - 3.5f * p), y = Math.round(cy - 3.5f * p);
        final BufferBuilder buffer = colors();
        for (int j = 0; j < 7; j++) {
            for (int i = 0; i < 7; i++) {
                if (drawing[j].charAt(i) == 'X') {
                    box(buffer, x + i * p, y + j * p, p, p, 0xE2D4F6, 255);
                }
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Only the part of a button seen in the list answers. */
    private void clip(Hit hit) {
        final float from = Math.max(hit.y(), y(TOP)), to = Math.min(hit.y() + hit.h(), y(BOTTOM));
        if (to > from) {
            hits.add(new Hit(hit.x(), from, hit.w(), to - from, hit.action()));
        }
    }

    /** Button of an option, lit when it is on. */
    private void button(Settings.Option option, float x, float y, float w, float h, Component label, boolean on, Runnable action, boolean inside) {
        final boolean editable = settings.editable(option);
        final Hit hit = new Hit(x, y, w, h, () -> {
            if (option != edited) {
                commit();
            }
            action.run();
        });
        final boolean over = editable && inside && hit.at(mouseX(), mouseY());
        if (editable) {
            clip(hit);
        }
        panel(x, y, w, h, 1, over ? GOLD : on ? BRASS : 0x786096);
        final float e = Math.max(1, Math.round(2 * s)) * 2;
        final BufferBuilder buffer = colors();
        box(buffer, Math.round(x) + e, Math.round(y) + e, Math.round(w) - 2 * e, Math.round(h) - 2 * e, on ? 0x8A35C8 : over ? 0x3A2464 : 0x22123F, editable ? 255 : 150);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        if (label != null) {
            final float k = font.width(label) * px(3) < w - 24 * s || w == h ? 3 : 2;
            text(label.getVisualOrderText(), x + w / 2, y + h / 2 - 3.5f * px(k), k, !editable ? 0xA898C4 : on || over ? 0xFFF6FF : 0xC4B2E2, DARK, 0.5f);
        }
    }

    /** Typed value: a click opens it. */
    private void field(Settings.Option option, float x, float y, float w, float h, String value, float align, boolean inside) {
        final boolean editable = settings.editable(option), typing = option == edited;
        final Hit hit = new Hit(x, y, w, h, () -> {
            if (option != edited) {
                edit(option);
            }
        });
        if (editable) {
            clip(hit);
        }
        final boolean over = editable && inside && hit.at(mouseX(), mouseY());
        final float e = Math.max(1, Math.round(2 * s)), k = px(2), room = w - 28 * s;
        final BufferBuilder buffer = colors();
        box(buffer, Math.round(x), Math.round(y), Math.round(w), Math.round(h), typing ? typed() == null ? 0xE0556A : GOLD : over ? BRASS : PURPLE, 255);
        box(buffer, Math.round(x) + e, Math.round(y) + e, Math.round(w) - 2 * e, Math.round(h) - 2 * e, 0x12082A, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        final float ty = y + h / 2 - 3.5f * k;
        if (!typing) {
            final String cut = font.width(value) * k > room ? font.plainSubstrByWidth(value, (int) (room / k) - 8) + "..." : value;
            final int size = align > 0 && font.width(cut) * px(3) < room ? 3 : 2;
            text(cut, align == 0 ? x + 14 * s : x + w / 2, y + h / 2 - 3.5f * px(size), size, editable ? 0xFFF0C8 : 0xCFC2E4, DARK, align, null);
            return;
        }
        // the end of the text stays visible when it is longer than the field
        final String all = box.getValue();
        final int cursor = box.getCursorPosition();
        int first = 0;
        while (first < cursor && font.width(all.substring(first, cursor)) * k > room) {
            first++;
        }
        final String seen = font.plainSubstrByWidth(all.substring(first), (int) (room / k));
        final float tx = x + 14 * s;
        final String marked = box.getHighlighted();
        if (!marked.isEmpty()) {
            final int a = all.startsWith(marked, cursor) ? cursor : cursor - marked.length();
            final int b = Mth.clamp(a + marked.length() - first, 0, seen.length());
            final float mx = tx + font.width(seen.substring(0, Mth.clamp(a - first, 0, b))) * k;
            final BufferBuilder mark = colors();
            box(mark, mx - k, ty - 2 * k, tx + font.width(seen.substring(0, b)) * k - mx + k, 11 * k, 0x6A3CB0, 255);
            BufferUploader.drawWithShader(mark.buildOrThrow());
        }
        text(seen, tx, ty, 2, 0xFFFFFF, DARK, 0, null);
        if (Util.getMillis() / 400 % 2 == 0) {
            final BufferBuilder bar = colors();
            box(bar, Math.round(tx + font.width(all.substring(first, cursor)) * k - k / 2), ty - 2 * k, Math.max(1, k / 2), 11 * k, 0xFFFFFF, 255);
            BufferUploader.drawWithShader(bar.buildOrThrow());
        }
    }

    private void foot() {
        final boolean editable = options(page).stream().anyMatch(settings::editable);
        final int count = settings.changes();
        float right = x(RIGHT);
        if (count > 0 || edited != null) {
            right = footButton(tr("save"), right, true, () -> leave(true)) - 16 * s;
            right = footButton(tr("cancel"), right, false, () -> {
                click();
                leave(false);
            }) - 16 * s;
        } else {
            right = footButton(tr("close"), right, true, () -> leave(true)) - 16 * s;
        }
        if (editable && options(page).stream().anyMatch(o -> !settings.isDefault(o))) {
            right = footButton(tr("reset_page"), right, false, () -> {
                edited = null;
                box = null;
                options(page).forEach(o -> set(o, o.spec().getDefault()));
                click();
            }) - 16 * s;
        }
        final Settings.Option about = edited != null ? edited : keyboard ? focus : hovered;
        final Component hint = failed ? tr("failed") : about != null ? limits(about) : count > 0 ? tr("changes", count) : null;
        if (hint != null) {
            final float k = px(2);
            final List<FormattedCharSequence> lines = font.split(hint, (int) Math.max(40, (right - x(RAIL)) / k));
            for (int i = 0; i < Math.min(3, lines.size()); i++) {
                text(lines.get(i), x(RAIL), y(1004) + (i - Math.min(3, lines.size()) / 2f) * 10 * k, 2, failed ? 0xFF8A9A : PALE, DARK, 0);
            }
        }
    }

    private Component limits(Settings.Option option) {
        final Component preset = Component.literal(shown(option, option.spec().getDefault()));
        final ModConfigSpec.Range<?> range = option.spec().getRange();
        if (range == null) {
            return tr("default", preset);
        }
        // no upper limit worth showing
        return ((Number) range.getMax()).doubleValue() >= Integer.MAX_VALUE ? tr("default", preset)
                : tr("range", number(option, range.getMin()), withUnit(option, range.getMax()), preset);
    }

    private float footButton(Component label, float right, boolean main, Runnable action) {
        final Component name = title(label);
        final float w = Math.max(210 * s, font.width(name) * px(3) + 50 * s), h = 62 * s, x = right - w, y = y(1004) - h / 2;
        final Hit hit = new Hit(x, y, w, h, () -> {
            action.run();
            if (main) {
                click();
            }
        });
        hits.add(hit);
        final boolean over = hit.at(mouseX(), mouseY());
        panel(x, y, w, h, 0.98f, over ? GOLD : main ? BRASS : 0x786096);
        text(name, x + w / 2, y + h / 2 - 5.5f * px(3), 3, over || main ? 0xFFF6FF : 0xB29ED6, DARK, 0.5f);
        return x;
    }
}
