package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SliderWidget.class)
public abstract class RustiqSliderMixin {
    @Shadow protected double value;
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void rustiq$slider(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){if(RustiqTheme.applies()){var b=(SliderWidget)(Object)this;int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();ctx.fill(x,y,x+w,y+h,0xd0394039);ctx.fill(x,y,x+(int)(w*value),y+h,0xa7758a46);int p=x+(int)((w-3)*value);ctx.fill(p,y,p+3,y+h,RustUi.WHITE);RustUi.centerFit(ctx,b.getMessage().getString(),x+w/2,y+(h-8)/2,w-12,RustUi.WHITE);ci.cancel();}}
}
