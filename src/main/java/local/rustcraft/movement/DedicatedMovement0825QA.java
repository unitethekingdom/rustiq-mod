package local.rustcraft.movement;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.weapon.HeldActionGate;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class DedicatedMovement0825QA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext c){var profile=new GameProfile(UUID.randomUUID(),"Movement-25");var data=ConnectedClientData.createDefault(profile,false);var p=new ServerPlayerEntity(c.getWorld().getServer(),c.getWorld(),profile,data.syncedOptions());var conn=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(conn);c.getWorld().getServer().getPlayerManager().onPlayerConnect(conn,p,data);p.changeGameMode(GameMode.SURVIVAL);p.setNoGravity(true);return p;}
    private static Vec3d clear(TestContext c){var v=c.getAbsolute(new Vec3d(12,1,12));for(var b:BlockPos.iterate(BlockPos.ofFloored(v.add(-9,0,-9)),BlockPos.ofFloored(v.add(9,8,9))))c.getWorld().setBlockState(b,Blocks.AIR.getDefaultState());for(var b:BlockPos.iterate(BlockPos.ofFloored(v.add(-9,-1,-9)),BlockPos.ofFloored(v.add(9,-1,9))))c.getWorld().setBlockState(b,Blocks.STONE.getDefaultState());return v;}
    private static BuildPiece piece(TestContext c,PieceKind k,Geometry.Pose at,UUID owner){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,owner);Construction.install(c.getWorld(),b);return b;}
    private static void finish(TestContext c,ServerPlayerEntity p){c.getWorld().getServer().getPlayerManager().remove(p);c.complete();}
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=80,batchId="rustcraft.ledge0825")
    public void halfWallAndRoofAssistCannotClimbFullWallsOrPassObstacles(TestContext c){
        var v=clear(c);var p=player(c);var half=piece(c,PieceKind.HALF_WALL,new Geometry.Pose(v.x,v.y,v.z,0),p.getUuid());p.setPosition(v.add(0,1.08,.52));p.setOnGround(false);var motion=new Vec3d(0,.01,-.12);
        c.assertTrue(Math.abs(RustMovement.roofStep(p,motion,v.y,6)-.421)<.002,"bare half-wall is reachable at the short jump apex");
        c.assertTrue(RustMovement.roofStep(p,motion,v.y,100)==0,"walking or falling cannot trigger a climb");
        c.assertTrue(RustMovement.roofStep(p,motion,v.y+1,6)>0,"legal jump still works from a raised launch surface");
        c.getWorld().setBlockState(BlockPos.ofFloored(v.add(0,3,0)),Blocks.STONE.getDefaultState());c.assertTrue(RustMovement.roofStep(p,motion,v.y,6)==0,"overhead obstacle blocks the whole player body");c.getWorld().setBlockState(BlockPos.ofFloored(v.add(0,3,0)),Blocks.AIR.getDefaultState());
        Construction.remove(c.getWorld(),half);var full=piece(c,PieceKind.WALL,half.pose,p.getUuid());c.assertTrue(RustMovement.roofStep(p,motion,v.y,6)==0,"full wall is not climbable");Construction.remove(c.getWorld(),full);
        for(var k:List.of(PieceKind.FLOOR,PieceKind.TRIANGLE_FLOOR)){var roof=piece(c,k,new Geometry.Pose(v.x,v.y+1.5,v.z,0),p.getUuid());c.assertTrue(RustMovement.roofStep(p,motion,v.y,6)>0,"ceiling edge on half wall remains reachable: "+k);Construction.remove(c.getWorld(),roof);}
        finish(c,p);
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=80,batchId="rustcraft.hammer0825")
    public void managementDuringDrawRetainsOwnershipRangeAndStrikeGates(TestContext c){
        var v=clear(c);var p=player(c);var wall=piece(c,PieceKind.WALL,new Geometry.Pose(v.x,v.y,v.z,0),p.getUuid());p.teleport(c.getWorld(),v.x,v.y,v.z+2,Set.of(),180,0);p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));p.getInventory().setStack(1,new ItemStack(Blocks.COBBLESTONE.asItem(),64));
        c.assertTrue(!HeldActionGate.ready(p),"fresh hammer still has native draw animation");
        // Creative grants materials only; targeting/held hammer checks still apply.
        p.changeGameMode(GameMode.CREATIVE);Construction.action(p,new ActionPayload(ActionPayload.UPGRADE,Grade.STONE.ordinal(),wall.id));c.assertTrue(wall.grade==Grade.STONE,"upgrade works in the same draw tick");
        Construction.update(c.getWorld(),wall,Grade.STONE,350);Construction.action(p,new ActionPayload(ActionPayload.REPAIR,0,wall.id));c.assertTrue(wall.health==350,"repair strike still waits for draw");
        p.changeGameMode(GameMode.SURVIVAL);var foreign=piece(c,PieceKind.WALL,new Geometry.Pose(v.x+4,v.y,v.z,0),UUID.randomUUID());p.teleport(c.getWorld(),v.x+4,v.y,v.z+2,Set.of(),180,0);Construction.action(p,new ActionPayload(ActionPayload.DEMOLISH,0,foreign.id));c.assertTrue(Construction.nearby(c.getWorld(),foreign.pose,1).stream().anyMatch(b->b.id.equals(foreign.id)),"foreign wall cannot be demolished");
        p.teleport(c.getWorld(),v.x,v.y,v.z+10,Set.of(),180,0);Construction.action(p,new ActionPayload(ActionPayload.DEMOLISH,0,wall.id));c.assertTrue(Construction.nearby(c.getWorld(),wall.pose,1).stream().anyMatch(b->b.id.equals(wall.id)),"out-of-range management rejected");
        p.teleport(c.getWorld(),v.x,v.y,v.z+2,Set.of(),180,0);c.assertTrue(!HeldActionGate.ready(p),"still within draw");Construction.action(p,new ActionPayload(ActionPayload.DEMOLISH,0,wall.id));c.assertTrue(Construction.nearby(c.getWorld(),wall.pose,1).stream().noneMatch(b->b.id.equals(wall.id)),"owned wall demolished during draw");Construction.action(p,new ActionPayload(ActionPayload.DEMOLISH,0,wall.id));finish(c,p);
    }
}
