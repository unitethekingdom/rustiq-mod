package local.rustcraft.mixin;
import local.rustcraft.client.RustiqTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(DownloadingTerrainScreen.class)
public abstract class RustiqTerrainMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void rustiq$render(DrawContext ctx,int x,int y,float delta,CallbackInfo ci){RustiqTheme.loading(ctx,(Screen)(Object)this,"ЗАГРУЗКА МИРА","Получение данных сервера",-1);ci.cancel();}
}
