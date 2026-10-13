package local.rustcraft.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.util.Util;

/** One video texture survives menu navigation; no decoding or allocation per screen. */
public final class RustiqTheme {
    private static RustPanorama panorama;
    public static boolean applies(){var c=MinecraftClient.getInstance();return c!=null&&c.currentScreen!=null&&!(c.currentScreen instanceof HandledScreen);}
    public static int frame(){return panorama==null?-1:panorama.currentFrame();}
    public static void clear(){if(panorama!=null){panorama.close();panorama=null;}}
    public static void background(DrawContext ctx,int w,int h){
        if(MinecraftClient.getInstance().world==null){if(panorama==null)panorama=new RustPanorama();panorama.render(ctx,w,h);ctx.fill(0,0,w,h,0xaa202621);}
        else ctx.fill(0,0,w,h,0xc9222926);
    }
    public static void brand(DrawContext ctx,int x,int y,float scale){int w=Math.round(scale*31),h=Math.round(w*182f/523);ctx.drawTexture(local.rustcraft.Rustcraft.id("textures/ui/rustiq_wordmark.png"),x,y,0,0,w,h,w,h);}
    public static void button(DrawContext ctx,ClickableWidget b){
        boolean hover=b.isHovered()||b.isFocused();int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();
        ctx.fill(x,y,x+w,y+h,!b.active?0x70464742:hover?0xffa94332:0xdb4b5047);
        if(hover&&b.active)ctx.fill(x,y,x+2,y+h,RustUi.WHITE);
        RustIcons.button(ctx,b.getMessage().getString(),x,y,w,h,!b.active?0xff898d84:hover?0xfff2f1e8:RustUi.WHITE);
    }
    public static void loading(DrawContext ctx,Screen screen,String title,String task,double progress){
        int w=screen.width,h=screen.height; background(ctx,w,h);
        int pad=Math.max(12,w/20),bw=Math.min(w-pad*2,360),x=w-pad-bw,y=Math.max(50,h-110);
        brand(ctx,pad,pad,Math.min(3,w/100f));
        ctx.fill(x-12,y-16,x+bw+12,y+56,0xda303730);
        RustIcons.draw(ctx,"refresh",x,y-2,12);RustUi.labelFit(ctx,title,x+17,y,bw-17,RustUi.WHITE);RustUi.labelFit(ctx,task,x,y+18,bw,RustUi.GRAY);
        ctx.fill(x,y+38,x+bw,y+42,0xff4c5148);
        if(progress>=0)ctx.fill(x,y+38,x+(int)(bw*Math.clamp(progress,0,1)),y+42,RustUi.GREEN);
        else {int p=(int)(Util.getMeasuringTimeMs()/8%(bw+60))-60;ctx.fill(x+Math.max(0,p),y+38,x+Math.min(bw,p+60),y+42,RustUi.GREEN);}
    }
    private RustiqTheme(){}
}
