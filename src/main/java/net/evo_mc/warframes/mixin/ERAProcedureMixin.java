package net.evo_mc.warframes.mixin;

import net.evo_mc.warframes.block.shared.WarframeEraBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.mcreator.crustychunks.procedures.ERAProcedureProcedure", remap = false)
public abstract class ERAProcedureMixin {

    @Inject(method = "execute", at = @At("TAIL"), remap = false, require = 0)
    private static void warframes$eraHit(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (world.isClientSide()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof WarframeEraBlock era) {
            world.setBlock(pos, era.afterEraHit(state), 3);
        }
    }
}