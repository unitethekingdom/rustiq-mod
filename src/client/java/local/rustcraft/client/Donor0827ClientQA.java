package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class Donor0827ClientQA {
    private static volatile String failure;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: donor 0827",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support){var b=new BuildPiece(UUID.randomUUID(),BlockPos.ofFloored(at.x(),at.y(),at.z()),at,k,p.getUuid());b.grade=Grade.STONE;b.health=500;b.root=Construction.block(b.cells().keySet().iterator().next());if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0827-"+name+".png",c.getFramebuffer(),m->{});}
    public static void tick(MinecraftClient c,int t){if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.getToastManager().clear();if(t<70)return;
        if(t==70){c.setScreen(null);c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{var w=p.getServerWorld();p.changeGameMode(GameMode.CREATIVE);p.getInventory().clear();for(var at:BlockPos.iterate(new BlockPos(3690,-1,3690),new BlockPos(3730,0,3720)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(3690,1,3690),new BlockPos(3730,12,3720)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);w.setWeather(0,0,false,false);p.teleport(w,3700,1,3710,Set.of(),180,45);p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));p.getInventory().selectedSlot=0;
            var base=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(3700,0,3700,0),null);var wall=piece(p,PieceKind.WALL,NativeSockets.candidates(PieceKind.WALL,base.kind,base.pose,0).getFirst(),base);var roof=NativeSockets.candidates(PieceKind.ROOF,wall.kind,wall.pose,0).getFirst();piece(p,PieceKind.ROOF,roof,wall);for(var k:List.of(PieceKind.STAIRS_U,PieceKind.STAIRS_L)){double x=k==PieceKind.STAIRS_U?3706:3712;var stairBase=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,3700,0),null);var stair=NativeSockets.candidates(k,stairBase.kind,stairBase.pose,0).stream().filter(a->NativeSockets.matches(k,a,stairBase.kind,stairBase.pose)).findFirst().orElseThrow();piece(p,k,stair,stairBase);}
        });RustcraftClient.kind=PieceKind.FOUNDATION;RustcraftClient.sendSelection();}
        if(t==90)shot(c,"planner-deploy");if(t==130)shot(c,"planner-idle");
        if(t==125)server(c,p->{for(var k:List.of(PieceKind.STAIRS_L,PieceKind.STAIRS_U)){var parts=BuildingIndex.all(p.getWorld()).stream().filter(b->b.kind==k).toList();check(parts.size()==1,"native stairs remain after stability ticks: "+k+" parts="+parts);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_DONOR_STAIRS {}",parts.stream().map(b->k+" "+b.pose+" stability="+b.stability+" sections="+b.sectionMask).toList());}});
        int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3}};for(int i=0;i<3;i++){int start=140+i*35;if(t==start){var s=sizes[i];c.getWindow().setWindowedSize(s[0],s[1]);c.options.getGuiScale().setValue(s[2]);c.onResolutionChanged();c.setScreen(new RadialMenu(null,false));}if(t==start+12)shot(c,"building-wheel-"+i);if(t==start+20){var menu=(RadialMenu)c.currentScreen;menu.qaClick(ActionPayload.BUILD,PieceKind.ROOF.ordinal());check(RustcraftClient.kind==PieceKind.ROOF,"native wheel click selects roof");}}
        if(t==255){server(c,p->{p.getAbilities().flying=true;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),3700,7,3708,Set.of(),180,35);});c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}if(t>=265&&t<295){c.player.setYaw(180);c.player.setPitch(35);}if(t==280)shot(c,"native-roof-world-and-ghost");
        if(t==300){c.options.useKey.setPressed(false);server(c,p->{p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),3700,1,3710,Set.of(),180,0);var gun=new ItemStack(Raids.LAUNCHER);Raids.rounds(gun,1);p.getInventory().setStack(0,gun);p.getInventory().setStack(1,new ItemStack(Raids.ROCKET,5));p.getInventory().selectedSlot=0;p.currentScreenHandler.sendContentUpdates();});}
        if(t==312)shot(c,"launcher-deploy");if(t==380)shot(c,"launcher-hip");if(t>=385&&t<=420)c.options.useKey.setPressed(true);if(t==410){check(RaidClient.aim(1)>.98,"native ADS zoom settles");shot(c,"launcher-ads");}if(t==420)RaidClient.press();if(t==424)shot(c,"launcher-fired");if(t==425)c.options.useKey.setPressed(false);
        if(t==440){c.player.setYaw(180);c.player.setPitch(0);local.rustcraft.client.donor.FxManager.play("rocket_explosion",c.player.getEyePos().add(0,-.5,-7),new Vec3d(0,0,1));}if(t==441)shot(c,"native-explosion-flash");if(t==444)shot(c,"native-explosion");if(t==460)RaidClient.reload();if(t==485)shot(c,"launcher-reload-start");if(t==520)shot(c,"launcher-reload-insert");if(t==595){check(!RaidClient.reloading&&Raids.rounds(c.player.getMainHandStack())==1,"server reload finishes with one rocket");shot(c,"launcher-reloaded");}
        var types=WeaponType.values();for(int i=0;i<types.length;i++){int start=610+i*100;var type=types[i];if(t==start){c.options.useKey.setPressed(false);server(c,p->{var stack=new ItemStack(net.minecraft.registry.Registries.ITEM.get(Rustcraft.id(type.id)));Weapons.rounds(stack,type.capacity);p.getInventory().setStack(0,stack);p.getInventory().selectedSlot=0;p.teleport(p.getServerWorld(),3700,1,3710,Set.of(),180,0);p.getServerWorld().setTimeOfDay(iTime(type));p.currentScreenHandler.sendContentUpdates();});}if(t==start+65)shot(c,"lightmap-"+type.id+"-hip");if(t>=start+70&&t<start+95)c.options.useKey.setPressed(true);if(t==start+90)shot(c,"lightmap-"+type.id+"-ads");}
        if(t==1320){c.options.useKey.setPressed(false);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_DONOR_0827_CLIENT_QA_OK: native planner, roofs, stairs, 17-sector wheel at three scales, launcher draw/ADS/fire/reload, explosion sprites and weapon lightmap");c.scheduleStop();}
    }
    private static long iTime(WeaponType type){return type.ordinal()%2==0?6000:18000;}
}
