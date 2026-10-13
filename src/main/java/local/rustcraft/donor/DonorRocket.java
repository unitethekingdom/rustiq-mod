package local.rustcraft.donor;

import local.rustcraft.Construction;
import local.rustcraft.raid.*;
import local.rustcraft.donor.building.BuildingCollision;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

/** Flight adapted from VADYM-RUST-MC RocketEntity; authoritative fixed 100 Hz steps. */
public final class DonorRocket {
    public static final double SPEED=18,GRAVITY=9.81*.25,DT=.01;
    public static void tick(RaidEntity rocket){
        var world=rocket.getWorld();if(!world.isClient&&rocket.fuse()<=0){Raids.explode((ServerWorld)world,RaidKind.ROCKET,rocket.getPos(),rocket.owner,null);rocket.discard();return;}
        if(!world.isClient)rocket.fuse(rocket.fuse()-1);
        for(int step=0;step<5;step++){
            var velocity=rocket.getVelocity().multiply(20).add(0,-GRAVITY*DT,0);rocket.setVelocity(velocity.multiply(.05));var from=rocket.getPos();var to=from.add(velocity.multiply(DT));
            if(world.isClient){rocket.setPosition(to);continue;}
            var block=world.raycast(new RaycastContext(from,to,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,rocket));var impact=block.getType()==HitResult.Type.MISS?to:block.getPos();double distance=from.distanceTo(impact);boolean hit=block.getType()!=HitResult.Type.MISS;java.util.UUID direct=null;
            var normal=hit?Vec3d.of(block.getSide().getVector()):velocity.normalize().negate();
            if(hit){var p=Construction.pick(world,block.getBlockPos(),impact);if(p!=null)direct=p.id;}
            var structure=BuildingCollision.raycast(world,from,to);var door=BuildingCollision.raycastDoors(world,from,to);
            if(structure!=null&&structure.distance()<distance){impact=structure.location();distance=structure.distance();direct=structure.block().piece.id;normal=structure.block().obb().normalAt(impact);hit=true;}
            if(door!=null&&door.distance()<distance){impact=door.location();distance=door.distance();normal=velocity.normalize().negate();direct=null;hit=true;}
            for(var entity:world.getOtherEntities(rocket,new Box(from,to).expand(.5),e->e.canHit()&&!e.isSpectator()&&(rocket.age>4||!e.getUuid().equals(rocket.owner)))){
                var collision=entity instanceof RaidEntity deployed&&deployed.kind().container()?local.rustcraft.survival.Survival.ray(deployed,from,to):entity.getBoundingBox().expand(.1).raycast(from,to);if(collision.isPresent()&&from.distanceTo(collision.get())<distance){impact=collision.get();distance=from.distanceTo(impact);direct=null;normal=velocity.normalize().negate();hit=true;}
            }
            rocket.setPosition(impact);
            if(hit){impact=impact.subtract(velocity.normalize().multiply(.1));rocket.setPosition(impact);Raids.explode((ServerWorld)world,RaidKind.ROCKET,impact,rocket.owner,direct,normal);rocket.discard();return;}
        }
        var v=rocket.getVelocity();rocket.setYaw((float)Math.toDegrees(Math.atan2(-v.x,v.z)));rocket.setPitch((float)Math.toDegrees(Math.atan2(-v.y,v.horizontalLength())));
    }
    /** Donor AimConeUtil cone; random values and aim state come from the server. */
    public static Vec3d cone(Vec3d dir,double degrees,net.minecraft.util.math.random.Random random){
        double cos=1-random.nextFloat()*(1-Math.cos(Math.toRadians(degrees)/2)),sin=Math.sqrt(1-cos*cos),phi=random.nextFloat()*Math.PI*2;var axis=Math.abs(dir.y)<.99?new Vec3d(0,1,0):new Vec3d(1,0,0);var x=dir.crossProduct(axis).normalize();var y=dir.crossProduct(x);
        return dir.multiply(cos).add(x.multiply(sin*Math.cos(phi))).add(y.multiply(sin*Math.sin(phi))).normalize();
    }
}
