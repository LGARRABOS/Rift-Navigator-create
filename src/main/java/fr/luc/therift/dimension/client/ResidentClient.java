package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.town.Resident;
import fr.luc.therift.dimension.town.TownContent;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Habitants de la ville : un seul modele ({@code blockbench/creatures/resident.bbmodel}), une texture par personne, et des coiffures, vetements et outils que
 * l'on montre ou cache. Les gestes sont des clips du modele.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ResidentClient {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(TheRift.id("resident"), "main");
    /** Ce que chacun porte ; meme table que {@code WEAR} de {@code blockbench/creatures/outil/residents_view.py}, qui dessine les portraits. */
    private static final Map<String, Set<String>> WEAR = Map.ofEntries(
            Map.entry("varga", Set.of("hat_captain", "hair_tail", "epaulettes", "coat_tail")), Map.entry("holt", Set.of("hat_knit", "beard", "moustache")),
            Map.entry("mira", Set.of("hair_bun", "apron", "apron_low")), Map.entry("ferren", Set.of("hat_straw", "hair_long", "satchel")),
            Map.entry("vale", Set.of("hat_sailor", "moustache")), Map.entry("reed", Set.of("bandana", "coat_tail", "satchel")), Map.entry("brant", Set.of("goggles", "hair_tail")),
            Map.entry("sorel", Set.of("hat_sailor", "beard", "coat_tail")), Map.entry("lowe", Set.of("goggles", "moustache")), Map.entry("winter", Set.of("hat_knit", "hair_long")),
            Map.entry("ashe", Set.of("hat_straw", "beard")), Map.entry("harrow", Set.of("hair_tail", "coat_tail", "satchel")), Map.entry("pike", Set.of("bandana", "moustache")),
            Map.entry("crane", Set.of("hair_bun", "satchel")));
    private static final List<String> CLOTHES = List.of("hair_long", "hair_bun", "hair_tail", "beard", "moustache", "hat_captain", "hat_knit", "hat_straw", "hat_sailor", "bandana", "goggles",
            "apron", "apron_low", "coat_tail", "epaulettes", "satchel"), TOOLS = List.of("tool_axe", "tool_hoe", "tool_hammer", "tool_ladle", "tool_mug", "tool_sabre", "crate");
    /** Temps de clip par unite de pas (un quart de bloc), et ampleur : la foulee du clip, 1,25 bloc, est allongee a la vitesse des habitants. */
    private static final float PACE = 2.5f, STRIDE = 1.5f, LYING = 16;
    private static final int BLEND = 5;

    private ResidentClient() {
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, () -> BlockbenchMeshes.get("resident"));
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TownContent.RESIDENT.get(), Renderer::new);
    }

    private static String tool(Resident folk) {
        return switch (folk.gesture()) {
            case "chop" -> "tool_axe";
            case "farm" -> "tool_hoe";
            case "hammer" -> "tool_hammer";
            case "cook" -> "tool_ladle";
            case "eat" -> "tool_mug";
            case "carry" -> "crate";
            // il se bat avec l'outil de son metier
            case "guard", "fight" -> switch (folk.job()) {
                case "lumber" -> "tool_axe";
                case "gardens" -> "tool_hoe";
                case "build" -> "tool_hammer";
                default -> "tool_sabre";
            };
            default -> "";
        };
    }

    private static final class Model extends HierarchicalModel<Resident> {
        private final ModelPart root;
        private final Map<String, ModelPart> parts = new HashMap<>();
        private final Vector3f cache = new Vector3f();

        Model(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        private ModelPart part(String name) {
            return parts.computeIfAbsent(name, key -> key.equals("root") ? root.getChild("root") : getAnyDescendantWithName(key).orElse(null));
        }

        private void play(String clip, float ticks, float weight) {
            final AnimationDefinition found = weight <= 0 ? null : CreatureClips.get("resident", clip);
            if (found != null) {
                CreatureClips.apply(found, ticks, weight, this::part, cache);
            }
        }

        @Override
        public void setupAnim(Resident folk, float step, float stride, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            final Set<String> worn = WEAR.getOrDefault(folk.folk(), Set.of());
            CLOTHES.forEach(name -> part(name).visible = worn.contains(name));
            final String held = tool(folk), gesture = folk.gesture();
            TOOLS.forEach(name -> part(name).visible = name.equals(held));
            if (gesture.equals("sleep")) {
                final float down = Mth.clamp((age - folk.changedAt) / LYING, 0, 1);
                play("idle", age, 1 - down);
                play("sleep", age, down * down * (3 - 2 * down));
                return;
            }
            // decale d'un habitant a l'autre : ils ne bougent pas tous ensemble
            final float own = age + folk.getId() * 17, since = age - folk.changedAt, turn = Mth.clamp(since / BLEND, 0, 1), walk = Math.min(1, stride * 3);
            final boolean moves = gesture.equals("carry") || gesture.equals("guard") || gesture.equals("cower");
            if (moves) {
                // les bras tiennent leur geste, les jambes marchent
                final float still = 1 - walk;
                play(gesture, own, turn);
                if (walk > 0.05f) {
                    legs(() -> {
                        play("walk", step * PACE, walk * STRIDE);
                        play(gesture, own, still * turn);
                    });
                }
            } else if (gesture.equals("fight")) {
                play("fight", since, 1);
            } else {
                final boolean idle = gesture.equals("idle");
                play("idle", own, (1 - walk) * (idle ? 1 : 1 - turn));
                play("walk", step * PACE, walk * STRIDE);
                if (!idle) {
                    play(gesture, gesture.equals("sit") || gesture.equals("talk") ? own : age, turn * (1 - walk));
                }
            }
            final ModelPart head = part("head");
            head.yRot += Mth.clamp(headYaw, -50, 50) * Mth.DEG_TO_RAD * 0.8f;
            head.xRot += Mth.clamp(headPitch, -30, 30) * Mth.DEG_TO_RAD * 0.6f;
            if (age - folk.hurtAt < 7) {
                play("hurt", age - folk.hurtAt, 1);
            }
        }

        /** Refait la pose des seules jambes. */
        private void legs(Runnable pose) {
            final List<ModelPart> above = List.of(part("body"), part("head"), part("arm_left"), part("arm_right"), part("fist_left"), part("fist_right"), part("tool"));
            final var kept = above.stream().map(ModelPart::storePose).toList();
            for (String name : new String[]{"root", "pelvis", "leg_left", "leg_right", "shin_left", "shin_right"}) {
                part(name).resetPose();
            }
            pose.run();
            for (int i = 0; i < kept.size(); i++) {
                above.get(i).loadPose(kept.get(i));
            }
        }
    }

    private static final class Renderer extends MobRenderer<Resident, Model> {
        Renderer(EntityRendererProvider.Context context) {
            super(context, new Model(context.bakeLayer(LAYER)), 0.45f);
        }

        @Override
        public ResourceLocation getTextureLocation(Resident folk) {
            return TheRift.id("textures/entity/resident/" + (WEAR.containsKey(folk.folk()) ? folk.folk() : "vale") + ".png");
        }

        @Override
        protected float getFlipDegrees(Resident folk) {
            return 0;
        }
    }
}
