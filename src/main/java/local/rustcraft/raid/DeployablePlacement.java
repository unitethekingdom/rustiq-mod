package local.rustcraft.raid;

import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.survival.Survival;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** One placement calculation for ghosts and server actions, using each item's footprint. */
public final class DeployablePlacement {
    public record Size(double width,double depth,double height){}
    public static Size size(RaidKind kind){return switch(kind){
        case FURNACE->new Size(.996,1.036,1.601);
        case FURNACE_LARGE->new Size(4.322,4.326,5.6);
        case LADDER->new Size(.575,.124,3.213);
        case CUPBOARD->new Size(1.12,.90,1.90);
        case BOX_SMALL->new Size(.969,.744,.553);
        case BOX_LARGE->new Size(1.872,1.052,.790);
        case SLEEPING_BAG->new Size(1.096*Survival.BAG_SCALE,1.836*Survival.BAG_SCALE,.355*Survival.BAG_SCALE);
        case BARRICADE->new Size(1.963,.674,2.613);
        default->throw new IllegalArgumentException("Not a deployable: "+kind);
    };}
    public static Box bounds(RaidKind kind,Vec3d at,float yaw){
        var s=size(kind);double a=Math.toRadians(yaw),x=(Math.abs(Math.cos(a))*s.width+Math.abs(Math.sin(a))*s.depth)/2,z=(Math.abs(Math.sin(a))*s.width+Math.abs(Math.cos(a))*s.depth)/2;
        return new Box(at.x-x,at.y,at.z-z,at.x+x,at.y+s.height,at.z+z);
    }
    /** Narrow phase uses the rotated footprint; its broad AABB is not a solid item. */
    public static java.util.List<Box> collision(RaidKind kind,Vec3d at,float yaw){
        if(Furnaces.oven(kind))return NativeDeployableCollision.boxes(kind,at,yaw);var s=size(kind);var pose=new Geometry.Pose(at.x,at.y,at.z,yaw);var out=new java.util.ArrayList<Geometry.Bounds>();
        Geometry.raster(java.util.List.of(new Geometry.Point(-s.width/2,-s.depth/2),new Geometry.Point(s.width/2,-s.depth/2),new Geometry.Point(s.width/2,s.depth/2),new Geometry.Point(-s.width/2,s.depth/2)).stream().map(pose::transform).toList(),at.y,at.y+s.height,out);
        return out.stream().map(Construction::box).toList();
    }
    public static boolean blocked(World w,PlayerEntity player,RaidKind kind,Vec3d at,float yaw){
        var broad=bounds(kind,at,yaw);if(!w.getWorldBorder().contains(broad))return true;
        var boxes=collision(kind,at,yaw).stream().map(b->b.contract(Math.min(.012,(b.maxX-b.minX)/4),.004,Math.min(.012,(b.maxZ-b.minZ)/4))).toList();
        for(var b:boxes){if(kind==RaidKind.FURNACE_LARGE&&b.maxY<=at.y+.025)continue;var above=kind==RaidKind.FURNACE_LARGE?new Box(b.minX,Math.max(b.minY,at.y+.025),b.minZ,b.maxX,b.maxY,b.maxZ):b;if(w.getBlockCollisions(player,above).iterator().hasNext())return true;}
        for(var e:w.getOtherEntities(player,broad,DeployablePlacement::obstacle)){
            var other=e instanceof RaidEntity r&&(r.kind()==RaidKind.CUPBOARD||eligibleSize(r.kind()))?collision(((RaidEntity)e).kind(),e.getPos(),e.getYaw()):java.util.List.of(e.getBoundingBox());
            if(boxes.stream().anyMatch(b->other.stream().anyMatch(b::intersects)))return true;
        }return false;
    }
    private static boolean eligibleSize(RaidKind k){return Furnaces.oven(k)||k==RaidKind.LADDER||k==RaidKind.BOX_SMALL||k==RaidKind.BOX_LARGE||k==RaidKind.SLEEPING_BAG||k==RaidKind.BARRICADE;}
    public static Raids.CupboardPlacement target(World w,PlayerEntity player,BlockHitResult hit,RaidKind kind,boolean snap,int rotation){
        if(hit.getType()!=HitResult.Type.BLOCK)return null;
        Vec3d point=hit.getPos();float yaw=Math.round(player.getYaw()/90)*90+180+(rotation&3)*90;
        var all=BuildingIndex.all(w);var size=size(kind);
        if(snap){
            BuildPiece wall=null;double closest=1.25;
            for(var p:all){
                if(!p.kind.isWall()||p.kind==PieceKind.DOORWAY||p.kind==PieceKind.WALL_FRAME||point.y<p.pose.y()-.1||point.y>Geometry.top(p.kind,p.pose)+.1)continue;
                double a=Math.toRadians(p.pose.yaw()),dx=point.x-p.pose.x(),dz=point.z-p.pose.z();
                double along=dx*Math.cos(a)+dz*Math.sin(a),distance=Math.abs(-dx*Math.sin(a)+dz*Math.cos(a));
                if(Math.abs(along)<=1.5&&distance<closest){wall=p;closest=distance;}
            }
            if(wall!=null){
                double a=Math.toRadians(wall.pose.yaw()),nx=-Math.sin(a),nz=Math.cos(a),margin=Geometry.THICKNESS/2+.035;
                double along=Math.clamp((point.x-wall.pose.x())*Math.cos(a)+(point.z-wall.pose.z())*Math.sin(a),-1.5+size.width/2+.035,1.5-size.width/2-.035);
                double side=(player.getX()-wall.pose.x())*nx+(player.getZ()-wall.pose.z())*nz<0?-1:1;
                double offset=size.depth/2+margin;
                point=new Vec3d(wall.pose.x()+Math.cos(a)*along+nx*side*offset,point.y,wall.pose.z()+Math.sin(a)*along+nz*side*offset);
                yaw=(float)(wall.pose.yaw()+(side>0?180:0));
            }
        }
        BuildPiece support=null;double top=-Double.MAX_VALUE;
        for(var p:all)if(!p.kind.isWall()&&Geometry.top(p.kind,p.pose)<=point.y+.12&&Geometry.top(p.kind,p.pose)>=point.y-3.1&&Geometry.top(p.kind,p.pose)>top&&Geometry.contains(Geometry.polygon(p.kind,p.pose),new Geometry.Point(point.x,point.z))){support=p;top=Geometry.top(p.kind,p.pose);}
        if(support!=null)return new Raids.CupboardPlacement(support,new Vec3d(point.x,top+.012,point.z),yaw);
        if(kind==RaidKind.CUPBOARD)return null;
        var floor=w.raycast(new RaycastContext(point.add(0,.08,0),point.add(0,-3.1,0),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
        return floor.getType()==HitResult.Type.BLOCK&&floor.getSide()==Direction.UP?new Raids.CupboardPlacement(null,floor.getPos().add(0,.012,0),yaw):null;
    }
    public static boolean supported(World w,PlayerEntity player,RaidKind kind,Vec3d at,float yaw){
        var s=size(kind);double a=Math.toRadians(yaw);
        // Check the centre and all four inset corners; no floating boxes/bags over a triangle tip.
        for(double[] q:new double[][]{{0,0},{-s.width/2+.055,-s.depth/2+.055},{-s.width/2+.055,s.depth/2-.055},{s.width/2-.055,-s.depth/2+.055},{s.width/2-.055,s.depth/2-.055}}){
            var start=at.add(q[0]*Math.cos(a)-q[1]*Math.sin(a),.08,q[0]*Math.sin(a)+q[1]*Math.cos(a));
            var hit=w.raycast(new RaycastContext(start,start.add(0,-.20,0),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
            if(hit.getType()!=HitResult.Type.BLOCK||hit.getSide()!=Direction.UP)return false;
            if((kind==RaidKind.BARRICADE||kind==RaidKind.FURNACE_LARGE)&&w.getBlockEntity(hit.getBlockPos()) instanceof BuildPieceEntity)return false;
        }return true;
    }
    public static boolean obstacle(net.minecraft.entity.Entity e){
        if(!e.isAlive()||e.isSpectator())return false;
        if(e instanceof RaidEntity r&&(r.kind()==RaidKind.CORPSE||r.kind()==RaidKind.LOOT_BAG))return false;
        return e instanceof net.minecraft.entity.LivingEntity||e instanceof RaidEntity||e.isCollidable();
    }
}
