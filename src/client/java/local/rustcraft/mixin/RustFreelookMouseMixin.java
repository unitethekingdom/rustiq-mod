package local.rustcraft.mixin;
import local.rustcraft.client.RustFreelook;
import net.minecraft.client.Mouse;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(Mouse.class)
public abstract class RustFreelookMouseMixin {
    @Redirect(method="updateMouse",at=@At(value="INVOKE",target="Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
    private void rustcraft$look(ClientPlayerEntity player,double dx,double dy){if(!RustFreelook.turn(dx,dy))player.changeLookDirection(dx,dy);}
}
