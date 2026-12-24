package fr.luc.therift.create;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.MachineContent;
import fr.luc.therift.dimension.machine.MachineRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Lien entre les machines de faille et Create : convertisseurs entre rotation et energie de faille, recettes de Create
 * dans les machines. A part de la dimension, qui n'importe pas Create.
 */
public final class RiftCreate {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RotationToRiftBlockEntity>> TO_RIFT_BE = ENTITIES.register(
            "rotation_to_rift_converter", () -> BlockEntityType.Builder.of(RotationToRiftBlockEntity::new,
                    MachineContent.ROTATION_TO_RIFT_CONVERTER.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftToRotationBlockEntity>> TO_ROTATION_BE = ENTITIES.register(
            "rift_to_rotation_converter", () -> BlockEntityType.Builder.of(RiftToRotationBlockEntity::new,
                    MachineContent.RIFT_TO_ROTATION_CONVERTER.get()).build(null));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    /** Sans objet : il n'existe que dans les murs des donjons. */
    static final net.neoforged.neoforge.registries.DeferredBlock<DungeonDriveBlock> DRIVE = BLOCKS.register("dungeon_drive",
            () -> new DungeonDriveBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY).requiresCorrectToolForDrops().strength(2.5f, 6f).noLootTable()
                    .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS)));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DungeonDriveBlockEntity>> DRIVE_BE = ENTITIES.register(
            "dungeon_drive", () -> BlockEntityType.Builder.of(DungeonDriveBlockEntity::new, DRIVE.get()).build(null));

    private RiftCreate() {
    }

    public static void register(IEventBus modBus) {
        MachineContent.converters = (toRift, p) -> toRift ? new ConverterBlock.ToRift(p) : new ConverterBlock.ToRotation(p);
        CreateRecipes.SOURCES.forEach(MachineRecipes.EXTRA::add);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }
}
