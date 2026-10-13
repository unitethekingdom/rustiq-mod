package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.weapon.*;
import local.rustcraft.mining.*;
import local.rustcraft.raid.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Actual frames and input in run-qa, without touching a user's running client or save. */
final class Animations0819ClientQA {
    private static volatile String failure;
    private static double swingStart;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: animations",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0819-"+name+".png",c.getFramebuffer(),m->{});}
    private static void equip(MinecraftClient c,Item item){c.setScreen(null);c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);server(c,p->{p.getInventory().clear();var stack=new ItemStack(item);var t=Weapons.type(stack);if(t!=null){Weapons.rounds(stack,t.capacity);p.getInventory().setStack(1,new ItemStack(AmmoType.initial(t).item(),100));}if(item==Raids.LAUNCHER){Raids.rounds(stack,1);p.getInventory().setStack(1,new ItemStack(Raids.ROCKET,10));}p.getInventory().setStack(0,stack);p.getInventory().selectedSlot=0;p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});}
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);
        c.options.pauseOnLostFocus=false;c.getToastManager().clear();
        for(var key:new net.minecraft.client.option.KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sprintKey,c.options.sneakKey})key.setPressed(false);
        if(tick==5){c.options.getFov().setValue(70);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{var w=p.getServerWorld();for(var at:BlockPos.iterate(new BlockPos(910,-1,910),new BlockPos(945,-1,945)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var e:w.getOtherEntities(p,new Box(910,-3,910,945,15,945),e->true))e.discard();w.setTimeOfDay(6000);p.changeGameMode(GameMode.CREATIVE);p.teleport(w,927.5,0,927.5,Set.of(),180,0);});}
        if(tick<20)return;
        c.player.setYaw(180);c.player.setPitch(0);
        int frame=tick-20,index=frame/330,step=frame%330;
        if(index<8){var t=index<7?WeaponType.values()[index]:null;String name=t==null?"rocket_launcher":t.id;
            if(step==0)equip(c,t==null?Raids.LAUNCHER:Weapons.ALL.stream().filter(g->g.type==t).findFirst().orElseThrow());
            if(step==10){check(!EquipClient.ready(),"native deploy gate "+name);shot(c,name+"-deploy");}
            if(step==70){check(EquipClient.ready(),"deploy completed "+name);shot(c,name+"-idle");c.options.useKey.setPressed(true);}
            if(step==112){check(t==null?RaidClient.ads>.98:WeaponClient.ads>.98,"settled ADS "+name);shot(c,name+"-aim");}
            if(step==115)c.options.attackKey.setPressed(true);
            if(step==116)c.options.attackKey.setPressed(false);
            if(step==117)shot(c,name+"-fire");
            if(step==130){c.options.useKey.setPressed(false);if(t==null)RaidClient.reload();else if(t!=WeaponType.BOW)WeaponClient.reload();}
            if(step==160)shot(c,name+"-reload");
            if(step==320){if(t!=WeaponType.BOW)check(t==null?Raids.rounds(c.player.getMainHandStack())==1:Weapons.rounds(c.player.getMainHandStack())==t.capacity,"full reload "+name);shot(c,name+"-loaded");}return;
        }
        int toolsFrame=frame-8*330,toolIndex=toolsFrame/175,local=toolsFrame%175;
        if(toolIndex<10){var tool=toolIndex<8?ToolType.values()[toolIndex]:null;String name=tool!=null?tool.id:toolIndex==8?"hammer":"building_plan";
            if(local==0)equip(c,tool!=null?Mining.tool(tool):toolIndex==8?Rustcraft.HAMMER:Rustcraft.PLAN);
            if(local==10){check(!ToolClient.ready(),"tool deploy gate "+name);shot(c,name+"-deploy");}
            if(local==70){check(ToolClient.ready(),"tool deploy completed "+name);shot(c,name+"-idle");}
            if(local==80){if(tool!=null)MiningClient.press();else ToolClient.play("fire");}
            if(local==84){check(!ToolClient.ready(),"tool swing busy "+name);swingStart=ToolClient.start;shot(c,name+"-swing");if(tool!=null)MiningClient.press();}
            if(local==90){check(ToolClient.start==swingStart,"repeat click preserves swing "+name);shot(c,name+"-swing-late");}
            if(local==168){check(ToolClient.ready(),"full swing completed "+name);shot(c,name+"-ready");}return;
        }
        int hidden=toolsFrame-10*175,v=hidden/80,s=hidden%80;
        if(v<3){int[][] sizes={{1330,720,2},{916,611,2},{640,480,3}};
            if(s==0){c.getWindow().setWindowedSize(sizes[v][0],sizes[v][1]);c.options.getGuiScale().setValue(sizes[v][2]);c.onResolutionChanged();equip(c,AmmoType.RIFLE.item());}
            if(s==15){check(!HeldVisuals.nativeModel(c.player.getMainHandStack()),"ammo icon has no held model");shot(c,"hidden-ammo-"+v);equip(c,Rustcraft.WOOD);}
            if(s==32){check(!HeldVisuals.nativeModel(c.player.getMainHandStack()),"resource icon has no held model");shot(c,"hidden-resource-"+v);equip(c,Items.AIR);}
            if(s==50){check(c.player.getMainHandStack().isEmpty()&&!HeldVisuals.nativeModel(c.player.getMainHandStack()),"empty hand hidden");shot(c,"empty-hotbar-"+v);}
            return;
        }
        Fixes0819ClientQA.tick(c,hidden-3*80);
        /* org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_ANIMATIONS_0819_CLIENT_QA_OK: eight weapons deploy/idle/ADS/fire/reload/loaded; ten tools deploy/idle/swing/busy/ready; warm hand tint; empty hand, ammo and resources at three GUI sizes");c.scheduleStop(); */
    }
}
