package local.rustcraft.mixin;
import local.rustcraft.BuildPieceEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntity.class)
public abstract class RustCrouchMixin {
    @Inject(method="getDimensions",at=@At("RETURN"),cancellable=true)
    private void rustcraft$crouch(EntityPose pose,CallbackInfoReturnable<EntityDimensions> ci) {
        if(pose!=EntityPose.CROUCHING||!((Object)this instanceof PlayerEntity player))return;
        var p=player.getBlockPos();
        for(var pos:BlockPos.iterate(p.add(-1,-1,-1),p.add(1,2,1)))if(player.getWorld().getBlockEntity(pos) instanceof BuildPieceEntity) {
            float scale=ci.getReturnValue().width()/.6f;
            ci.setReturnValue(EntityDimensions.changing(.6f*scale,1.25f*scale).withEyeHeight(1.08f*scale));return;
        }
    }
    @Inject(method="tick",at=@At("TAIL"))
    private void rustcraft$resize(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if((Object)this instanceof PlayerEntity p&&p.getPose()==EntityPose.CROUCHING&&Math.abs(p.getHeight()-p.getDimensions(p.getPose()).height())>.001)p.calculateDimensions();
    }
}
