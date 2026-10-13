package local.rustcraft.client;
import com.google.gson.*;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;

/** ViewmodelRenderer's prefab R + D * rig-point mapping and native ADS aim socket. */
public final class DonorViewPlacement {
    private record Placement(float[] offset,float[] scale,float[] aim,org.joml.Quaternionf alignment){}
    private static final Map<String,Placement> CACHE=new HashMap<>();
    public static void clear(){CACHE.clear();}
    private static float[] array(JsonArray a){return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
    private static Placement data(String key){if(CACHE.isEmpty())try(var r=MinecraftClient.getInstance().getResourceManager().getResource(Rustcraft.id("donor/viewmodels.json")).orElseThrow().getReader()){
        for(var e:JsonParser.parseReader(r).getAsJsonObject().entrySet()){var o=e.getValue().getAsJsonObject();var alignment=new org.joml.Quaternionf();if(o.has("barrel_forward")){var f=new org.joml.Vector3f(array(o.getAsJsonArray("barrel_forward"))).normalize();var u=new org.joml.Vector3f(array(o.getAsJsonArray("barrel_up")));var right=u.cross(f,new org.joml.Vector3f()).normalize();u=f.cross(right,new org.joml.Vector3f()).normalize();alignment.setFromNormalized(new org.joml.Matrix3f(right,u,f)).invert();}CACHE.put(e.getKey(),new Placement(array(o.getAsJsonArray("offset")),array(o.getAsJsonArray("scale")),array(o.getAsJsonArray("aim")),alignment));}
    }catch(Exception e){throw new IllegalStateException("Native view placement unavailable",e);}return CACHE.get(key);}
    public static void apply(String key,float ads,MatrixStack m){var p=data(key);m.scale(1,1,-1);if(ads>0){float depth=p.offset[2]+p.scale[2]*p.aim[2];m.translate(0,0,depth);m.multiply(new org.joml.Quaternionf().slerp(p.alignment,ads));m.translate(0,0,-depth);}m.translate(p.offset[0]-(p.offset[0]+p.scale[0]*p.aim[0])*ads,p.offset[1]-(p.offset[1]+p.scale[1]*p.aim[1])*ads,p.offset[2]);m.scale(p.scale[0],p.scale[1],p.scale[2]);}
}
