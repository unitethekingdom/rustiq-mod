package local.rustcraft.mixin;
import local.rustcraft.client.RustiqTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ProgressScreen.class)
public abstract class RustiqProgressMixin {
    @Shadow private Text title;
    @Shadow private Text task;
    @Shadow private int progress;
    @Shadow private boolean done;
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void rustiq$render(DrawContext ctx,int x,int y,float delta,CallbackInfo ci){if(done)return;RustiqTheme.loading(ctx,(Screen)(Object)this,title==null?"ЗАГРУЗКА":title.getString().toUpperCase(java.util.Locale.ROOT),task==null?"":task.getString(),progress==0?-1:progress/100d);ci.cancel();}
}
