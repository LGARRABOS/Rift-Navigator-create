package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fr.luc.therift.dimension.content.GearEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Les outils de Minecraft s'usent plus vite dans The Rift. NeoForge n'a pas d'evenement pour l'usure d'un objet. */
@Mixin(ItemStack.class)
abstract class ItemStackWearMixin {
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int therift$wearFaster(int damage, @Local(argsOnly = true) ServerLevel level) {
        return GearEffects.wear(damage, (ItemStack) (Object) this, level);
    }
}
