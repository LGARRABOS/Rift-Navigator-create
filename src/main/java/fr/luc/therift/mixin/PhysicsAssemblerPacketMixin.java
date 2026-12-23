package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.api.network.handler.ServerPacketContext;
import fr.luc.therift.navigation.anchor.AnchorAssembly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Levier du Physics Assembler (Simulated) : retient qui le tire, pour ne pas emporter l'ancre d'un autre joueur.
 * Facultatif ({@code require = 0}) : si Simulated change, les ancres posees au sol restent au sol pour tout le monde.
 */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.network.packets.AssemblePacket")
abstract class PhysicsAssemblerPacketMixin {
    @WrapMethod(method = "handle", require = 0)
    private void therift$assembledBy(ServerPacketContext context, Operation<Void> original) {
        AnchorAssembly.by(context.player(), () -> original.call(context));
    }
}
