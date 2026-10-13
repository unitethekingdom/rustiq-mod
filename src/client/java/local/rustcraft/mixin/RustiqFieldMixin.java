package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TextFieldWidget.class)
public abstract class RustiqFieldMixin {
    @Inject(method="renderWidget",at=@At("HEAD"))
    private void rustiq$field(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){if(RustiqTheme.applies())((TextFieldWidget)(Object)this).setRenderTextProvider((s,i)->RustUi.text(s).asOrderedText());}
    @Redirect(method="renderWidget",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
    private void rustiq$texture(DrawContext ctx,net.minecraft.util.Identifier texture,int x,int y,int w,int h){if(RustiqTheme.applies()){var b=(TextFieldWidget)(Object)this;ctx.fill(x,y,x+w,y+h,0xdd30382f);ctx.fill(x,y+h-1,x+w,y+h,b.isFocused()?RustUi.GREEN:0xff636b5a);}else ctx.drawGuiTexture(texture,x,y,w,h);}
    @Redirect(method={"onClick(DD)V","renderWidget(Lnet/minecraft/client/gui/DrawContext;IIF)V","updateFirstCharacterIndex(I)V"},at=@At(value="INVOKE",target="Lnet/minecraft/client/font/TextRenderer;trimToWidth(Ljava/lang/String;I)Ljava/lang/String;"))
    private String rustiq$trim(net.minecraft.client.font.TextRenderer r,String text,int width){return RustiqTheme.applies()?r.getTextHandler().trimToWidth(text,width,RustUi.text("").getStyle()):r.trimToWidth(text,width);}
    @Redirect(method="updateFirstCharacterIndex(I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/font/TextRenderer;trimToWidth(Ljava/lang/String;IZ)Ljava/lang/String;"))
    private String rustiq$reverse(net.minecraft.client.font.TextRenderer r,String text,int width,boolean reverse){if(!RustiqTheme.applies())return r.trimToWidth(text,width,reverse);if(!reverse)return rustiq$trim(r,text,width);int start=text.length();while(start>0){int next=text.offsetByCodePoints(start,-1);if(r.getWidth(RustUi.text(text.substring(next)))>width)break;start=next;}return text.substring(start);}
    @Redirect(method={"renderWidget(Lnet/minecraft/client/gui/DrawContext;IIF)V","getCharacterX(I)I"},at=@At(value="INVOKE",target="Lnet/minecraft/client/font/TextRenderer;getWidth(Ljava/lang/String;)I"))
    private int rustiq$width(net.minecraft.client.font.TextRenderer r,String text){return RustiqTheme.applies()?r.getWidth(RustUi.text(text)):r.getWidth(text);}
}
