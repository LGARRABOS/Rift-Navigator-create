package team.useless.therift.navigation.client.ponder;

import team.useless.therift.dimension.content.EnergyContent;
import team.useless.therift.dimension.content.CrystalContent;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import team.useless.therift.navigation.content.CellChargerBlockEntity;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftContent;
import team.useless.therift.navigation.content.RiftConnectorBlock;
import team.useless.therift.navigation.content.RiftGeneratorBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scenes. The order of the calls to text(...) sets the language keys (text_1, text_2...): adding or removing
 * a text shifts the following ones in en_us.json and fr_fr.json.
 */
public final class RiftPonderScenes {

    private RiftPonderScenes() {
    }

    /** Generator, emitter and console: what a ship needs to jump. */
    public static void generator(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("rift_generator", "Equipping an Airship for Rift Jumps");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        // Small airship (tools/make_ponder.js): hull y 1..3, machines on the deck (y 3), balloon y 4..7
        final BlockPos generator = util.grid().at(2, 3, 5);
        final BlockPos emitter = util.grid().at(3, 3, 0);
        final BlockPos console = util.grid().at(3, 3, 3);
        final Selection kinetics = util.select().fromTo(2, 3, 5, 4, 3, 5);
        final Selection balloon = util.select().fromTo(0, 4, 0, 6, 7, 6)
                .substract(util.select().fromTo(0, 4, 6, 6, 4, 6));
        final Selection hull = util.select().fromTo(0, 1, 0, 6, 4, 6)
                .substract(util.select().position(generator)).substract(kinetics)
                .substract(util.select().position(emitter)).substract(util.select().position(console))
                .substract(balloon);
        scene.world().showSection(hull, Direction.UP);
        scene.idle(10);

        scene.world().showSection(util.select().position(generator), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Rift Generator powers the jump. An airship can only carry one")
                .pointAt(util.vector().topOf(generator))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(3, 3, 5, 4, 3, 5), Direction.WEST);
        scene.world().setKineticSpeed(kinetics, 64);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("It needs rotation: connect a shaft to one of its two cog faces")
                .pointAt(util.vector().blockSurface(generator, Direction.EAST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(generator), Pointing.DOWN, 50)
                .rightClick()
                .withItem(RiftCellItem.full(EnergyContent.RIFT_CELL.get()));
        scene.idle(10);
        scene.overlay().showText(70)
                .text("Rift Cells are its fuel. Open it to insert charged cells")
                .pointAt(util.vector().topOf(generator))
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().position(emitter), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("A Rift Emitter at the bow, facing forward, opens the rift")
                .pointAt(util.vector().blockSurface(emitter, Direction.NORTH))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().position(console), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Navigation Console picks the destination anchor and starts the jump")
                .pointAt(util.vector().topOf(console))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(balloon, Direction.DOWN);
        scene.idle(15);
        scene.world().modifyBlock(generator, s -> s.setValue(RiftGeneratorBlock.CHARGING, true), false);
        scene.overlay().showText(80)
                .text("A jump first draws rotational energy, then empties the cells and opens a rift ahead of the emitter")
                .pointAt(util.vector().topOf(generator))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.MEDIUM, emitter,
                new AABB(util.grid().at(1, 3, -1)).expandTowards(4, 3, 0), 80);
        scene.overlay().showText(70)
                .text("Fly through the rift before it closes to come out above the anchor")
                .pointAt(util.vector().blockSurface(emitter, Direction.NORTH))
                .placeNearTarget();
        scene.idle(80);
        scene.world().modifyBlock(generator, s -> s.setValue(RiftGeneratorBlock.CHARGING, false), false);
        scene.markAsFinished();
    }

    /** T1/T2 anchors: placing, settings, key. */
    public static void anchor(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("dimensional_anchor", "Placing Anchors and Engraving Keys");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.world().showSection(util.select().layer(1), Direction.UP);
        scene.idle(10);

        final BlockPos anchor = util.grid().at(3, 2, 3);
        scene.overlay().showControls(util.vector().topOf(anchor.below()), Pointing.DOWN, 50)
                .rightClick()
                .whileSneaking()
                .withItem(new ItemStack(RiftContent.ANCHOR_T1_ITEM.get()));
        scene.overlay().showText(60)
                .text("Sneak and right-click with an anchor in hand to scan the spot before placing it")
                .pointAt(util.vector().topOf(anchor.below()))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(util.select().position(anchor), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("Dimensional Anchors are placed on the ground and mark a jump destination")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(anchor), Pointing.DOWN, 50).rightClick();
        scene.overlay().showText(70)
                .text("Right-click it to set its name, the rift opening height and who may come")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        final AABB rift = new AABB(util.grid().at(1, 5, 3)).expandTowards(4, 3, 0);
        scene.overlay().showLine(PonderPalette.MEDIUM, util.vector().topOf(anchor), util.vector().of(3.5, 5, 3.5), 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.MEDIUM, anchor, rift, 70);
        scene.overlay().showText(70)
                .text("Arriving ships come out of a rift above the anchor, at that height")
                .pointAt(util.vector().of(3.5, 6.5, 3.5))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(anchor), Pointing.DOWN, 50)
                .rightClick()
                .withItem(new ItemStack(RiftContent.ANCHOR_KEY.get()));
        scene.overlay().showText(70)
                .text("Right-click with a blank Anchor Key to engrave it")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(70)
                .text("Then right-click a Navigation Console with the key: the airship learns the anchor")
                .pointAt(util.vector().topOf(anchor))
                .placeNearTarget();
        scene.idle(80);

        scene.world().setBlock(anchor, RiftContent.ANCHOR_T2.get().defaultBlockState(), true);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("A tier 1 anchor is reachable from its own dimension, a tier 2 anchor from every dimension")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Cell charger. */
    public static void charger(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cell_charger", "Charging Rift Cells");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        final BlockPos charger = util.grid().at(1, 1, 2);
        final Selection kinetics = util.select().fromTo(1, 1, 2, 3, 1, 2);
        scene.world().showSection(util.select().position(charger), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Cell Charger fills Rift Cells using Rift Dust")
                .pointAt(util.vector().topOf(charger))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(2, 1, 2, 3, 1, 2), Direction.WEST);
        scene.world().setKineticSpeed(kinetics, 128);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("It needs rotation: the faster it spins, the faster it charges")
                .pointAt(util.vector().blockSurface(charger, Direction.EAST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(charger), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(EnergyContent.RIFT_CELL.get()));
        scene.idle(10);
        scene.world().modifyBlockEntity(charger, CellChargerBlockEntity.class, be ->
                be.inventory().setStackInSlot(CellChargerBlockEntity.CELL_SLOT, new ItemStack(EnergyContent.RIFT_CELL.get())));
        scene.idle(35);
        scene.overlay().showControls(util.vector().topOf(charger), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(CrystalContent.RIFT_DUST.get(), 2));
        scene.overlay().showText(80)
                .text("Right-click with a cell to insert it, then with Rift Dust. One dust gives 4 UC")
                .pointAt(util.vector().topOf(charger))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("A Rift Cell holds 8 UC, a Reinforced Rift Cell 32")
                .pointAt(util.vector().topOf(charger))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(charger), Pointing.DOWN, 40).rightClick();
        scene.overlay().showText(80)
                .text("Right-click with an empty hand to take the cell back. Funnels and belts can automate it: only full cells come out")
                .pointAt(util.vector().topOf(charger))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Flywheel bearing. */
    public static void flywheel(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("flywheel_bearing", "Storing Rotational Energy in Flywheels");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);

        final BlockPos bearing = util.grid().at(4, 1, 4);
        final BlockPos lever = util.grid().at(4, 1, 5);
        final BlockPos lamp = util.grid().at(6, 1, 4);
        final Selection kinetics = util.select().fromTo(4, 1, 4, 4, 3, 4);

        scene.world().showSection(kinetics, Direction.DOWN);
        scene.world().setKineticSpeed(kinetics, 64);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Flywheel Bearing stores rotational energy for rift jumps")
                .pointAt(util.vector().blockSurface(bearing, Direction.WEST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        Selection masses = util.select().position(2, 1, 2);
        for (int[] p : new int[][] {{4, 2}, {6, 2}, {2, 4}, {2, 6}, {4, 6}, {6, 6}, {0, 0}, {8, 0}, {0, 8}, {8, 8}}) {
            masses = masses.add(util.select().position(p[0], 1, p[1]));
        }
        scene.world().showSection(masses, Direction.DOWN);
        scene.idle(10);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, bearing,
                new AABB(util.grid().at(0, 1, 0)).expandTowards(8, 0, 8), 80);
        scene.overlay().showText(80)
                .text("Place Flywheel Masses around it, within a 9 x 9 square perpendicular to its axis")
                .pointAt(util.vector().topOf(2, 1, 2))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("Each mass adds storage and output power")
                .pointAt(util.vector().topOf(6, 1, 6))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showText(70)
                .text("Without a redstone signal, it fills up using the spare capacity of the network")
                .pointAt(util.vector().blockSurface(bearing, Direction.WEST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(lever, s -> s.setValue(LeverBlock.POWERED, true), false);
        scene.effects().indicateRedstone(lever);
        scene.overlay().showText(80)
                .text("With a redstone signal, it gives the energy back, for example while the Rift Generator charges")
                .pointAt(util.vector().topOf(lever))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(5, 1, 4, 6, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(util.grid().at(5, 1, 4), s -> s.setValue(BlockStateProperties.POWERED, true), false);
        scene.world().modifyBlock(lamp, s -> s.setValue(RedstoneLampBlock.LIT, true), false);
        scene.overlay().showText(70)
                .text("A comparator reads how full it is")
                .pointAt(util.vector().topOf(5, 1, 4))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);
        scene.markAsFinished();
    }

    /** Connector anchor and rift connector: docking on arrival, hull to hull. */
    public static void connector(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("connector_anchor", "Docking with Rift Connectors");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);

        final BlockPos anchor = util.grid().at(1, 2, 4);
        final BlockPos connector = util.grid().at(3, 2, 4);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 3, 6).substract(util.select().position(anchor)),
                Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().position(anchor), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Connector Anchor is an anchor that airships dock against")
                .pointAt(util.vector().blockSurface(anchor, Direction.EAST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);

        final ElementLink<WorldSectionElement> ship = scene.world().showIndependentSection(
                util.select().fromTo(3, 1, 2, 8, 6, 6), Direction.DOWN);
        scene.world().moveSection(ship, new Vec3(3, 3, 0), 0);
        scene.idle(15);
        scene.overlay().showText(80)
                .text("The arriving airship needs a Rift Connector. No redstone is needed")
                .pointAt(util.vector().blockSurface(connector.offset(3, 3, 0), Direction.WEST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);

        scene.world().moveSection(ship, new Vec3(-3, -3, 0), 30);
        scene.idle(35);
        scene.world().modifyBlock(anchor, s -> s.setValue(RiftConnectorBlock.DOCKED, true), false);
        scene.world().modifyBlock(connector, s -> s.setValue(RiftConnectorBlock.DOCKED, true), false);
        scene.effects().indicateSuccess(connector);
        scene.overlay().showText(90)
                .text("On arrival, the airship stops one block away from the anchor, facing it. Both arms extend and lock together")
                .pointAt(util.vector().blockSurface(anchor, Direction.EAST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(100);

        scene.overlay().showText(80)
                .text("Two Rift Connectors facing each other one block apart also dock on their own, between two airships")
                .pointAt(util.vector().blockSurface(connector, Direction.UP))
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(80)
                .text("On a mothership, the anchor carries the docked airship through every move")
                .pointAt(util.vector().blockSurface(anchor, Direction.EAST))
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showControls(util.vector().topOf(connector), Pointing.DOWN, 40).rightClick();
        scene.world().modifyBlock(anchor, s -> s.setValue(RiftConnectorBlock.DOCKED, false), false);
        scene.world().modifyBlock(connector, s -> s.setValue(RiftConnectorBlock.DOCKED, false), false);
        scene.world().moveSection(ship, new Vec3(3, 2, 0), 40);
        scene.overlay().showText(80)
                .text("Starting a new jump undocks the airship. Right-click a Rift Connector to undock it by hand")
                .pointAt(util.vector().blockSurface(anchor, Direction.EAST))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("Jumping to a Connector Anchor costs a little more energy")
                .pointAt(util.vector().blockSurface(anchor, Direction.EAST))
                .placeNearTarget();
        scene.idle(80);
        scene.markAsFinished();
    }

    /** Mothership anchor. */
    public static void mothership(SceneBuilder builder, SceneBuildingUtil util) {
        final CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mothership_anchor", "Mothership Anchors");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        // Mothership (tools/make_ponder.js): hull y 1..3 flanked by two balloons, anchor at the centre of the deck
        final BlockPos anchor = util.grid().at(3, 3, 3);
        scene.world().showSection(util.select().fromTo(0, 1, 0, 6, 5, 6).substract(util.select().position(anchor)),
                Direction.UP);
        scene.idle(10);

        scene.world().showSection(util.select().position(anchor), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .text("The Mothership Anchor is placed on an airship and follows it everywhere")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(70)
                .text("Airships that learned its key can jump to it, wherever the mothership is")
                .pointAt(util.vector().topOf(anchor))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showLine(PonderPalette.MEDIUM, util.vector().topOf(anchor), util.vector().of(3.5, 9, 3.5), 80);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.MEDIUM, anchor,
                new AABB(util.grid().at(1, 9, 3)).expandTowards(4, 3, 0), 80);
        scene.overlay().showText(80)
                .text("The rift opens at least 30 blocks above the top of the mothership")
                .pointAt(util.vector().of(3.5, 9, 3.5))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showText(80)
                .text("If the mothership is gone for more than 5 seconds, consoles show the anchor as missing")
                .pointAt(util.vector().topOf(anchor))
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("An airship cannot jump to an anchor placed on itself")
                .pointAt(util.vector().topOf(anchor))
                .placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(70)
                .text("To dock against the mothership, use a Connector Anchor")
                .pointAt(util.vector().topOf(anchor))
                .placeNearTarget();
        scene.idle(80);
        scene.markAsFinished();
    }
}
