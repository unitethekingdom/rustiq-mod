package local.rustcraft.client;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;

public final class RustiqSlider extends SliderWidget {
    private final DoubleConsumer setter;private final DoubleFunction<String> format;
    public RustiqSlider(int x,int y,int w,double value,DoubleConsumer setter,DoubleFunction<String> format){super(x,y,w,22,RustUi.text(""),value);this.setter=setter;this.format=format;updateMessage();}
    @Override protected void updateMessage(){if(format!=null)setMessage(RustUi.text(format.apply(value)));}
    @Override protected void applyValue(){setter.accept(value);}
    @Override public void renderWidget(DrawContext ctx,int mx,int my,float delta){
        int x=getX(),y=getY();ctx.fill(x,y,x+width,y+height,0xd0394039);ctx.fill(x,y,x+(int)(width*value),y+height,0xa7758a46);
        int p=x+(int)((width-3)*value);ctx.fill(p,y,p+3,y+height,isHovered()?RustUi.WHITE:0xff9eaa91);RustUi.centerFit(ctx,getMessage().getString(),x+width/2,y+7,width-12,RustUi.WHITE);
    }
    @Override public void playDownSound(net.minecraft.client.sound.SoundManager sounds){RustUiAudio.play("select");}
}
