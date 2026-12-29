package fr.luc.therift.dimension.respawn;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.WakingStoneContent;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Rien n'est sauvegarde : chez chaque joueur, la pierre s'ouvre si c'est la sienne et se referme sinon. */
public final class WakingStoneBlockEntity extends BlockEntity {
    /** Duree du clip « wake ». */
    public static final int WAKE_TICKS = 40;

    /** Client : la pierre du joueur, recue du serveur. */
    private static Optional<GlobalPos> mine = Optional.empty();

    private int open = -1, last, idle;

    public WakingStoneBlockEntity(BlockPos pos, BlockState state) {
        super(WakingStoneContent.STONE_BE.get(), pos, state);
    }

    public static void receive(Optional<GlobalPos> stone) {
        mine = stone;
    }

    static boolean isMine(BlockGetter getter, BlockPos pos) {
        return mine.isPresent() && getter instanceof Level level && level.isClientSide && mine.get().pos().equals(pos)
                && mine.get().dimension().equals(level.dimension());
    }

    /** Ticks du clip « wake », 0 fermee, {@link #WAKE_TICKS} ouverte. */
    public float open(float partialTick) {
        return Mth.lerp(partialTick, last, Math.max(0, open));
    }

    public float idle(float partialTick) {
        return idle + (open == WAKE_TICKS && last == WAKE_TICKS ? partialTick : 0);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, WakingStoneBlockEntity stone) {
        final boolean lit = isMine(level, pos);
        if (stone.open < 0) {
            // deja la sienne quand elle apparait : ouverte d'emblee
            stone.open = stone.last = lit ? WAKE_TICKS : 0;
        } else {
            stone.last = stone.open;
            stone.open = Mth.clamp(stone.open + (lit ? 1 : -2), 0, WAKE_TICKS);
        }
        if (stone.open == 0) {
            stone.idle = 0;
        } else if (stone.last == WAKE_TICKS && stone.open == WAKE_TICKS) {
            stone.idle++;
        }
        // la lumiere envoyee par le serveur avec le tronçon ignore cette pierre
        if (lit && level.getGameTime() % 10 == 0 && level.getBrightness(LightLayer.BLOCK, pos) < state.getLightEmission(level, pos)
                || !lit && stone.last > 0) {
            level.getLightEngine().checkBlock(pos);
        }
        final RandomSource random = level.random;
        if (lit && random.nextInt(stone.open < WAKE_TICKS ? 2 : 7) == 0) {
            final double angle = random.nextDouble() * Math.PI * 2, r = 0.25 + random.nextDouble() * 0.35;
            level.addParticle((state.is(WakingStoneContent.WAYFARER) ? ParticleContent.SAP_GLOW : ParticleContent.TEMPLE_SPARK).get(), pos.getX() + 0.5 + Math.cos(angle) * r, pos.getY() + 0.5 + random.nextDouble() * 0.6,
                    pos.getZ() + 0.5 + Math.sin(angle) * r, 0, 0.03, 0);
        }
    }
}
