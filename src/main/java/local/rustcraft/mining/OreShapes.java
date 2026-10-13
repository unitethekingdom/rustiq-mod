package local.rustcraft.mining;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.util.math.Vec3d;

/** Shared source-mesh surface raycasts; a hotspot is on the rendered rock. */
public final class OreShapes {
    public static final double SCALE=.50;
    public record Triangle(Vec3d a,Vec3d b,Vec3d c){}
    private static final Map<Integer,List<Triangle>> CACHE=new HashMap<>();
    public static synchronized List<Triangle> triangles(int stage){return CACHE.computeIfAbsent(stage,s->{try(var stream=OreShapes.class.getResourceAsStream("/assets/rustcraft/rust/addons/ore_stone_"+s+".json")){if(stream==null)throw new IOException("Missing ore stage "+s);var json=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();var out=new ArrayList<Triangle>();for(var pv:json.getAsJsonArray("parts")){var v=pv.getAsJsonObject().getAsJsonArray("vertices");for(int i=0;i<v.size();i+=3)out.add(new Triangle(vec(v,i),vec(v,i+1),vec(v,i+2)));}return List.copyOf(out);}catch(IOException ex){throw new IllegalStateException(ex);}});}
    private static Vec3d vec(JsonArray a,int i){var v=a.get(i).getAsJsonArray();return new Vec3d(v.get(0).getAsDouble()*SCALE,v.get(1).getAsDouble()*SCALE,v.get(2).getAsDouble()*SCALE);}
    public static Optional<Vec3d> ray(int stage,Vec3d start,Vec3d end){Vec3d d=end.subtract(start);double nearest=Double.POSITIVE_INFINITY;for(var t:triangles(stage)){var ab=t.b.subtract(t.a);var ac=t.c.subtract(t.a);var cross=d.crossProduct(ac);double det=ab.dotProduct(cross);if(Math.abs(det)<1e-9)continue;double inv=1/det;var dist=start.subtract(t.a);double u=dist.dotProduct(cross)*inv;if(u<0||u>1)continue;var q=dist.crossProduct(ab);double v=d.dotProduct(q)*inv;if(v<0||u+v>1)continue;double hit=ac.dotProduct(q)*inv;if(hit>=0&&hit<=1&&hit<nearest)nearest=hit;}return Double.isFinite(nearest)?Optional.of(start.add(d.multiply(nearest))):Optional.empty();}
    public static Vec3d hotspot(int stage,Vec3d eye,net.minecraft.util.math.random.Random random){var tris=triangles(stage);for(int i=0;i<200;i++){var t=tris.get(random.nextInt(tris.size()));double u=.15+random.nextDouble()*.5,v=.15+random.nextDouble()*(.85-u);var point=t.a.add(t.b.subtract(t.a).multiply(u)).add(t.c.subtract(t.a).multiply(v));if(point.y<.35)continue;var visible=ray(stage,eye,point.add(point.subtract(eye).normalize().multiply(.06)));if(visible.isPresent()&&visible.get().squaredDistanceTo(point)<.01)return point.add(eye.subtract(point).normalize().multiply(.018));}return ray(stage,eye,new Vec3d(0,.8,0)).orElse(new Vec3d(0,.8,0));}
}
