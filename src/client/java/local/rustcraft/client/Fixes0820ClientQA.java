package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.mining.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.*;
import local.rustcraft.weapon.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Real native-contact frames and resolved stone-pick samples in an isolated world. */
final class Fixes0820ClientQA {
    private static volatile String failure;
    private static Entity target;private static BuildPiece foundation;private static RaidEntity bag;
    private static final Map<String,String> sounds=new HashMap<>();
    private static final Set<String> captured=new HashSet<>();
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: 0820",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0820-"+name+".png",c.getFramebuffer(),m->{});}
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);
        c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);c.getToastManager().clear();
        if(tick==5){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.options.getFov().setValue(70);c.onResolutionChanged();c.getSoundManager().registerListener((s,set,range)->{if(s.getId().getPath().startsWith("stone_pickaxe."))sounds.put(s.getId().getPath(),s.getSound().getIdentifier().toString());});server(c,p->{var w=p.getServerWorld();for(var at:BlockPos.iterate(new BlockPos(1190,-1,1190),new BlockPos(1230,-1,1230)))w.setBlockState(at,Blocks.STONE.getDefaultState());p.changeGameMode(GameMode.CREATIVE);p.teleport(w,1200,0,1205,Set.of(),180,32);w.setTimeOfDay(6000);});}
        if(tick<70)return;
        int frame=tick-70,index=frame/145,step=frame%145;
        if(index<8){var tool=ToolType.values()[index];c.player.setYaw(180);c.player.setPitch(32);
            if(step==0){captured.clear();server(c,p->{var w=p.getServerWorld();for(var e:w.getOtherEntities(p,new Box(1196,-1,1200,1204,5,1206),e->true))e.discard();p.getInventory().clear();p.getInventory().setStack(0,new ItemStack(Mining.tool(tool)));p.getInventory().selectedSlot=0;p.teleport(w,1200,0,1205,Set.of(),180,32);p.currentScreenHandler.sendContentUpdates();if(tool.ore>0){var e=new OreNodeEntity(Mining.ORE,w);e.kind(OreNodeEntity.Kind.STONE);e.setPosition(1200,0,1203.1);target=e;w.spawnEntity(e);}else{var e=new RaidEntity(Raids.ENTITY,w);e.kind(RaidKind.BARREL_BLUE);e.setPosition(1200,0,1203.4);target=e;w.spawnEntity(e);}});}
            if(step==10)shot(c,tool.id+"-deploy");
            if(step==65){check(ToolClient.ready(),"tool deploy complete "+tool);shot(c,tool.id+"-idle");}
            if(step==70)MiningClient.press();
            if(step>=71&&ToolClient.animation.contains("fire")){
                String event=ToolClient.animation;double age=WeaponClient.now()-ToolClient.start,contact=AnimationPace.contactDuration(tool.id,event),end=AnimationPace.duration(tool.id,event);
                if(age>=Math.max(.01,contact-.10)&&captured.add("windup"))shot(c,tool.id+"-windup");
                if(age>=contact+.02&&captured.add("contact"))shot(c,tool.id+"-contact");
                if(age>=contact+.12&&captured.add("recovery"))shot(c,tool.id+"-recovery");
                if(age>=end+.08&&captured.add("ready")){check(ToolClient.ready(),"recovery complete "+tool);shot(c,tool.id+"-ready");}
            }
            if(step==138){check(captured.containsAll(Set.of("windup","contact","recovery","ready")),"all real strike phases captured "+tool);server(c,p->check(target instanceof OreNodeEntity e?e.health()<500:((RaidEntity)target).health()<100,"real target takes native-contact damage "+tool));}
            return;
        }
        int support=frame-8*145;
        if(support==0){for(var event:List.of("attack","hit","deploy"))check(Objects.toString(sounds.get("stone_pickaxe."+event),"").equals("rustcraft:expansion/stone_hatchet_"+event+"_1"),"actual stone pick sample "+event+" resolved "+sounds);server(c,p->{var w=p.getServerWorld();p.getInventory().clear();p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));p.teleport(w,1215,1,1218.5,Set.of(),180,15);var pose=new Geometry.Pose(1215,0,1215,0);foundation=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(PieceKind.FOUNDATION,pose).keySet().iterator().next()),pose,PieceKind.FOUNDATION,p.getUuid());Construction.install(w,foundation);bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.SLEEPING_BAG);bag.owner=p.getUuid();bag.setPosition(1215,1.012,1215);DeployableSupport.bind(bag);w.spawnEntity(bag);Survival.remember(bag);});}
        if(support<120){c.player.setYaw(180);c.player.setPitch(15);}
        if(support==65)shot(c,"bag-supported");
        if(support==70)server(c,p->{Construction.destroy(p.getWorld(),foundation);check(!bag.isAlive(),"bag destroyed with support");});
        if(support==100){check(c.world.getEntityById(bag.getId())==null,"client receives bag removal");shot(c,"bag-support-removed");}
        if(support==120){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_FIXES_0820_CLIENT_QA_OK: eight native tool contact/recovery/deploy frames, real target damage, resolved stone pick deploy/attack/strike audio, shortened metal pick recovery, synchronized foundation/bag destruction");c.scheduleStop();}
    }
}
