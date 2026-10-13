package local.rustcraft.mixin;

import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class RustMenuMovementMixin {
    @Inject(method="tick",at=@At("HEAD"))
    private void rustcraft$movement(boolean slowDown,float factor,CallbackInfo ci){
        var c=MinecraftClient.getInstance();if(c.isWindowFocused())RustMenuMovement.sync(c,key->InputUtil.isKeyPressed(c.getWindow().getHandle(),key));
    }
}
