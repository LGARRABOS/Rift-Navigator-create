package team.useless.therift.dimension.client.menu;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import team.useless.therift.TheRift;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What {@link SettingsScreen} edits: every option of every config file of the mod, found in the specs themselves, so a new option needs nothing
 * here. Nothing is written before {@link #save}.
 */
final class Settings {
    /** Who decides of the server options right now. */
    enum Mode {
        /** No world open: the files of the config folder, used by all single-player worlds. */
        FILE,
        /** Single-player world of this game: applied at once. */
        WORLD,
        /** Someone else's server: values received from it, read only. */
        REMOTE
    }

    record Option(ModConfig file, String section, String key, ModConfigSpec.ConfigValue<?> value, ModConfigSpec.ValueSpec spec) {
        String id() {
            return section + "." + key;
        }

        boolean client() {
            return file.getType() == ModConfig.Type.CLIENT;
        }
    }

    final Mode mode;
    final List<Option> options = new ArrayList<>();
    private final Map<Option, Object> current = new LinkedHashMap<>(), changes = new LinkedHashMap<>();

    Settings() {
        final Minecraft mc = Minecraft.getInstance();
        mode = mc.hasSingleplayerServer() ? Mode.WORLD : mc.level == null ? Mode.FILE : Mode.REMOTE;
        for (ModConfig file : ModConfigs.getModConfigs(TheRift.MOD_ID)) {
            if (file.getSpec() instanceof ModConfigSpec spec) {
                final CommentedConfig read = onDisk(file) ? read(file) : null;
                collect(file, spec.getValues(), spec.getSpec(), "", read);
            }
        }
    }

    private void collect(ModConfig file, UnmodifiableConfig values, UnmodifiableConfig specs, String section, CommentedConfig read) {
        for (Map.Entry<String, Object> entry : values.valueMap().entrySet()) {
            final Object spec = specs.valueMap().get(entry.getKey());
            if (entry.getValue() instanceof UnmodifiableConfig inner && spec instanceof UnmodifiableConfig innerSpec) {
                collect(file, inner, innerSpec, section.isEmpty() ? entry.getKey() : section + "." + entry.getKey(), read);
            } else if (entry.getValue() instanceof ModConfigSpec.ConfigValue<?> value && spec instanceof ModConfigSpec.ValueSpec valueSpec) {
                final Option option = new Option(file, section, entry.getKey(), value, valueSpec);
                options.add(option);
                final Object found = read != null ? raw(value, read) : file.getLoadedConfig() != null ? value.getRaw() : value.getDefault();
                current.put(option, valueSpec.test(found) ? found : valueSpec.correct(found));
            }
        }
    }

    private static <T> T raw(ModConfigSpec.ConfigValue<T> value, CommentedConfig config) {
        return value.getRaw(config, value.getPath(), value::getDefault);
    }

    // ------------------------------------------------------------------ values

    boolean editable(Option option) {
        return option.client() || mode != Mode.REMOTE;
    }

    Object get(Option option) {
        return changes.getOrDefault(option, current.get(option));
    }

    /** Notes a change; out of range, the value is brought back inside. False if it cannot be used at all. */
    boolean set(Option option, Object value) {
        if (!editable(option)) {
            return false;
        }
        final Object kept = option.spec.getRange() != null ? option.spec.correct(value) : value;
        if (!option.spec.test(kept)) {
            return false;
        }
        if (Objects.equals(kept, current.get(option))) {
            changes.remove(option);
        } else {
            changes.put(option, kept);
        }
        return true;
    }

    boolean isDefault(Option option) {
        return Objects.equals(get(option), option.spec.getDefault());
    }

    boolean changed(Option option) {
        return changes.containsKey(option);
    }

    int changes() {
        return changes.size();
    }

    // ------------------------------------------------------------------ files

    /** Without a world, the server files are not loaded (or hold what the last server sent): they are read and written directly. */
    private boolean onDisk(ModConfig file) {
        return file.getType() == ModConfig.Type.SERVER && mode == Mode.FILE;
    }

    private static Path path(ModConfig file) {
        return FMLPaths.CONFIGDIR.get().resolve(file.getFileName());
    }

    /** The file as the next world would load it: a modpack's default file if there is none yet. */
    private static CommentedConfig read(ModConfig file) {
        final CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        Path from = path(file);
        if (!Files.exists(from)) {
            from = FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(file.getFileName());
        }
        if (Files.exists(from)) {
            try (Reader reader = Files.newBufferedReader(from)) {
                new TomlParser().parse(reader, config, ParsingMode.REPLACE);
            } catch (IOException | RuntimeException e) {
                TheRift.LOGGER.warn("Unreadable config file {}, default values shown", from, e);
                config.clear();
            }
        }
        return config;
    }

    /** Writes and applies the changes. False if a file could not be written; its changes are then kept here. */
    boolean save() {
        final Map<ModConfig, Map<Option, Object>> files = new LinkedHashMap<>();
        changes.forEach((option, value) -> files.computeIfAbsent(option.file, f -> new LinkedHashMap<>()).put(option, value));
        boolean done = true;
        for (Map.Entry<ModConfig, Map<Option, Object>> entry : files.entrySet()) {
            final ModConfig file = entry.getKey();
            try {
                if (onDisk(file)) {
                    final CommentedConfig config = read(file);
                    // corrected first: a new file keeps the order of the spec
                    file.getSpec().correct(config);
                    entry.getValue().forEach((option, value) -> config.set(option.value.getPath(), value));
                    Files.createDirectories(path(file).getParent());
                    new TomlWriter().write(config, path(file), WritingMode.REPLACE_ATOMIC);
                } else {
                    entry.getValue().forEach((option, value) -> put(option.value, value));
                    ((ModConfigSpec) file.getSpec()).save();
                }
                current.putAll(entry.getValue());
                changes.keySet().removeAll(entry.getValue().keySet());
            } catch (IOException | RuntimeException e) {
                TheRift.LOGGER.error("Config file {} could not be saved", file.getFileName(), e);
                done = false;
            }
        }
        return done;
    }

    @SuppressWarnings("unchecked")
    private static <T> void put(ModConfigSpec.ConfigValue<T> option, Object value) {
        option.set((T) value);
    }
}
