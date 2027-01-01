package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import team.useless.therift.dimension.content.ItemContent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Minecraft only holds its own spyglass to the eye: the captain's goes there too. */
@Mixin(PlayerItemInHandLayer.class)
public class PlayerItemInHandLayerMixin {
    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean therift$toTheEye(boolean original, @Local(argsOnly = true) ItemStack stack) {
        return original || stack.is(ItemContent.CAPTAIN_SPYGLASS.get());
    }
}
