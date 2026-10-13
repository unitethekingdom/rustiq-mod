package local.rustcraft.loot;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import local.rustcraft.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.server.network.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

public final class DedicatedLootQA implements FabricGameTest {
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,tickLimit=120,batchId="rustcraft.groundloot")
    public void groundLootAndBeancan(TestContext c){
        var w=c.getWorld();var profile=new GameProfile(UUID.randomUUID(),"Ground-QA");var data=ConnectedClientData.createDefault(profile,false);
        var p=new ServerPlayerEntity(w.getServer(),w,profile,data.syncedOptions());var connection=new ClientConnection(NetworkSide.SERVERBOUND);new EmbeddedChannel(connection);w.getServer().getPlayerManager().onPlayerConnect(connection,p,data);p.changeGameMode(GameMode.SURVIVAL);
        var at=c.getAbsolute(new Vec3d(5,2,5));p.teleport(w,at.x,at.y,at.z,Set.of(),0,45);p.getInventory().clear();
        var drop=new ItemEntity(w,at.x,at.y+.15,at.z+1.55,new ItemStack(Rustcraft.WOOD,77));drop.setVelocity(Vec3d.ZERO);drop.resetPickupDelay();drop.setOwner(UUID.randomUUID());w.spawnEntity(drop);drop.onPlayerCollision(p);
        c.assertTrue(drop.isAlive()&&p.getInventory().isEmpty(),"touching a drop does not auto pickup");
        p.setPitch((float)-Math.toDegrees(Math.atan2(drop.getBoundingBox().getCenter().y-p.getEyeY(),1.55)));p.setYaw(0);
        c.assertTrue(GroundLoot.take(p,drop.getId()),"aimed E picks up entire stack");c.assertTrue(!GroundLoot.take(p,drop.getId())&&p.getInventory().count(Rustcraft.WOOD)==77,"duplicate request never duplicates loot");
        var partial=new ItemEntity(w,at.x,at.y+.15,at.z+1.55,new ItemStack(Rustcraft.WOOD,77));partial.resetPickupDelay();w.spawnEntity(partial);
        for(int slot=0;slot<36;slot++)p.getInventory().setStack(slot,new ItemStack(Rustcraft.STONES,1000));p.getInventory().setStack(0,new ItemStack(Rustcraft.WOOD,995));
        c.assertTrue(GroundLoot.take(p,partial.getId())&&partial.getStack().getCount()==72&&p.getInventory().getStack(0).getCount()==1000,"partial pickup leaves remainder in physical bag");c.assertTrue(!GroundLoot.take(p,partial.getId())&&partial.getStack().getCount()==72,"full inventory does not delete remaining loot");p.getInventory().clear();
        var far=new ItemEntity(w,at.x,at.y,at.z+8,new ItemStack(Rustcraft.STONES,29));far.resetPickupDelay();w.spawnEntity(far);c.assertTrue(!GroundLoot.take(p,far.getId()),"remote request rejected");
        var blocked=new ItemEntity(w,at.x,at.y+.3,at.z+2.5,new ItemStack(Rustcraft.STONES,29));blocked.resetPickupDelay();w.spawnEntity(blocked);var barrier=BlockPos.ofFloored(at.x,at.y+1,at.z+1);w.setBlockState(barrier,net.minecraft.block.Blocks.STONE.getDefaultState());p.setPitch(20);c.assertTrue(!GroundLoot.take(p,blocked.getId()),"obstructed or unaimed request rejected");w.setBlockState(barrier,net.minecraft.block.Blocks.AIR.getDefaultState());
        var tc=new RaidEntity(Raids.ENTITY,w);tc.kind(RaidKind.CUPBOARD);tc.setPosition(at.add(0,0,2));w.spawnEntity(tc);p.setPitch(10);p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(RustResources.BEANCAN,4));
        c.assertTrue(!RaidKind.BEANCAN.container()&&!RaidKind.BEANCAN.storage()&&!RaidKind.BEANCAN.worldLoot(),"appended grenade preserves persisted container ordinals");
        Raids.attach(p);c.assertTrue(p.getMainHandStack().getCount()==4,"cannot attach before deploy finishes");
        c.runAtTick(12,()->{
            p.teleport(w,at.x,at.y,at.z,Set.of(),0,10);Raids.attach(p);Raids.attach(p);
            var charges=w.getEntitiesByClass(RaidEntity.class,tc.getBoundingBox().expand(1),e->e.kind()==RaidKind.BEANCAN);c.assertTrue(charges.size()==1&&p.getMainHandStack().getCount()==3,"attaches once to cupboard and enforces repeat delay");
            var grenade=charges.getFirst();c.assertTrue(grenade.attached&&tc.getUuid().equals(grenade.attachedEntity)&&grenade.fuse()>=70&&grenade.fuse()<=80,"native timer and entity attachment");
            var n=new net.minecraft.nbt.NbtCompound();grenade.writeNbt(n);n.putBoolean("dud",true);n.putInt("fuse",0);var restored=new RaidEntity(Raids.ENTITY,w);restored.readNbt(n);c.assertTrue(restored.dud()&&restored.attachedEntity.equals(tc.getUuid()),"dud and attachment persist");restored.relight();c.assertTrue(!restored.dud()&&restored.fuse()>=70&&restored.fuse()<=80,"dud can relight with native timer");int before=restored.fuse();restored.relight();c.assertTrue(restored.fuse()==before,"repeat relight does not reset fuse");
            c.assertTrue(Math.abs(RaidKind.BEANCAN.falloff(1)-1)<.0001&&Math.abs(RaidKind.BEANCAN.falloff(3)-.5)<.0001,"native inner and outer explosion radii");
        });
        c.runAtTick(23,()->{
            Raids.input(p,new RaidPayload(RaidPayload.FIRE,0));
            var airborne=w.getEntitiesByClass(RaidEntity.class,p.getBoundingBox().expand(3),e->e.kind()==RaidKind.BEANCAN&&!e.attached);c.assertTrue(airborne.size()==1&&Math.abs(airborne.getFirst().getVelocity().length()-.65)<.001,"native 13 m/s throw without attaching");
            var grenade=airborne.getFirst();var water=c.getAbsolutePos(new BlockPos(12,1,12));w.setBlockState(water,net.minecraft.block.Blocks.WATER.getDefaultState());grenade.setPosition(Vec3d.ofCenter(water));grenade.setVelocity(Vec3d.ZERO);grenade.tick();c.assertTrue(grenade.dud(),"water extinguishes beancan");grenade.relight();c.assertTrue(grenade.dud(),"underwater relight rejected");
            Raids.explode(w,RaidKind.BEANCAN,tc.getPos().add(0,.8,-.48),p.getUuid(),tc.getUuid());c.assertTrue(Math.abs(tc.health()-35)<.01,"native protected 65 damage on cupboard");
        });
        c.runAtTick(25,()->{w.getServer().getPlayerManager().remove(p);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0812_SERVER_QA_OK: no auto pickup, aimed full stack, duplicate/range/obstruction rejection, native beancan fuse, attach cupboard, cadence, saved dud and relight");c.complete();});
    }
}
