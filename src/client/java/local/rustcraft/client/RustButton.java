package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
public final class RustButton extends ButtonWidget {
    private final boolean filled;
    private boolean wasHovered;
    private boolean selected;
    private String iconOnly;
    public RustButton iconOnly(String name){iconOnly=name;return this;}
    public void selected(boolean selected){this.selected=selected;}
    public RustButton(int x,int y,int w,int h,String text,boolean filled,PressAction action){super(x,y,w,h,RustUi.text(text),action,DEFAULT_NARRATION_SUPPLIER);this.filled=filled;}
    @Override protected void renderWidget(DrawContext ctx,int mx,int my,float delta){
        if(isHovered()&&!wasHovered&&active)RustUiAudio.play("hover");wasHovered=isHovered();
        if(filled||isHovered())ctx.fill(getX(),getY(),getX()+width,getY()+height,!active?0x70464742:isHovered()||selected?0xffa94332:0xdb4b5047);
        if(iconOnly!=null){int size=Math.min(16,height-8);RustIcons.draw(ctx,iconOnly,getX()+(width-size)/2,getY()+(height-size)/2,size);}else RustIcons.button(ctx,getMessage().getString(),getX(),getY(),width,height,active?(isHovered()?0xffffffff:RustUi.WHITE):0xff77786f);
    }
    @Override public void playDownSound(net.minecraft.client.sound.SoundManager sounds){RustUiAudio.play("select");}
}
