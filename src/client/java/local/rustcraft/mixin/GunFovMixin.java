package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GameRenderer.class)
public abstract class GunFovMixin {
    @Inject(method="getFov",at=@At("RETURN"),cancellable=true)
    private void rustcraft$ads(Camera camera,float delta,boolean changing,CallbackInfoReturnable<Double> cir){if(changing&&(WeaponClient.holding(MinecraftClient.getInstance())||RaidClient.launcher(MinecraftClient.getInstance())))cir.setReturnValue(cir.getReturnValue()*(1-(RaidClient.launcher(MinecraftClient.getInstance())?.2:.25)*(RaidClient.launcher(MinecraftClient.getInstance())?RaidClient.aim(delta):WeaponClient.aim(delta))));}
    @Inject(method="bobView",at=@At("HEAD"),cancellable=true)
    private void rustcraft$noBob(net.minecraft.client.util.math.MatrixStack matrices,float tickDelta,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){ci.cancel();}
}
