package local.rustcraft.mixin;
import local.rustcraft.raid.*;
import local.rustcraft.survival.Survival;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Broad entity boxes select the candidate; actual native colliders select the hit. */
@Mixin(GameRenderer.class)
public abstract class RustDeployableTargetMixin {
    @Inject(method="updateCrosshairTarget",at=@At("RETURN"))
    private void rustcraft$nativeCollider(float delta,CallbackInfo ci){
        var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||!(c.crosshairTarget instanceof EntityHitResult hit)||!(hit.getEntity() instanceof RaidEntity r)||!Furnaces.oven(r.kind())&&r.kind()!=RaidKind.LADDER)return;
        var camera=c.getCameraEntity();if(camera==null)return;double range=Math.max(c.player.getBlockInteractionRange(),c.player.getEntityInteractionRange());var eye=camera.getCameraPosVec(delta);var end=eye.add(camera.getRotationVec(delta).multiply(range));
        var block=camera.raycast(range,delta,false);double nearest=eye.squaredDistanceTo(block.getPos());net.minecraft.entity.Entity best=null;Vec3d point=null;
        for(var e:c.world.getOtherEntities(camera,new Box(eye,end).expand(1),e->!e.isSpectator()&&e.canHit())){
            var ray=e instanceof RaidEntity?Survival.ray(e,eye,end):e.getBoundingBox().expand(e.getTargetingMargin()).raycast(eye,end);if(ray.isEmpty())continue;double distance=eye.squaredDistanceTo(ray.get());if(distance<nearest&&distance<=Math.pow(c.player.getEntityInteractionRange(),2)){nearest=distance;best=e;point=ray.get();}
        }
        c.crosshairTarget=best==null?block:new EntityHitResult(best,point);c.targetedEntity=best;
    }
}
