package fr.luc.therift.navigation.anchor;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import dev.ryanhcode.sable.Sable;
import fr.luc.therift.navigation.content.AnchorHolder;
import fr.luc.therift.navigation.content.DimensionalAnchorBlock;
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
 * Emporter une ancre en l'assemblant (colle et Physics Assembler) revient a la retirer : meme regle que la casser, seul
 * le proprietaire (ou un operateur en creatif) le peut. Sinon l'ancre reste au sol et le reste part sans elle.
 * <p>
 * Create et Simulated demandent « ce bloc peut-il bouger ? » sans dire qui assemble : {@code PhysicsAssembler*Mixin} le note ici. Sans
 * joueur connu (mecanisme, piston), une ancre posee au sol qui a un proprietaire ne bouge pas. Une ancre deja a bord
 * d'un vaisseau n'est pas concernee.
 */
public final class AnchorAssembly {

    /** Joueur qui assemble en ce moment, et ancres laissees au sol. Fil du serveur seulement. */
    @Nullable
    private static Player assembler;
    private static final Set<AnchorRecord> LEFT = new LinkedHashSet<>();

    private AnchorAssembly() {
    }

    /** A appeler au demarrage (fil principal). */
    public static void register() {
        // Contraptions de Create ; le Physics Assembler a sa propre recherche (mixin PhysicsAssemblerSearchMixin).
        BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                movable(state, level, pos) ? CheckResult.PASS : CheckResult.FAIL);
    }

    /** Execute l'action de l'assembleur au nom de ce joueur. */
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

    /** L'assemblage en cours peut-il emporter ce bloc ? */
    public static boolean movable(BlockState state, Level level, BlockPos pos) {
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
