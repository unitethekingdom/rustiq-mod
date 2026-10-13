package local.rustcraft.team;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
public final class DedicatedTeamsQA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext c,String name,Vec3d at){var profile=new GameProfile(UUID.randomUUID(),name);var data=ConnectedClientData.createDefault(profile,false);var p=new ServerPlayerEntity(c.getWorld().getServer(),c.getWorld(),profile,data.syncedOptions());var conn=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(conn);c.getWorld().getServer().getPlayerManager().onPlayerConnect(conn,p,data);p.changeGameMode(GameMode.SURVIVAL);p.setNoGravity(true);p.setPosition(at);return p;}
    private static void aim(ServerPlayerEntity p,Vec3d at){var d=at.subtract(p.getEyePos());p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=120,batchId="rustiq.teams0829")
    public void authoritativeInvitesCoverPrivacyAndPersistence(TestContext c){var v=c.getAbsolute(new Vec3d(8.5,2,8.5));for(var at:BlockPos.iterate(BlockPos.ofFloored(v.add(-3,-1,-3)),BlockPos.ofFloored(v.add(8,5,10))))c.getWorld().setBlockState(at,Blocks.AIR.getDefaultState());var a=player(c,"Team-A",v);var b=player(c,"Team-B",v.add(0,0,4));var outsider=player(c,"Team-C",v.add(5,0,4));var state=TeamState.get(c.getWorld().getServer());var team=state.model.create(a.getUuid(),"Team-A");
        aim(a,b.getEyePos());c.assertTrue(Teams.canInvite(a,b),"visible nearby player can be invited");b.setPosition(v.add(0,0,8));c.assertTrue(!Teams.canInvite(a,b),"invitation range is server gated");b.setPosition(v.add(0,0,4));var obstacle=BlockPos.ofFloored(v.add(0,1,2));c.getWorld().setBlockState(obstacle,Blocks.STONE.getDefaultState());c.assertTrue(!Teams.canInvite(a,b),"invite cannot cross solid wall");c.getWorld().setBlockState(obstacle,Blocks.AIR.getDefaultState());
        c.assertTrue(!state.model.invite(b.getUuid(),outsider.getUuid()),"nonleader cannot invite");c.assertTrue(state.model.invite(a.getUuid(),b.getUuid()),"leader creates target invite");c.assertTrue(!state.model.accept(outsider.getUuid(),team.id,"Team-C"),"outsider cannot consume another player's invite");c.assertTrue(Teams.input(b,new TeamAction(TeamAction.ACCEPT,team.id)),"real accept action joins player");c.assertTrue(!Teams.input(b,new TeamAction(TeamAction.ACCEPT,team.id)),"duplicate accept is rejected");
        c.assertTrue(Teams.snapshot(a.getServer(),a.getUuid()).members().size()==2&&Teams.snapshot(a.getServer(),outsider.getUuid()).members().isEmpty(),"roster and coordinates are private to members");
        c.assertTrue(TeamChat.recipients(a).size()==2&&!TeamChat.recipients(a).contains(outsider)&&!TeamChat.input(outsider,"unauthorized"),"team chat excludes outsiders");
        var saved=state.writeNbt(new net.minecraft.nbt.NbtCompound(),c.getWorld().getRegistryManager());var restored=TeamState.read(saved,c.getWorld().getRegistryManager());c.assertTrue(restored.model.same(a.getUuid(),b.getUuid())&&restored.model.team(b.getUuid()).leader.equals(a.getUuid()),"membership and leader survive restart serialization");
        c.getWorld().getServer().setPvpEnabled(true);for(int i=0;i<65;i++)b.tick();b.setHealth(20);b.damage(b.getDamageSources().playerAttack(a),2);c.assertTrue(b.getHealth()<20,"team keeps friendly damage");c.assertTrue(!state.model.promote(b.getUuid(),a.getUuid()),"nonleader cannot promote");c.assertTrue(state.model.promote(a.getUuid(),b.getUuid()),"leader transfer succeeds");c.assertTrue(!state.model.kick(a.getUuid(),b.getUuid()),"old leader loses permissions");c.assertTrue(state.model.leave(b.getUuid())&&team.leader.equals(a.getUuid()),"leadership passes to oldest remaining member");state.model.leave(a.getUuid());state.markDirty();for(var p:List.of(a,b,outsider))c.getWorld().getServer().getPlayerManager().remove(p);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TEAMS_0829_SERVER_QA_OK");c.complete();
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=150,batchId="rustiq.component0829")
    public void componentBucketsPreserveConnectionsAndCacheInvalidation(TestContext c){var w=c.getWorld();var v=c.getAbsolute(new Vec3d(10,1,10));var parts=new ArrayList<BuildPiece>();for(int i=0;i<25;i++){var pose=new Geometry.Pose(v.x+i*3,v.y,v.z,0);var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(PieceKind.FOUNDATION,pose).keySet().iterator().next()),pose,PieceKind.FOUNDATION,null);w.getChunk(b.root);Construction.install(w,b);parts.add(b);}var separate=new BuildPiece(UUID.randomUUID(),BlockPos.ofFloored(v.add(120,0,0)),new Geometry.Pose(v.x+120,v.y,v.z,0),PieceKind.FOUNDATION,null);w.getChunk(separate.root);Construction.install(w,separate);
        c.assertTrue(BuildingIndex.component(w,parts.getFirst().id).size()==25,"chunk bucket traversal keeps whole long building and excludes separate grid");Construction.remove(w,parts.get(12));c.assertTrue(BuildingIndex.component(w,parts.getFirst().id).size()==12,"removal splits building component immediately");for(var p:parts)if(p!=parts.get(12))Construction.remove(w,p);Construction.remove(w,separate);c.complete();
    }
}
