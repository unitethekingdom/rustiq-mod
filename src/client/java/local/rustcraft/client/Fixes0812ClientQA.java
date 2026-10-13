package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

public final class Fixes0812ClientQA {
    private static volatile String failure;private static ItemEntity drop;private static RaidEntity tc;private static final WeaponType[] guns=WeaponType.values();
    private static void check(boolean value,String reason){if(!value)throw new IllegalStateException("Rustcraft QA: "+reason);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> action){c.getServer().execute(()->{try{action.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0812-"+name+".png",c.getFramebuffer(),m->{});}
    public static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);
        if(tick==50)server(c,p->{var w=p.getServerWorld();for(var pos:BlockPos.iterate(new BlockPos(1800,-1,1800),new BlockPos(1850,-1,1840)))w.setBlockState(pos,Blocks.STONE.getDefaultState());w.setTimeOfDay(6000);p.changeGameMode(GameMode.SURVIVAL);p.getInventory().clear();p.teleport(w,1810,0,1810,Set.of(),0,48);drop=new ItemEntity(w,1810,.7,1811.55,new ItemStack(Rustcraft.WOOD,77));drop.setVelocity(.015,0,.01);drop.resetPickupDelay();w.spawnEntity(drop);});
        if(tick==95){var e=c.world.getEntityById(drop.getId());check(e!=null&&Math.abs(e.getY())<.01,"bag settles on ground with physics");var dir=e.getBoundingBox().getCenter().subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-dir.x,dir.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(dir.y,Math.hypot(dir.x,dir.z))));}
        if(tick==100){check(GroundLootClient.target()!=null&&c.hasOutline(GroundLootClient.target()),"aimed bag has silhouette outline");shot(c,"ground-bag-outline");}
        if(tick==102){c.getWindow().setWindowedSize(916,611);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(tick==108)shot(c,"ground-layout-medium");
        if(tick==110){c.getWindow().setWindowedSize(640,480);c.options.getGuiScale().setValue(3);c.onResolutionChanged();}
        if(tick==118)shot(c,"ground-layout-small");
        if(tick==120){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(tick==123){RustInteraction.action.setPressed(true);RustInteraction.action.onKeyPressed(net.minecraft.client.util.InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
        if(tick==124)RustInteraction.action.setPressed(false);
        if(tick==129){check(c.player.getInventory().count(Rustcraft.WOOD)==77,"actual E packet collects whole stack");server(c,p->check(!drop.isAlive()&&p.getInventory().count(Rustcraft.WOOD)==77,"server confirms one pickup"));}
        if(tick==130)server(c,p->{p.getInventory().clear();p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(RustResources.BEANCAN,4));tc=new RaidEntity(Raids.ENTITY,p.getWorld());tc.kind(RaidKind.CUPBOARD);tc.setPosition(1810,0,1812.5);p.getServerWorld().spawnEntity(tc);p.teleport(p.getServerWorld(),1810,0,1810,Set.of(),0,20);});
        if(tick==155)shot(c,"beancan-preview");if(tick==158)RaidClient.send(RaidPayload.ATTACH,0);
        if(tick==168){server(c,p->check(p.getMainHandStack().getCount()==3,"beancan attaches by packet"));shot(c,"beancan-attached");}
        if(tick==244)shot(c,"beancan-explosion");
        int time=tick-250,index=time/100,phase=time%100;
        if(time>=0&&index<guns.length){var gun=guns[index];
            if(phase==0)server(c,p->{p.teleport(p.getServerWorld(),1820,0,1810,Set.of(),0,0);p.setHealth(20);p.getInventory().clear();p.getInventory().selectedSlot=0;var stack=new ItemStack(Weapons.ALL.get(gun.ordinal()));Weapons.rounds(stack,gun.capacity);p.getInventory().setStack(0,stack);for(var ammo:AmmoType.values())p.getInventory().offerOrDrop(new ItemStack(ammo.item(),100));});
            if(phase==35)shot(c,gun.id+"-idle");
            if(phase==40)c.options.useKey.setPressed(true);
            if(phase==68)shot(c,gun.id+"-ads");
            if(phase==72)WeaponClient.press();if(phase==74)shot(c,gun.id+"-fire");
            if(phase==77){c.options.useKey.setPressed(false);WeaponClient.reload();}if(phase==88)shot(c,gun.id+"-reload");
        }
        if(tick==250+guns.length*100+20){check(WeaponModels.coldLoads==0,"all models prepared before equip; cold loads="+WeaponModels.coldLoads);check(WeaponModels.maxDrawNanos<500_000_000L,"no second-long viewmodel stalls; max ns="+WeaponModels.maxDrawNanos);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0812_DRAW_MAX_MS: {}",WeaponModels.maxDrawNanos/1_000_000d);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0812_CLIENT_QA_OK: physical bag, white outline, actual E pickup, native beancan preview/attachment, all weapon idle/ADS/fire/reload and zero render-thread model loads");c.scheduleStop();}
    }
}
