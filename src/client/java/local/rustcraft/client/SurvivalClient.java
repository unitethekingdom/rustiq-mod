package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keybinding.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.texture.*;
import net.minecraft.client.render.*;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import org.lwjgl.glfw.GLFW;
public final class SurvivalClient {
    public static final Identifier MAP_TEXTURE=Rustcraft.id("map/current");
    public static NativeImageBackedTexture mapTexture;
    public static List<MapStatus.Marker> markers=List.of();
    public static int mapX,mapZ,mapSpan=1024;
    private static double updated;
    private static KeyBinding map;public static int rotation;
    public static void send(int action,UUID id){send(action,id,0,0,0,"");}
    public static void send(int action,UUID id,int x,int z,int span,String name){if(ClientPlayNetworking.canSend(SurvivalAction.ID))ClientPlayNetworking.send(new SurvivalAction(action,id,x,z,span,name));}
    public static int remaining(MapStatus.Marker m){return Math.max(0,m.seconds()-(int)(WeaponClient.now()-updated));}
    public static boolean holding(MinecraftClient c){return c.player!=null&&Survival.item(c.player.getMainHandStack());}
    public static void press(){send(SurvivalAction.PLACE,SurvivalAction.NONE,rotation,DeploymentClient.snapping(MinecraftClient.getInstance())?1:0,0,"");}
    public static void register(){map=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.map",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_G,"category.rustcraft"));
        ClientPlayNetworking.registerGlobalReceiver(MapStatus.ID,(p,c)->c.client().execute(()->{markers=p.markers();updated=WeaponClient.now();if(p.terrain().length!=16384)return;mapX=p.x();mapZ=p.z();mapSpan=p.span();var image=new NativeImage(128,128,false);for(int y=0;y<128;y++)for(int x=0;x<128;x++){int argb=p.terrain()[y*128+x];image.setColor(x,y,(argb&0xff00ff00)|(argb>>16&255)|(argb&255)<<16);}if(mapTexture==null){mapTexture=new NativeImageBackedTexture(image);c.client().getTextureManager().registerTexture(MAP_TEXTURE,mapTexture);}else{mapTexture.setImage(image);mapTexture.upload();}}));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{markers=List.of();rotation=0;if(mapTexture!=null){c.getTextureManager().destroyTexture(MAP_TEXTURE);mapTexture=null;}});
        ClientTickEvents.END_CLIENT_TICK.register(c->{while(map.wasPressed())if(c.player!=null&&c.currentScreen==null)c.setScreen(new RustMapScreen(false));});
        for(var item:new net.minecraft.item.Item[]{Survival.BAG,Survival.BARRICADE})BuiltinItemRendererRegistry.INSTANCE.register(item,(stack,mode,m,v,l,o)->{if(mode==net.minecraft.client.render.model.json.ModelTransformationMode.GUI){var c=v.getBuffer(RenderLayer.getEntityCutoutNoCull(Rustcraft.id("textures/item/"+(stack.isOf(Survival.BAG)?"sleeping_bag":"wood_barricade")+".png")));var e=m.peek();for(float[] a:new float[][]{{0,0,0,1},{1,0,1,1},{1,1,1,0},{0,1,0,0}})c.vertex(e,a[0],a[1],0).color(-1).texture(a[2],a[3]).overlay(o).light(l).normal(e,0,0,1);}else{m.push();m.scale(.2f,.2f,.2f);AddonModels.draw(stack.isOf(Survival.BAG)?"sleeping_bag":"wood_barricade",m,v,l,o);m.pop();}});
        WorldRenderEvents.AFTER_ENTITIES.register(ctx->{var c=MinecraftClient.getInstance();if(c.player==null||c.currentScreen!=null||!holding(c)||ctx.matrixStack()==null||ctx.consumers()==null)return;var p=Survival.placement(c.player,rotation,DeploymentClient.snapping(c));if(p==null)return;var kind=c.player.getMainHandStack().isOf(Survival.BAG)?RaidKind.SLEEPING_BAG:RaidKind.BARRICADE;boolean valid=Survival.rejection(c.player,kind,p)==null;boolean nearby=kind==RaidKind.SLEEPING_BAG&&markers.stream().anyMatch(b->b.kind()==0&&new Vec3d(b.x(),b.y(),b.z()).squaredDistanceTo(p.position())<Survival.SHARED_RADIUS*Survival.SHARED_RADIUS);int color=!valid?0x88ff4444:nearby?0x88ff9a28:0x8800ee77;var m=ctx.matrixStack();var cam=ctx.camera().getPos();m.push();m.translate(p.position().x-cam.x,p.position().y-cam.y,p.position().z-cam.z);m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-p.yaw()));AddonModels.draw(kind.id,m,ctx.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,color);m.pop();});

    }
}
