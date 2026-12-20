package fr.luc.riftnavigator.dev.showcase;

import fr.luc.riftnavigator.dev.showcase.ShowcaseCreatures.Creature;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Vitrine de dev des créatures de The Rift (jalon 6, modèles seulement) : une entité sans IA et un œuf par créature,
 * dans l'onglet « Rift Navigator ». Source set « dev » : présent dans runClient / runServer, absent du jar publié.
 * Ne touche à aucun registre du mod principal (enregistrement direct par RegisterEvent).
 */
@EventBusSubscriber(modid = ShowcaseContent.MOD_ID)
public final class ShowcaseContent {

    static final String MOD_ID = "riftnavigator";
    private static final ResourceKey<CreativeModeTab> RIFT_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("main"));

    private static final Map<String, EntityType<ShowcaseEntity>> TYPES = new LinkedHashMap<>();
    private static final Map<EntityType<?>, Creature> BY_TYPE = new HashMap<>();
    private static final List<Item> EGGS = new ArrayList<>();

    private ShowcaseContent() {
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    static EntityType<ShowcaseEntity> type(String creatureId) {
        return TYPES.get(creatureId);
    }

    static Creature info(EntityType<?> type) {
        return BY_TYPE.get(type);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, helper -> {
            for (Creature c : ShowcaseCreatures.ALL) {
                String name = "showcase_" + c.id();
                EntityType<ShowcaseEntity> type = EntityType.Builder.<ShowcaseEntity>of(ShowcaseEntity::new, MobCategory.MISC)
                        .sized(c.width(), c.height())
                        .clientTrackingRange(10)
                        .build(MOD_ID + ":" + name);
                TYPES.put(c.id(), type);
                BY_TYPE.put(type, c);
                helper.register(id(name), type);
            }
        });
        event.register(Registries.ITEM, helper -> {
            for (Creature c : ShowcaseCreatures.ALL) {
                Item egg = new ShowcaseEgg(c);
                EGGS.add(egg);
                helper.register(id("showcase_" + c.id() + "_spawn_egg"), egg);
            }
        });
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        for (EntityType<ShowcaseEntity> type : TYPES.values()) {
            event.put(type, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).build());
        }
    }

    @SubscribeEvent
    public static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RIFT_TAB) || event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            EGGS.forEach(event::accept);
        }
    }

    /** Œuf nommé sans fichier de langue (les fichiers de langue du mod principal ne sont pas fusionnés). */
    private static final class ShowcaseEgg extends DeferredSpawnEggItem {
        private final Creature creature;

        ShowcaseEgg(Creature c) {
            super(() -> TYPES.get(c.id()), c.eggBackground(), c.eggSpots(), new Item.Properties());
            this.creature = c;
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.literal("Vitrine : " + creature.name() + " (" + creature.kind() + ")");
        }
    }
}
