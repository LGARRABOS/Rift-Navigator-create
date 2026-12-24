package fr.luc.therift;

import com.mojang.logging.LogUtils;
import fr.luc.therift.create.RiftCreate;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.navigation.RiftNavigation;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Point d'entree de The Rift (ex-Create: Rift Navigator, renomme le 20 decembre 2026).
 * <p>
 * Deux parties separees, pour publier plus tard une version avec la dimension seule (demande de Luc) :
 * {@link RiftDimension} ({@code fr.luc.therift.dimension}, sans Sable ni Aeronautics) et {@link RiftNavigation}
 * ({@code fr.luc.therift.navigation}, dirigeables et sauts, qui peut utiliser la dimension). {@link RiftCreate} relie les
 * machines de faille a Create.
 */
@Mod(TheRift.MOD_ID)
public final class TheRift {
    public static final String MOD_ID = "therift";
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Commandes de test permises ? Propriete de developpement {@code therift.testCommands} ; la navigation y ajoute
     * l'option {@code debug.testCommands} de sa config serveur.
     */
    public static BooleanSupplier testCommands = () -> Boolean.getBoolean("therift.testCommands");

    /** Les sauts de vaisseaux peuvent-ils finir en naufrage dans The Rift ? Branche par la navigation. */
    public static BooleanSupplier jumpsCanFail = () -> false;

    /** Un vaisseau occupe-t-il cette place ? Branche par la navigation : la dimension ne connait pas les vaisseaux. */
    public static java.util.function.BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.world.phys.Vec3> occupied =
            (level, pos) -> false;

    /**
     * Met en mouvement l'ilot de ce coeur de derive ; vrai s'il faut reessayer plus tard. Branche par la navigation : sans
     * vaisseaux Sable, les iles derivantes restent sur place.
     */
    public static java.util.function.BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos> drift =
            (level, core) -> false;

    /**
     * Ou se trouve vraiment ce point ? Branche par la navigation : un bloc d'ile derivante ou de vaisseau est range par Sable
     * loin de l'endroit ou on le voit.
     */
    public static java.util.function.BiFunction<net.minecraft.world.level.Level, net.minecraft.world.phys.Vec3,
            net.minecraft.world.phys.Vec3> worldPosition = (level, pos) -> pos;

    public TheRift(IEventBus modBus, ModContainer container) {
        // avant la dimension : branche ses convertisseurs sur Create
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
