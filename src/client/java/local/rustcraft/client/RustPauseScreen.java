package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
public final class RustPauseScreen extends GameMenuScreen {
    public RustPauseScreen(){super(true);}
    @Override protected void init(){
        int x=Math.max(25,width/17),h=height<220?18:28,gap=h+6,y=Math.max(54,Math.min(height/3,height-3*gap-48)),w=Math.min(180,width-x-20);
        addDrawableChild(new RustButton(x,y,w,h,"ПРОДОЛЖИТЬ",true,b->client.setScreen(null)));
        addDrawableChild(new RustButton(x,y+gap,w,h,"НАСТРОЙКИ",true,b->client.setScreen(new RustiqSettingsScreen(this))));
        addDrawableChild(new RustButton(x,y+gap*2,w,h,"ВЫЙТИ В ГЛАВНОЕ МЕНЮ",true,b->{client.world.disconnect();client.disconnect();client.setScreen(new RustTitleScreen());}));
        RustSocialButton.add(b->addDrawableChild(b),x,height-(height<220?24:30)-12,height<220?24:30);
    }
    @Override public void renderBackground(DrawContext ctx,int mx,int my,float delta){ctx.fill(0,0,width,height,0xbb252921);}
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        RustiqTheme.background(ctx,width,height);RustiqTheme.brand(ctx,Math.max(25,width/17),28,Math.min(3.8f,width/100f));
        for(var widget:children())if(widget instanceof net.minecraft.client.gui.Drawable d)d.render(ctx,mx,my,delta);
        for(var e:children())if(e instanceof RustSocialButton b)b.hint(ctx);
    }
}
