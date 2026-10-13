package local.rustcraft.mixin;
import local.rustcraft.client.RustiqTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EntryListWidget.class)
public abstract class RustiqListMixin {
    @Inject(method="drawMenuListBackground",at=@At("HEAD"),cancellable=true)
    private void rustiq$list(DrawContext ctx,CallbackInfo ci){if(RustiqTheme.applies()){var b=(EntryListWidget<?>)(Object)this;ctx.fill(b.getX(),b.getY(),b.getRight(),b.getBottom(),0xb8363e35);ci.cancel();}}
    @Inject(method="drawHeaderAndFooterSeparators",at=@At("HEAD"),cancellable=true)
    private void rustiq$separators(DrawContext ctx,CallbackInfo ci){if(RustiqTheme.applies())ci.cancel();}
}
