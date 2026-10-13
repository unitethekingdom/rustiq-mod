package local.rustcraft.raid;

import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.survival.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Mounted deployables lose their support with the floor, including legacy bags without a saved link. */
public final class DeployableSupport {
    private static boolean mounted(RaidKind kind){return Furnaces.oven(kind)||kind==RaidKind.SLEEPING_BAG||kind==RaidKind.BARRICADE||kind==RaidKind.CUPBOARD||kind==RaidKind.BOX_SMALL||kind==RaidKind.BOX_LARGE;}
    public static BuildPiece beneath(World world,Vec3d position){
        return Construction.at(world,BlockPos.ofFloored(position.add(0,-.06,0))).stream()
            .filter(p->!p.kind.isWall()&&Math.abs(Geometry.top(p.kind,p.pose)-position.y)<.15&&Geometry.contains(Geometry.polygon(p.kind,p.pose),new Geometry.Point(position.x,position.z)))
            .findFirst().orElse(null);
    }
    public static void bind(RaidEntity e){var floor=beneath(e.getWorld(),e.getPos());if(floor!=null)e.building=floor.id;}
    private static void destroy(RaidEntity e){
        var owner=e.owner;boolean bag=e.kind()==RaidKind.SLEEPING_BAG;var w=(ServerWorld)e.getWorld();
        e.damageRust(e.health());
        var player=owner==null?null:w.getServer().getPlayerManager().getPlayer(owner);
        if(bag&&player!=null)Survival.sendMap(player,(int)player.getX(),(int)player.getZ(),1024,true);
    }
    public static void removed(ServerWorld world,BuildPiece floor){
        if(floor.kind.isWall()){
            for(var entity:world.getOtherEntities(null,new Box(floor.pose.x()-4,floor.pose.y()-1,floor.pose.z()-4,floor.pose.x()+4,floor.pose.y()+7,floor.pose.z()+4),e->e instanceof RaidEntity r&&r.kind()==RaidKind.LADDER&&floor.id.equals(r.building)))destroy((RaidEntity)entity);return;
        }
        double top=Geometry.top(floor.kind,floor.pose);
        var region=new Box(floor.pose.x()-4,top-.2,floor.pose.z()-4,floor.pose.x()+4,top+3,floor.pose.z()+4);
        for(var entity:world.getOtherEntities(null,region,e->e instanceof RaidEntity r&&mounted(r.kind())&&r.isAlive())){
            var e=(RaidEntity)entity;
            boolean above=Math.abs(e.getY()-top)<.15&&Geometry.contains(Geometry.polygon(floor.kind,floor.pose),new Geometry.Point(e.getX(),e.getZ()));
            if(!floor.id.equals(e.building)&&!above)continue;
            var alternative=beneath(world,e.getPos());
            if(alternative!=null){e.building=alternative.id;Survival.remember(e);}else destroy(e);
        }
    }
    /** Migrate old placements and catch support loss after a saved chunk reload; never load an anchor chunk. */
    public static boolean tick(RaidEntity e){
        if(e.getWorld().isClient||e.age<40||e.age%20!=0)return true;
        var floor=beneath(e.getWorld(),e.getPos());
        if(floor!=null){if(!floor.id.equals(e.building)){e.building=floor.id;Survival.remember(e);}return true;}
        if(e.building!=null&&e.getWorld().isChunkLoaded(e.getBlockPos().down())&&BuildingIndex.missing(e.getWorld(),e.building)){destroy(e);return false;}
        return true;
    }
}
