package local.rustcraft.mixin;
import local.rustcraft.client.RustCameraPolicy;
import net.minecraft.client.option.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameOptions.class)
public class RustCameraPolicyMixin {
    @Inject(method="setPerspective",at=@At("HEAD"),cancellable=true)
    private void rustcraft$perspective(Perspective perspective,CallbackInfo ci){if(perspective!=Perspective.FIRST_PERSON&&!RustCameraPolicy.thirdPerson())ci.cancel();}
    @Inject(method="load",at=@At("RETURN"))
    private void rustcraft$afterLoad(CallbackInfo ci){((GameOptions)(Object)this).getBobView().setValue(false);}
}
