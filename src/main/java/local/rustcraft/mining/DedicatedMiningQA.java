package local.rustcraft.mining;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.*;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Regression: harvested ore, old 64-count stacks and container merges share the Rust limit. */
public final class DedicatedMiningQA implements FabricGameTest {
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=40,batchId="rustcraft.miningstacks")
    public void oreStacksMergeToOneThousand(TestContext c){
        var w=c.getWorld();var profile=new GameProfile(UUID.randomUUID(),"Ore-Stacks-QA");var data=ConnectedClientData.createDefault(profile,false);
        var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);p.changeGameMode(GameMode.SURVIVAL);p.setNoGravity(true);
        var at=c.getAbsolute(new Vec3d(4,2,4));p.teleport(w,at.x,at.y,at.z,Set.of(),0,0);
        for(var ore:List.of(Mining.METAL_ORE,Mining.SULFUR_ORE,Mining.HQM_ORE)){
            p.getInventory().clear();var h=p.playerScreenHandler;
            // Reload a stack with the shape written by previous versions, then use real pickup/merge clicks.
            var old=new ItemStack(ore,64);var nbt=old.encode(w.getRegistryManager());
            p.getInventory().setStack(9,ItemStack.fromNbt(w.getRegistryManager(),nbt).orElseThrow());p.getInventory().setStack(10,new ItemStack(ore,64));
            h.onSlotClick(10,0,SlotActionType.PICKUP,p);h.onSlotClick(9,0,SlotActionType.PICKUP,p);
            c.assertTrue(h.getCursorStack().isEmpty()&&p.getInventory().getStack(9).getCount()==128,"old 64-count ore stacks merge with ordinary clicks");
            p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(ore,936));p.getInventory().offerOrDrop(new ItemStack(ore,100));
            c.assertTrue(p.getInventory().getStack(9).getCount()==1000&&p.getInventory().count(ore)==1036,"ore fills to 1000 and preserves overflow");
            var full=p.getInventory().getStack(9);c.assertTrue(ItemStack.fromNbt(w.getRegistryManager(),full.encode(w.getRegistryManager())).orElseThrow().getCount()==1000,"1000-count ore survives save and reload");
            p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(ore,100));
            var box=new RaidEntity(Raids.ENTITY,w);box.kind(RaidKind.BOX_SMALL);box.setPosition(at);box.setStack(0,new ItemStack(ore,936));
            var storage=new StorageScreenHandler(900,p.getInventory(),box);storage.quickMove(p,storage.capacity);
            c.assertTrue(box.getStack(0).getCount()==1000&&box.getStack(1).getCount()==36&&p.getInventory().count(ore)==0,"container transfer consolidates ore with an exact 1000 boundary");
            storage.quickMove(p,0);storage.quickMove(p,1);storage.onClosed(p);
            c.assertTrue(p.getInventory().count(ore)==1036&&p.getInventory().main.stream().anyMatch(s->s.isOf(ore)&&s.getCount()==1000),"taking ore back retains a 1000-count stack");
        }
        for(var kind:OreNodeEntity.Kind.values()){
            p.getInventory().clear();var node=new OreNodeEntity(Mining.ORE,w);node.kind(kind);node.setPosition(at.add(0,0,3));
            p.getInventory().setStack(9,new ItemStack(node.resource(),950));int hits=0;
            while(node.health()>0&&hits++<100)node.mine(p,ToolType.SALVAGED_ICEPICK,node.hotspot());
            c.assertTrue(node.health()==0&&p.getInventory().count(node.resource())==950+kind.yield,"mining preserves the complete node yield");
            c.assertTrue(p.getInventory().getStack(9).getCount()==1000,"mined resource joins an existing stack up to 1000");
            c.assertTrue(p.getInventory().main.stream().filter(s->s.isOf(node.resource())).allMatch(s->s.getCount()<=1000),"mining overflow never exceeds the ore limit");
            if(kind==OreNodeEntity.Kind.METAL)c.assertTrue(p.getInventory().count(Mining.HQM_ORE)==2,"HQM ore bonus is retained");
        }
        w.getServer().getPlayerManager().remove(p);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0814_MINING_SERVER_QA_OK: actual mining, legacy 64-count manual merge, 1000 boundary, overflow, container transfers and NBT reload");c.complete();
    }
}
