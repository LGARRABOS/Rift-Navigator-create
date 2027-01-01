package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.api.network.handler.ServerPacketContext;
import team.useless.therift.navigation.anchor.AnchorAssembly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Lever of the Physics Assembler (Simulated): remembers who pulls it, so as not to take away another player's anchor.
 * Optional ({@code require = 0}): if Simulated changes, the anchors placed on the ground stay on the ground for
 * everyone.
 */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.network.packets.AssemblePacket")
abstract class PhysicsAssemblerPacketMixin {
    @WrapMethod(method = "handle", require = 0)
    private void therift$assembledBy(ServerPacketContext context, Operation<Void> original) {
        AnchorAssembly.by(context.player(), () -> original.call(context));
    }
}
