package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ConnectScreen.class)
public abstract class RustiqConnectMixin {
    @Shadow private Text status;
    @Inject(method="init",at=@At("TAIL"))
    private void rustiq$layout(CallbackInfo ci){var s=(Screen)(Object)this;for(var e:s.children())if(e instanceof ButtonWidget b){b.setDimensionsAndPosition(110,24,s.width-126,s.height-32);b.setMessage(RustUi.text("ОТМЕНА"));}}
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void rustiq$render(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){var s=(Screen)(Object)this;String key=status.getContent() instanceof net.minecraft.text.TranslatableTextContent t?t.getKey():"";String label=switch(key){case "connect.connecting"->"Установка соединения";case "connect.authorizing"->"Авторизация";case "connect.encrypting"->"Защита соединения";case "connect.joining"->"Вход на сервер";case "connect.negotiating"->"Согласование подключения";default->status.getString();};RustiqTheme.loading(ctx,s,"ПОДКЛЮЧЕНИЕ К СЕРВЕРУ",label,-1);for(var e:s.children())if(e instanceof net.minecraft.client.gui.Drawable d)d.render(ctx,mx,my,delta);ci.cancel();}
}
