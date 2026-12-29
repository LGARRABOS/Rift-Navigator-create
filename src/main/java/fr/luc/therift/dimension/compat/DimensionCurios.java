package fr.luc.therift.dimension.compat;

import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.respawn.WakingMapItem;
import fr.luc.therift.dimension.travel.RiftGlider;
import fr.luc.therift.dimension.travel.RiftGrapple;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Curios (facultatif) : un emplacement reserve au planeur, un au grappin, un a la carte des eveils ({@code data/therift/curios}). Charge
 * seulement si le mod est la : rien d'autre ne doit nommer cette classe.
 */
public final class DimensionCurios {
    private DimensionCurios() {
    }

    /** Lu dans l'emplacement meme : les recherches de Curios gardent leur reponse pendant un tick, meme si l'objet a change. */
    private static ItemStack worn(LivingEntity entity, String slot) {
        return CuriosApi.getCuriosInventory(entity).flatMap(worn -> worn.getStacksHandler(slot))
                .filter(stacks -> stacks.getSlots() > 0).map(stacks -> stacks.getStacks().getStackInSlot(0)).orElse(ItemStack.EMPTY);
    }

    public static void register(IEventBus modBus) {
        RiftGlider.extraSlot = entity -> worn(entity, "rift_glider");
        RiftGrapple.extraSlot = entity -> worn(entity, "rift_grapple");
        WakingMapItem.extraSlot = entity -> worn(entity, "waking_map");
        WakingMapItem.wear = (entity, map) -> CuriosApi.getCuriosInventory(entity).flatMap(worn -> worn.getStacksHandler("waking_map"))
                .filter(stacks -> stacks.getSlots() > 0 && stacks.getStacks().getStackInSlot(0).isEmpty()).map(stacks -> {
                    stacks.getStacks().setStackInSlot(0, map);
                    return true;
                }).orElse(false);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            // en l'air, le clic droit sert l'objet au lieu de le ranger
            final ICurioItem curio = new ICurioItem() {
                @Override
                public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
                    return context.entity().onGround();
                }

                /**
                 * En creatif, le clic droit laisse aussi l'objet dans la main : on en avait deux. Curios appelle aussi cette methode
                 * quand on depose l'objet dans l'emplacement, avec l'objet range lui-meme : ne vider que la main.
                 */
                @Override
                public void onEquipFromUse(SlotContext context, ItemStack stack) {
                    ICurioItem.super.onEquipFromUse(context, stack);
                    final LivingEntity entity = context.entity();
                    if ((stack == entity.getMainHandItem() || stack == entity.getOffhandItem()) && stack != worn(entity, context.identifier())) {
                        stack.setCount(0);
                    }
                }
            };
            CuriosApi.registerCurio(ItemContent.RIFT_GLIDER.get(), curio);
            CuriosApi.registerCurio(ItemContent.RIFT_GRAPPLE.get(), curio);
            // le clic droit ouvre la carte, il ne la range pas
            CuriosApi.registerCurio(WakingStoneContent.MAP.get(), new ICurioItem() {
                @Override
                public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
                    return false;
                }
            });
        }));
        // Dans The Rift, une mort ne fait rien perdre (RiftDeath) : les emplacements de Curios non plus
        NeoForge.EVENT_BUS.addListener((DropRulesEvent event) -> {
            if (RiftWorld.isRift(event.getEntity().level())) {
                event.addOverride(stack -> true, ICurio.DropRule.ALWAYS_KEEP);
            }
        });
    }
}
