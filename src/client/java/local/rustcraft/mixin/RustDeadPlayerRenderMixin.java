package local.rustcraft.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The loot corpse replaces the dying player model; do not draw two bodies. */
@Mixin(EntityRenderDispatcher.class)
public abstract class RustDeadPlayerRenderMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void dead(Entity e,double x,double y,double z,float yaw,float delta,MatrixStack matrices,VertexConsumerProvider consumers,int light,CallbackInfo ci){
        if(e instanceof PlayerEntity p&&p.isDead())ci.cancel();
    }
}
