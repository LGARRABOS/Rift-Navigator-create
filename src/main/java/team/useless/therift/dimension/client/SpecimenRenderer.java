package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.abyss.SpecimenBlock;
import team.useless.therift.dimension.content.AbyssDungeonContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Creatures of the factory ({@link SpecimenBlock}), drawn with their own models. Until they are finished, their skin is replaced by nerves, bones
 * or flesh, and nothing on them shines. An explorer takes the look of the player who is watching.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SpecimenRenderer implements BlockEntityRenderer<SpecimenBlock.Socket> {
    private static final RenderType[] MATTER = {matter("nerve"), matter("bone"), matter("flesh")};

    private static final int GLOW = 13;

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AbyssDungeonContent.SOCKET_BE.get(), context -> new SpecimenRenderer());
    }

    private static RenderType matter(String name) {
        return RenderType.entityCutoutNoCull(TheRift.id("textures/entity/specimen/" + name + ".png"));
    }

    @Override
    public void render(SpecimenBlock.Socket socket, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(socket.getLevel() instanceof ClientLevel level)) {
            return;
        }
        final BlockState state = socket.getBlockState();
        final SpecimenBlock.Creature creature = state.getValue(SpecimenBlock.CREATURE);
        final int stage = state.getValue(SpecimenBlock.STAGE);
        if (socket.shown == null || socket.shownAs != creature) {
            socket.shown = make(level, creature);
            if (socket.shown == null && creature == SpecimenBlock.Creature.QUEEN) {
                socket.shown = BlockbenchMeshes.get(creature.id).bakeRoot();
            }
            socket.shownAs = creature;
        }
        if (socket.shown instanceof ModelPart model) {
            renderModel(socket, creature, stage, model, level, partial, pose, buffers);
            return;
        }
        if (!(socket.shown instanceof Entity shown)) {
            return;
        }
        final BlockPos pos = socket.getBlockPos();
        final boolean floats = creature.lift > 0;
        final double time = level.getGameTime() % 24000 + partial + pos.asLong() % 97 * 7;
        final float size = creature.size * (stage == 0 ? 0.55f : 1);
        final double lift = creature.lift + (stage == 0 ? shown.getBbHeight() * creature.size * 0.25 : 0) + (floats ? Math.sin(time / 34) * 0.12 : 0);
        shown.setPos(pos.getX() + 0.5, pos.getY() + 1 + lift, pos.getZ() + 0.5);
        shown.xo = shown.xOld = shown.getX();
        shown.yo = shown.yOld = shown.getY();
        shown.zo = shown.zOld = shown.getZ();
        pose.pushPose();
        pose.translate(0.5, 1 + lift, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(SpecimenBlock.FACING).toYRot() + (floats ? (float) Math.sin(time / 51) * 5 : 0)));
        pose.scale(size, size, size);
        final int around = LevelRenderer.getLightColor(level, pos.above(2 + (int) lift));
        final int seen = LightTexture.pack(Math.max(GLOW, LightTexture.block(around)), LightTexture.sky(around)); // the vats light what they hold
        final EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        dispatcher.render(shown, 0, 0, 0, 0, 1, pose, stage == 3 ? buffers : type -> raw(buffers, type, stage), seen);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }

    /** A creature that only exists as a model so far. */
    private static void renderModel(SpecimenBlock.Socket socket, SpecimenBlock.Creature creature, int stage, ModelPart model, ClientLevel level, float partial,
            PoseStack pose, MultiBufferSource buffers) {
        final BlockState state = socket.getBlockState();
        final double time = level.getGameTime() % 24000 + partial;
        final int around = LevelRenderer.getLightColor(level, socket.getBlockPos().above(3));
        final int seen = LightTexture.pack(Math.max(GLOW, LightTexture.block(around)), LightTexture.sky(around));
        pose.pushPose();
        pose.translate(0.5, 1 + creature.lift + Math.sin(time / 34) * 0.12, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(SpecimenBlock.FACING).toYRot() + (float) Math.sin(time / 51) * 5));
        pose.scale(-creature.size, -creature.size, creature.size);
        pose.translate(0, -1.501, 0);
        final RenderType skin = stage == 3 ? RenderType.entityCutoutNoCull(TheRift.id("textures/entity/" + creature.id + ".png")) : MATTER[stage];
        model.render(pose, buffers.getBuffer(skin), seen, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static VertexConsumer raw(MultiBufferSource buffers, RenderType type, int stage) {
        final String name = type.toString();
        return name.contains("emissive") || name.contains("eyes") || name.contains("swirl") ? Nothing.HERE : buffers.getBuffer(MATTER[stage]);
    }

    @Nullable
    private static Entity make(ClientLevel level, SpecimenBlock.Creature creature) {
        final Entity made;
        if (creature.id.isEmpty()) {
            final Minecraft game = Minecraft.getInstance();
            if (game.player == null) {
                return null;
            }
            made = new Explorer(level, game.player.getGameProfile());
        } else {
            final ResourceLocation id = TheRift.id(creature.id);
            made = BuiltInRegistries.ENTITY_TYPE.containsKey(id) ? BuiltInRegistries.ENTITY_TYPE.get(id).create(level) : null;
        }
        if (made instanceof LivingEntity living) {
            living.setYRot(0);
            living.yRotO = living.yBodyRot = living.yBodyRotO = living.yHeadRot = living.yHeadRotO = 0;
            living.setXRot(creature.id.isEmpty() ? 22 : 0); // the chin on the chest
            living.xRotO = living.getXRot();
        }
        return made;
    }

    @Override
    public AABB getRenderBoundingBox(SpecimenBlock.Socket socket) {
        return socket.seen();
    }

    @Override
    public boolean shouldRenderOffScreen(SpecimenBlock.Socket socket) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 112;
    }

    /** The player who is looking, without a name above the head. */
    private static final class Explorer extends RemotePlayer {
        private final PlayerTeam unnamed = new PlayerTeam(new Scoreboard(), "specimen");

        Explorer(ClientLevel level, com.mojang.authlib.GameProfile profile) {
            super(level, profile);
            unnamed.setNameTagVisibility(Team.Visibility.NEVER);
        }

        @Override
        public PlayerTeam getTeam() {
            return unnamed;
        }

        /** Whoever looks in Spectator mode would only see a head. */
        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return part != PlayerModelPart.CAPE;
        }
    }

    private enum Nothing implements VertexConsumer {
        HERE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
