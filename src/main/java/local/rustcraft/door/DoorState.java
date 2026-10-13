package local.rustcraft.door;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import local.rustcraft.build.Geometry;
import net.minecraft.nbt.*;
import net.minecraft.util.math.Vec3d;
public final class DoorState {
    public enum Material { WOOD(200),METAL(250),ARMORED(1000);public final int health;Material(int h){health=h;} }
    public enum Lock { NONE,KEY,CODE }
    public Material material=Material.WOOD;
    public Lock lock=Lock.NONE;
    public UUID owner,id=UUID.randomUUID(),lockId=UUID.randomUUID();
    public int health=200;
    public double damageFraction;
    public double decayFraction;
    public int lockSide=1;
    public boolean open,locked,hasCode,doubleDoor;
    public String salt="",hash="";
    public Set<UUID> authorized=new HashSet<>();
    public long changedAt;
    public Geometry.Pose leaf(Geometry.Pose frame) {
        return leaf(frame,0);
    }
    public double width(){return doubleDoor?Geometry.DOUBLE_DOOR_WIDTH:Geometry.DOOR_WIDTH;}
    public double bottom(){return .10;}
    public double height(){return (doubleDoor?Geometry.DOUBLE_DOOR_HEIGHT:Geometry.DOOR_HEIGHT)-bottom();}
    public double leafWidth(){return width()/(doubleDoor?2:1);}
    public Geometry.Pose leaf(Geometry.Pose frame,int index) {
        double sign=index==0?1:-1;
        var hinge=frame.transform(new Geometry.Point(-sign*width()/2,0));
        double yaw=frame.yaw()+(open?sign*90:0);double rad=Math.toRadians(yaw);
        return new Geometry.Pose(hinge.x()+Math.cos(rad)*sign*leafWidth()/2,frame.y()+bottom(),hinge.z()+Math.sin(rad)*sign*leafWidth()/2,yaw);
    }
    public List<Geometry.Bounds> boxes(Geometry.Pose frame) {
        var out=new ArrayList<Geometry.Bounds>();double half=leafWidth()/2-.01;
        for(int i=0;i<(doubleDoor?2:1);i++){var p=leaf(frame,i);
            Geometry.raster(List.of(new Geometry.Point(-half,-.07),new Geometry.Point(half,-.07),new Geometry.Point(half,.07),new Geometry.Point(-half,.07)).stream().map(p::transform).toList(),p.y()+.01,p.y()+height()-.01,out);
        }
        if(doubleDoor){
            for(var region:new double[][]{{-1.35,-1.20,0,2.85},{1.20,1.35,0,2.85},{-1.20,1.20,2.20,2.85},{-1.20,1.20,0,.10}})
                Geometry.raster(List.of(new Geometry.Point(region[0],-.10),new Geometry.Point(region[1],-.10),new Geometry.Point(region[1],.10),new Geometry.Point(region[0],.10)).stream().map(frame::transform).toList(),frame.y()+region[2],frame.y()+region[3],out);
        }return out;
    }
    public boolean hit(Geometry.Pose frame,Vec3d point) { return boxes(frame).stream().anyMatch(b->point.x>=b.x0()-.025&&point.x<=b.x1()+.025&&point.y>=b.y0()-.025&&point.y<=b.y1()+.025&&point.z>=b.z0()-.025&&point.z<=b.z1()+.025); }
    private String digest(String code) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((salt+":"+code).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}
    }
    public void code(String code) { salt=UUID.randomUUID().toString();hash=digest(code);hasCode=true;authorized.clear();authorized.add(owner);locked=true; }
    public boolean accepts(String code) { return hasCode&&MessageDigest.isEqual(hash.getBytes(StandardCharsets.UTF_8),digest(code).getBytes(StandardCharsets.UTF_8)); }
    public NbtCompound nbt(boolean secrets) {
        var n=new NbtCompound();n.putUuid("id",id);n.putUuid("lockId",lockId);if(owner!=null)n.putUuid("owner",owner);
        n.putDouble("damageFraction",damageFraction);n.putDouble("decayFraction",decayFraction);n.putInt("material",material.ordinal());n.putInt("health",health);n.putInt("lock",lock.ordinal());n.putBoolean("open",open);n.putBoolean("locked",locked);n.putBoolean("hasCode",hasCode);n.putBoolean("doubleDoor",doubleDoor);n.putLong("changedAt",changedAt);
        n.putInt("lockSide",lockSide);
        if(secrets){n.putString("salt",salt);n.putString("hash",hash);}
        var a=new NbtList();for(var uuid:authorized)a.add(NbtHelper.fromUuid(uuid));n.put("authorized",a);return n;
    }
    public static DoorState read(NbtCompound n) {
        var d=new DoorState();d.id=n.getUuid("id");d.lockId=n.getUuid("lockId");d.owner=n.containsUuid("owner")?n.getUuid("owner"):null;
        d.lockSide=n.getInt("lockSide")==-1?-1:1;
        d.damageFraction=n.getDouble("damageFraction");d.decayFraction=n.getDouble("decayFraction");d.material=Material.values()[Math.clamp(n.getInt("material"),0,2)];d.health=Math.clamp(n.getInt("health"),0,d.material.health);d.lock=Lock.values()[Math.clamp(n.getInt("lock"),0,2)];d.open=n.getBoolean("open");d.doubleDoor=n.getBoolean("doubleDoor");d.locked=n.getBoolean("locked");d.hasCode=n.getBoolean("hasCode");d.changedAt=n.getLong("changedAt");d.salt=n.getString("salt");d.hash=n.getString("hash");
        for(var a:n.getList("authorized",NbtElement.INT_ARRAY_TYPE))d.authorized.add(NbtHelper.toUuid(a));return d;
    }
}
