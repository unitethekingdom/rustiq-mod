package local.rustcraft.mixin;
import com.mojang.datafixers.util.Pair;
import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Slot.class)
public abstract class RustInventorySlotMixin {
    @Inject(method="isEnabled",at=@At("HEAD"),cancellable=true)
    private void rustcraft$hiddenCrafting(CallbackInfoReturnable<Boolean> cir){if((MinecraftClient.getInstance().currentScreen instanceof RustInventoryScreen||MinecraftClient.getInstance().currentScreen instanceof RustStorageScreen||MinecraftClient.getInstance().currentScreen instanceof RustCupboardScreen)&&((Slot)(Object)this).x<0)cir.setReturnValue(false);}
}
