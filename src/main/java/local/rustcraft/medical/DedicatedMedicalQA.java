package local.rustcraft.medical;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.combat.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class DedicatedMedicalQA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext c,String name){var w=c.getWorld();var profile=new GameProfile(UUID.randomUUID(),name);var data=ConnectedClientData.createDefault(profile,false);var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);p.changeGameMode(GameMode.SURVIVAL);p.setNoGravity(true);p.getHungerManager().setFoodLevel(0);return p;}
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=900,batchId="rustcraft.medical")
    public void medicinesAreServerAuthoritative(TestContext c){var w=c.getWorld();var p=player(c,"Medic-QA");var q=player(c,"Patient-QA");var at=c.getAbsolute(new Vec3d(4,3,4));p.teleport(w,at.x,at.y,at.z,Set.of(),0,0);q.teleport(w,at.x,at.y,at.z+1.5,Set.of(),180,0);p.setHealth(5);q.setHealth(5);p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(Medical.SYRINGE,2));
        Medical.begin(p,new Medical.Request(-1));c.assertTrue(!Medical.busy(p),"draw animation gates medicine use");
        c.runAtTick(50,()->{Medical.begin(p,new Medical.Request(-1));Medical.begin(p,new Medical.Request(-1));c.assertTrue(Medical.busy(p)&&p.getHealth()==5&&p.getMainHandStack().getCount()==2,"duplicate uses do not consume or heal before full animation");});
        c.runAtTick(116,()->c.assertTrue(p.getHealth()==5&&p.getMainHandStack().getCount()==2,"healing does not finish early"));
        c.runAtTick(120,()->{c.assertTrue(Math.abs(p.getHealth()-8)<.01&&p.getMainHandStack().getCount()==1,"after the full animation one syringe heals exactly 15 Rust HP; gradual healing starts later");});
        c.runAtTick(136,()->c.assertTrue(Math.abs(p.getHealth()-8)<.01,"gradual healing cannot join the instant heal"));
        c.runAtTick(260,()->{c.assertTrue(Math.abs(p.getHealth()-12)<.01,"syringe total heal is 35 Rust HP");q.teleport(w,at.x,at.y,at.z+5,Set.of(),180,0);Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(!Medical.busy(p),"remote medical request rejected");q.teleport(w,at.x,at.y,at.z+1.5,Set.of(),180,0);p.setPitch(5);Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(Medical.busy(p),"other-player heal accepts aimed close target");q.teleport(w,at.x,at.y,at.z+5,Set.of(),180,0);});
        c.runAtTick(263,()->{c.assertTrue(!Medical.busy(p)&&p.getMainHandStack().getCount()==1&&q.getHealth()==5,"moving out of reach cancels without consuming");p.getInventory().setStack(0,new ItemStack(Medical.BANDAGE,3));});
        c.runAtTick(330,()->{Medical.begin(p,new Medical.Request(-1));c.assertTrue(Medical.busy(p),"bandage starts after native draw");});
        c.runAtTick(396,()->c.assertTrue(Math.abs(p.getHealth()-12)<.01&&p.getMainHandStack().getCount()==3,"bandage cannot heal before the full animation"));
        c.runAtTick(400,()->{c.assertTrue(Math.abs(p.getHealth()-12.6)<.01&&p.getMainHandStack().getCount()==2,"bandage heals 3 Rust HP after the full animation and consumes one");Medical.begin(p,new Medical.Request(-1));p.getInventory().selectedSlot=1;});
        c.runAtTick(415,()->{c.assertTrue(!Medical.busy(p)&&p.getInventory().getStack(0).getCount()==2,"switching slot cancels medicine");p.getInventory().selectedSlot=0;q.teleport(w,at.x,at.y,at.z+1.5,Set.of(),180,0);p.setPitch(5);var wall=BlockPos.ofFloored(at.add(0,1,1));w.setBlockState(wall,net.minecraft.block.Blocks.STONE.getDefaultState());Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(!Medical.busy(p),"medicine cannot pass through a wall");w.setBlockState(wall,net.minecraft.block.Blocks.AIR.getDefaultState());});
        c.runAtTick(480,()->{Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(Medical.busy(p),"valid bandage target");});
        c.runAtTick(481,()->{p.currentScreenHandler=new net.minecraft.screen.GenericContainerScreenHandler(net.minecraft.screen.ScreenHandlerType.GENERIC_9X1,802,p.getInventory(),new net.minecraft.inventory.SimpleInventory(9),1);});
        c.runAtTick(485,()->{c.assertTrue(!Medical.busy(p)&&p.getInventory().getStack(0).getCount()==2,"opening container cancels treatment and rejects repeat packets");p.currentScreenHandler=p.playerScreenHandler;});
        c.runAtTick(500,()->{Medical.begin(p,new Medical.Request(q.getId()));Medical.begin(p,new Medical.Request(q.getId()));});
        c.runAtTick(582,()->{c.assertTrue(Math.abs(q.getHealth()-5.6)<.01&&p.getMainHandStack().getCount()==1,"one completed other-player bandage heals 3 Rust HP exactly once");((Wounded)q).rustcraft$wounded(true);((Wounded)q).rustcraft$woundTicks(500);Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(Medical.busy(p),"native MedicalTool accepts wounded other-player target");});
        c.runAtTick(630,()->c.assertTrue(Combat.down(q)&&p.getMainHandStack().getCount()==1,"wounded treatment must wait the full accelerated wounded animation"));
        c.runAtTick(636,()->{c.assertTrue(!Combat.down(q)&&p.getMainHandStack().isEmpty()&&Math.abs(q.getHealth()-.6)<.01,"wounded treatment revives and consumes the last bandage once with 3 Rust HP");p.getInventory().setStack(0,new ItemStack(Medical.SYRINGE,1));});
        c.runAtTick(685,()->{((Wounded)q).rustcraft$wounded(true);((Wounded)q).rustcraft$woundTicks(500);Medical.begin(p,new Medical.Request(q.getId()));c.assertTrue(Medical.busy(p),"syringe starts wounded treatment");});
        c.runAtTick(745,()->c.assertTrue(Combat.down(q)&&p.getMainHandStack().getCount()==1,"syringe wounded treatment waits longer than bandage"));
        c.runAtTick(756,()->{c.assertTrue(!Combat.down(q)&&p.getMainHandStack().isEmpty()&&Math.abs(q.getHealth()-2.0)<.01,"syringe revives with 10 Rust HP");w.getServer().getPlayerManager().remove(p);w.getServer().getPlayerManager().remove(q);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0813_MEDICAL_SERVER_QA_OK: two clients, timed self/other healing, bandage/syringe wounded revival and health restoration, equip gate, repeats, reach, wall and switch/container cancellation");c.complete();});
    }
}
