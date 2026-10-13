package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.door.DoorState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
public final class RustMenuScene {
    static void create(ServerPlayerEntity p){
        var w=p.getServerWorld();
        for(var pos:net.minecraft.util.math.BlockPos.iterate(new net.minecraft.util.math.BlockPos(173,1,0),new net.minecraft.util.math.BlockPos(188,8,16)))if(w.getBlockState(pos).isOf(Rustcraft.PIECE))w.removeBlock(pos,false);
        for(var pos:net.minecraft.util.math.BlockPos.iterate(new net.minecraft.util.math.BlockPos(165,0,-4),new net.minecraft.util.math.BlockPos(195,0,25)))w.setBlockState(pos,Blocks.GRASS_BLOCK.getDefaultState());
        var floor=Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(180,1,6,0),List.of()),Grade.STONE);
        var door=Sandbox.add(p,new Construction.Placement(PieceKind.DOORWAY,new Geometry.Pose(180,2,4.5,0),List.of(floor.link())),Grade.STONE);
        var d=new DoorState();d.owner=p.getUuid();d.material=DoorState.Material.METAL;d.health=d.material.health;door.door=d;Construction.reindex(w,door);
        Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(178.5,2,6,90),List.of(floor.link())),Grade.STONE);
        var side=Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(181.5,2,6,90),List.of(floor.link())),Grade.METAL);
        Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(180,2,7.5,0),List.of(floor.link())),Grade.STONE);
        Sandbox.add(p,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(180,5,6,0),List.of(side.link())),Grade.METAL);
        for(int x:List.of(173,189)){
            for(int y=1;y<6;y++)w.setBlockState(new net.minecraft.util.math.BlockPos(x,y,10),Blocks.OAK_LOG.getDefaultState());
            for(var pos:net.minecraft.util.math.BlockPos.iterate(new net.minecraft.util.math.BlockPos(x-2,4,8),new net.minecraft.util.math.BlockPos(x+2,7,12)))if(w.getBlockState(pos).isAir())w.setBlockState(pos,Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.state.property.Properties.PERSISTENT,true));
        }
        p.teleport(w,185.5,2.5,.5,Set.of(),35,0);p.getAbilities().flying=true;p.sendAbilitiesUpdate();w.setTimeOfDay(11000);
    }
}
