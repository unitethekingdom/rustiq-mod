package local.rustcraft.mixin;
import local.rustcraft.client.RustFreelook;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
@Mixin(Camera.class)
public abstract class RustFreelookCameraMixin {
    @ModifyArgs(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/Camera;setRotation(FF)V",ordinal=0))
    private void rustcraft$camera(Args args){args.set(0,(Float)args.get(0)+RustFreelook.yaw);args.set(1,MathHelper.clamp((Float)args.get(1)+RustFreelook.pitch,-90,90));}
}
