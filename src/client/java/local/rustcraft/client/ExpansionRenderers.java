package local.rustcraft.client;
import local.rustcraft.*;
import local.rustcraft.mining.*;
import local.rustcraft.weapon.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public final class ExpansionRenderers {
    public static final class Ore extends EntityRenderer<OreNodeEntity> {
        public Ore(EntityRendererFactory.Context c){super(c);shadowRadius=.92f;}
        public Identifier getTexture(OreNodeEntity e){return Rustcraft.id("textures/fx/ore_hotspot.png");}
        @Override public void render(OreNodeEntity e,float yaw,float delta,MatrixStack m,VertexConsumerProvider v,int light){m.push();m.scale((float)OreShapes.SCALE,(float)OreShapes.SCALE,(float)OreShapes.SCALE);AddonModels.draw("ore_"+e.kind().id+"_"+e.stage(),m,v,light,OverlayTexture.DEFAULT_UV);m.pop();var camera=dispatcher.camera;var eye=camera.getPos();var target=e.hotspot();if(eye.squaredDistanceTo(target)<32*32){var local=target.subtract(e.getPos());m.push();m.translate(local.x,local.y,local.z);m.multiply(camera.getRotation());float pulse=.7f+(float)Math.sin((e.age+delta)*.14)*.025f;var consumer=v.getBuffer(RenderLayer.getEyes(getTexture(e)));var entry=m.peek();for(float[] c:new float[][]{{-pulse,-pulse,0,1},{pulse,-pulse,1,1},{pulse,pulse,1,0},{-pulse,pulse,0,0}})consumer.vertex(entry,c[0],c[1],0).color(1f,.78f,.16f,1f).texture(c[2],c[3]).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry,0,0,1);m.pop();}super.render(e,yaw,delta,m,v,light);}
    }
    public static final class Bullet extends EntityRenderer<BulletEntity>{
        public Bullet(EntityRendererFactory.Context c){super(c);}
        public Identifier getTexture(BulletEntity e){return Rustcraft.id("textures/fx/tracer.png");}
        // Native tracer packets draw each swept segment; never render an arrow-shaped rifle round.
    }
    public static final class Projectile extends EntityRenderer<RustProjectileEntity> {
        public Projectile(EntityRendererFactory.Context c){super(c);shadowRadius=0;}
        public Identifier getTexture(RustProjectileEntity e){return Rustcraft.id("textures/item/"+e.ammo().id+".png");}
        @Override public void render(RustProjectileEntity e,float yaw,float delta,MatrixStack m,VertexConsumerProvider v,int light){var c=net.minecraft.client.MinecraftClient.getInstance();if(!e.stuck()&&c.player!=null&&c.options.getPerspective().isFirstPerson()&&dispatcher.camera.getPos().squaredDistanceTo(e.getPos())<1.25*1.25)return;m.push();m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(e.getYaw()));m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(e.getPitch()));AddonModels.draw("flight_"+e.ammo().id,m,v,light,OverlayTexture.DEFAULT_UV);m.pop();super.render(e,yaw,delta,m,v,light);}
    }
}
