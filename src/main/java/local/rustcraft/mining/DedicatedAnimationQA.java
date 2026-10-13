package local.rustcraft.mining;

import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Real native-contact damage and full recovery gating against a separate server player. */
public final class DedicatedAnimationQA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext c,String name,Vec3d offset){
        var w=c.getWorld();var profile=new GameProfile(UUID.randomUUID(),name);var data=ConnectedClientData.createDefault(profile,false);var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);p.changeGameMode(GameMode.SURVIVAL);p.setNoGravity(true);p.getHungerManager().setFoodLevel(6);var at=c.getAbsolute(offset);p.teleport(w,at.x,at.y,at.z,Set.of(),0,8);return p;
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=1500,batchId="rustcraft.animations")
    public void toolsHitAtNativeContact(TestContext c){
        var w=c.getWorld();w.getServer().setPvpEnabled(true);var p=player(c,"Swing-QA",new Vec3d(3,3,3));var q=player(c,"Swing-target",new Vec3d(3,3,4.2));
        int tick=80;
        for(var tool:ToolType.values()){
            var stack=new ItemStack(Mining.tool(tool));int equip=tick,fire=tick+HeldActionGate.ticks(stack)+2;
            int first=AnimationPace.ticks(tool.id,"fire2"),second=AnimationPace.ticks(tool.id,"fire");
            int firstContact=AnimationPace.contactTicks(tool.id,"fire2"),secondContact=AnimationPace.contactTicks(tool.id,"fire");
            c.runAtTick(equip,()->{q.setHealth(20);p.getInventory().setStack(0,stack);p.getInventory().selectedSlot=0;Mining.input(p,MiningPayload.ATTACK);Mining.input(p,MiningPayload.ATTACK);c.assertTrue(!HeldActionGate.ready(p),"deploy blocks repeated attack "+tool);});
            c.runAtTick(fire-2,()->c.assertTrue(q.getHealth()==20,"no hit during deploy "+tool+" hp="+q.getHealth()+" age="+q.age));
            c.runAtTick(fire,()->{c.assertTrue(HeldActionGate.ready(p),"deploy ends before accepted swing "+tool);Mining.input(p,MiningPayload.ATTACK);Mining.input(p,MiningPayload.ATTACK);c.assertTrue(!HeldActionGate.ready(p),"accepted swing locks held action "+tool);});
            c.runAtTick(fire+firstContact-1,()->{for(int i=0;i<10;i++){Mining.input(p,MiningPayload.EQUIP);Mining.input(p,MiningPayload.ATTACK);}c.assertTrue(q.getHealth()==20,"no damage before native contact under repeated packets "+tool);});
            c.runAtTick(fire+firstContact,()->{Mining.input(p,MiningPayload.ATTACK);c.assertTrue(Math.abs(q.getHealth()-(20-tool.damage/5f))<.01,"one damage exactly at native Strike, including packet before server tick "+tool);});
            c.runAtTick(fire+first-1,()->{Mining.input(p,MiningPayload.ATTACK);c.assertTrue(!HeldActionGate.ready(p),"recovery still blocks the next strike "+tool);c.assertTrue(Math.abs(q.getHealth()-(20-tool.damage/5f))<.01,"repeated requests during recovery cause no extra damage "+tool);});
            c.runAtTick(fire+first,()->{c.assertTrue(HeldActionGate.ready(p),"unlocks at native end "+tool);Mining.input(p,MiningPayload.ATTACK);c.assertTrue(Math.abs(q.getHealth()-(20-tool.damage/5f))<.01,"first damage exactly when strike completes, including packet before server tick "+tool);Mining.input(p,MiningPayload.ATTACK);});
            c.runAtTick(fire+first+secondContact+2,()->c.assertTrue(Math.abs(q.getHealth()-(20-2*tool.damage/5f))<.01,"next alternating native contact damages once "+tool));
            tick=fire+first+Math.max(second,17)+3;
        }
        int cancelEquip=tick,cancelFire=tick+70,cancelEnd=cancelFire+AnimationPace.ticks("metal_pickaxe","fire2")+2;
        c.runAtTick(cancelEquip,()->{q.setHealth(20);p.getInventory().setStack(0,new ItemStack(Mining.tool(ToolType.METAL_PICKAXE)));p.getInventory().selectedSlot=0;});
        c.runAtTick(cancelFire,()->Mining.input(p,MiningPayload.ATTACK));c.runAtTick(cancelFire+5,()->p.getInventory().selectedSlot=1);c.runAtTick(cancelFire+8,()->p.getInventory().selectedSlot=0);c.runAtTick(cancelEnd,()->c.assertTrue(q.getHealth()==20,"switching away cancels the pending hit even when the tool is selected again"));
        int finish=cancelEnd+2;
        for(int i=1;i<finish;i++)c.runAtTick(i,()->{p.networkHandler.tick();q.networkHandler.tick();p.setVelocity(Vec3d.ZERO);q.setVelocity(Vec3d.ZERO);q.setPosition(c.getAbsolute(new Vec3d(3,3,4.2)));});
        c.runAtTick(finish,()->{w.getServer().getPlayerManager().remove(p);w.getServer().getPlayerManager().remove(q);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TOOL_CONTACT_0821_SERVER_QA_OK: eight tools, native Strike with uniform full-clip playback, native prefab cadence, recovery/deploy gates, duplicate/equip/switch rejection, two separate players");c.complete();});
    }
}
