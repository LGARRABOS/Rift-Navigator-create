package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Surface of the reef water (asked by the team, 27 December 2026): an 8 x 8 block drawing instead of one pattern per block, colour and transparency depending on
 * depth, foam at the edge. "Amethyst" colours chosen by the team. Called while chunks are built, off the main thread: only reads blocks. Flowing water and its
 * neighbours keep Minecraft's drawing, with the reef tint. Textures: tools/make_reef_water.py.
 */
final class ReefWater {
    static final ResourceLocation SMALL = TheRift.id("block/reef_water_small"), FLOW = TheRift.id("block/reef_water_flow");
    private static final ResourceLocation SURFACE = TheRift.id("block/reef_water"), FOAM = TheRift.id("block/reef_water_foam");
    /** From the shore outwards, then colour of the surface seen from below. */
    private static final float[] SHALLOW = {0.86f, 0.70f, 1f}, MIDDLE = {0.58f, 0.38f, 0.96f}, DEEP = {0.26f, 0.13f, 0.55f}, BELOW = {0.90f, 0.76f, 1f};
    private static final float SHALLOW_ALPHA = 0.55f, DEEP_ALPHA = 0.98f, DEPTH = 6f;
    private static final int DEEPEST = 16;
    private static final float TOP = 8 / 9f - 0.001f;

    private ReefWater() {
    }

    static boolean isHere(BlockPos pos) {
        final Level level = Minecraft.getInstance().level;
        return level != null && level.dimension() == RiftWorld.LEVEL && level.getBiome(pos).is(RiftWorld.REEFS);
    }

    /** Tint of the waterfalls and edges, drawn by Minecraft. */
    static int tint(BlockAndTintGetter getter, BlockPos pos) {
        final float e = deepness(depth(getter, pos.mutable(), pos.getX(), pos.getY(), pos.getZ()));
        return net.minecraft.util.FastColor.ARGB32.colorFromFloat(Mth.lerp(e, 0.8f, DEEP_ALPHA), color(e, 0), color(e, 1), color(e, 2));
    }

    static boolean render(FluidState fluid, BlockAndTintGetter getter, BlockPos pos, VertexConsumer out) {
        if (!fluid.isSource()) {
            return false;
        }
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        final int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        final BlockState above = getter.getBlockState(at.set(x, y + 1, z));
        final boolean covered = isWater(above);
        boolean inside = covered && isWater(getter.getBlockState(at.set(x, y - 1, z)));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            inside &= isWater(getter.getBlockState(at.setWithOffset(pos, side)));
        }
        if (inside) {
            return true; // open water: no face
        }
        if (!isHere(pos)) {
            return false;
        }
        if (!covered) {
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    final FluidState near = getter.getBlockState(at.set(x + i, y, z + j)).getFluidState();
                    // slope or waterfall next to it: the corner heights are no longer those of flat water
                    if (isWater(near) && (!near.isSource() || (i != 0 || j != 0) && isWater(getter.getBlockState(at.set(x + i, y + 1, z + j))))) {
                        return false;
                    }
                }
            }
        }
        final java.util.function.Function<ResourceLocation, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        final TextureAtlasSprite surface = atlas.apply(SURFACE);
        final float bx = x & 15, by = y & 15, bz = z & 15, height = covered ? 1f : TOP;
        final int here = light(getter, pos), over = light(getter, at.set(x, y + 1, z));
        final int light = Math.max(here & 0xFFFF, over & 0xFFFF) | Math.max(here >>> 16, over >>> 16) << 16;
        if (!covered && !hides(getter, at.set(x, y + 1, z), above, Direction.DOWN)) {
            final TextureAtlasSprite foam = atlas.apply(FOAM);
            final float[] deep = new float[4], shore = new float[4];
            columns(getter, at, x, y, z, deep, shore);
            boolean edge = false;
            for (int k = 0; k < 4; k++) {
                final int i = k >> 1, j = k == 1 || k == 2 ? 1 : 0; // (0,0) (0,1) (1,1) (1,0)
                final float e = deepness(deep[k]);
                final float w = swell(x + i, z + j);
                vertex(out, bx + i, by + height, bz + j, color(e, 0) * w, color(e, 1) * w, color(e, 2) * w, Mth.lerp(e, SHALLOW_ALPHA, DEEP_ALPHA), surface, x, i, z, j, light);
                edge |= shore[k] > 0f;
            }
            for (int k = 3; k >= 0; k--) {
                final int i = k >> 1, j = k == 1 || k == 2 ? 1 : 0;
                final float w = swell(x + i, z + j);
                vertex(out, bx + i, by + height, bz + j, BELOW[0] * w, BELOW[1] * w, BELOW[2] * w, 0.9f, surface, x, i, z, j, light);
            }
            if (edge) {
                for (int k = 0; k < 4; k++) {
                    final int i = k >> 1, j = k == 1 || k == 2 ? 1 : 0;
                    vertex(out, bx + i, by + height + 0.006f, bz + j, 1f, 0.94f, 1f, shore[k], foam, x, i, z, j, light);
                }
            }
        }
        final float e = deepness(depth(getter, at, x, y, z)), r = color(e, 0), g = color(e, 1), b = color(e, 2), alpha = Mth.lerp(e, 0.7f, DEEP_ALPHA);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            final BlockState near = getter.getBlockState(at.setWithOffset(pos, side));
            if (isWater(near) || hides(getter, at, near, side.getOpposite())) {
                continue;
            }
            final float shade = side.getAxis() == Direction.Axis.Z ? 0.8f : 0.65f;
            final int sx = side.getStepX(), sz = side.getStepZ();
            // the two corners of the face, then the same ones seen from the other side
            final float x0 = sx == 0 ? 0f : sx > 0 ? 0.999f : 0.001f, z0 = sz == 0 ? 0f : sz > 0 ? 0.999f : 0.001f;
            final float x1 = sx == 0 ? 1f : x0, z1 = sz == 0 ? 1f : z0;
            final int along = sx == 0 ? x : z;
            for (int turn = 0; turn < 2; turn++) {
                for (int k = 0; k < 4; k++) {
                    final int c = turn == 0 ? k : 3 - k, end = c >> 1, up = c == 1 || c == 2 ? 0 : 1;
                    vertex(out, bx + (end == 0 ? x0 : x1), by + up * height, bz + (end == 0 ? z0 : z1), r * shade, g * shade, b * shade, alpha,
                            surface, along, end, -y, 1 - up, light);
                }
            }
        }
        final BlockState below = getter.getBlockState(at.set(x, y - 1, z));
        if (!isWater(below) && !hides(getter, at, below, Direction.UP)) {
            final int under = light(getter, at);
            for (int k = 3; k >= 0; k--) {
                final int i = k >> 1, j = k == 1 || k == 2 ? 1 : 0;
                vertex(out, bx + i, by + 0.001f, bz + j, r * 0.5f, g * 0.5f, b * 0.5f, alpha, surface, x, i, z, j, under);
            }
        }
        return true;
    }

    /**
     * For each corner: average depth of the nearby columns and share of foam. Depends only on the corner, so it is continuous from one
     * block to the next.
     */
    private static void columns(BlockAndTintGetter getter, BlockPos.MutableBlockPos at, int x, int y, int z, float[] deep, float[] shore) {
        final int[] depths = new int[25];
        for (int i = 0; i < 25; i++) {
            depths[i] = depth(getter, at, x + i / 5 - 2, y, z + i % 5 - 2);
        }
        for (int k = 0; k < 4; k++) {
            final int ci = k >> 1, cj = k == 1 || k == 2 ? 1 : 0;
            int sum = 0;
            float closest = 9f;
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    final int d = depths[(ci + i) * 5 + cj + j];
                    sum += d;
                    if (d == 0) {
                        closest = Math.min(closest, Mth.sqrt((i - 1.5f) * (i - 1.5f) + (j - 1.5f) * (j - 1.5f)));
                    }
                }
            }
            deep[k] = sum / 16f;
            shore[k] = closest < 0.8f ? 0.95f : closest < 1.7f ? 0.43f : closest < 2.2f ? 0.11f : 0f;
        }
    }

    /** Height of water under this cell, included, two by two. */
    private static int depth(BlockAndTintGetter getter, BlockPos.MutableBlockPos at, int x, int y, int z) {
        if (!isWater(getter.getBlockState(at.set(x, y, z)))) {
            return 0;
        }
        int d = 1;
        while (d < DEEPEST && isWet(getter, at.set(x, y - d - 1, z))) {
            d += 2;
        }
        return d < DEEPEST && isWet(getter, at.set(x, y - d, z)) ? d + 1 : d;
    }

    /** Sodium only gives blocks close to the chunk being drawn, and air farther away: the world is then asked. */
    private static boolean isWet(BlockAndTintGetter getter, BlockPos at) {
        if (isWater(getter.getBlockState(at))) {
            return true;
        }
        final Level level = Minecraft.getInstance().level;
        return level != null && isWater(level.getBlockState(at));
    }

    /** Wide, slightly darker areas, unrelated to the drawing: the repetition shows less. */
    private static float swell(int x, int z) {
        return 0.93f + 0.035f * (Mth.sin(x * 0.23f + z * 0.11f) + Mth.sin(z * 0.19f - x * 0.08f + 1.3f));
    }

    private static float deepness(float depth) {
        return 1f - (float) Math.exp(-depth / DEPTH);
    }

    private static float color(float e, int i) {
        return e < 0.5f ? Mth.lerp(e * 2f, SHALLOW[i], MIDDLE[i]) : Mth.lerp(e * 2f - 1f, MIDDLE[i], DEEP[i]);
    }

    static boolean isWater(BlockState state) {
        return isWater(state.getFluidState());
    }

    private static boolean isWater(FluidState fluid) {
        return !fluid.isEmpty() && fluid.getFluidType() == TerrainContent.RIFT_WATER_TYPE.get();
    }

    private static boolean hides(BlockAndTintGetter getter, BlockPos pos, BlockState state, Direction face) {
        return state.canOcclude() && state.isFaceSturdy(getter, pos, face);
    }

    private static int light(BlockAndTintGetter getter, BlockPos pos) {
        return LevelRenderer.getLightColor(getter, pos);
    }

    private static void vertex(VertexConsumer out, float x, float y, float z, float r, float g, float b, float a, TextureAtlasSprite sprite,
                               int wu, int du, int wv, int dv, int light) {
        // 16 pixels of the drawing per block, pulled in slightly so as not to bleed into the neighbouring texture
        final int tile = sprite.contents().width() / 16;
        final float u = Mth.clamp((float) (Math.floorMod(wu, tile) + du) / tile, 0.001f, 0.999f), v = Mth.clamp((float) (Math.floorMod(wv, tile) + dv) / tile, 0.001f, 0.999f);
        out.addVertex(x, y, z).setColor(r, g, b, a).setUv(sprite.getU(u), sprite.getV(v)).setLight(light).setNormal(0f, 1f, 0f);
    }
}
