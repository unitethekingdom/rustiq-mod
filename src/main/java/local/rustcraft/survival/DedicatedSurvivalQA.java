package local.rustcraft.survival;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.combat.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;

/** Real server players exercise offline inventories, cover and owned respawns. */
public final class DedicatedSurvivalQA implements FabricGameTest {
    private static ServerPlayerEntity player(TestContext ctx,String name,Vec3d relative){
        var w=ctx.getWorld();var profile=new GameProfile(UUID.randomUUID(),name);
        var data=ConnectedClientData.createDefault(profile,false);
        var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());
        var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);
        w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);
        p.changeGameMode(GameMode.CREATIVE);var at=ctx.getAbsolute(relative);
        p.teleport(w,at.x,at.y,at.z,Set.of(),0,0);p.setHealth(20);p.setOnGround(true);return p;
    }
    private static RaidEntity deployment(TestContext ctx,RaidKind kind,UUID owner,Vec3d relative){
        var e=new RaidEntity(Raids.ENTITY,ctx.getWorld());e.kind(kind);e.owner=owner;
        e.health(kind.maxHealth());e.setPosition(ctx.getAbsolute(relative));e.lastUsed=ctx.getWorld().getTime();
        ctx.getWorld().spawnEntity(e);Survival.tick(e);Survival.remember(e);return e;
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=250)
    public void survivalLifecycle(TestContext ctx){
        var w=ctx.getWorld();w.getServer().setPvpEnabled(true);
        for(var pos:BlockPos.iterate(BlockPos.ORIGIN,new BlockPos(30,0,30)))ctx.setBlockState(pos,Blocks.STONE);
        var owner=player(ctx,"Bag-owner",new Vec3d(12.5,1,12.5));
        var other=player(ctx,"Bag-other",new Vec3d(2.5,1,6.5));other.changeGameMode(GameMode.SURVIVAL);
        var near=deployment(ctx,RaidKind.SLEEPING_BAG,owner.getUuid(),new Vec3d(16.5,1,14.5));
        var far=deployment(ctx,RaidKind.SLEEPING_BAG,owner.getUuid(),new Vec3d(180.5,1,14.5));
        var cover=deployment(ctx,RaidKind.BARRICADE,owner.getUuid(),new Vec3d(2.5,1,4.5));
        for(int t=1;t<224;t++)ctx.runAtTick(t,()->{owner.networkHandler.tick();other.networkHandler.tick();});
        ctx.runAtTick(80,()->{
            owner.getInventory().setStack(0,new ItemStack(Survival.BAG));owner.setYaw(0);owner.setPitch(65);
            owner.changeGameMode(GameMode.SURVIVAL);var placed=Survival.place(owner);
            ctx.assertTrue(placed!=null&&owner.getMainHandStack().isEmpty(),"bag placement consumes item on the server");
            ctx.assertTrue(placed.readyAt==w.getTime()+12000&&near.readyAt==placed.readyAt&&far.readyAt==0,"600s cooldown joins only nearby bags");
            ctx.assertTrue(Survival.shared(owner,near.getPos())&&!Survival.shared(owner,near.getPos().add(300,0,0)),"near/far preview uses owned bag radius");
            ctx.assertTrue(w.getEntityCollisions(owner,cover.getBoundingBox()).stream().anyMatch(s->!s.isEmpty()),"native cover blocks movement");
            owner.changeGameMode(GameMode.CREATIVE);owner.setPosition(ctx.getAbsolute(new Vec3d(2.5,1,1.5)));owner.setPitch(7);
            owner.changeGameMode(GameMode.CREATIVE);owner.getInventory().setStack(0,new ItemStack(Weapons.AK));Weapons.rounds(owner.getMainHandStack(),30);
        });
        ctx.runAtTick(124,()->{owner.setOnGround(true);Weapons.fire(owner,true);});
        ctx.runAtTick(128,()->{
            ctx.assertTrue(other.getHealth()==20&&cover.health()<100,"cover intercepts swept bullets before a server player");
            cover.damageRust(1000);ctx.assertTrue(!SurvivalState.get(w.getServer()).entries.containsKey(cover.getUuid()),"destroyed cover leaves no deployment record");
            Weapons.fire(owner,true);
        });
        ctx.runAtTick(132,()->{
            ctx.assertTrue(other.getHealth()<20,"uncovered player receives authoritative damage");
            owner.setPosition(ctx.getAbsolute(new Vec3d(25.5,1,25.5)));owner.setHealth(15);owner.getInventory().clear();
            owner.getInventory().setStack(9,new ItemStack(Rustcraft.STONES,1000));
            var sar=new ItemStack(Weapons.SAR);Weapons.rounds(sar,13);sar.setDamage(31);owner.getInventory().setStack(10,sar);
            ((RustCraftQueue)owner).rustcraft$craftQueue().add(new RustCrafting.Job(2,600,true));
            Survival.logout(owner);var state=SurvivalState.get(w.getServer());var body=(RaidEntity)w.getEntity(state.sleepers.get(owner.getUuid()));
            ctx.assertTrue(body!=null&&body.kind()==RaidKind.SLEEPER&&owner.getInventory().isEmpty(),"logout transfers inventory to one lootable sleeping player");
            body.removeStack(9,400);body.markDirty();Survival.hitSleeper(body,10);Survival.wake(owner);
            ctx.assertTrue(owner.getInventory().getStack(9).getCount()==600&&Weapons.rounds(owner.getInventory().getStack(10))==13&&owner.getInventory().getStack(10).getDamage()==31&&owner.getHealth()==13,"wake restores only remaining loot, health and components");
            ctx.assertTrue(((RustCraftQueue)owner).rustcraft$craftQueue().size()==1&&!body.isAlive(),"wake restores queue and removes the sleeper exactly once");
            Survival.wake(owner);ctx.assertTrue(owner.getInventory().getStack(9).getCount()==600,"repeated reconnect cannot duplicate items");
            Survival.logout(owner);body=(RaidEntity)w.getEntity(state.sleepers.get(owner.getUuid()));var sleepingNbt=body.writeNbt(new NbtCompound());var sleepingId=body.getUuid();body.discard();
            Survival.wake(owner);ctx.assertTrue(owner.getInventory().getStack(9).getCount()==600&&state.consumed.contains(sleepingId),"unloaded sleeper restores from persistent journal");
            var ghost=new RaidEntity(Raids.ENTITY,w);ghost.readNbt(sleepingNbt);w.spawnEntity(ghost);
            ctx.assertTrue(!ghost.isAlive(),"late chunk load cannot restore a consumed sleeper with duplicated loot");
            var oldBag=near.writeNbt(new NbtCompound());var canonical=state.entries.get(near.getUuid());canonical.remove("owner");canonical.putLong("readyAt",w.getTime()+1000);
            var reloadedBag=new RaidEntity(Raids.ENTITY,w);reloadedBag.readNbt(oldBag);net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.invoker().onLoad(reloadedBag,w);
            ctx.assertTrue(reloadedBag.owner==null&&reloadedBag.readyAt==w.getTime()+1000,"remote unclaim and shared cooldown survive stale chunk data");Survival.remember(near);
            Survival.logout(owner);body=(RaidEntity)w.getEntity(state.sleepers.get(owner.getUuid()));
            Survival.hitSleeper(body,1000);var corpse=body;owner.changeGameMode(GameMode.SURVIVAL);Survival.wake(owner);
            ctx.assertTrue(!owner.isAlive()&&corpse.isAlive()&&corpse.kind()==RaidKind.CORPSE&&owner.getInventory().isEmpty(),"offline kill keeps the lootable corpse after reconnect and kills the owner");
            int wood=java.util.stream.IntStream.range(0,corpse.size()).filter(i->corpse.getStack(i).isOf(Rustcraft.WOOD)).map(i->corpse.getStack(i).getCount()).sum();
            ctx.assertTrue(wood==1000,"offline death refunds reserved craft materials to the corpse");
            ctx.assertTrue(!Survival.respawn(owner,near.getUuid()),"cooldown blocks bag respawn");
            near.owner=other.getUuid();Survival.remember(near);near.readyAt=0;Survival.remember(near);
            ctx.assertTrue(!Survival.respawn(owner,near.getUuid()),"another player's bag cannot be used");
            near.owner=owner.getUuid();Survival.remember(near);
            ctx.assertTrue(Survival.respawn(owner,near.getUuid()),"owned ready bag accepts respawn");
            var revived=w.getServer().getPlayerManager().getPlayer(owner.getUuid());
            ctx.assertTrue(revived.isAlive()&&revived.getPos().squaredDistanceTo(near.getPos().add(0,.4,0))<.01&&near.readyAt==w.getTime()+12000,"bag respawn: alive="+revived.isAlive()+" pos="+revived.getPos()+" bag="+near.getPos()+" cd="+near.readyAt+" state="+SurvivalState.get(w.getServer()).entries.get(near.getUuid()).getLong("readyAt")+" now="+w.getTime());
            var saved=SurvivalState.get(w.getServer());var reloaded=SurvivalState.read(saved.writeNbt(new NbtCompound(),w.getRegistryManager()),w.getRegistryManager());
            ctx.assertTrue(reloaded.entries.get(near.getUuid()).getLong("readyAt")==near.readyAt,"ownership/cooldown journal survives NBT reload");
            w.getServer().getPlayerManager().remove(revived);w.getServer().getPlayerManager().remove(other);
            LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DEDICATED_SURVIVAL_QA_OK: placement, 600s near/far cooldown, cover collision/bullet interception, offline loot/damage/wake, retained killed corpse/refunds, ownership/cooldown rejection, exact bag respawn and persistent journal");ctx.complete();
        });
    }
}
