package local.rustcraft.mixin;
import net.minecraft.client.sound.MusicTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MusicTracker.class)
public abstract class RustMusicMixin {
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void rustcraft$noMinecraftMusic(CallbackInfo ci){ci.cancel();}
}
