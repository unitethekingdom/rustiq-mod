package local.rustcraft.donor.building;

import local.rustcraft.BuildPiece;
import local.rustcraft.build.Geometry;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.*;

/** Adapter over Rustiq's persisted server-owned building anchors. */
public final class BuildingEntity {
    private static final Map<World,Map<UUID,BuildingEntity>> CACHE=Collections.synchronizedMap(new WeakHashMap<>());
    public final World world;public BuildPiece piece;
    private BuildingEntity(World w,BuildPiece p){world=w;piece=p;}
    public static BuildingEntity of(World w,BuildPiece p){var map=CACHE.computeIfAbsent(w,k->new HashMap<>());var b=map.computeIfAbsent(p.id,k->new BuildingEntity(w,p));b.piece=p;return b;}
    public static void clear(World world){CACHE.remove(world);}
    public static void forget(World world,UUID id){var map=CACHE.get(world);if(map!=null)map.remove(id);}
    public World getWorld(){return world;}
    public BuildingDefs.Piece def(){return BuildingDefs.piece(piece());}
    public int piece(){return DonorConstruction.index(piece.kind);}
    public int grade(){return piece.grade.ordinal();}
    public float yawRad(){return DonorConstruction.yaw(piece.kind,piece.pose);}
    public Vec3d position(){return DonorConstruction.position(piece.kind,piece.pose);}
    public double getX(){return position().x;}public double getY(){return position().y;}public double getZ(){return position().z;}
    public Box getBoundingBox(){return obb().bounds();}
    public int getId(){return piece.id.hashCode();}
    public boolean isRemoved(){return local.rustcraft.Construction.resolve(world,piece.link())==null;}
    public Obb obb(){return obbAt(def(),position(),yawRad());}
    public static Obb obbAt(BuildingDefs.Piece def,Vec3d pos,float yaw){return Obb.at(new org.joml.Vector3f[]{def.boundsCenter,def.boundsExtents},pos,yaw);}
    public List<Obb> placementSolids(){
        return placementSolids(null);
    }
    public List<Obb> placementSolids(RoofShape.Candidate proposed){
        // Old anchors use their persisted collision frame. Native decorative collider columns
        // can protrude across a shared triangle edge; they must not displace that saved frame.
        if(!piece.kind.donorGeometry())return Geometry.boxes(piece.kind,piece.pose).stream().map(b->new Obb(new Vec3d((b.x0()+b.x1())/2,(b.y0()+b.y1())/2,(b.z0()+b.z1())/2),(b.x1()-b.x0())/2,(b.y1()-b.y0())/2,(b.z1()-b.z0())/2,0)).toList();
        return placementSolidsAt(def(),position(),yawRad(),grade(),proposed==null?RoofShape.mask(this):RoofShape.mask(world,def(),position(),yawRad(),grade(),this,proposed));
    }
    public List<Obb> solids(){return solidsAt(def(),position(),yawRad(),grade(),RoofShape.mask(this),false);}
    public static List<Obb> placementSolidsAt(BuildingDefs.Piece def,Vec3d pos,float yaw,int grade,long mask){return solidsAt(def,pos,yaw,grade,mask,true);}
    public static List<Obb> solidsAt(BuildingDefs.Piece def,Vec3d pos,float yaw){return solidsAt(def.colliders,pos,yaw);}
    public static List<Obb> solidsAt(BuildingDefs.Piece def,Vec3d pos,float yaw,int grade,long mask,boolean placement){
        var sections=def.grades[grade].sections;if(sections.isEmpty())return solidsAt(def,pos,yaw);var out=new ArrayList<Obb>();
        for(int i=0;i<sections.size();i++)if((mask&(1L<<i))!=0)out.addAll(solidsAt(placement?sections.get(i).placementColliders:sections.get(i).colliders,pos,yaw));return out;
    }
    private static List<Obb> solidsAt(List<org.joml.Vector3f[]> boxes,Vec3d pos,float yaw){return boxes.stream().map(b->Obb.at(b,pos,yaw)).toList();}
}
