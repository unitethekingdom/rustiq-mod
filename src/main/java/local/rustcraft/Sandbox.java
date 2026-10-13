package local.rustcraft;

import local.rustcraft.build.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import java.util.*;
import org.slf4j.LoggerFactory;

/** Only initializes its own named sandbox; QA uses a separate run directory. */
public final class Sandbox {
    private record Saved(UUID owner,Grade grade,int health,net.minecraft.nbt.NbtCompound door) {}
    private static final Map<UUID,Saved> migrationBefore=new HashMap<>();
    private static net.minecraft.server.world.ServerWorld migrationWorld;
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server) -> {
            String name=server.getSaveProperties().getLevelName();
            if(Boolean.getBoolean("rustcraft.smoke"))LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_QA_JOIN: singleplayer {} name {}",server.isSingleplayer(),name);
            if(!server.isSingleplayer()||!(name.equals("Rustcraft Sandbox")||name.equals("Rustcraft QA v2")))return;
            server.execute(() -> {
                if(Boolean.getBoolean("rustcraft.migrationSmoke")) {
                    migrationWorld=handler.player.getServerWorld();
                    for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)migrationWorld.getChunk(x,z);
                    for(var piece:loadedPieces(migrationWorld).values())migrationBefore.put(piece.id,new Saved(piece.owner,piece.grade,piece.health,piece.door==null?null:piece.door.nbt(true)));
                    require(!migrationBefore.isEmpty(),"Copied world contains pieces");
                }
                setup(handler.player,name.equals("Rustcraft QA v2"));
            });
        });
    }
    private static void setup(ServerPlayerEntity player,boolean qa) {
        var world=player.getServerWorld();
        boolean fresh=!world.getBlockState(new BlockPos(-5,-2,-5)).isOf(Blocks.BEDROCK)&&!world.getBlockState(new BlockPos(-4,-1,-4)).isOf(Blocks.STONE);
        if(fresh||qa) {
            player.changeGameMode(GameMode.CREATIVE);player.getAbilities().flying=true;player.sendAbilitiesUpdate();
            if(qa)for(var pos:BlockPos.iterate(new BlockPos(-6,0,-6),new BlockPos(90,15,30)))if(world.getBlockState(pos).isOf(Rustcraft.PIECE))world.removeBlock(pos,false);
            for(var pos:BlockPos.iterate(new BlockPos(-5,-1,-5),new BlockPos(90,-1,30)))world.setBlockState(pos,Blocks.STONE.getDefaultState());
            world.setBlockState(new BlockPos(-5,-2,-5),Blocks.BEDROCK.getDefaultState());
            player.teleport(world,12,7,17,Set.of(),180,22);
            int x=0;
            for(var grade:Grade.values()) {
                var foundation=add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(x+1.5,0,1.5,0),List.of()),grade);
                add(player,wall(foundation,0),grade);
                add(player,new Construction.Placement(PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(x+1.5,0,7,0),List.of()),grade);
                x+=5;
            }
            if(fresh) { player.getInventory().offerOrDrop(new ItemStack(Rustcraft.PLAN));player.getInventory().offerOrDrop(new ItemStack(Rustcraft.HAMMER)); }
        }
        world.setTimeOfDay(6000);
        if(qa){player.getInventory().clear();verify(player);}
        Construction.select(player,new SelectionPayload(PieceKind.FOUNDATION.ordinal(),0,Grade.WOOD.ordinal()));
    }
    public static BuildPiece add(ServerPlayerEntity player,Construction.Placement placement,Grade grade) {
        var world=player.getServerWorld();String reason=Construction.rejection(world,player,placement);
        require(reason==null,"Placement "+placement.kind()+" "+placement.pose()+": "+reason);
        require(Construction.placeAt(world,player,placement).isAccepted(),"Installation "+placement.kind());
        var first=Construction.block(Construction.cells(placement).keySet().iterator().next());
        var piece=Construction.at(world,first).stream().filter(p -> p.kind==placement.kind()&&p.pose.equals(placement.pose())).findFirst().orElseThrow();
        Construction.update(world,piece,grade,grade.maxHealth);return piece;
    }
    private static Construction.Placement wall(BuildPiece foundation,int edge) {
        var hit=Geometry.edges(foundation.kind,foundation.pose).get(edge).middle();
        return new Construction.Placement(PieceKind.WALL,Geometry.adjoining(PieceKind.WALL,foundation.kind,foundation.pose,hit,0),List.of(foundation.link()));
    }
    private static void verify(ServerPlayerEntity player) {
        var world=player.getServerWorld();
        var root=add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(41.5,0,1.5,270),List.of()),Grade.STONE);
        require(Construction.anchor(world,new BlockPos(42,0,2)).id.equals(root.id),"Rotated cells resolve root");
        require(Construction.rejection(world,player,new Construction.Placement(root.kind,root.pose,List.of()))!=null,"Duplicate blocked");
        require(Construction.rejection(world,player,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(60,20,0,0),List.of()))!=null,"Unsupported floor blocked");
        for(var ceiling:new PieceKind[]{PieceKind.FLOOR,PieceKind.TRIANGLE_FLOOR})for(int flip=0;flip<4;flip++){
            var placement=new Construction.Placement(ceiling,Geometry.adjoining(ceiling,root.kind,root.pose,Geometry.edges(root.kind,root.pose).getFirst().middle(),flip),List.of(root.link()));
            require(Construction.rejection(world,player,placement)!=null,"Ceiling cannot attach directly to foundation, kind "+ceiling+" flip "+flip);
        }
        var walls=new ArrayList<BuildPiece>();for(int i=0;i<4;i++)walls.add(add(player,wall(root,i),Grade.METAL));
        var shared=walls.get(0).cells().keySet().stream().filter(c -> walls.get(1).cells().containsKey(c)).findFirst().orElseThrow();
        var be=(BuildPieceEntity)world.getBlockEntity(Construction.block(shared));
        require(be.pieces.size()==2,"Corner preserves both walls");
        var collision=be.getCachedState().getCollisionShape(world,be.getPos());
        double occupied=collision.getBoundingBoxes().stream().mapToDouble(b -> b.getLengthX()*b.getLengthY()*b.getLengthZ()).sum();
        require(occupied<.99,"Shared corner collision is not a full grid cube");
        var restored=new BuildPieceEntity(be.getPos(),be.getCachedState());restored.read(be.createNbt(world.getRegistryManager()),world.getRegistryManager());
        require(restored.pieces.size()==2&&restored.get(walls.get(0).id).owner.equals(player.getUuid()),"Composite NBT roundtrip");
        var roof=add(player,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(41.5,4,1.5,90),walls.stream().map(BuildPiece::link).toList()),Grade.WOOD);
        require(roof.pose.y()==Geometry.top(walls.getFirst().kind,walls.getFirst().pose),"Floor flush with wall top");
        var upper=add(player,new Construction.Placement(PieceKind.HALF_WALL,new Geometry.Pose(41.5,4,0,0),List.of(roof.link())),Grade.WOOD);
        require(Geometry.top(upper.kind,upper.pose)==5.5,"Half wall height");
        var halfBase=add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(30.5,0,14.5,0),List.of()),Grade.WOOD);
        var half=add(player,new Construction.Placement(PieceKind.HALF_WALL,new Geometry.Pose(30.5,1,13,0),List.of(halfBase.link())),Grade.WOOD);
        add(player,wall(halfBase,1),Grade.STONE);
        var halfRoof=add(player,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(30.5,2.5,14.5,0),List.of(half.link())),Grade.WOOD);
        require(Construction.rotate(world,player,half).isAccepted()&&half.pose.yaw()==180,"Half wall flip preserves adjacent roof");
        var halfTarget=Construction.target(world,new BlockHitResult(new Vec3d(30.5,1.8,13),Direction.SOUTH,new BlockPos(30,1,13),false),PieceKind.FLOOR,0);
        require(Math.abs(halfTarget.pose().z()-14.5)<.001&&halfTarget.pose().y()==2.5,"Half-wall roof socket remains inside after flip");
        Construction.destroy(world,half);require(Construction.resolve(world,halfRoof.link())!=null,"Half-height roof keeps full-wall support after original support removed");
        // Recreate the half wall for the live jump test.
        add(player,new Construction.Placement(PieceKind.HALF_WALL,new Geometry.Pose(30.5,1,13,0),List.of(halfBase.link())),Grade.WOOD);
        local.rustcraft.door.DoorQA.verify(player);
        var triPose=Geometry.adjoining(PieceKind.TRIANGLE_FOUNDATION,root.kind,root.pose,new Geometry.Point(43,1.5),0);
        var tri=add(player,new Construction.Placement(PieceKind.TRIANGLE_FOUNDATION,triPose,List.of()),Grade.ARMORED);
        var sloping=Geometry.edges(tri.kind,tri.pose).get(1).middle();
        var attached=add(player,new Construction.Placement(PieceKind.TRIANGLE_FOUNDATION,Geometry.adjoining(PieceKind.TRIANGLE_FOUNDATION,tri.kind,tri.pose,sloping,0),List.of()),Grade.TWIG);
        require(!Geometry.intersects(tri.kind,tri.pose,attached.kind,attached.pose),"Sixty degree triangle socket");
        for(var pos:BlockPos.iterate(new BlockPos(235,0,115),new BlockPos(245,8,125)))if(world.getBlockState(pos).isOf(Rustcraft.PIECE))world.removeBlock(pos,false);
        for(var pos:BlockPos.iterate(new BlockPos(235,-1,115),new BlockPos(245,-1,125)))world.setBlockState(pos,Blocks.STONE.getDefaultState());
        for(int angle:new int[]{0,60,90,180,270}){
            var checkBase=add(player,new Construction.Placement(PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(240,0,120,angle),List.of()),Grade.TWIG);
            var added=new ArrayList<BuildPiece>();
            for(var edge:Geometry.edges(checkBase.kind,checkBase.pose)){
                var a=Geometry.adjoining(PieceKind.WALL,checkBase.kind,checkBase.pose,edge.middle(),0);
                var b=Geometry.adjoining(PieceKind.WALL,checkBase.kind,checkBase.pose,edge.middle(),1);
                require(Math.abs(a.x()-b.x())<.001&&Math.abs(a.z()-b.z())<.001,"Wall flip keeps hovered triangle edge");
                var placement=new Construction.Placement(PieceKind.WALL,b,List.of(checkBase.link()));
                require(Construction.rejection(world,player,placement)==null,"Triangle wall with adjacent corners, yaw "+angle);
                added.add(add(player,placement,Grade.TWIG));
            }
            for(var piece:added)Construction.destroy(world,piece);Construction.destroy(world,checkBase);
        }
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_BUILD_SOCKETS_QA_OK: square/triangle ceilings cannot attach to foundations; all three triangle walls place with adjacent corners at five rotations and preserve edge when flipped");
        for(int r=0;r<4;r++) {
            var hit=new BlockHitResult(new Vec3d(55.2+r*5,-.0,10.2),Direction.UP,new BlockPos(55+r*5,-1,10),false);
            var predicted=Construction.target(world,hit,PieceKind.FOUNDATION,r);
            var actual=add(player,predicted,Grade.values()[r]);
            require(actual.pose.equals(predicted.pose()),"Preview and placed pose "+r);
            var before=actual.pose;Construction.update(world,actual,Grade.ARMORED,Grade.ARMORED.maxHealth);require(before.equals(actual.pose),"Upgrade preserves socket");
        }
        var openingsBase=add(player,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(70.5,0,1.5,0),List.of()),Grade.STONE);
        var doorway=add(player,new Construction.Placement(PieceKind.DOORWAY,new Geometry.Pose(70.5,1,0,0),List.of(openingsBase.link())),Grade.STONE);
        var doorCell=new BlockPos(70,1,0);var doorShape=world.getBlockState(doorCell).getCollisionShape(world,doorCell);
        require(doorShape.isEmpty(),"Door opening has no phantom grid collision");
        Construction.damage(world,doorway,1);require(doorway.health==Grade.STONE.maxHealth-1,"Damage synchronizes health");
        Construction.select(player,new SelectionPayload(PieceKind.DOORWAY.ordinal(),0,Grade.ARMORED.ordinal()));
        require(Construction.hammer(world,player,new BlockPos(69,1,0),new Vec3d(69.5,1.5,0)).isAccepted()&&doorway.grade==Grade.ARMORED,"Hammer picks and upgrades correct piece");
        Construction.destroy(world,walls.getFirst());require(Construction.resolve(world,walls.get(1).link())!=null,"Destroy keeps shared corner neighbor");
        Construction.destroy(world,root);require(Construction.resolve(world,roof.link())!=null&&Construction.resolve(world,tri.link())!=null,"Alternate adjacent foundation keeps connected wall and roof");
        Construction.destroy(world,tri);require(Construction.resolve(world,roof.link())==null&&Construction.resolve(world,upper.link())==null,"Unsupported descendants removed after all physical supports lost");
        // Reproduce a previous-version foundation and wall using the old saved schema.
        var legacyRoot=new BlockPos(50,0,20);
        var old=new net.minecraft.nbt.NbtCompound();old.putLong("anchor",legacyRoot.asLong());old.putInt("kind",PieceKind.FOUNDATION.ordinal());old.putInt("rotation",0);old.putInt("grade",Grade.METAL.ordinal());old.putInt("health",321);old.putUuid("owner",player.getUuid());
        for(var pos:BlockPos.iterate(legacyRoot,legacyRoot.add(2,0,2))) {
            world.setBlockState(pos,Rustcraft.PIECE.getDefaultState());((BuildPieceEntity)world.getBlockEntity(pos)).read(old,world.getRegistryManager());
        }
        var legacy=Construction.anchor(world,legacyRoot);Construction.migrate(world,legacy);
        require(!legacy.legacy&&legacy.grade==Grade.METAL&&legacy.health==321&&legacy.owner.equals(player.getUuid()),"Legacy metadata migration");
        old.putLong("anchor",legacyRoot.up().asLong());old.putInt("kind",PieceKind.WALL.ordinal());old.putInt("health",200);
        for(var pos:BlockPos.iterate(legacyRoot.up(),legacyRoot.add(2,3,0))) {
            world.setBlockState(pos,Rustcraft.PIECE.getDefaultState());((BuildPieceEntity)world.getBlockEntity(pos)).read(old,world.getRegistryManager());
        }
        var legacyWall=Construction.anchor(world,legacyRoot.up());Construction.migrate(world,legacyWall);
        require(!legacyWall.legacy&&legacyWall.pose.z()==20&&legacyWall.pose.y()==1&&legacyWall.supports.getFirst().id().equals(legacy.id),"Legacy wall aligns to foundation socket");
        Construction.destroy(world,legacy);require(Construction.resolve(world,legacyWall.link())==null,"Migrated support cascade");
        player.changeGameMode(GameMode.SURVIVAL);player.getInventory().clear();player.getInventory().offerOrDrop(new ItemStack(Rustcraft.WOOD,49));
        var paid=new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(80.5,0,10.5,180),List.of());
        require(!Construction.placeAt(world,player,paid).isAccepted()&&player.getInventory().count(Rustcraft.WOOD)==49,"Failed placement costs nothing");
        player.getInventory().offerOrDrop(new ItemStack(Rustcraft.WOOD,1));require(Construction.placeAt(world,player,paid).isAccepted()&&player.getInventory().count(Rustcraft.WOOD)==0,"Exact wood cost");
        player.changeGameMode(GameMode.CREATIVE);player.getAbilities().flying=true;player.sendAbilitiesUpdate();
        player.getInventory().offerOrDrop(new ItemStack(Rustcraft.PLAN));player.getInventory().offerOrDrop(new ItemStack(Rustcraft.HAMMER));
        player.getInventory().selectedSlot=0;
        player.teleport(world,12,7,17,Set.of(),180,22);
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_QA_OK: rotations, shared corners, floor height, triangle sockets, NBT, openings, damage, hammer upgrade, cascade removal, legacy migration, resource transaction");
    }
    private static void require(boolean condition,String label) { if(!condition)throw new IllegalStateException("Rustcraft QA: "+label); }
    private static Map<UUID,BuildPiece> loadedPieces(net.minecraft.server.world.ServerWorld world) {
        var pieces=new HashMap<UUID,BuildPiece>();
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++) {
            if(!world.isChunkLoaded(new BlockPos(x*16,0,z*16)))continue;
            var chunk=world.getChunk(x,z);
            for(var pos:new ArrayList<>(chunk.getBlockEntityPositions()))if(chunk.getBlockEntity(pos) instanceof BuildPieceEntity be)for(var p:be.pieces)if(p.isAnchor(be.getPos()))pieces.put(p.id,p);
        }
        return pieces;
    }
    public static void verifyMigratedWorld() {
        var after=loadedPieces(migrationWorld);
        require(after.values().stream().noneMatch(p -> p.legacy),"All loaded saved pieces migrated");
        for(var entry:migrationBefore.entrySet()) {
            var p=after.get(entry.getKey());var old=entry.getValue();
            require(p!=null&&!p.legacy,"Real saved piece migrated "+entry.getKey());
            require(Objects.equals(old.owner,p.owner)&&old.grade==p.grade&&old.health==p.health,"Real saved metadata retained");
            require(old.door==null?p.door==null:p.door!=null&&old.door.equals(p.door.nbt(true)),"Saved doors, lock ownership, authorization and PIN hashes retained");
            for(var cell:p.cells().keySet())require(Construction.at(migrationWorld,Construction.block(cell)).stream().anyMatch(q -> q.id.equals(p.id)&&q.pose.equals(p.pose)),"Real saved collision cells rebuilt: "+p.id+" "+p.kind+" root="+p.root+" missing="+cell+" pose="+p.pose+" state="+migrationWorld.getBlockState(Construction.block(cell)));
        }
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_MIGRATION_QA_OK: {} actual saved pieces before, {} after; owners, grades, health and collision cells preserved",migrationBefore.size(),after.size());
    }
}
