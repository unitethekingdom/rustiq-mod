package local.rustcraft.mixin;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public abstract class RustHudMixin {
    @Inject(method={"renderHotbar","renderStatusBars","renderExperienceBar","renderHeldItemTooltip"},at=@At("HEAD"),cancellable=true)
    private void rustcraft$replace(CallbackInfo ci){ci.cancel();}
}
