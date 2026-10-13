package local.rustcraft.client;
import java.util.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.render.*;
import net.minecraft.util.math.Vec3d;
/** Native Rust flipbooks; particle motion is adapted to Minecraft's renderer. */
public final class RaidEffects {
    private record Blast(BlastVisual packet,double start){}
    private static final List<Blast> blasts=new ArrayList<>();
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(BlastVisual.ID,(p,c)->c.client().execute(()->{if(p.kind()<0||p.kind()>4&&p.kind()!=RaidKind.BEANCAN.ordinal())return;if(p.kind()==RaidKind.ROCKET.ordinal()){local.rustcraft.client.donor.FxManager.play("rocket_explosion",new Vec3d(p.x(),p.y(),p.z()),new Vec3d(p.nx(),p.ny(),p.nz()));return;}if(blasts.size()>=64)blasts.removeFirst();blasts.add(new Blast(p,WeaponClient.now()));}));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->blasts.clear());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx->{
            double now=WeaponClient.now();blasts.removeIf(b->now-b.start>2.8);
            if(ctx.consumers()==null||ctx.matrixStack()==null)return;
            var camera=ctx.camera();var sorted=new ArrayList<>(blasts);sorted.sort(Comparator.comparingDouble((Blast b)->camera.getPos().squaredDistanceTo(b.packet.x(),b.packet.y(),b.packet.z())).reversed());
            var client=net.minecraft.client.MinecraftClient.getInstance();
            if(client.world!=null)for(var entity:client.world.getEntities())if(entity instanceof RaidEntity charge&&charge.kind()==RaidKind.BEANCAN&&!charge.dud()&&charge.fuse()>0){
                var p=new BlastVisual(charge.kind().ordinal(),charge.getX(),charge.getY()+.08,charge.getZ());sprite(ctx,p,"flame_torch",12,6,(int)(now*24)%72,.13f,1,true,0);
            }
            if(client.world!=null)for(var entity:client.world.getEntities())if(entity instanceof RaidEntity oven&&Furnaces.oven(oven.kind())&&oven.lit()){boolean big=oven.kind()==RaidKind.FURNACE_LARGE;double a=Math.toRadians(oven.getYaw()),z=big?0:.38;var p=new BlastVisual(0,oven.getX()-Math.sin(a)*z,oven.getY()+(big?1.5:.4),oven.getZ()+Math.cos(a)*z);sprite(ctx,p,"flame_torch",12,6,(int)(now*24)%72,big?1.15f:.5f,1,true,0);}
            for(var blast:sorted){var p=blast.packet;float age=(float)(now-blast.start);if(p.kind()==4){if(age<.12f)sprite(ctx,p,"muzzle_flash-front-3x3",3,3,Math.min(8,(int)(age/.12*9)),.16f,1,true,0);continue;}if(p.kind()==3){if(age<.45f){sprite(ctx,p,"explosion_med_em",4,4,Math.min(15,(int)(age/.45*16)),.55f,1,true,0);sprite(ctx,p,"explosion_small_mushroom_bc_b",6,6,Math.min(35,(int)(age/.45*36)),.5f,Math.max(0,1-age/.45f),false,age*.2f);}continue;}float size=p.kind()==RaidKind.BEANCAN.ordinal()?1.6f:p.kind()==RaidKind.C4.ordinal()?5:p.kind()==RaidKind.SATCHEL.ordinal()?2.8f:4;
                sprite(ctx,p,"explosion_small_mushroom_bc_b",6,6,Math.min(35,(int)(age/2.8*36)),size,Math.max(0,1-age/2.8f),false,age*.4f);
                if(age<.7f){boolean large=p.kind()==RaidKind.C4.ordinal();sprite(ctx,p,large?"explosion_large_em":"explosion_med_em",large?8:4,4,Math.min(large?31:15,(int)(age/.7*(large?32:16))),size*1.2f,1,true,.15f);}
            }
        });
    }
    private static void sprite(WorldRenderContext ctx,BlastVisual p,String name,int columns,int rows,int frame,float size,float alpha,boolean emissive,float rise){
        var m=ctx.matrixStack();var camera=ctx.camera();m.push();m.translate(p.x()-camera.getPos().x,p.y()-camera.getPos().y+rise,p.z()-camera.getPos().z);m.multiply(camera.getRotation());
        var tex=Rustcraft.id("textures/fx/"+name+".png");var vertices=ctx.consumers().getBuffer(emissive?RenderLayer.getEyes(tex):RenderLayer.getEntityTranslucent(tex));var e=m.peek();float u=(frame%columns)/(float)columns,v=(frame/columns)/(float)rows,du=1f/columns,dv=1f/rows,s=size/2;
        float[][] corners={{-s,-s,u,v+dv},{s,-s,u+du,v+dv},{s,s,u+du,v},{-s,s,u,v}};
        for(var c:corners)vertices.vertex(e,c[0],c[1],0).color(1,1,1,alpha).texture(c[2],c[3]).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(e,0,0,1);
        m.pop();
    }
}
