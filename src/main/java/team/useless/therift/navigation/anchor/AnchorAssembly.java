package team.useless.therift.navigation.anchor;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import dev.ryanhcode.sable.Sable;
import com.simibubi.create.content.contraptions.AssemblyException;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.dimension.world.IslandRules;
import team.useless.therift.navigation.content.AnchorHolder;
import team.useless.therift.navigation.content.DimensionalAnchorBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Taking an anchor away by assembling it (glue and Physics Assembler) amounts to removing it: same rule as breaking it, only the owner
 * (or an operator in creative) can. Otherwise the anchor stays on the ground and the rest leaves without it.
 * <p> Create and Simulated ask "can this block move?" without saying who is assembling: {@code PhysicsAssembler*Mixin} notes it here.
 * Without a known player (mechanism, piston), an anchor placed on the ground that has an owner does not move. An anchor already aboard
 * a ship is not concerned.
 */
public final class AnchorAssembly {

    /** Player assembling at the moment, and anchors left on the ground. Server thread only. */
    @Nullable
    private static Player assembler;
    private static final Set<AnchorRecord> LEFT = new LinkedHashSet<>();

    private AnchorAssembly() {
    }

    /** To be called at startup (main thread). */
    public static void register() {
        // Create contraptions; the Physics Assembler has its own search (mixin PhysicsAssemblerSearchMixin).
        BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                movable(state, level, pos) ? CheckResult.PASS : CheckResult.FAIL);
    }

    /** Runs the assembler's action on behalf of this player. */
    public static void by(Player player, Runnable action) {
        if (player.level().isClientSide) {
            action.run();
            return;
        }
        final Player before = assembler;
        assembler = player;
        try {
            action.run();
        } finally {
            assembler = before;
            for (AnchorRecord record : LEFT) {
                player.displayClientMessage(Component.translatable("message.therift.anchor.stays", record.name,
                        record.ownerName).withStyle(ChatFormatting.RED), false);
            }
            LEFT.clear();
        }
    }

    /**
     * Putting a ship back into blocks amounts to building: refused on Crash Island ({@code mixin/PhysicsAssemblerShipMixin}). The ship stays a ship, and
     * can still be changed block by block. Simulated asks again once the ship is aligned, no longer saying for whom: already settled.
     */
    public static void checkLanding(ServerSubLevel ship) throws AssemblyException {
        if (assembler == null) {
            return;
        }
        final var box = ship.boundingBox();
        final Level level = ship.getLevel();
        for (double x : new double[] {box.minX(), (box.minX() + box.maxX()) / 2, box.maxX()}) {
            for (double z : new double[] {box.minZ(), (box.minZ() + box.maxZ()) / 2, box.maxZ()}) {
                if (IslandRules.refuses(level, BlockPos.containing(x, box.minY(), z), assembler)) {
                    IslandRules.warn(assembler);
                    throw new AssemblyException(Component.translatable("message.therift.island_protected"));
                }
            }
        }
    }

    /** Can the current assembly take this block away? */
    public static boolean movable(BlockState state, Level level, BlockPos pos) {
        // nobody leaves with a piece of Crash Island
        if (!level.isClientSide && !state.isAir() && IslandRules.refuses(level, pos, assembler)) {
            return false;
        }
        if (level.isClientSide || !state.hasBlockEntity() || !(level.getBlockEntity(pos) instanceof AnchorHolder holder)) {
            return true;
        }
        final AnchorRecord record = holder.record();
        if (record == null || record.owner == null || Sable.HELPER.isInPlotGrid(level, pos)) {
            return true;
        }
        if (assembler == null) {
            return false;
        }
        if (DimensionalAnchorBlock.canEdit(assembler, record)) {
            return true;
        }
        LEFT.add(record);
        return false;
    }
}
