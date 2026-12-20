package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bloc oriente de la porte de faille (modeles du fil Blockbench, decrits face au nord) : pilier lumineux, cle de voute,
 * coin d'arche (en escalier ; {@link #MIRRORED} pour le coin droit, tourne d'un demi-tour) et socle d'energie.
 * {@link #POWERED} : porte reparee et alimentee (modeles {@code _active}). La reparation, l'alimentation et le voyage
 * entre les portes visitees viendront plus tard.
 */
public class RiftGatePartBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty MIRRORED = BooleanProperty.create("mirrored");

    public enum Kind { LIT_STONE, KEYSTONE, ARCH, SOCLE }

    private final Kind kind;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final Map<Direction, VoxelShape> mirroredShapes = new EnumMap<>(Direction.class);

    public RiftGatePartBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false)
                .setValue(MIRRORED, false));
        double[][] boxes = switch (kind) {
            case ARCH -> new double[][] {{0, 12, 0, 16, 16, 16}, {0, 7, 0, 10, 12, 16}, {0, 0, 0, 5, 7, 16}};
            case SOCLE -> new double[][] {{0, 0, 0, 16, 10, 16}, {2, 10, 2, 14, 12, 14}};
            default -> new double[][] {{0, 0, 0, 16, 16, 16}};
        };
        for (Direction d : Direction.Plane.HORIZONTAL) {
            shapes.put(d, shape(boxes, d));
            mirroredShapes.put(d, shape(boxes, d.getOpposite()));
        }
    }

    public Kind kind() {
        return kind;
    }

    /** Boites decrites face au nord, tournees comme le blockstate (y = 90 pour l'est, etc.). */
    private static VoxelShape shape(double[][] boxes, Direction facing) {
        VoxelShape out = Shapes.empty();
        for (double[] b : boxes) {
            double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5];
            double[] r = switch (facing) {
                case EAST -> new double[] {16 - z2, x1, 16 - z1, x2};
                case SOUTH -> new double[] {16 - x2, 16 - z2, 16 - x1, 16 - z1};
                case WEST -> new double[] {z1, 16 - x2, z2, 16 - x1};
                default -> new double[] {x1, z1, x2, z2};
            };
            out = Shapes.or(out, Block.box(r[0], b[1], r[1], r[2], b[4], r[3]));
        }
        return out;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new RiftGatePartBlock(kind, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, MIRRORED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return state.getValue(MIRRORED) ? mirroredShapes.get(facing) : shapes.get(facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return kind == Kind.ARCH && mirror != Mirror.NONE ? state.setValue(MIRRORED, !state.getValue(MIRRORED))
                : state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
