package local.rustcraft.mixin;
import local.rustcraft.client.RustiqTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.server.WorldGenerationProgressTracker;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LevelLoadingScreen.class)
public abstract class RustiqLevelLoadingMixin {
    @Shadow @Final private WorldGenerationProgressTracker progressProvider;
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void rustiq$render(DrawContext ctx,int x,int y,float delta,CallbackInfo ci){int p=progressProvider.getProgressPercentage();RustiqTheme.loading(ctx,(Screen)(Object)this,"ЗАГРУЗКА МИРА","Подготовка мира · "+p+"%",p/100d);ci.cancel();}
}
