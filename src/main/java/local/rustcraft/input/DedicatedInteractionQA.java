package local.rustcraft.input;

import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.door.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

public final class DedicatedInteractionQA implements FabricGameTest {
    private static BuildPiece piece(TestContext c,PieceKind kind,Vec3d relative,Grade grade,ServerPlayerEntity p){
        var at=c.getAbsolute(relative);var pose=new Geometry.Pose(at.x,at.y,at.z,0);var root=Geometry.cells(kind,pose).keySet().iterator().next();
        var b=new BuildPiece(UUID.randomUUID(),Construction.block(root),pose,kind,p.getUuid());b.grade=grade;b.health=grade.maxHealth;Construction.install(c.getWorld(),b);return b;
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=100,batchId="rustcraft.interactions")
    public void doorInventoryAndUpkeep(TestContext c){
        var w=c.getWorld();var profile=new GameProfile(UUID.randomUUID(),"Interaction-QA");var data=ConnectedClientData.createDefault(profile,false);
        var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);p.changeGameMode(GameMode.SURVIVAL);
        var box=new RaidEntity(Raids.ENTITY,w);box.kind(RaidKind.BOX_SMALL);box.setPosition(c.getAbsolute(new Vec3d(5,1,5)));w.spawnEntity(box);p.teleport(w,box.getX(),box.getY(),box.getZ()+1,Set.of(),0,0);
        var h=new StorageScreenHandler(801,p.getInventory(),box);p.currentScreenHandler=h;p.getInventory().setStack(9,new ItemStack(Rustcraft.WOOD,77));
        InventoryTransfer.input(p,new InventoryTransfer.Request(801,18,InventoryTransfer.SINGLE));InventoryTransfer.input(p,new InventoryTransfer.Request(801,18,InventoryTransfer.SINGLE));
        c.assertTrue(box.isEmpty()&&p.getInventory().getStack(9).getCount()==77,"ordinary RMB cannot bypass delay, including repeated requests");
        c.runAtTick(5,()->{
            c.assertTrue(box.getStack(0).getCount()==77&&p.getInventory().getStack(9).isEmpty()&&h.getCursorStack().isEmpty(),"delayed RMB moves entire stack once");
            p.getInventory().setStack(10,new ItemStack(Rustcraft.STONES,43));InventoryTransfer.input(p,new InventoryTransfer.Request(801,19,InventoryTransfer.START));InventoryTransfer.input(p,new InventoryTransfer.Request(801,19,InventoryTransfer.START));InventoryTransfer.input(p,new InventoryTransfer.Request(801,19,InventoryTransfer.FINISH));
            c.assertTrue(p.getInventory().getStack(10).getCount()==43,"early finish cannot bypass hover delay");
        });
        c.runAtTick(12,()->{
            c.assertTrue(p.getInventory().getStack(10).isEmpty()&&box.getStack(1).getCount()==43,"server finishes after four simulation ticks");InventoryTransfer.input(p,new InventoryTransfer.Request(801,19,InventoryTransfer.FINISH));c.assertTrue(box.getStack(1).getCount()==43,"repeat finish cannot duplicate items");
            p.getInventory().setStack(11,new ItemStack(Rustcraft.METAL,9));InventoryTransfer.input(p,new InventoryTransfer.Request(801,20,InventoryTransfer.START));p.currentScreenHandler=p.playerScreenHandler;InventoryTransfer.input(p,new InventoryTransfer.Request(801,20,InventoryTransfer.FINISH));c.assertTrue(p.getInventory().getStack(11).getCount()==9,"closed/mismatched container rejects transfer");
            for(boolean doubled:new boolean[]{false,true})for(var material:DoorState.Material.values()){
                var frame=piece(c,doubled?PieceKind.WALL_FRAME:PieceKind.DOORWAY,new Vec3d(10+material.ordinal()*5,1,doubled?20:14),Grade.STONE,p);var d=new DoorState();d.owner=p.getUuid();d.doubleDoor=doubled;d.material=material;d.health=material.health;Doors.change(w,frame,()->frame.door=d);
                p.teleport(w,frame.pose.x(),frame.pose.y(),frame.pose.z()+.38,Set.of(),180,0);c.assertTrue(Doors.target(w,p)!=null&&Doors.target(w,p).id.equals(frame.id),"closed door targeted while touching it");Doors.action(p,new DoorPayload(frame.id,DoorPayload.TOGGLE,""));c.assertTrue(d.open,"player does not block opening "+material+" doubled="+doubled);
                var leaf=d.leaf(frame.pose);p.teleport(w,leaf.x()+.38,frame.pose.y(),leaf.z(),Set.of(),90,0);c.assertTrue(Doors.target(w,p)!=null&&Doors.target(w,p).id.equals(frame.id),"open leaf targeted at contact distance");Doors.action(p,new DoorPayload(frame.id,DoorPayload.TOGGLE,""));c.assertTrue(!d.open,"door closes beside player");
            }
            var base=piece(c,PieceKind.FOUNDATION,new Vec3d(4,1,28),Grade.WOOD,p);var tc=new RaidEntity(Raids.ENTITY,w);tc.kind(RaidKind.CUPBOARD);tc.building=base.id;tc.setPosition(base.pose.x(),base.pose.y()+1.01,base.pose.z());tc.setStack(0,new ItemStack(Rustcraft.WOOD,1000));tc.setStack(1,new ItemStack(Rustcraft.STONES,1000));w.spawnEntity(tc);Cupboards.remember(tc);Cupboards.update(tc);
            int woodCost=tc.dailyCost[0];tc.lastUpkeepTick=w.getTime()-Cupboards.DAY;Construction.update(w,base,Grade.STONE,500);Cupboards.update(tc);c.assertTrue(Cupboards.count(tc,0)==1000-woodCost&&Cupboards.count(tc,1)==1000,"upgrade never bills new stone cost for a past day");
            var saved=new RaidEntity(Raids.ENTITY,w);saved.readNbt(tc.writeNbt(new net.minecraft.nbt.NbtCompound()));c.assertTrue(Arrays.equals(saved.dailyCost,tc.dailyCost),"upkeep rates survive reload");
            tc.building=UUID.randomUUID();Cupboards.invalidate(w);c.assertTrue(Cupboards.pieces(tc).stream().anyMatch(x->x.id.equals(base.id)),"saved stale support id recovers beneath cupboard");base.decayLastTick=w.getTime()-3600*20;Cupboards.tick(w);c.assertTrue(base.health==500,"stocked cupboard protects its connected building");
            var exposed=piece(c,PieceKind.FOUNDATION,new Vec3d(20,1,28),Grade.WOOD,p);exposed.decayLastTick=w.getTime()-3600*20;Cupboards.tick(w);c.assertTrue(exposed.health>=166&&exposed.health<=167,"unprotected wood loses one third in an hour, not in a Minecraft day; hp="+exposed.health);
            h.onClosed(p);w.getServer().getPlayerManager().remove(p);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0811_SERVER_QA_OK: close doors, whole-stack transfer, timed/repeated/stale hover requests, persisted non-retroactive upkeep, stocked protection and hourly decay");c.complete();
        });
    }
}
