package team.useless.therift.dimension.abyss;

/** Materials of a place. The first four come from the dungeons already made, already eaten away by the abyss. */
enum AbyssStyle {
    ABYSS("abyss_dungeon", "abyss_stone", "cobbled_abyss_stone", "oozing_abyss_dungeon_bricks", "abyss_dungeon_bricks", "abyss_pillar_base", "abyss_pillar_capital",
            "abyss_dungeon_tiles", "abyss_dungeon_lamp"),
    REEF("reef_dungeon", "reef_sandstone", "bleached_coral_block", "swallowed_reef_bricks", "mossy_reef_dungeon_bricks", "reef_pillar_base", "reef_pillar_capital",
            "reef_ceiling", "reef_dungeon_lamp"),
    FOREST("forest_dungeon", "rift_slate", "cobbled_rift_slate", "swallowed_forest_bricks", "rooted_forest_dungeon_bricks", "smooth_forest_dungeon_stone",
            "smooth_forest_dungeon_stone", "forest_dungeon_tiles", "forest_dungeon_lamp"),
    CRYSTAL("crystal_dungeon", "crystal_sandstone", "geode_shell", "swallowed_crystal_bricks", "inlaid_crystal_dungeon_bricks", "smooth_crystal_dungeon_stone",
            "smooth_crystal_dungeon_stone", "crystal_dungeon_tiles", "crystal_dungeon_lamp"),
    /** The node: the three worlds blend together. */
    KNOT("abyss_dungeon", "abyss_stone", "swallowed_forest_bricks", "swallowed_reef_bricks", "swallowed_crystal_bricks", "abyss_pillar_base", "abyss_pillar_capital",
            "abyss_dungeon_tiles", "abyss_dungeon_lamp"),
    /** The nerve: the stone turns into flesh. */
    NERVE("abyss_dungeon", "abyss_eyelid", "abyss_eyelid", "oozing_abyss_dungeon_bricks", "abyss_eyelid", "abyss_pillar_base", "abyss_pillar_capital",
            "abyss_eyelid", "abyss_dungeon_lamp");

    final String bricks;
    final String cracked;
    final String chiseled;
    final String pillar;
    final String tiles;
    final String paving;
    final String smooth;
    final String brickSlab;
    final String tileSlab;
    final String brickStairs;
    final String smoothSlab;
    final String wall;
    final String rock;
    final String rough;
    final String eaten;
    final String second;
    final String base;
    final String capital;
    final String ceiling;
    final String lamp;

    AbyssStyle(String family, String rock, String rough, String eaten, String second, String base, String capital, String ceiling, String lamp) {
        final String theme = family.replace("_dungeon", "");
        bricks = family + "_bricks";
        cracked = "cracked_" + family + "_bricks";
        chiseled = "chiseled_" + family + "_bricks";
        pillar = family + "_pillar";
        tiles = family + "_tiles";
        paving = family + "_paving";
        smooth = "smooth_" + theme + "_dungeon_stone";
        brickSlab = family + "_brick_slab";
        tileSlab = family + "_tile_slab";
        brickStairs = family + "_brick_stairs";
        smoothSlab = smooth + "_slab";
        wall = family + "_brick_wall";
        this.rock = rock;
        this.rough = rough;
        this.eaten = eaten;
        this.second = second;
        this.base = base;
        this.capital = capital;
        this.ceiling = ceiling;
        this.lamp = lamp;
    }
}
