package local.rustcraft.mixin;
import net.minecraft.client.*;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Keyboard.class)
public class RustDebugKeysMixin {
    @Inject(method="onKey",at=@At("HEAD"),cancellable=true)
    private void rustcraft$debug(long window,int key,int scan,int action,int mods,CallbackInfo ci){if(key==GLFW.GLFW_KEY_F5&&!local.rustcraft.client.RustCameraPolicy.thirdPerson()||key==GLFW.GLFW_KEY_F3||InputUtil.isKeyPressed(window,GLFW.GLFW_KEY_F3))ci.cancel();}
}
