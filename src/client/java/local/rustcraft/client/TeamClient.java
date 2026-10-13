package local.rustcraft.client;
import java.util.*;
import local.rustcraft.team.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
public final class TeamClient {
    public static TeamStatus status=TeamStatus.EMPTY;
    public static boolean teamChat;public static String lastTeamMessage="";
    public static final int GREEN=0xffa9db52;
    public static boolean grouped(){return !status.team().equals(TeamModel.NONE);}
    public static boolean leader(){var p=MinecraftClient.getInstance().player;return p!=null&&status.leader().equals(p.getUuid());}
    public static boolean member(UUID id){return status.members().stream().anyMatch(m->m.id().equals(id));}
    public static void send(int action,UUID target){if(ClientPlayNetworking.canSend(TeamAction.ID))ClientPlayNetworking.send(new TeamAction(action,target));}
    public static void chat(String message){if(ClientPlayNetworking.canSend(TeamChat.Message.ID))ClientPlayNetworking.send(new TeamChat.Message(message));}
    public static void open(){MinecraftClient.getInstance().setScreen(new RustInventoryScreen(MinecraftClient.getInstance().player));}
    public static PlayerEntity inviteTarget(){var c=MinecraftClient.getInstance();if(!leader()||c.player==null||c.world==null||status.members().size()>=TeamModel.MAX_MEMBERS)return null;return c.world.getPlayers().stream().filter(p->!member(p.getUuid())&&Teams.canInvite(c.player,p)).min(Comparator.comparingDouble(c.player::squaredDistanceTo)).orElse(null);}
    public static boolean invite(){var p=inviteTarget();if(p==null)return false;send(TeamAction.INVITE,p.getUuid());return true;}
    public static void crown(net.minecraft.client.gui.DrawContext ctx,int x,int y,int color){ctx.fill(x,y+5,x+9,y+8,color);ctx.fill(x,y,x+2,y+5,color);ctx.fill(x+4,y,x+5,y+5,color);ctx.fill(x+7,y,x+9,y+5,color);ctx.fill(x+2,y+3,x+7,y+5,color);}
    public static void register(){ClientPlayNetworking.registerGlobalReceiver(TeamChat.Line.ID,(p,c)->c.client().execute(()->{lastTeamMessage=p.text();c.client().inGameHud.getChatHud().addMessage(RustUi.text("[КОМАНДА] "+p.name()+": "+p.text()).copy().withColor(GREEN));}));ClientPlayNetworking.registerGlobalReceiver(TeamStatus.ID,(p,c)->c.client().execute(()->{status=p;net.minecraft.client.toast.SystemToast.hide(c.client().getToastManager(),net.minecraft.client.toast.SystemToast.Type.UNSECURE_SERVER_WARNING);if(!grouped())teamChat=false;}));ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{status=TeamStatus.EMPTY;teamChat=false;lastTeamMessage="";});
        HudRenderCallback.EVENT.register((ctx,clock)->{var c=MinecraftClient.getInstance();if(c.player==null||c.currentScreen!=null||c.options.hudHidden)return;int h=ctx.getScaledWindowHeight(),w=ctx.getScaledWindowWidth(),bottom=h-RustUi.hotbarSize(w)-34;
            int y=Math.max(16,bottom-status.members().size()*12);for(var m:status.members()){int color=!m.alive()?0xffd7644b:m.online()?GREEN:RustUi.GRAY;ctx.fill(8,y+3,11,y+6,color);boolean lead=status.leader().equals(m.id());if(lead)crown(ctx,16,y,0xffdfc355);RustUi.labelFit(ctx,m.name(),lead?28:16,y,Math.min(145,w/3)-(lead?12:0),color);if(!m.alive())RustUi.labelFit(ctx,"МЁРТВ",164,y,30,color);else if(!m.online())RustUi.labelFit(ctx,"СПИТ",164,y,30,RustUi.GRAY);else if(m.wounded())RustUi.labelFit(ctx,"НОК",164,y,30,0xffd7644b);y+=12;}
            if(!status.invitation().equals(TeamModel.NONE)){RustUi.panel(ctx,8,Math.max(10,bottom-27),210,25);RustUi.labelFit(ctx,"ПРИГЛАШЕНИЕ: "+status.inviter(),14,Math.max(13,bottom-24),198,GREEN);RustUi.labelFit(ctx,"Открой инвентарь",14,Math.max(24,bottom-13),198,RustUi.GRAY);}
            var target=inviteTarget();if(target!=null){RustUi.centerFit(ctx,"["+RustBindings.actionName()+"] ПРИГЛАСИТЬ В КОМАНДУ",w/2,h/2+16,220,GREEN);}
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ctx->{var c=MinecraftClient.getInstance();if(c.player==null||c.options.hudHidden||ctx.matrixStack()==null||ctx.consumers()==null||!grouped())return;var camera=ctx.camera();String dimension=c.world.getRegistryKey().getValue().toString();for(var m:status.members()){if(m.id().equals(c.player.getUuid())||!m.alive()||!m.dimension().equals(dimension))continue;var live=c.world.getPlayerByUuid(m.id());var pos=live==null?new Vec3d(m.x(),m.y()+1.5,m.z()):live.getLerpedPos(ctx.tickCounter().getTickDelta(false)).add(0,live.getHeight()+.35,0);double distance=pos.distanceTo(camera.getPos());if(distance>1000)continue;var matrices=ctx.matrixStack();matrices.push();matrices.translate(pos.x-camera.getPos().x,pos.y-camera.getPos().y,pos.z-camera.getPos().z);matrices.multiply(camera.getRotation());float scale=(float)Math.clamp(distance*.0012,.023,.16);matrices.scale(scale,-scale,scale);String label=m.name()+(m.online()?"":" · СПИТ");var text=RustUi.text(label);c.textRenderer.draw(text,-c.textRenderer.getWidth(text)/2f,0,GREEN,false,matrices.peek().getPositionMatrix(),ctx.consumers(),TextRenderer.TextLayerType.SEE_THROUGH,0x66303920,LightmapTextureManager.MAX_LIGHT_COORDINATE);matrices.pop();}});
    }
}
