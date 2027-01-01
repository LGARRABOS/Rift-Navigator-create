package team.useless.therift.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import team.useless.therift.dimension.content.GearEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Minecraft's tools wear out faster in The Rift. NeoForge has no event for the wear of an item. */
@Mixin(ItemStack.class)
abstract class ItemStackWearMixin {
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int therift$wearFaster(int damage, @Local(argsOnly = true) ServerLevel level) {
        return GearEffects.wear(damage, (ItemStack) (Object) this, level);
    }
}
