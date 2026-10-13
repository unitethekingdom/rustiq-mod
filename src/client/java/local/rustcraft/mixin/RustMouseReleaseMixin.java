package local.rustcraft.mixin;
import local.rustcraft.client.RustInputGuard;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class RustMouseReleaseMixin {
    @Inject(method="onMouseButton",at=@At("TAIL"))
    private void rustcraft$release(long window,int button,int action,int mods,CallbackInfo ci){
        if(action==GLFW.GLFW_RELEASE)RustInputGuard.released(button);
    }
}
