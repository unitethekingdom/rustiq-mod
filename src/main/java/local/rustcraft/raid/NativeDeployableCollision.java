package local.rustcraft.raid;
import java.util.*;
import com.google.gson.*;
import java.io.*;
import net.minecraft.util.math.*;
/** Native convex collider meshes sampled vertically, retaining the large oven's archways. */
public final class NativeDeployableCollision {
    private record Key(RaidKind kind,Vec3d at,float yaw){}
    private static final Map<RaidKind,List<Box>> templates=new EnumMap<>(RaidKind.class);
    private static final Map<Key,List<Box>> cache=new LinkedHashMap<>(256,.75f,true){protected boolean removeEldestEntry(Map.Entry<Key,List<Box>> e){return size()>256;}};
    private static List<Box> load(RaidKind k){return templates.computeIfAbsent(k,key->{try(var r=new InputStreamReader(Objects.requireNonNull(NativeDeployableCollision.class.getResourceAsStream("/assets/rustcraft/rust/"+key.id+"-collision.json")),java.nio.charset.StandardCharsets.UTF_8)){
        var result=new ArrayList<Box>();for(var row:JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("boxes")){var b=row.getAsJsonArray();result.add(new Box(b.get(0).getAsDouble(),b.get(1).getAsDouble(),b.get(2).getAsDouble(),b.get(3).getAsDouble(),b.get(4).getAsDouble(),b.get(5).getAsDouble()));}return List.copyOf(result);
    }catch(Exception e){throw new IllegalStateException("Native collider "+key,e);}});}
    public static synchronized List<Box> boxes(RaidKind k,Vec3d at,float yaw){return cache.computeIfAbsent(new Key(k,at,yaw),key->{double a=Math.toRadians(yaw),c=Math.cos(a),s=Math.sin(a);var out=new ArrayList<Box>();for(var b:load(k)){
        double x0=Double.POSITIVE_INFINITY,z0=x0,x1=-x0,z1=-x0;for(double x:new double[]{b.minX,b.maxX})for(double z:new double[]{b.minZ,b.maxZ}){double xx=at.x+x*c-z*s,zz=at.z+x*s+z*c;x0=Math.min(x0,xx);x1=Math.max(x1,xx);z0=Math.min(z0,zz);z1=Math.max(z1,zz);}out.add(new Box(x0,at.y+b.minY,z0,x1,at.y+b.maxY,z1));}return List.copyOf(out);});}
}
