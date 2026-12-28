package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particules des boss (demande de Luc du 26 decembre 2026 : des effets a nous). Dessin et mouvement : {@code client/BossEffects}. */
public final class ParticleContent {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, TheRift.MOD_ID);

    /** Eclat de cristal : rose, ou bleu electrique pour le Gardien reactive. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRYSTAL_SHARD = particle("crystal_shard"),
            CRYSTAL_SHARD_BLUE = particle("crystal_shard_blue");
    /** Goutte de seve lumineuse, qui s'eteint en flottant. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SAP_GLOW = particle("sap_glow"), SAP_GLOW_BLUE = particle("sap_glow_blue");
    /** Eclat du coeur, en grand. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEART_FLARE = particle("heart_flare"), HEART_FLARE_BLUE = particle("heart_flare_blue");
    /** Le meme eclat, bien plus grand : coup critique sur le coeur. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRIT_FLARE = particle("crit_flare"), CRIT_FLARE_BLUE = particle("crit_flare_blue");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BARK_CHIP = particle("bark_chip"), RIFT_DUST_PUFF = particle("rift_dust_puff");

    /** Etincelle electrique du Gardien reactive et de ses bobines. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ELECTRIC_SPARK = particle("electric_spark");

    /** Goutte d'eau de faille : celles de Minecraft sont bleues. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RIFT_DROP = particle("rift_drop");

    /** Feu du temple : grande bouffee du souffle, flamme, braise qui retombe, etincelle qui monte. */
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
