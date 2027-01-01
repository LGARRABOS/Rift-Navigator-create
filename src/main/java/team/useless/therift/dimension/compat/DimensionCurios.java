package team.useless.therift.dimension.compat;

import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.respawn.WakingMapItem;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.travel.RiftGrapple;
import team.useless.therift.dimension.world.RiftWorld;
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
 * Curios (optional): one slot reserved for the glider, one for the grapple, one for the waking map ({@code data/therift/curios}). Loaded
 * only if the mod is present: nothing else may name this class.
 */
public final class DimensionCurios {
    private DimensionCurios() {
    }

    /** Read from the slot itself: Curios lookups keep their answer for a tick, even if the item has changed. */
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
            // in the air, right click uses the item instead of stowing it
            final ICurioItem curio = new ICurioItem() {
                @Override
                public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
                    return context.entity().onGround();
                }

                /**
                 * In creative, right click also leaves the item in the hand: you ended up with two. Curios also calls this method
                 * when the item is dropped into the slot, with the stowed item itself: only empty the hand.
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
            // right click opens the map, it does not stow it
            CuriosApi.registerCurio(WakingStoneContent.MAP.get(), new ICurioItem() {
                @Override
                public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
                    return false;
                }
            });
        }));
        // In The Rift, a death loses nothing (RiftDeath): neither do the Curios slots
        NeoForge.EVENT_BUS.addListener((DropRulesEvent event) -> {
            if (RiftWorld.isRift(event.getEntity().level())) {
                event.addOverride(stack -> true, ICurio.DropRule.ALWAYS_KEEP);
            }
        });
    }
}
