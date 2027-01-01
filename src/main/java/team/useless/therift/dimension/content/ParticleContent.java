package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Boss particles (asked by the team on 26 December 2026: effects of our own). Drawing and movement: {@code client/BossEffects}. */
public final class ParticleContent {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, TheRift.MOD_ID);

    /** Crystal shard: pink, or electric blue for the Reactivated Guardian. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRYSTAL_SHARD = particle("crystal_shard"),
            CRYSTAL_SHARD_BLUE = particle("crystal_shard_blue");
    /** Drop of glowing sap, going out as it floats. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SAP_GLOW = particle("sap_glow"), SAP_GLOW_BLUE = particle("sap_glow_blue");
    /** Flare of the heart, large. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEART_FLARE = particle("heart_flare"), HEART_FLARE_BLUE = particle("heart_flare_blue");
    /** The same flare, much larger: critical hit on the heart. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRIT_FLARE = particle("crit_flare"), CRIT_FLARE_BLUE = particle("crit_flare_blue");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BARK_CHIP = particle("bark_chip"), RIFT_DUST_PUFF = particle("rift_dust_puff");

    /** Electric spark of the Reactivated Guardian and its coils. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ELECTRIC_SPARK = particle("electric_spark");

    /** Drop of rift water: Minecraft's are blue. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RIFT_DROP = particle("rift_drop");

    /** Temple fire: large puff of the blast, flame, falling ember, rising spark. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPLE_BLAZE = particle("temple_blaze"), TEMPLE_FLAME = particle("temple_flame"),
            TEMPLE_EMBER = particle("temple_ember"), TEMPLE_SPARK = particle("temple_spark");

    private ParticleContent() {
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> particle(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    public static SimpleParticleType shard(boolean blue) {
        return (blue ? CRYSTAL_SHARD_BLUE : CRYSTAL_SHARD).get();
    }

    public static SimpleParticleType sap(boolean blue) {
        return (blue ? SAP_GLOW_BLUE : SAP_GLOW).get();
    }

    public static SimpleParticleType flare(boolean blue) {
        return (blue ? HEART_FLARE_BLUE : HEART_FLARE).get();
    }

    public static SimpleParticleType critFlare(boolean blue) {
        return (blue ? CRIT_FLARE_BLUE : CRIT_FLARE).get();
    }

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
