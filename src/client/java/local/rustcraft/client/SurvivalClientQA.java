package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;

final class SurvivalClientQA {
    private static int tick;
    private static volatile boolean ready;
    private static volatile String failure;
    private static RaidEntity bag,cover,sleeper;
    private static void check(boolean value,String why){if(!value)throw new IllegalStateException("Rustcraft QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> action){c.getServer().execute(()->{try{action.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA: survival",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"fix088-"+name+".png",c.getFramebuffer(),m->{});}
    private static void look(MinecraftClient c,Vec3d at){var d=at.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z))));}
    private static void click(RustMapScreen s,int x,int y){s.mouseClicked((s.uiLeft()+x)*s.uiScale(),(s.uiTop()+y)*s.uiScale(),0);}
    static void tick(MinecraftClient c){
        if(failure!=null)throw new IllegalStateException(failure);if(tick>=5&&!ready)return;
        int t=++tick;c.getToastManager().clear();
        for(var key:new net.minecraft.client.option.KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.sneakKey,c.options.jumpKey,c.options.sprintKey})key.setPressed(false);
        if(t==5)server(c,p->{
            var w=p.getServerWorld();w.setTimeOfDay(6000);p.changeGameMode(GameMode.CREATIVE);
            for(var b:BlockPos.iterate(new BlockPos(890,-1,890),new BlockPos(930,-1,930)))w.setBlockState(b,Blocks.STONE.getDefaultState());
            for(var b:BlockPos.iterate(new BlockPos(1090,-1,890),new BlockPos(1110,-1,910)))w.setBlockState(b,Blocks.GRASS_BLOCK.getDefaultState());
            p.teleport(w,902.5,0,908.5,Set.of(),180,0);p.getInventory().clear();
            cover=new RaidEntity(Raids.ENTITY,w);cover.kind(RaidKind.BARRICADE);cover.setPosition(902.5,0,904.5);cover.health(100);cover.lastUsed=w.getTime();w.spawnEntity(cover);Survival.remember(cover);
            bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.SLEEPING_BAG);bag.owner=p.getUuid();bag.setPosition(908.5,0,904.5);bag.health(200);bag.setCustomName(net.minecraft.text.Text.literal("Дом"));w.spawnEntity(bag);Survival.remember(bag);
            var far=new RaidEntity(Raids.ENTITY,w);far.kind(RaidKind.SLEEPING_BAG);far.owner=p.getUuid();far.setPosition(1100.5,0,900.5);far.health(200);far.readyAt=w.getTime()+12000;far.setCustomName(net.minecraft.text.Text.literal("Дальний мешок"));w.spawnEntity(far);Survival.remember(far);
            // Populate map with sampled loaded terrain without generating unknown chunks.
            for(int z=880;z<=1120;z+=16)for(int x=880;x<=1120;x+=16)w.getChunk(x>>4,z>>4);
            Survival.sendMap(p,1000,910,512,true);ready=true;
        });
        if(t==25){c.getWindow().setWindowedSize(1280,900);c.options.getGuiScale().setValue(2);c.onResolutionChanged();look(c,cover.getPos().add(0,1.2,0));}
        if(t==40)shot(c,"barricade-native");
        if(t==43)server(c,p->p.teleport(p.getServerWorld(),908.5,0,908.5,Set.of(),180,30));
        if(t==55){look(c,bag.getPos());shot(c,"sleeping-bag-native");}
        if(t==60)server(c,p->{p.getInventory().setStack(0,new ItemStack(Survival.BAG));p.getInventory().selectedSlot=0;p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});
        if(t>=65&&t<=85)look(c,new Vec3d(911.5,0,905.5));
        if(t==78)shot(c,"bag-preview-orange");
        if(t==88)server(c,p->{p.teleport(p.getServerWorld(),926.5,0,920.5,Set.of(),180,40);var state=SurvivalState.get(p.getServer());for(var n:Survival.owned(p,RaidKind.SLEEPING_BAG))n.remove("owner");bag.owner=null;state.markDirty();Survival.sendMap(p,1000,910,512,true);});
        if(t>=98&&t<=114)look(c,new Vec3d(926.5,0,918));
        if(t==110)shot(c,"bag-preview-green");
        if(t==116)server(c,p->{bag.owner=p.getUuid();Survival.remember(bag);for(var n:SurvivalState.get(p.getServer()).entries.values())if(n.getInt("kind")==RaidKind.SLEEPING_BAG.ordinal())n.putUuid("owner",p.getUuid());p.getInventory().clear();p.teleport(p.getServerWorld(),908.5,0,908.5,Set.of(),180,25);Survival.sendMap(p,1000,910,512,true);});
        if(t==128)server(c,p->{sleeper=new RaidEntity(Raids.ENTITY,p.getWorld());sleeper.kind(RaidKind.SLEEPER);sleeper.setPosition(908.5,0,906.5);sleeper.health(100);sleeper.setCustomName(net.minecraft.text.Text.literal("Спящий игрок"));sleeper.setStack(9,new ItemStack(Rustcraft.WOOD,300));p.getServerWorld().spawnEntity(sleeper);});
        if(t==143){look(c,sleeper.getPos().add(0,.15,0));shot(c,"sleeping-player");}
        if(t==146)server(c,p->p.openHandledScreen(sleeper));
        if(t==160){check(c.currentScreen instanceof RustStorageScreen,"sleeper opens normal inventory/loot panel");shot(c,"sleeping-player-loot");c.player.closeHandledScreen();c.setScreen(null);}
        int f=t-175,variant=f/65,step=f%65;int[][] sizes={{1280,900,2},{916,611,2},{640,480,3}};
        if(f>=0&&variant<3){
            if(step==0){c.setScreen(null);c.getWindow().setWindowedSize(sizes[variant][0],sizes[variant][1]);c.options.getGuiScale().setValue(sizes[variant][2]);c.onResolutionChanged();c.setScreen(new RustMapScreen(false));}
            if(step==25){check(SurvivalClient.mapTexture!=null&&SurvivalClient.markers.size()==2,"terrain and both bags received from server");shot(c,"map-"+variant);}
            if(step==30){var s=(RustMapScreen)c.currentScreen;s.mouseScrolled(100,100,0,1);s.mouseClicked((s.uiLeft()+200)*s.uiScale(),(s.uiTop()+200)*s.uiScale(),0);s.mouseDragged((s.uiLeft()+235)*s.uiScale(),(s.uiTop()+205)*s.uiScale(),0,35*s.uiScale(),5*s.uiScale());s.mouseReleased(100,100,0);}
            if(step==50)shot(c,"map-pan-"+variant);
            return;
        }
        if(t==375){c.setScreen(null);server(c,p->{p.closeHandledScreen();p.changeGameMode(GameMode.SURVIVAL);p.damage(p.getDamageSources().genericKill(),1000);});}
        if(t==415){check(c.currentScreen instanceof CombatClient.DeathMenu,"actual player death opens map respawn screen");shot(c,"death-map-small");c.getWindow().setWindowedSize(1280,900);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(t==435){shot(c,"death-map-large");var s=(RustMapScreen)c.currentScreen;int row=0;for(var marker:SurvivalClient.markers.stream().filter(m->m.kind()==0).toList()){if(marker.id().equals(bag.getUuid()))break;row++;}click(s,20+115*row+20,296+10);click(s,300,385);}
        if(t==465){check(c.player.isAlive()&&c.currentScreen==null,"click bag respawn restores live gameplay");server(c,p->{check(p.getPos().squaredDistanceTo(bag.getPos().add(0,.4,0))<1,"client packet respawns at selected bag");check(bag.readyAt>p.getWorld().getTime()+11800,"bag cooldown resets after actual UI click");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_SURVIVAL_CLIENT_QA_OK: native cover/bag/sleeper; orange and green preview; sleeper loot; terrain and own bag map, pan/zoom at three scales; actual death map and selected-bag C2S respawn");});}
        if(t==485)c.scheduleStop();
    }
}
