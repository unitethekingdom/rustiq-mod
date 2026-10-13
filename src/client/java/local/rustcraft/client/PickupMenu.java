package local.rustcraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.*;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Context actions without a hammer use the same hold/release wheel as doors and the cupboard. */
public final class PickupMenu extends Screen {
    private final RaidEntity entity;
    private final boolean secondary;
    private int selected=-1,sounded=-1;
    private float radius;
    private boolean committed;private final DonorWheel wheel=new DonorWheel();
    public PickupMenu(RaidEntity e){super(Text.literal("Действия"));entity=e;secondary=e.kind()==RaidKind.SLEEPING_BAG&&net.minecraft.client.MinecraftClient.getInstance().player.getUuid().equals(e.owner);}
    @Override protected void init(){radius=DonorWheel.radius(height);RustUiAudio.play("open");GLFW.glfwSetCursorPos(client.getWindow().getHandle(),width/2d*client.getWindow().getScaleFactor(),(height/2d-5)*client.getWindow().getScaleFactor());}
    private void hover(double x,double y){double dx=x-width/2d,dy=y-(height/2d-5);if(Math.hypot(dx,dy)<radius*.1){selected=-1;return;}int count=secondary?2:1;selected=Math.floorMod((int)Math.floor((Math.atan2(dy,dx)+Math.PI/2+Math.PI/count)/(Math.PI*2)*count),count);}
    @Override public void renderBackground(DrawContext c,int x,int y,float dt){}
    @Override public void render(DrawContext ctx,int x,int y,float delta){
        hover(x,y);var options=new java.util.ArrayList<DonorWheel.Option>();options.add(new DonorWheel.Option(entity.kind()==RaidKind.SLEEPING_BAG?"Переименовать":"Открыть","crate","",true));if(secondary)options.add(new DonorWheel.Option("Отказаться от мешка","close","",true));wheel.render(ctx,width,height,x,y,options,selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }
    private static void icon(DrawContext ctx,String name,int x,int y,int size,float shade){ctx.draw();RenderSystem.setShaderColor(shade,shade,shade,1);RustIcons.draw(ctx,name,x,y,size);ctx.draw();RenderSystem.setShaderColor(1,1,1,1);}
    private void commit(double x,double y){
        if(committed)return;committed=true;hover(x,y);int chosen=selected;
        close();if(chosen<0)return;RustUiAudio.play("select");
        if(chosen==1)SurvivalClient.send(local.rustcraft.survival.SurvivalAction.UNCLAIM,entity.getUuid());
        else if(entity.kind()==RaidKind.SLEEPING_BAG)client.setScreen(new SurvivalMenu(entity));else RaidClient.send(RaidPayload.OPEN_STORAGE,entity.getId());
    }
    public static void send(RaidEntity e,int action){if(ClientPlayNetworking.canSend(PickupPayload.ID))ClientPlayNetworking.send(new PickupPayload(e.getUuid(),PickupPayload.ENTITY,action));}
    @Override public void tick(){if(!entity.isAlive()){close();return;}if(!RustInteraction.action.isPressed()){double s=client.getWindow().getScaleFactor();close();}}
    @Override public boolean keyReleased(int k,int scan,int mod){if(RustInteraction.action.matchesKey(k,scan)){double s=client.getWindow().getScaleFactor();close();return true;}return super.keyReleased(k,scan,mod);}
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0){commit(x,y);return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean shouldPause(){return false;}
    @Override public void close(){super.close();if(client!=null){RustInteraction.action.setPressed(false);client.options.attackKey.setPressed(false);client.options.useKey.setPressed(false);}}
    @Override public void removed(){DonorWheel.restoreCursor();RustUiAudio.play("close");}
}
