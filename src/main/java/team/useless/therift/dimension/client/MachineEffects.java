package team.useless.therift.dimension.client;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sound and particles of a rift machine at work (client, every tick). */
public final class MachineEffects {
    private MachineEffects() {
    }

    public static void tick(MachineBlockEntity machine) {
        final Level level = machine.getLevel();
        final BlockPos pos = machine.getBlockPos();
        final float pitch = switch (machine.kind()) {
            case CONDENSER -> 0.6f;
            case CRUSHER -> 0.75f;
            case DRILL -> 0.9f;
            default -> 1.1f;
        };
        LoopSounds.keep(machine, SoundContent.MACHINE_WORK.get(), SoundSource.BLOCKS, Vec3.atCenterOf(pos), 0.4f, pitch);
        final RandomSource random = level.random;
        if (random.nextInt(4) != 0) {
            return;
        }
        final ParticleOptions particle = switch (machine.kind()) {
            case CRUSHER, DRILL -> ParticleTypes.SMOKE;
            case PRESS -> ParticleTypes.CRIT;
            default -> ParticleTypes.WITCH;
        };
        level.addParticle(particle, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 1.02,
                pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.02, 0);
    }
}
