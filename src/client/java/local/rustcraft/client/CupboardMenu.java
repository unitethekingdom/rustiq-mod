package local.rustcraft.client;

import local.rustcraft.raid.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;

public final class CupboardMenu extends Screen {
    private final RaidEntity cupboard;private final boolean held;
    private int selected=-1;private float radius;private boolean committed;private final DonorWheel wheel=new DonorWheel();
    private String[] titles;private int[] actions;private String[] icons;
    public CupboardMenu(RaidEntity cupboard,boolean held){super(Text.literal("Шкаф"));this.cupboard=cupboard;this.held=held;}
    @Override protected void init(){
        radius=DonorWheel.radius(height);boolean authorized=cupboard.authorized.contains(client.player.getUuid());
        titles=new String[]{"Открыть",authorized?"Снять авторизацию":"Авторизоваться","Очистить авторизации"};
        actions=new int[]{RaidPayload.OPEN_CUPBOARD,authorized?RaidPayload.DEAUTHORIZE:RaidPayload.AUTHORIZE,RaidPayload.CLEAR_AUTH};icons=new String[]{"crate",authorized?"deauthorize":"authorize","clear_list"};
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getHandle(),width/2d*client.getWindow().getScaleFactor(),(height/2d-5)*client.getWindow().getScaleFactor());RustUiAudio.play("open");
    }
    private void hover(double x,double y){double dx=x-width/2d,dy=y-(height/2d-5);selected=Math.hypot(dx,dy)<radius*.1?-1:Math.floorMod((int)Math.floor((Math.atan2(dy,dx)+Math.PI/2+Math.PI/3)/(Math.PI*2)*3),3);}
    @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
    @Override public void render(DrawContext ctx,int x,int y,float delta){
        hover(x,y);var opts=new java.util.ArrayList<DonorWheel.Option>();for(int i=0;i<3;i++)opts.add(new DonorWheel.Option(titles[i],icons[i],"",i!=2||cupboard.authorized.contains(client.player.getUuid())));wheel.render(ctx,width,height,x,y,opts,selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }
    private static void icon(DrawContext ctx,String name,int x,int y,int size,float shade){ctx.draw();RenderSystem.setShaderColor(shade,shade,shade,1);RustIcons.draw(ctx,name,x,y,size);ctx.draw();RenderSystem.setShaderColor(1,1,1,1);}
    private void commit(double x,double y){if(committed)return;committed=true;hover(x,y);int index=selected;close();if(index<0||index==2&&!cupboard.authorized.contains(client.player.getUuid()))return;RaidClient.send(actions[index],cupboard.getId());RustUiAudio.play("select");}
    @Override public void tick(){if(cupboard.isRemoved()){close();return;}if(held&&!RustInteraction.action.isPressed()){double s=client.getWindow().getScaleFactor();close();}}
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0){commit(x,y);return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean keyReleased(int key,int scan,int modifiers){if(held&&RustInteraction.action.matchesKey(key,scan)){double s=client.getWindow().getScaleFactor();close();return true;}return super.keyReleased(key,scan,modifiers);}
    @Override public void close(){super.close();RustInteraction.action.setPressed(false);}
    @Override public boolean shouldPause(){return false;}
    @Override public void removed(){DonorWheel.restoreCursor();RustUiAudio.play("close");}
}
