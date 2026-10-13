package local.rustcraft.movement;

import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.*;

/** Metres/second at 20 simulation ticks, with a short jump and a bounded step onto a roof edge. */
public final class RustMovement {
    public static final double WALK=3.2,SPRINT=5.5,CROUCH=1.7,GRAVITY=.05;
    public static final float JUMP=.31f;
    public static Vec3d horizontal(Vec3d old,Vec3d input,float yaw,boolean ground,boolean sprint,boolean crouch){
        double length=Math.hypot(input.x,input.z),x=0,z=0;
        if(length>1e-4){double speed=(crouch?CROUCH:sprint?SPRINT:WALK)/20,rad=Math.toRadians(yaw);
            x=(input.x*Math.cos(rad)-input.z*Math.sin(rad))/length*speed;
            z=(input.z*Math.cos(rad)+input.x*Math.sin(rad))/length*speed;}
        double blend=ground?.75:.16;
        return new Vec3d(old.x+(x-old.x)*blend,old.y,old.z+(z-old.z)*blend);
    }
    public static double roofStep(PlayerEntity p,Vec3d motion,double launchY,int airborneTicks){
        if(airborneTicks<1||airborneTicks>18||p.isOnGround()||motion.y<-.12||motion.horizontalLengthSquared()<1e-5)return 0;
        var at=p.getBlockPos();var projected=p.getBoundingBox().offset(motion.x*1.5,0,motion.z*1.5);
        double best=Double.POSITIVE_INFINITY;
        var seen=new java.util.HashSet<java.util.UUID>();
        for(var pos:BlockPos.iterate(at.add(-1,-1,-1),at.add(1,2,1)))if(p.getWorld().getBlockEntity(pos) instanceof BuildPieceEntity be)for(var part:be.pieces){
            // Half walls are landing surfaces too; full walls never provide a jump assist.
            if(part.kind!=PieceKind.FLOOR&&part.kind!=PieceKind.TRIANGLE_FLOOR&&part.kind!=PieceKind.HALF_WALL||!seen.add(part.id))continue;
            double top=Geometry.top(part.kind,part.pose),dy=top-p.getY();
            if(dy<=0||dy>.55||top-launchY>1.60)continue;
            for(var b:Geometry.boxes(part.kind,part.pose))if(projected.maxX>b.x0()&&projected.minX<b.x1()&&projected.maxZ>b.z0()&&projected.minZ<b.z1()){
                if(p.getWorld().isSpaceEmpty(p,projected.offset(0,dy+.001,0)))best=Math.min(best,dy+.001);
            }
        }
        return Double.isFinite(best)?best:0;
    }
}
