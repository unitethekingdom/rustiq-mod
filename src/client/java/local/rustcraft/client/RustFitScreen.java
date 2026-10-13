package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
public abstract class RustFitScreen extends Screen {
    private float uiScale=1;
    protected RustFitScreen(Text title){super(title);}
    public float uiScale(){return uiScale;}
    @Override protected void init(){uiScale=Math.min(1,Math.min(width/368f,height/246f));width=(int)Math.ceil(width/uiScale);height=(int)Math.ceil(height/uiScale);}
    @Override public final void render(DrawContext ctx,int mx,int my,float delta){ctx.getMatrices().push();ctx.getMatrices().scale(uiScale,uiScale,1);renderContent(ctx,(int)(mx/uiScale),(int)(my/uiScale),delta);ctx.getMatrices().pop();}
    protected void renderContent(DrawContext ctx,int mx,int my,float delta){super.render(ctx,mx,my,delta);}
    @Override public boolean mouseClicked(double mx,double my,int button){return clickContent(mx/uiScale,my/uiScale,button);}
    protected boolean clickContent(double mx,double my,int button){return super.mouseClicked(mx,my,button);}
    @Override public boolean mouseReleased(double mx,double my,int button){return super.mouseReleased(mx/uiScale,my/uiScale,button);}
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){return super.mouseDragged(mx/uiScale,my/uiScale,button,dx/uiScale,dy/uiScale);}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){return scrollContent(mx/uiScale,my/uiScale,horizontal,vertical);}
    protected boolean scrollContent(double mx,double my,double horizontal,double vertical){return super.mouseScrolled(mx,my,horizontal,vertical);}
}
