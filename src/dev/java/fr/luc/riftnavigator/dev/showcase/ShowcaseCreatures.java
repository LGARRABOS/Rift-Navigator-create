package fr.luc.riftnavigator.dev.showcase;

import java.util.List;

/** Liste des 18 créatures de la vitrine. FICHIER GÉNÉRÉ par creatures/outil/gen_java.py : ne pas modifier à la main. */
public final class ShowcaseCreatures {

    /**
     * @param id     identifiant (entité « showcase_&lt;id&gt; », texture « textures/entity/showcase/&lt;id&gt;.png »)
     * @param name   nom provisoire affiché
     * @param kind   Passif, Hostile, Boss...
     * @param width  largeur de la boîte de collision (blocs)
     * @param height hauteur de la boîte de collision (blocs)
     * @param flying sans gravité (la créature reste où l'œuf l'a posée)
     * @param glow   texture « _glow » dessinée en pleine lumière
     */
    public record Creature(String id, String name, String kind, float width, float height, float shadow, boolean flying,
                           boolean glow, int eggBackground, int eggSpots) {
    }

    public static final List<Creature> ALL = List.of(
            new Creature("rift_gleaner", "Gleaner", "Passive", 1.0875F, 1.375F, 0.54F, false, true, 0x969EAC, 0xF05FE1),
            new Creature("cloud_bird", "Cloud Bird", "Passive", 0.825F, 1.0F, 0.41F, false, true, 0xECE4FA, 0xB08CEC),
            new Creature("crystal_turtle", "Crystal Turtle", "Passive", 0.9375F, 1.25F, 0.47F, false, true, 0x78C8D2, 0x5AAF78),
            new Creature("rift_fish", "Rift Fish", "Passive", 0.75F, 0.6875F, 0.38F, true, true, 0x965AE6, 0x82E6FF),
            new Creature("rift_firefly", "Rift Firefly", "Passive", 0.6F, 0.875F, 0.3F, true, true, 0x3C285A, 0xE6FFA0),
            new Creature("rift_ray", "Rift Ray", "Neutral", 2.4F, 0.75F, 1.2F, true, true, 0x5848AF, 0x78F0FF),
            new Creature("bark_larva", "Bark Larva", "Hostile", 1.6875F, 0.875F, 0.84F, false, true, 0x968AA0, 0xC85A78),
            new Creature("petrified_sentinel", "Petrified Sentinel", "Hostile", 1.4625F, 4.0F, 0.73F, false, true, 0x807E88, 0x82E6FF),
            new Creature("crystal_bramble", "Crystal Bramble", "Hostile", 1.3125F, 1.8125F, 0.66F, false, true, 0x5F3778, 0x82E6FF),
            new Creature("shard_swarm", "Shard Swarm", "Hostile", 0.7875F, 1.625F, 0.39F, true, true, 0xF0AFE6, 0xF05FE1),
            new Creature("prismatic_strider", "Prismatic Strider", "Hostile", 1.0687F, 3.4375F, 0.53F, false, true, 0x966EF5, 0x82E6FF),
            new Creature("crystal_shooter", "Crystal Shooter", "Hostile", 0.8063F, 1.8125F, 0.4F, true, true, 0x3C3648, 0xF05FE1),
            new Creature("abyss_prowler", "Abyss Prowler", "Hostile", 2.7F, 1.5625F, 1.35F, false, true, 0x28203A, 0xD75AF5),
            new Creature("void_jelly", "Void Jelly", "Hostile", 0.825F, 2.375F, 0.41F, true, true, 0x6E46C8, 0xF5AAFF),
            new Creature("torn_shade", "Torn Shade", "Hostile", 0.6375F, 2.75F, 0.32F, true, true, 0x16101F, 0xD75AF5),
            new Creature("sylvan_guardian", "Sylvan Guardian", "Boss", 2.4F, 5.4375F, 1.2F, false, true, 0x706A76, 0x82E6FF),
            new Creature("shard_queen", "Shard Queen", "Boss", 1.2F, 4.3125F, 0.6F, false, true, 0x8C64E6, 0xF05FE1),
            new Creature("rift_creature", "Rift Creature", "Final Boss", 3.75F, 8.0F, 1.88F, true, true, 0x221230, 0xF0B2E4),
            new Creature("sky_whale", "Sky Whale", "Passive", 4.95F, 4.0F, 2.48F, true, true, 0x96A8DE, 0x82EBFF),
            new Creature("prism_moth", "Prism Moth", "Passive", 0.7125F, 0.75F, 0.36F, true, true, 0xEEE8F6, 0xE6A0FF),
            new Creature("isle_glider", "Isle Glider", "Passive", 3.15F, 1.0F, 1.57F, true, true, 0x46968C, 0xFF965A));

    private ShowcaseCreatures() {
    }
}
