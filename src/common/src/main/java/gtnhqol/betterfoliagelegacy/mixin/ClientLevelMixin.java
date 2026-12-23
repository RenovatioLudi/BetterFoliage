package gtnhqol.betterfoliagelegacy.mixin;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives the particles the game's random block animation ticks. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {

    @Inject(method = "doAnimateTick", at = @At("TAIL"))
    private void betterfoliagelegacy$animate(int x, int y, int z, int range, RandomSource random, Block marker,
            BlockPos.MutableBlockPos pos, CallbackInfo info) {
        BetterFoliageLegacy.onAnimateTick((ClientLevel) (Object) this, pos);
    }
}
