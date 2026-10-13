package local.rustcraft.mixin;

import local.rustcraft.*;
import local.rustcraft.build.PieceKind;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class RustJumpMixin {
    @Inject(method="getJumpVelocity()F",at=@At("RETURN"),cancellable=true)
    private void rustcraft$jump(CallbackInfoReturnable<Float> cir) {
        if(!((Object)this instanceof PlayerEntity player))return;
        if(local.rustcraft.combat.Combat.down(player)){cir.setReturnValue(0f);return;}
        cir.setReturnValue(local.rustcraft.movement.RustMovement.JUMP);
    }
}
