package net.evo_mc.warframes.mixin;

import net.evo_mc.warframes.block.custom.WarframeTankBulletHit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "net.mcreator.crustychunks.procedures.HVParticleProjectileHitsBlockProcedure",
        "net.mcreator.crustychunks.procedures.XLBulletHitBlockProcedure"
}, remap = false)
public abstract class BulletHitProcedureMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void warframes$damageFuelTank(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (WarframeTankBulletHit.absorb(world, BlockPos.containing(x, y, z))) {
            ci.cancel();
        }
    }
}
