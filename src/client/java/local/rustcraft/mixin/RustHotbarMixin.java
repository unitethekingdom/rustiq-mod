package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerInventory.class)
public abstract class RustHotbarMixin {
    @Shadow public int selectedSlot;
    @Inject(method="scrollInHotbar",at=@At("HEAD"),cancellable=true)
    private void rustcraft$scroll(double amount,CallbackInfo ci){if(RustUi.hotbarCount()==6){selectedSlot=Math.floorMod(selectedSlot-(int)Math.signum(amount),6);ci.cancel();}}
}
