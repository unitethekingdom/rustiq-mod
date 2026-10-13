package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
public final class RustiqConfirmScreen extends RustiqScreen {
    private final Screen parent;private final String message;private final Runnable action;
    public RustiqConfirmScreen(Screen parent,String title,String message,Runnable action){super(title);this.parent=parent;this.message=message;this.action=action;}
    @Override protected void init(){super.init();addDrawableChild(new RustButton(width/2-160,height/2+36,156,28,"ОТМЕНА",true,b->close()));addDrawableChild(new RustButton(width/2+4,height/2+36,156,28,"ПОДТВЕРДИТЬ",true,b->{action.run();close();}));}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){RustiqTheme.background(ctx,width,height);ctx.fill(width/2-180,height/2-58,width/2+180,height/2+80,0xda343c33);RustUi.centerFit(ctx,title.getString(),width/2,height/2-38,328,RustUi.WHITE);RustUi.centerFit(ctx,message,width/2,height/2-5,328,RustUi.GRAY);widgets(ctx,mx,my,delta);}
    @Override public void close(){client.setScreen(parent);}
}
