package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.luc.therift.dimension.dungeon.CreatureGeneratorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;

/** Creature en miniature qui tourne dans la cage du generateur, comme dans celui de Minecraft. */
public final class GeneratorCageRenderer implements BlockEntityRenderer<CreatureGeneratorBlockEntity> {
    private final EntityRenderDispatcher dispatcher;

    public GeneratorCageRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getEntityRenderer();
    }

    @Override
    public void render(CreatureGeneratorBlockEntity cage, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (cage.getLevel() == null) {
            return;
        }
        final Entity shown = cage.spawner().getOrCreateDisplayEntity(cage.getLevel(), cage.getBlockPos());
        if (shown != null) {
            SpawnerRenderer.renderEntityInSpawner(partial, pose, buffers, light, shown, dispatcher, cage.spawner().getoSpin(), cage.spawner().getSpin());
        }
    }
}
