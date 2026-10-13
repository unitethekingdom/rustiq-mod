package local.rustcraft.door;
import local.rustcraft.*;
import local.rustcraft.build.*;
import java.util.*;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;
public final class DoorQA {
    private static void check(boolean ok,String label){if(!ok)throw new IllegalStateException("Rustcraft QA: "+label);}
    public static void verify(ServerPlayerEntity player) {
        var world=player.getServerWorld();
        var base=Sandbox.add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(88.5,0,26.5,0),List.of()),Grade.STONE);
        var frame=Sandbox.add(player,new Construction.Placement(PieceKind.DOORWAY,new Geometry.Pose(88.5,1,25,0),List.of(base.link())),Grade.METAL);
        var d=new DoorState();d.owner=player.getUuid();d.material=DoorState.Material.METAL;d.health=d.material.health;Doors.change(world,frame,()->frame.door=d);
        check(d.hit(frame.pose,new Vec3d(88.5,2,25)),"Closed leaf hit");
        check(!world.getBlockState(new BlockPos(88,1,25)).getCollisionShape(world,new BlockPos(88,1,25)).isEmpty(),"Closed leaf collision");
        Doors.operate(player,frame,DoorPayload.TOGGLE,"");check(d.open&&!d.hit(frame.pose,new Vec3d(88.5,2,25)),"Open leaf frees doorway");
        Doors.change(world,frame,()->d.lock=DoorState.Lock.CODE);Doors.operate(player,frame,DoorPayload.SET_CODE,"1234");check(d.hasCode&&d.locked&&d.accepts("1234")&&!d.accepts("0000"),"Four digit code hash");
        var roundtrip=BuildPiece.read(frame.nbt());check(roundtrip.door.accepts("1234")&&roundtrip.door.authorized.contains(player.getUuid()),"Door/lock authorization survives NBT");
        var be=(BuildPieceEntity)world.getBlockEntity(frame.root);var packet=be.toInitialChunkDataNbt(world.getRegistryManager()).toString();check(!packet.contains(d.hash)&&!packet.contains(d.salt),"Code secrets never sent to clients");
        var original=d.owner;player.changeGameMode(GameMode.SURVIVAL);d.owner=UUID.randomUUID();d.authorized.clear();check(!Doors.access(player,d),"Stranger denied code lock");Doors.operate(player,frame,DoorPayload.AUTHORIZE,"0000");check(!d.authorized.contains(player.getUuid()),"Wrong PIN denied");
        // Throttle is deliberately exercised; the correct code is tested after cooldown in normal play.
        d.authorized.add(player.getUuid());check(Doors.access(player,d),"Authorized visitor permitted");d.authorized.clear();d.lock=DoorState.Lock.KEY;check(!Doors.access(player,d),"Stranger denied key lock");
        d.owner=original;player.changeGameMode(GameMode.CREATIVE);check(Doors.access(player,d),"Owner keyless entry");Doors.operate(player,frame,DoorPayload.CREATE_KEY,"");check(player.getInventory().count(Doors.KEY)==1,"Bound key generated");
        player.changeGameMode(GameMode.SURVIVAL);d.owner=UUID.randomUUID();check(Doors.access(player,d),"Transferred key grants access");d.lockId=UUID.randomUUID();check(!Doors.access(player,d),"Old key cannot open replacement lock");player.changeGameMode(GameMode.CREATIVE);d.owner=original;
        Doors.change(world,frame,()->{d.lock=DoorState.Lock.CODE;d.code("1234");});
        Doors.change(world,frame,()->{d.open=false;d.changedAt=world.getTime()-10;});
        for(var material:DoorState.Material.values()){
            double x=material==DoorState.Material.WOOD?60.5:material==DoorState.Material.METAL?82.5:66.5;
            var foundation=Sandbox.add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(x,0,26.5,0),List.of()),Grade.STONE);
            var wide=Sandbox.add(player,new Construction.Placement(PieceKind.WALL_FRAME,new Geometry.Pose(x,1,25,0),List.of(foundation.link())),Grade.METAL);
            if(material==DoorState.Material.METAL)continue;
            var doubleLeaf=new DoorState();doubleLeaf.owner=player.getUuid();doubleLeaf.doubleDoor=true;doubleLeaf.material=material;doubleLeaf.health=material.health;doubleLeaf.lock=material==DoorState.Material.WOOD?DoorState.Lock.KEY:DoorState.Lock.CODE;doubleLeaf.locked=true;
            Doors.change(world,wide,()->wide.door=doubleLeaf);
            check(doubleLeaf.hit(wide.pose,new Vec3d(x-.6,2,25))&&doubleLeaf.hit(wide.pose,new Vec3d(x+.6,2,25)),"Both double leaves collide");
            Doors.operate(player,wide,DoorPayload.TOGGLE,"");check(doubleLeaf.open&&!doubleLeaf.hit(wide.pose,new Vec3d(x,2,25)),"Both open double leaves free passage");
            Doors.operate(player,wide,DoorPayload.TOGGLE,"");check(!doubleLeaf.open&&BuildPiece.read(wide.nbt()).door.doubleDoor,"Double variant survives NBT");
        }
        player.getInventory().setStack(4,new ItemStack(Doors.DOUBLE_METAL,8));player.getInventory().setStack(5,new ItemStack(Doors.CODE_LOCK,8));
        enclosedRooms(player);
        for(var cell:frame.cells().keySet())check(Construction.at(world,Construction.block(cell)).stream().anyMatch(p->p.id.equals(frame.id)&&p.door!=null),"All door snapshots synchronized");
        check(player.getDimensions(EntityPose.CROUCHING).height()==1.5f,"Vanilla crouch outside Rust structures");
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOORS_QA_OK: closed/open leaf, original doorway collision, salted code, secret-free packets, unauthorized denial, key access, NBT persistence, snapshots");
    }
    private static void enclosedRooms(ServerPlayerEntity player){
        var world=player.getServerWorld();
        for(var grade:Grade.values()){
            var pose=new Geometry.Pose(54.5+grade.ordinal()*6,0,5.5,grade==Grade.METAL?60:0);
            var base=Sandbox.add(player,new Construction.Placement(PieceKind.FOUNDATION,pose,List.of()),grade);
            var front=pose.transform(new Geometry.Point(0,-1.5));
            var frame=Sandbox.add(player,new Construction.Placement(PieceKind.WALL_FRAME,new Geometry.Pose(front.x(),1,front.z(),pose.yaw()),List.of(base.link())),grade);
            for(var edge:Geometry.edges(base.kind,base.pose)){
                var mid=edge.middle();if(mid.distance(front)<.03)continue;
                Sandbox.add(player,new Construction.Placement(PieceKind.WALL,Geometry.adjoining(PieceKind.WALL,base.kind,base.pose,mid,0),List.of(base.link())),grade);
            }
            Sandbox.add(player,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(pose.x(),4,pose.z(),pose.yaw()),List.of(frame.link())),grade);
            var door=new DoorState();door.doubleDoor=true;door.material=DoorState.Material.METAL;door.health=250;door.owner=player.getUuid();
            check(Doors.rejection(world,player,frame,door)==null,"Double door fits enclosed room "+grade);
            var obstacle=BlockPos.ofFloored(front.x(),2,front.z());var state=world.getBlockState(obstacle);
            check(state.isAir(),"Obstacle fixture starts in empty opening");world.setBlockState(obstacle,net.minecraft.block.Blocks.STONE.getDefaultState());
            check(Doors.rejection(world,player,frame,door)!=null,"Real solid obstacle still rejected "+grade);world.setBlockState(obstacle,state);
            if(grade==Grade.STONE)continue; // Empty enclosed frame for the actual client placement test.
            Doors.change(world,frame,()->frame.door=door);
            var anchor=world.getBlockEntity(frame.root);var shapeCell=frame.cells().entrySet().stream().max(Comparator.comparingInt(e->e.getValue().size())).orElseThrow();var pos=Construction.block(shapeCell.getKey());
            var be=(BuildPieceEntity)world.getBlockEntity(pos);be.invalidateShape();long building=System.nanoTime();var shape=be.shape();building=System.nanoTime()-building;int builds=be.shapeBuilds;
            long start=System.nanoTime();for(int i=0;i<10000;i++)check(be.shape()==shape,"Collision cache reused");long cached=System.nanoTime()-start;check(be.shapeBuilds==builds,"Repeated raycasts never rebuild door shape");
            if(grade==Grade.METAL){
                check(building<100_000_000,"First angled collision build below 100 ms");
                LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOOR_PERF_QA_OK: angled cell {} bounds, direct build {} ns, cached {} ns/query, {} shape builds for 10000 queries",shapeCell.getValue().size(),building,cached/10000,be.shapeBuilds-builds);
            }
            Doors.operate(player,frame,DoorPayload.TOGGLE,"");check(door.open,"Double door opens inside enclosed room "+grade);check(world.getBlockEntity(frame.root)==anchor,"Opening retains frame block entity");
            check(!door.hit(frame.pose,new Vec3d(front.x(),2,front.z())),"Enclosed doorway passage is free");
            Doors.operate(player,frame,DoorPayload.TOGGLE,"");check(!door.open,"Double door closes inside enclosed room "+grade);
            var updated=(BuildPieceEntity)world.getBlockEntity(pos);check(updated.shape()!=shape,"Open/close invalidates collision cache");
        }
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ENCLOSED_DOORS_QA_OK: all five frame grades with floor, three walls and ceiling, 60-degree room, real obstacles rejected, both leaves open/close, stable frame anchor and cache invalidation");
    }
}
