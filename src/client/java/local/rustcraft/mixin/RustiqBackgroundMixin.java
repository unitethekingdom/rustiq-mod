package local.rustcraft.mixin;
import local.rustcraft.client.RustiqTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Screen.class)
public abstract class RustiqBackgroundMixin {
    @Inject(method="renderBackground",at=@At("HEAD"),cancellable=true)
    private void rustiq$background(DrawContext ctx,int x,int y,float d,CallbackInfo ci){if(RustiqTheme.applies()){var s=(Screen)(Object)this;RustiqTheme.background(ctx,s.width,s.height);ci.cancel();}}
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void rustiq$message(DrawContext ctx,int x,int y,float d,CallbackInfo ci){if((Object)this instanceof net.minecraft.client.gui.screen.MessageScreen){var s=(Screen)(Object)this;RustiqTheme.loading(ctx,s,"ЗАГРУЗКА",s.getTitle().getString(),-1);ci.cancel();}}
}
