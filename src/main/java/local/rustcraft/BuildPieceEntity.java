package local.rustcraft;

import local.rustcraft.build.*;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.*;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class BuildPieceEntity extends BlockEntity {
    public final List<BuildPiece> pieces=new ArrayList<>();
    private boolean refreshDoorGeometry;
    private boolean migrateLegacy;
    private boolean repairSavedCells;
    private net.minecraft.util.shape.VoxelShape shape;
    public int shapeBuilds;
    public void invalidateShape(){shape=null;}
    /** Immutable between block-entity updates; raycasts and movement reuse this union. */
    public net.minecraft.util.shape.VoxelShape shape(){
        if(shape==null){
            var bounds=new ArrayList<Geometry.Bounds>();shapeBuilds++;
            var pos=getPos();var cell=new Geometry.Cell(pos.getX(),pos.getY(),pos.getZ());
            for(var piece:pieces){
                var root=world==null?null:Construction.resolve(world,piece.link());
                boolean same=root!=null&&root.pose.equals(piece.pose)&&root.kind==piece.kind&&(root.door==null?piece.door==null:piece.door!=null&&root.door.open==piece.door.open&&root.door.doubleDoor==piece.door.doubleDoor);
                bounds.addAll((same?root:piece).cells().getOrDefault(cell,List.of()));
            }
            shape=CollisionShape.of(bounds,pos);
        }return shape;
    }
    public BuildPieceEntity(BlockPos pos,BlockState state) { super(Rustcraft.PIECE_ENTITY,pos,state); }
    public static void clientTick(World world,BlockPos pos,BlockState state,BuildPieceEntity be){
        for(var piece:be.pieces)if(piece.isAnchor(pos))local.rustcraft.raid.BuildingIndex.remember(world,piece);
    }
    public BuildPiece get(UUID id) { return pieces.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null); }
    @Override protected void writeNbt(NbtCompound nbt,RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt,registries);var list=new NbtList();for(var piece:pieces)list.add(piece.nbt());nbt.put("pieces",list);nbt.putInt("geometryVersion",4);
    }
    @Override protected void readNbt(NbtCompound nbt,RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt,registries);pieces.clear();invalidateShape();
        if(nbt.contains("pieces",NbtElement.LIST_TYPE)) {
            var list=nbt.getList("pieces",NbtElement.COMPOUND_TYPE);for(int i=0;i<list.size();i++)pieces.add(BuildPiece.read(list.getCompound(i)));
        } else if(nbt.contains("anchor")) {
            BlockPos anchor=BlockPos.fromLong(nbt.getLong("anchor"));
            var kind=PieceKind.values()[Math.clamp(nbt.getInt("kind"),0,PieceKind.values().length-1)];int rotation=Math.floorMod(nbt.getInt("rotation"),4);
            double x=anchor.getX()+1.5,z=anchor.getZ()+1.5,y=anchor.getY(),yaw=rotation*90;
            if(kind.isWall()) {
                x=anchor.getX()+switch(rotation) { case 1,3 -> .5;case 2 -> -.5;default -> 1.5; };
                z=anchor.getZ()+switch(rotation) { case 1 -> 1.5;case 2 -> .875;case 3 -> -.5;default -> .125; };
            } else {
                if(rotation==1||rotation==2)x-=2;if(rotation==2||rotation==3)z-=2;
                if(!kind.isFoundation())y+=.25;if(kind.isTriangle())z-=1.5;
            }
            UUID id=UUID.nameUUIDFromBytes(("rustcraft-legacy:"+anchor.asLong()).getBytes(StandardCharsets.UTF_8));
            var piece=new BuildPiece(id,anchor,new Geometry.Pose(x,y,z,yaw),kind,nbt.containsUuid("owner")?nbt.getUuid("owner"):null);
            piece.grade=Grade.values()[Math.clamp(nbt.getInt("grade"),0,Grade.values().length-1)];piece.health=nbt.getInt("health");piece.legacy=true;pieces.add(piece);
        }
        refreshDoorGeometry=nbt.getInt("geometryVersion")==2&&pieces.stream().anyMatch(p->p.door!=null||p.kind==PieceKind.DOORWAY);
        migrateLegacy=pieces.stream().anyMatch(p->p.legacy);
        repairSavedCells=true;
    }
    public static void tick(World world,BlockPos pos,BlockState state,BuildPieceEntity be) {
        for(var piece:be.pieces)if(piece.isAnchor(pos))local.rustcraft.raid.BuildingIndex.remember(world,piece);
        if(world.isClient)return;
        if(be.refreshDoorGeometry){be.refreshDoorGeometry=false;for(var piece:new ArrayList<>(be.pieces))if(!piece.legacy&&piece.isAnchor(pos)&&(piece.door!=null||piece.kind==PieceKind.DOORWAY))Construction.reindex(world,piece);}
        if(be.migrateLegacy){for(var piece:new ArrayList<>(be.pieces))if(piece.legacy&&piece.isAnchor(pos))Construction.migrate(world,piece);be.migrateLegacy=be.pieces.stream().anyMatch(p->p.legacy);}
        if(be.repairSavedCells){
            be.repairSavedCells=false;
            for(var piece:new ArrayList<>(be.pieces))if(!piece.legacy){
                if(piece.isAnchor(pos)){if(!Construction.repairCells(world,piece))be.repairSavedCells=true;}
                else if(world.isChunkLoaded(piece.root)&&Construction.resolve(world,piece.link())==null)Construction.remove(world,piece);
            }
        }
    }
    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) { var n=createNbt(registries);for(var entry:n.getList("pieces",NbtElement.COMPOUND_TYPE)) { var p=(NbtCompound)entry;if(p.contains("door")){var d=p.getCompound("door");d.remove("salt");d.remove("hash");} }return n; }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
