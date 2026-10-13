package local.rustcraft.combat;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;

/** Runs without a client, using real player-manager entries and memory network channels. */
public final class DedicatedCombatQA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext ctx,String name,GameMode mode,Vec3d relative){
        var w=ctx.getWorld();var profile=new GameProfile(UUID.randomUUID(),name);
        var data=ConnectedClientData.createDefault(profile,false);
        var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());
        var connection=new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);
        p.changeGameMode(mode);var pos=ctx.getAbsolute(relative);
        p.teleport(w,pos.x,pos.y,pos.z,Set.of(),0,0);p.setHealth(20);p.setOnGround(true);
        return p;
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=320)
    public void multiplayerLifecycle(TestContext ctx){
        var w=ctx.getWorld();
        w.getServer().setPvpEnabled(true);
        for(var pos:BlockPos.iterate(BlockPos.ORIGIN,new BlockPos(7,0,7)))ctx.setBlockState(pos,Blocks.STONE);
        var shooter=player(ctx,"QA-shooter",GameMode.CREATIVE,new Vec3d(2.5,1,1.5));
        var target=player(ctx,"QA-target",GameMode.SURVIVAL,new Vec3d(2.5,1,5.5));
        // Embedded channels have no ServerNetworkIo socket loop. Tick their play handlers
        // just as that loop would, including spawn immunity and player simulation.
        for(int t=1;t<=215;t++)ctx.runAtTick(t,()->{shooter.networkHandler.tick();target.networkHandler.tick();});
        shooter.getInventory().setStack(0,new ItemStack(Weapons.AK));Weapons.rounds(shooter.getMainHandStack(),30);
        var wall=ctx.getAbsolutePos(new BlockPos(2,2,3));
        ctx.runAtTick(80,()->{
            w.setBlockState(wall,Blocks.STONE.getDefaultState());shooter.setYaw(0);shooter.setHeadYaw(60);shooter.setPitch(0);
            int before=Weapons.rounds(shooter.getMainHandStack());Weapons.fire(shooter,true);Weapons.fire(shooter,true);
            ctx.assertTrue(Weapons.rounds(shooter.getMainHandStack())==before-1,"duplicate fire packet cannot bypass cadence");
        });
        ctx.runAtTick(84,()->{
            ctx.assertTrue(target.getHealth()==20,"wall stops damage to the other server player");
            w.removeBlock(wall,false);shooter.setHeadYaw(60);shooter.setPitch(7);Weapons.fire(shooter,true);
        });
        ctx.runAtTick(88,()->{
            ctx.assertTrue(target.getHealth()<20&&!Combat.down(target),"body shot hits the latest look direction: health="+target.getHealth()+" shooter="+shooter.getPos()+" target="+target.getPos());
            ctx.assertTrue(target.getVelocity().horizontalLengthSquared()<.01,"native bullets have no Minecraft knockback");
            target.setHealth(12);shooter.setHeadYaw(60);shooter.setPitch(0);Weapons.fire(shooter,true);
        });
        ctx.runAtTick(92,()->{
            ctx.assertTrue(Combat.down(target)&&target.isAlive(),"head shot wounds a player on a headless server");
            target.getInventory().setStack(0,new ItemStack(Weapons.REVOLVER));Weapons.rounds(target.getMainHandStack(),8);
            Weapons.fire(target,true);ctx.assertTrue(Weapons.rounds(target.getMainHandStack())==8,"wounded fire is rejected");
            target.getInventory().offHand.set(0,new ItemStack(Rustcraft.WOOD,57));
            ctx.assertTrue(!target.playerScreenHandler.getSlot(45).canInsert(new ItemStack(Rustcraft.WOOD)),"offhand insertion rejected");
            shooter.setPosition(target.getPos().add(0,0,-6));
            Combat.input(shooter,new CombatAction(CombatAction.REVIVE,target.getId(),0));
            ctx.assertTrue(Combat.down(target),"remote revive rejected");
            shooter.setPosition(target.getPos().add(0,0,-1.5));
        });
        for(int t=96;t<=208;t+=4)ctx.runAtTick(t,()->Combat.input(shooter,new CombatAction(CombatAction.REVIVE,target.getId(),0)));
        ctx.runAtTick(212,()->{
            ctx.assertTrue(!Combat.down(target)&&target.getHealth()==4,"continuous server-validated rescue revives the target");
            ctx.assertTrue(target.getOffHandStack().isEmpty()&&target.getInventory().count(Rustcraft.WOOD)==57,"legacy offhand stack migrates without loss");
            target.getInventory().setStack(9,new ItemStack(Rustcraft.STONES,1000));
            target.getInventory().setStack(10,new ItemStack(Weapons.SAR));Weapons.rounds(target.getInventory().getStack(10),13);target.getInventory().getStack(10).setDamage(31);
            ((RustCraftQueue)target).rustcraft$craftQueue().add(new RustCrafting.Job(2,600,true));
            target.damage(target.getDamageSources().genericKill(),1000);
        });
        ctx.runAtTick(216,()->{
            var bodies=w.getEntitiesByClass(RaidEntity.class,target.getBoundingBox().expand(5),e->e.kind()==RaidKind.CORPSE&&target.getUuid().equals(e.owner));
            ctx.assertTrue(bodies.size()==1&&target.getInventory().isEmpty(),"one death transfers the complete inventory once");
            var body=bodies.getFirst();ctx.assertTrue(body.getStack(9).getCount()==1000&&Weapons.rounds(body.getStack(10))==13&&body.getStack(10).getDamage()==31,"corpse retains Rust counts, magazine and condition");
            int wood=java.util.stream.IntStream.range(0,body.size()).filter(i->body.getStack(i).isOf(Rustcraft.WOOD)).map(i->body.getStack(i).getCount()).sum();
            ctx.assertTrue(wood==1057,"paid queue materials join the corpse loot");
            target.onDeath(target.getDamageSources().genericKill());
            ctx.assertTrue(w.getEntitiesByClass(RaidEntity.class,target.getBoundingBox().expand(5),e->e.kind()==RaidKind.CORPSE&&target.getUuid().equals(e.owner)).size()==1,"repeated death cannot duplicate the body");
            var saved=new RaidEntity(Raids.ENTITY,w);saved.readNbt(body.writeNbt(new net.minecraft.nbt.NbtCompound()));
            ctx.assertTrue(saved.kind()==RaidKind.CORPSE&&saved.getStack(9).getCount()==1000,"corpse survives save/load");
            var manager=w.getServer().getPlayerManager();var respawn=manager.respawnPlayer(target,false,Entity.RemovalReason.KILLED);
            ctx.assertTrue(!Combat.down(respawn)&&respawn.isAlive(),"respawn resets wounded state");
            manager.remove(shooter);manager.remove(respawn);
            LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DEDICATED_COMBAT_QA_OK: two player-manager connections; obstruction, cadence, raw look, body/head damage, wounded restrictions, held rescue, corpse/refund/NBT and respawn without a client");
            ctx.complete();
        });
    }
}
