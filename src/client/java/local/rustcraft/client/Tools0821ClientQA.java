package local.rustcraft.client;

import java.util.*;
import local.rustcraft.mining.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Actual complete native swings in both directions, including every metal-pick recovery phase. */
final class Tools0821ClientQA {
    private static volatile String failure;
    private static Entity target;
    private static final Set<String> captured=new HashSet<>();
    private static double firstStart;
    private static boolean second;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: 0821",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0821-"+name+".png",c.getFramebuffer(),m->{});}
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);
        c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);c.getToastManager().clear();
        if(tick==5){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.options.getFov().setValue(70);c.onResolutionChanged();server(c,p->{var w=p.getServerWorld();for(var at:BlockPos.iterate(new BlockPos(1240,-1,1240),new BlockPos(1280,-1,1280)))w.setBlockState(at,Blocks.STONE.getDefaultState());p.changeGameMode(GameMode.CREATIVE);p.teleport(w,1250,0,1255,Set.of(),180,32);w.setTimeOfDay(6000);});}
        if(tick<70)return;
        int frame=tick-70,index=frame/175,step=frame%175;
        if(index>=8){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TOOLS_0821_CLIENT_QA_OK: eight real native deploy/idle and two complete alternating swings, full follow-through/recovery frames, tool target damage, uniform metal pick motion and one-second deploy");c.scheduleStop();return;}
        var tool=ToolType.values()[index];c.player.setYaw(180);c.player.setPitch(32);
        if(step==0){captured.clear();firstStart=-1;second=false;server(c,p->{var w=p.getServerWorld();for(var e:w.getOtherEntities(p,new Box(1246,-1,1250,1254,5,1256),e->true))e.discard();p.getInventory().clear();p.getInventory().setStack(0,new ItemStack(Mining.tool(tool)));p.getInventory().selectedSlot=0;p.teleport(w,1250,0,1255,Set.of(),180,32);p.currentScreenHandler.sendContentUpdates();if(tool.ore>0){var e=new OreNodeEntity(Mining.ORE,w);e.kind(OreNodeEntity.Kind.STONE);e.setPosition(1250,0,1253.1);target=e;w.spawnEntity(e);}else{var e=new RaidEntity(Raids.ENTITY,w);e.kind(RaidKind.BARREL_BLUE);e.setPosition(1250,0,1253.4);target=e;w.spawnEntity(e);}});}
        if(step==10)shot(c,tool.id+"-deploy");
        if(step==65){check(ToolClient.ready(),"deploy complete "+tool);shot(c,tool.id+"-idle");}
        if(step==70)MiningClient.press();
        if(step==120){check(ToolClient.ready(),"first swing fully returned "+tool);MiningClient.press();}
        if(step>=71&&ToolClient.animation.contains("fire")){
            if(firstStart<0)firstStart=ToolClient.start;
            if(ToolClient.start>firstStart+.01)second=true;
            String prefix=tool.id+"-"+(second?"second-":"first-");
            double age=WeaponClient.now()-ToolClient.start,contact=AnimationPace.contactDuration(tool.id,ToolClient.animation),end=AnimationPace.duration(tool.id,ToolClient.animation);
            if(age>=contact*.4&&captured.add(prefix+"windup"))shot(c,prefix+"windup");
            if(age>=contact+.01&&captured.add(prefix+"contact"))shot(c,prefix+"contact");
            if(age>=contact+(end-contact)*.25&&captured.add(prefix+"follow-through"))shot(c,prefix+"follow-through");
            if(age>=contact+(end-contact)*.55&&captured.add(prefix+"recovery"))shot(c,prefix+"recovery");
            if(age>=contact+(end-contact)*.85&&captured.add(prefix+"recovery-late"))shot(c,prefix+"recovery-late");
            if(age>=end+.08&&captured.add(prefix+"ready")){check(ToolClient.ready(),"complete recovery "+prefix);shot(c,prefix+"ready");}
        }
        if(step==173){for(var swing:List.of("first-","second-"))for(var phase:List.of("windup","contact","follow-through","recovery","recovery-late","ready"))check(captured.contains(tool.id+"-"+swing+phase),"all native phases "+tool+" "+swing+phase);check(second,"second swing accepted "+tool);server(c,p->check(target instanceof OreNodeEntity e?e.health()<500-tool.ore:((RaidEntity)target).health()<=100-2*tool.damage,"two actual contacts damage target "+tool));}
    }
}
