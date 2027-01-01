package team.useless.therift;

import com.mojang.logging.LogUtils;
import team.useless.therift.create.RiftCreate;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.navigation.RiftNavigation;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Entry point of The Rift (formerly Create: Rift Navigator, renamed on 20 December 2026).
 * <p> Two separate parts, so that a version with the dimension alone can be published later (asked by the team): {@link
 * RiftDimension} ({@code team.useless.therift.dimension}, without Sable or Aeronautics) and {@link RiftNavigation} ({@code
 * team.useless.therift.navigation}, airships and jumps, which may use the dimension). {@link RiftCreate} connects the rift
 * machines to Create.
 */
@Mod(TheRift.MOD_ID)
public final class TheRift {
    public static final String MOD_ID = "therift";
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Are test commands allowed? Development property {@code therift.testCommands}; the navigation adds the {@code
     * debug.testCommands} option of its server config.
     */
    public static BooleanSupplier testCommands = () -> Boolean.getBoolean("therift.testCommands");

    /** Can ship jumps end in a shipwreck in The Rift? Plugged in by the navigation. */
    public static BooleanSupplier jumpsCanFail = () -> false;

    /** Does a ship occupy this place? Plugged in by the navigation: the dimension knows nothing about ships. */
    public static java.util.function.BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.world.phys.Vec3> occupied =
            (level, pos) -> false;

    /**
     * Sets the islet of this drift core in motion; true if it must be tried again later. Plugged in by the navigation:
     * without Sable ships, drifting islands stay where they are.
     */
    public static java.util.function.BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos> drift =
            (level, core) -> false;

    /**
     * Where is this point really? Plugged in by the navigation: Sable stores a block of a drifting island or ship far from
     * where it is seen.
     */
    public static java.util.function.BiFunction<net.minecraft.world.level.Level, net.minecraft.world.phys.Vec3,
            net.minecraft.world.phys.Vec3> worldPosition = (level, pos) -> pos;

    public TheRift(IEventBus modBus, ModContainer container) {
        // before the dimension: plugs its converters into Create
        RiftCreate.register(modBus);
        RiftDimension.register(modBus, container);
        RiftNavigation.register(modBus, container);
        LOGGER.info("The Rift charge");
    }

    public static boolean testCommands() {
        return testCommands.getAsBoolean();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
