package fr.luc.riftnavigator.dev.showcase;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.luc.riftnavigator.dev.showcase.ShowcaseCreatures.Creature;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Rendu des créatures de vitrine : modèle généré, texture, et calque « _glow » en pleine lumière. */
@EventBusSubscriber(modid = ShowcaseContent.MOD_ID, value = Dist.CLIENT)
public final class ShowcaseClient {

    private ShowcaseClient() {
    }

    static ModelLayerLocation layer(Creature c) {
        return new ModelLayerLocation(ShowcaseContent.id("showcase/" + c.id()), "main");
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (Creature c : ShowcaseCreatures.ALL) {
            event.registerLayerDefinition(layer(c), () -> ShowcaseModels.get(c.id()));
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (Creature c : ShowcaseCreatures.ALL) {
            event.registerEntityRenderer(ShowcaseContent.type(c.id()), ctx -> new Renderer(ctx, c));
        }
    }

    static final class Model extends EntityModel<ShowcaseEntity> {
        private final ModelPart root;

        Model(ModelPart root) {
            super(RenderType::entityTranslucent);
            this.root = root;
        }

        @Override
        public void setupAnim(ShowcaseEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                              float netHeadYaw, float headPitch) {
            // Modèles statiques : les animations viendront avec les vraies entités.
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                                   int color) {
            root.render(poseStack, buffer, packedLight, packedOverlay, color);
        }
    }

    static final class Renderer extends MobRenderer<ShowcaseEntity, Model> {
        private final ResourceLocation texture;

        Renderer(EntityRendererProvider.Context ctx, Creature c) {
            super(ctx, new Model(ctx.bakeLayer(layer(c))), c.shadow());
            this.texture = ShowcaseContent.id("textures/entity/showcase/" + c.id() + ".png");
            if (c.glow()) {
                RenderType glow = RenderType.eyes(ShowcaseContent.id("textures/entity/showcase/" + c.id() + "_glow.png"));
                addLayer(new EyesLayer<>(this) {
                    @Override
                    public RenderType renderType() {
                        return glow;
                    }
                });
            }
        }

        @Override
        public ResourceLocation getTextureLocation(ShowcaseEntity entity) {
            return texture;
        }
    }
}
