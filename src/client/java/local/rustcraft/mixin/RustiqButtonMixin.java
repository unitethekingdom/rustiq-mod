package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PressableWidget.class)
public abstract class RustiqButtonMixin {
    @Unique private boolean rustiq$hover;
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void rustiq$button(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){if(RustiqTheme.applies()){var b=(PressableWidget)(Object)this;if(b.isHovered()&&!rustiq$hover&&b.active)RustUiAudio.play("hover");rustiq$hover=b.isHovered();RustiqTheme.button(ctx,b);ci.cancel();}}
}
