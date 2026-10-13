package local.rustcraft.raid;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class RustDeployables {
    public static void register(){PayloadTypeRegistry.playC2S().register(DeployablePayload.ID,DeployablePayload.CODEC);ServerPlayNetworking.registerGlobalReceiver(DeployablePayload.ID,(a,c)->c.server().execute(()->place(c.player(),a.snap())));}
    public static Raids.CupboardPlacement placement(World w,PlayerEntity p,BlockHitResult hit,RaidKind k,boolean snap){
        if(k!=RaidKind.LADDER)return DeployablePlacement.target(w,p,hit,k,snap,0);
        if(hit.getType()!=HitResult.Type.BLOCK||hit.getSide().getAxis()==Direction.Axis.Y)return null;
        var wall=Construction.pick(w,hit.getBlockPos(),hit.getPos());float yaw=hit.getSide().asRotation();Vec3d normal=Vec3d.of(hit.getSide().getVector());
        if(wall!=null&&wall.kind.isWall()){double a=Math.toRadians(wall.pose.yaw()),nx=-Math.sin(a),nz=Math.cos(a),side=(p.getX()-wall.pose.x())*nx+(p.getZ()-wall.pose.z())*nz<0?-1:1;
            double along=Math.clamp((hit.getPos().x-wall.pose.x())*Math.cos(a)+(hit.getPos().z-wall.pose.z())*Math.sin(a),-1.15,1.15);
            return new Raids.CupboardPlacement(wall,new Vec3d(wall.pose.x()+along*Math.cos(a)+nx*side*(Geometry.THICKNESS/2+.075),Math.max(wall.pose.y(),hit.getPos().y-1.606),wall.pose.z()+along*Math.sin(a)+nz*side*(Geometry.THICKNESS/2+.075)),(float)(wall.pose.yaw()+(side>0?0:180)));
        }
        if(wall!=null)return null;
        return new Raids.CupboardPlacement(null,hit.getPos().add(normal.multiply(.075)).add(0,-1.606,0),yaw);
    }
    public static String rejection(World w,PlayerEntity p,RaidKind k,Raids.CupboardPlacement at){
        if(at==null)return k==RaidKind.LADDER?"Лестнице нужна стена":"Нужна опора на землю или перекрытие";
        if(k!=RaidKind.LADDER&&!Cupboards.canBuild(w,p,at.position()))return "Строительство запрещено шкафом";
        if(DeployablePlacement.blocked(w,p,k,at.position(),at.yaw()))return "Мешает препятствие";
        if(k==RaidKind.LADDER){if(!ladderAttached(w,p,at.position(),at.yaw()))return "Лестнице нужна стена";}
        else if(!DeployablePlacement.supported(w,p,k,at.position(),at.yaw()))return k==RaidKind.FURNACE_LARGE?"Большая печь ставится на землю":"Нужна опора под печью";
        return null;
    }
    public static boolean ladderAttached(World w,PlayerEntity p,Vec3d at,float yaw){double a=Math.toRadians(yaw);var normal=new Vec3d(-Math.sin(a),0,Math.cos(a));for(double y:new double[]{.3,1.6,2.9}){var start=at.add(0,y,0);var h=w.raycast(new RaycastContext(start,start.subtract(normal.multiply(.3)),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(h.getType()!=HitResult.Type.BLOCK)return false;}return true;}
    public static void place(ServerPlayerEntity p,boolean snap){
        var s=p.getMainHandStack();var k=Furnaces.kind(s);if(k==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;
        var w=p.getServerWorld();var h=p.raycast(p.getBlockInteractionRange(),1,false);if(!(h instanceof BlockHitResult hit)||h.getType()!=HitResult.Type.BLOCK)return;
        var at=placement(w,p,hit,k,snap);var reason=rejection(w,p,k,at);if(reason!=null){p.sendMessage(Text.literal(reason),true);return;}if(!w.canPlayerModifyAt(p,hit.getBlockPos()))return;
        var e=new RaidEntity(Raids.ENTITY,w);e.kind(k);e.owner=p.getUuid();e.building=at.support()==null?null:at.support().id;e.setPosition(at.position());e.setYaw(at.yaw());e.health(DeployablePickup.condition(s,k.maxHealth()));e.setBoundingBox(DeployablePlacement.bounds(k,e.getPos(),e.getYaw()));if(!w.spawnEntity(e))return;if(!p.isCreative())s.decrement(1);p.getInventory().markDirty();if(Furnaces.oven(k))Raids.sound(w,e.getPos(),Furnaces.sound(k,"deploy"),1);else RustSounds.play(w,e.getBlockPos(),"build.place");
    }
    public static RaidEntity ladder(PlayerEntity p){return p.getWorld().getOtherEntities(p,p.getBoundingBox().expand(.3,0,.3),e->e instanceof RaidEntity r&&r.kind()==RaidKind.LADDER&&r.isAlive()).stream().map(e->(RaidEntity)e).filter(e->{
        double a=Math.toRadians(e.getYaw()),dx=p.getX()-e.getX(),dz=p.getZ()-e.getZ();
        double along=dx*Math.cos(a)+dz*Math.sin(a),normal=-dx*Math.sin(a)+dz*Math.cos(a),radius=p.getWidth()/2;
        return Math.abs(along)<.2875+radius&&Math.abs(normal)<.062+radius+.18&&p.getY()<e.getY()+3.213&&p.getBoundingBox().maxY>e.getY();
    }).min(java.util.Comparator.comparingDouble(p::squaredDistanceTo)).orElse(null);}
    public static void tickLadder(RaidEntity e){e.setBoundingBox(DeployablePlacement.bounds(e.kind(),e.getPos(),e.getYaw()));if(!e.getWorld().isClient&&e.age>40&&e.age%20==0&&e.building!=null&&BuildingIndex.missing(e.getWorld(),e.building))e.damageRust(e.health());}
}
