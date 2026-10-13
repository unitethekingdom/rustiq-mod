package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.render.*;
/** Native dust texture on explicit synchronized upgrades; health repair remains silent to this effect. */
public final class BuildEffects {
    private record Dust(BuildEffect p,double start){}
    private static final List<Dust> effects=new ArrayList<>();
    private static boolean rendered;
    static boolean visible(){return rendered&&!effects.isEmpty();}
    public static void register(){ClientPlayNetworking.registerGlobalReceiver(BuildEffect.ID,(p,c)->c.client().execute(()->{if(p.kind()<0||p.kind()>=PieceKind.values().length)return;if(effects.size()>=32)effects.removeFirst();effects.add(new Dust(p,WeaponClient.now()));}));ClientPlayConnectionEvents.DISCONNECT.register((h,c)->effects.clear());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx->{rendered=false;double now=WeaponClient.now();effects.removeIf(d->now-d.start>1.15);if(ctx.matrixStack()==null||ctx.consumers()==null)return;for(var d:effects){rendered=true;var p=d.p;var kind=PieceKind.values()[p.kind()];float age=(float)(now-d.start),alpha=(float)Math.sin(age/1.15*Math.PI)*.95f,size=1.2f+age*1.8f;for(int i=0;i<7;i++){double x=(i%3-1)*.95,z=kind.isWall()?0:(i/3-1)*.85,y=kind.isWall()?Geometry.height(kind)*(i/3+.3)/3:Geometry.height(kind);double a=Math.toRadians(p.yaw()),px=p.x()+x*Math.cos(a)-z*Math.sin(a),pz=p.z()+x*Math.sin(a)+z*Math.cos(a);if(kind.isWall()){double dx=ctx.camera().getPos().x-px,dz=ctx.camera().getPos().z-pz,length=Math.max(.01,Math.hypot(dx,dz));px+=dx/length*.55;pz+=dz/length*.55;}var m=ctx.matrixStack();m.push();m.translate(px-ctx.camera().getPos().x,p.y()+y+age*.3-ctx.camera().getPos().y,pz-ctx.camera().getPos().z);m.multiply(ctx.camera().getRotation());var v=ctx.consumers().getBuffer(RenderLayer.getEntityTranslucent(Rustcraft.id("textures/fx/build_dust.png")));var entry=m.peek();float s=size/2;for(float[] q:new float[][]{{-s,-s,0,1},{s,-s,1,1},{s,s,1,0},{-s,s,0,0}})v.vertex(entry,q[0],q[1],0).color(.82f,.72f,.54f,alpha).texture(q[2],q[3]).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry,0,0,1);m.pop();}}if(ctx.consumers() instanceof VertexConsumerProvider.Immediate immediate)immediate.draw(RenderLayer.getEntityTranslucent(Rustcraft.id("textures/fx/build_dust.png")));});}
}
