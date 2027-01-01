package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import team.useless.therift.navigation.anchor.AnchorAssembly;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Physics Assembler operated by a Create deployer: it acts on behalf of the player who placed it. */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlock")
abstract class PhysicsAssemblerBlockMixin {
    @WrapMethod(method = "useWithoutItem", require = 0)
    private InteractionResult therift$assembledBy(BlockState state, Level level, BlockPos pos, Player player,
                                                  BlockHitResult hit, Operation<InteractionResult> original) {
        final InteractionResult[] result = new InteractionResult[1];
        AnchorAssembly.by(player, () -> result[0] = original.call(state, level, pos, player, hit));
        return result[0];
    }
}
