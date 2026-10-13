package local.rustcraft.raid;

import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Fractional damage survives hits and saves; side is computed in the wall's frame. */
public final class BuildingDamage {
    public static boolean softSide(BuildPiece p,Vec3d source){
        if(!p.kind.isWall())return source.y<p.pose.y();
        double a=Math.toRadians(p.pose.yaw());
        return -(source.x-p.pose.x())*Math.sin(a)+(source.z-p.pose.z())*Math.cos(a)>0;
    }
    public static double melee(BuildPiece p,Vec3d source,double raw){
        boolean soft=softSide(p,source);
        return raw*switch(p.grade){case TWIG->10;case WOOD->soft?1:.5;case STONE->soft?.3:.02;case METAL->soft?.08:.005;case ARMORED->soft?.04:.002;};
    }
    public static double bullet(BuildPiece p,Vec3d source,double raw){
        return raw*switch(p.grade){case TWIG->1;case WOOD->softSide(p,source)?.25:.1;default->0;};
    }
    public static void hit(World world,BuildPiece p,double damage){
        if(world.isClient||damage<=0)return;
        p.damageFraction+=damage;int whole=(int)p.damageFraction;p.damageFraction-=whole;
        if(whole>0)Construction.damage(world,p,whole);
        else {if(world.getBlockEntity(p.root) instanceof BuildPieceEntity be)be.markDirty();}
    }
}
