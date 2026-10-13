package local.rustcraft.donor.building;

import local.rustcraft.build.*;
import net.minecraft.util.math.Vec3d;

/** Maps saved Rustiq ordinals/poses to the donor's native prefab pivots. */
public final class DonorConstruction {
    public static java.util.List<Geometry.Bounds> boxes(PieceKind k,Geometry.Pose p){
        var def=BuildingDefs.piece(index(k));return boxes(k,p,0,RoofShape.layoutMask(def,position(k,p),yaw(k,p),0,java.util.List.of()));
    }
    public static java.util.List<Geometry.Bounds> boxes(PieceKind k,Geometry.Pose p,int grade,long mask){
        var def=BuildingDefs.piece(index(k));var boxes=BuildingEntity.solidsAt(def,position(k,p),yaw(k,p),grade,mask,false);var out=new java.util.ArrayList<Geometry.Bounds>();
        for(var box:boxes){var bounds=box.bounds();double step=.10;int nx=(int)Math.ceil(bounds.getLengthX()/step),nz=(int)Math.ceil(bounds.getLengthZ()/step);
            for(int x=0;x<nx;x++)for(int z=0;z<nz;z++){double x0=bounds.minX+x*step,x1=Math.min(bounds.maxX,x0+step),z0=bounds.minZ+z*step,z1=Math.min(bounds.maxZ,z0+step);var cell=new net.minecraft.util.math.Box(x0,bounds.minY,z0,x1,bounds.maxY,z1);double top=box.topAt(cell),bottom=box.bottomAt(cell);if(Double.isFinite(top)&&Double.isFinite(bottom)&&top>bottom+1e-6)out.add(new Geometry.Bounds(x0,bottom,z0,x1,top,z1));}
        }return out;
    }
    public static void refreshShapes(net.minecraft.world.World world){
        for(var piece:java.util.List.copyOf(local.rustcraft.raid.BuildingIndex.all(world)))if(piece.kind.donorGeometry()){
            var def=BuildingDefs.piece(index(piece.kind));long mask=RoofShape.mask(world,def,position(piece.kind,piece.pose),yaw(piece.kind,piece.pose),piece.grade.ordinal(),BuildingEntity.of(world,piece));
            if(piece.sectionMask!=mask){piece.sectionMask=mask;local.rustcraft.Construction.reindex(world,piece);}
        }
    }
    public static java.util.List<Geometry.Pose> candidates(PieceKind child,PieceKind parent,Geometry.Pose pose,int rotation){
        var cd=BuildingDefs.piece(index(child));var pd=BuildingDefs.piece(index(parent));var q=new org.joml.Quaternionf().rotationY(yaw(parent,pose));var at=position(parent,pose);var out=new java.util.ArrayList<Geometry.Pose>();
        for(var female:pd.sockets)if(female.female&&!female.femaleDummy&&!female.neighbour){
            var point=q.transform(new org.joml.Vector3d(female.pos)).add(at.x,at.y,at.z);var turn=new org.joml.Quaternionf(q).mul(female.rot);
            if(female.male)turn.rotateX((float)Math.PI).rotateZ((float)Math.PI);
            for(var male:cd.sockets)if(male.male&&!male.maleDummy&&male.compatible(female))for(var ray:new org.joml.Vector3f[]{new org.joml.Vector3f(1,0,0),new org.joml.Vector3f(-1,0,0),new org.joml.Vector3f(0,0,1),new org.joml.Vector3f(0,0,-1)}){
                var placed=SocketPlacement.doPlacement(male,female,point,turn,ray,rotation*90);var result=pose(child,placed.pos(),placed.yaw());
                if(out.stream().noneMatch(p->new Vec3d(p.x(),p.y(),p.z()).squaredDistanceTo(new Vec3d(result.x(),result.y(),result.z()))<.0001&&Math.abs(Math.IEEEremainder(p.yaw()-result.yaw(),360))<.01))out.add(result);
            }
        }return out;
    }
    public static local.rustcraft.Construction.Placement target(net.minecraft.entity.player.PlayerEntity player,PieceKind kind,int rotation,float partialTick){
        var nativePlacement=SocketPlacement.compute(player,index(kind),rotation*90,partialTick);if(nativePlacement==null)return null;
        var result=pose(kind,nativePlacement.pos(),nativePlacement.yaw());var supports=new java.util.ArrayList<local.rustcraft.BuildPiece.Link>();
        for(var parent:local.rustcraft.raid.BuildingIndex.nearby(player.getWorld(),result,6))if(NativeSockets.matches(kind,result,parent.kind,parent.pose))supports.add(parent.link());
        return new local.rustcraft.Construction.Placement(kind,result,supports,nativePlacement.valid(),true);
    }
    public static String rejection(net.minecraft.world.World world,net.minecraft.entity.player.PlayerEntity player,local.rustcraft.Construction.Placement p){
        if(!p.socketValid())return "Неверная точка крепления или место занято";
        var def=BuildingDefs.piece(index(p.kind()));var pos=position(p.kind(),p.pose());var angle=yaw(p.kind(),p.pose());var proposed=new SocketPlacement.Placement(pos,angle,true);
        if(SocketPlacement.occupied(player,def,proposed)||!PlacementRules.spatial(world,def,pos,angle))return "Место занято";
        if(p.kind().isFoundation())return SocketPlacement.terrainOk(player,def,proposed)&&!SocketPlacement.overlapsBlocks(player,def,proposed)?null:"Фундаменту нужна свободная опора на землю";
        if(p.nativeAim()&&p.supports().stream().map(l->local.rustcraft.Construction.resolve(world,l)).filter(java.util.Objects::nonNull).map(b->BuildingEntity.of(world,b)).noneMatch(b->PlacementRules.visibleAttachment(world,player.getEyePos(),player.getRotationVec(1),def,pos,angle,b)))return "Нет доступной точки крепления";
        return null;
    }
    public static int index(PieceKind k){String nativeName=k.id.replace('_','.');for(int i=0;i<BuildingDefs.PIECES.length;i++)if(BuildingDefs.PIECES[i].equals(nativeName))return i;throw new IllegalArgumentException(k.id);}
    public static PieceKind kind(BuildingDefs.Piece def){for(var k:PieceKind.values())if(k.id.replace('_','.').equals(def.name))return k;throw new IllegalArgumentException(def.name);}
    public static Vec3d position(PieceKind k,Geometry.Pose p){return new Vec3d(p.x(),p.y()+(k.isFoundation()?1:0),p.z());}
    private static double offset(PieceKind k){return k.isWall()?90:k.isTriangle()?180:0;}
    public static float yaw(PieceKind k,Geometry.Pose p){return (float)Math.toRadians(offset(k)-p.yaw());}
    public static Geometry.Pose pose(PieceKind k,Vec3d p,float yaw){return new Geometry.Pose(p.x,p.y-(k.isFoundation()?1:0),p.z,offset(k)-Math.toDegrees(yaw));}
}
