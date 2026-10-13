package local.rustcraft.client;

import java.net.URI;
import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Util;

/** Icon-only links with visible hover labels and accessible narration. */
public final class RustSocialButton extends ButtonWidget {
    private final String icon,label;private final URI uri;private boolean wasHovered;
    private static Consumer<URI> open=uri->Util.getOperatingSystem().open(uri);
    static void captureLinksForQA(Consumer<URI> capture){if(!Boolean.getBoolean("rustcraft.icons0817Smoke"))throw new IllegalStateException("QA only");open=capture;}
    public RustSocialButton(int x,int y,int size,String icon,String label,String url){super(x,y,size,size,RustUi.text(label),b->open.accept(URI.create(url)),DEFAULT_NARRATION_SUPPLIER);this.icon=icon;this.label=label;uri=URI.create(url);}
    public URI uri(){return uri;}public String hoverLabel(){return label;}
    @Override protected void renderWidget(DrawContext ctx,int mx,int my,float delta){boolean hover=isHovered()||(isFocused()&&net.minecraft.client.MinecraftClient.getInstance().getNavigationType().isKeyboard());if(isHovered()&&!wasHovered)RustUiAudio.play("hover");wasHovered=isHovered();ctx.fill(getX(),getY(),getRight(),getBottom(),hover?0xffa94332:0xdb4b5047);RustIcons.draw(ctx,icon,getX()+7,getY()+7,getWidth()-14);}
    public void hint(DrawContext ctx){if(!isHovered()&&!(isFocused()&&net.minecraft.client.MinecraftClient.getInstance().getNavigationType().isKeyboard()))return;var c=net.minecraft.client.MinecraftClient.getInstance();int w=c.textRenderer.getWidth(RustUi.text(label))+16;int x=Math.clamp(getX(),4,Math.max(4,ctx.getScaledWindowWidth()-w-4)),y=Math.max(4,getY()-26);ctx.getMatrices().push();ctx.getMatrices().translate(0,0,400);ctx.fill(x,y,x+w,y+20,0xf027302a);ctx.fill(x,y+19,x+w,y+20,RustUi.GRAY);RustUi.label(ctx,label,x+8,y+6,RustUi.WHITE);ctx.getMatrices().pop();}
    public static void add(java.util.function.Consumer<RustSocialButton> add,int x,int y,int size){
        add.accept(new RustSocialButton(x,y,size,"web","Перейти на сайт","https://rustiq.fun"));
        add.accept(new RustSocialButton(x+size+6,y,size,"telegram","Перейти в ТГК","https://t.me/rustiq_off"));
        add.accept(new RustSocialButton(x+(size+6)*2,y,size,"discord","Перейти в Discord","https://discord.gg/rpth4RCzj9"));
    }
    @Override public void playDownSound(net.minecraft.client.sound.SoundManager sounds){RustUiAudio.play("select");}
}
