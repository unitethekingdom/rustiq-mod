package local.rustcraft.mixin;
import local.rustcraft.client.*;
import local.rustcraft.Rustcraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(DrawContext.class)
public abstract class RustiqFontMixin {
    @ModifyVariable(method="drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",at=@At("HEAD"),argsOnly=true)
    private Text rustiq$font(Text text){return RustiqTheme.applies()?text.copy().setStyle(text.getStyle().withFont(Rustcraft.id("rust"))):text;}
    @Inject(method="drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",at=@At("HEAD"),cancellable=true)
    private void rustiq$string(TextRenderer renderer,String text,int x,int y,int color,boolean shadow,CallbackInfoReturnable<Integer> ci){if(RustiqTheme.applies()&&text!=null)ci.setReturnValue(((DrawContext)(Object)this).drawText(renderer,RustUi.text(text),x,y,color,false));}
}
