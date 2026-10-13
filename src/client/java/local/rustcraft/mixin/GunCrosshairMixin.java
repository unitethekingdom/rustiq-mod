package local.rustcraft.mixin;
import local.rustcraft.client.WeaponClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public abstract class GunCrosshairMixin {
    @Inject(method="renderCrosshair",at=@At("HEAD"),cancellable=true)
    private void rustcraft$ironSights(CallbackInfo ci){if(WeaponClient.holding(MinecraftClient.getInstance())&&WeaponClient.ads>.75f||local.rustcraft.client.RaidClient.ads>.75f)ci.cancel();}
}
