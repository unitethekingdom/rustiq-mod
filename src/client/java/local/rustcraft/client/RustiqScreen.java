package local.rustcraft.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** A fixed minimum canvas keeps rendering and hit boxes identical at every GUI scale. */
public abstract class RustiqScreen extends Screen {
    private float scale=1;
    protected RustiqScreen(String title){super(RustUi.text(title));}
    public float scale(){return scale;}
    @Override protected void init(){scale=Math.min(1,Math.min(width/640f,height/360f));width=(int)Math.ceil(width/scale);height=(int)Math.ceil(height/scale);}
    @Override public final void render(DrawContext ctx,int mx,int my,float delta){ctx.getMatrices().push();ctx.getMatrices().scale(scale,scale,1);renderContent(ctx,(int)(mx/scale),(int)(my/scale),delta);ctx.getMatrices().pop();}
    protected abstract void renderContent(DrawContext ctx,int mx,int my,float delta);
    protected void widgets(DrawContext ctx,int mx,int my,float delta){for(var e:children())if(e instanceof net.minecraft.client.gui.Drawable d)d.render(ctx,mx,my,delta);}
    protected boolean click(double x,double y,int b){return super.mouseClicked(x,y,b);}
    protected boolean scroll(double x,double y,double h,double v){return super.mouseScrolled(x,y,h,v);}
    @Override public boolean mouseClicked(double x,double y,int b){return click(x/scale,y/scale,b);}
    @Override public boolean mouseReleased(double x,double y,int b){return super.mouseReleased(x/scale,y/scale,b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged(x/scale,y/scale,b,dx/scale,dy/scale);}
    @Override public void mouseMoved(double x,double y){super.mouseMoved(x/scale,y/scale);}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){return scroll(x/scale,y/scale,h,v);}
}
