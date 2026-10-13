package local.rustcraft.donor.building;

import java.util.*;
import local.rustcraft.raid.BuildingIndex;
import local.rustcraft.build.Geometry;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Shared lookup and ray bridge; does not load chunks or trust client entities. */
public final class BuildingCollision {
    public static List<BuildingEntity> blocksNear(World world,Box area){
        var c=area.getCenter();int radius=(int)Math.ceil(Math.max(area.getLengthX(),area.getLengthZ())*.5)+4;
        return BuildingIndex.nearby(world,new Geometry.Pose(c.x,c.y,c.z,0),radius).stream().map(p->BuildingEntity.of(world,p)).filter(b->b.getBoundingBox().intersects(area)).toList();
    }
    public record Hit(BuildingEntity block,Vec3d location,double distance){}
    public record DoorHit(Vec3d location,double distance){}
    public static Hit raycast(World w,Vec3d from,Vec3d to){Hit result=null;double length=from.distanceTo(to);if(length<1e-8)return null;var dir=to.subtract(from).multiply(1/length);
        for(var b:blocksNear(w,new Box(from,to).expand(.01)))for(var box:b.placementSolids()){double t=box.raycast(from,dir,length);if(t>=0&&(result==null||t<result.distance))result=new Hit(b,from.add(dir.multiply(t)),t);}return result;
    }
    public static DoorHit raycastDoors(World w,Vec3d from,Vec3d to){DoorHit result=null;for(var b:blocksNear(w,new Box(from,to).expand(.5)))if(b.piece.door!=null)for(var box:b.piece.door.boxes(b.piece.pose)){var hit=new Box(box.x0(),box.y0(),box.z0(),box.x1(),box.y1(),box.z1()).raycast(from,to);if(hit.isPresent()){double d=from.distanceTo(hit.get());if(result==null||d<result.distance)result=new DoorHit(hit.get(),d);}}return result;}
}
