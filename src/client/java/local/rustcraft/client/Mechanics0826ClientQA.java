package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class Mechanics0826ClientQA {
    private static volatile String failure;private static RaidEntity oven,large,ladder;private static BuildPiece roof;private static double maxY,ladderPeak;private static boolean landed;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: mechanics 0826",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,p.getUuid());b.grade=Grade.STONE;b.health=500;if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static RaidEntity entity(ServerPlayerEntity p,RaidKind k,Vec3d at,float yaw,BuildPiece support){var e=new RaidEntity(Raids.ENTITY,p.getWorld());e.kind(k);e.owner=p.getUuid();e.health(k.maxHealth());e.building=support==null?null:support.id;e.setPosition(at);e.setYaw(yaw);e.setBoundingBox(DeployablePlacement.bounds(k,at,yaw));p.getServerWorld().spawnEntity(e);return e;}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0826-"+name+".png",c.getFramebuffer(),m->{});}
    public static void tick(MinecraftClient c,int t){if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.sprintKey.setPressed(false);c.getToastManager().clear();if(t<70)return;
        if(t==70){c.setScreen(null);c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{var w=p.getServerWorld();p.changeGameMode(GameMode.SURVIVAL);p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.getInventory().clear();for(var at:BlockPos.iterate(new BlockPos(3290,-1,3290),new BlockPos(3320,0,3310)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(3290,1,3290),new BlockPos(3320,10,3310)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);w.setWeather(0,0,false,false);
            var base=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(3300,0,3300,0),null);var north=piece(p,PieceKind.WALL,new Geometry.Pose(3300,1,3298.5,0),base);piece(p,PieceKind.HALF_WALL,new Geometry.Pose(3300,1,3301.5,0),base);roof=piece(p,PieceKind.FLOOR,new Geometry.Pose(3300,4,3300,0),north);p.teleport(w,3300,2.501,3301.82,Set.of(),180,10);
            oven=entity(p,RaidKind.FURNACE,new Vec3d(3307,.012,3300),0,null);oven.setStack(3,new ItemStack(RustResources.SULFUR,7));oven.setStack(0,new ItemStack(Rustcraft.WOOD,1000));oven.setStack(1,new ItemStack(local.rustcraft.mining.Mining.SULFUR_ORE,1000));oven.setStack(2,new ItemStack(local.rustcraft.mining.Mining.METAL_ORE,1000));large=entity(p,RaidKind.FURNACE_LARGE,new Vec3d(3315,.012,3300),0,null);large.setStack(0,new ItemStack(Rustcraft.WOOD,1000));for(int i=2;i<7;i++)large.setStack(i,new ItemStack(local.rustcraft.mining.Mining.HQM_ORE,1000));
            ladder=entity(p,RaidKind.LADDER,new Vec3d(3300,1,3298.325),180,north);
        });}
        if(t>=90&&t<160){c.player.setYaw(180);c.player.setPitch(10);}
        if(t==100)shot(c,"half-wall-before-jump");if(t==105){maxY=2.5;landed=false;c.options.forwardKey.setPressed(true);c.options.jumpKey.setPressed(true);}if(t==107)c.options.jumpKey.setPressed(false);
        if(t>=105&&t<150){maxY=Math.max(maxY,c.player.getY());org.slf4j.LoggerFactory.getLogger("Rustcraft").info("JUMP26 {} y={} z={} vy={} ground={}",t,c.player.getY(),c.player.getZ(),c.player.getVelocity().y,c.player.isOnGround());if(c.player.getY()>3.99&&c.player.isOnGround()){landed=true;c.options.forwardKey.setPressed(false);}}
        if(t==150){c.options.forwardKey.setPressed(false);shot(c,"half-wall-jump-result");check(landed,"jump from half wall onto normal ceiling, max="+maxY+" final="+c.player.getY());server(c,p->{p.changeGameMode(GameMode.CREATIVE);p.teleport(p.getServerWorld(),3310,1,3305,Set.of(),145,10);});}
        if(t>=175&&t<205){c.player.setYaw(145);c.player.setPitch(10);}if(t==200)shot(c,"native-furnaces-and-ladder");
        if(t==205)server(c,p->{p.teleport(p.getServerWorld(),3307,1,3302.5,Set.of(),180,10);p.openHandledScreen(oven);});
        if(t==230){check(c.currentScreen instanceof RustFurnaceScreen,"native oven menu");var h=(FurnaceScreenHandler)c.player.currentScreenHandler;var screen=(RustFurnaceScreen)c.currentScreen;screen.mouseClicked((screen.left()+470)*screen.uiScale(),(screen.top()+334)*screen.uiScale(),0);screen.mouseReleased((screen.left()+470)*screen.uiScale(),(screen.top()+334)*screen.uiScale(),0);shot(c,"furnace-ui-0");}
        if(t==250){check(((FurnaceScreenHandler)c.player.currentScreenHandler).lit(),"real power button click lights furnace");shot(c,"furnace-lit-ui");}
        if(t==255){var screen=(RustFurnaceScreen)c.currentScreen;var slot=c.player.currentScreenHandler.getSlot(3);screen.mouseClicked((screen.left()+slot.x+4)*screen.uiScale(),(screen.top()+slot.y+4)*screen.uiScale(),1);screen.mouseReleased((screen.left()+slot.x+4)*screen.uiScale(),(screen.top()+slot.y+4)*screen.uiScale(),1);}
        if(t==256)check(c.player.currentScreenHandler.getSlot(3).hasStack(),"RMB furnace output is not transferred instantly");
        if(t==265){check(!c.player.currentScreenHandler.getSlot(3).hasStack(),"RMB furnace output transfers after delay");check(c.player.getInventory().contains(new ItemStack(RustResources.SULFUR)),"whole furnace output stack reaches player");}
        int[][] sizes={{960,540,2},{1600,900,3},{1280,720,4}};for(int i=0;i<3;i++){if(t==270+i*40){var s=sizes[i];c.getWindow().setWindowedSize(s[0],s[1]);c.options.getGuiScale().setValue(s[2]);c.onResolutionChanged();}if(t==290+i*40){check(c.currentScreen instanceof RustFurnaceScreen,"furnace screen at scale "+i);shot(c,"furnace-ui-"+(i+1));}}
        if(t==380){c.player.closeHandledScreen();server(c,p->p.teleport(p.getServerWorld(),3315,3,3308,Set.of(),180,10));}if(t>=385&&t<400){c.player.setYaw(180);c.player.setPitch(10);}if(t==395)shot(c,"large-furnace-world");
        if(t==400){c.player.closeHandledScreen();server(c,p->{p.teleport(p.getServerWorld(),3315,1,3303.8,Set.of(),180,10);p.openHandledScreen(large);});}if(t==430){check(c.currentScreen instanceof RustFurnaceScreen,"large oven screen");var h=(FurnaceScreenHandler)c.player.currentScreenHandler;net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new FurnaceSwitchPayload(h.syncId,true));shot(c,"large-furnace-ui");}
        if(t==450){c.player.closeHandledScreen();server(c,p->p.teleport(p.getServerWorld(),3300,1,3295,Set.of(),0,0));}if(t>=455&&t<470){c.player.setYaw(0);c.player.setPitch(0);}if(t==465)shot(c,"ladder-front");
        if(t==470){c.player.closeHandledScreen();server(c,p->{p.changeGameMode(GameMode.SURVIVAL);p.teleport(p.getServerWorld(),3300,1,3298.08,Set.of(),0,0);});}
        if(t==495)ladderPeak=c.player.getY();if(t>=495&&t<560){c.player.setYaw(0);c.player.setPitch(0);ladderPeak=Math.max(ladderPeak,c.player.getY());c.options.forwardKey.setPressed(!(ladderPeak>=4&&c.player.isOnGround()&&c.player.getZ()>3298.6));org.slf4j.LoggerFactory.getLogger("Rustcraft").info("LADDER26 {} y={} z={} present={}",t,c.player.getY(),c.player.getZ(),RustDeployables.ladder(c.player)!=null);if(t==505)shot(c,"ladder-climbing");if(t==520)shot(c,"ladder-climbing-top");}if(t==550){c.player.setPitch(55);shot(c,"ladder-climb");}
        if(t==560){c.options.forwardKey.setPressed(false);check(ladderPeak>4,"actual ladder climb reaches wall top: "+ladderPeak);server(c,p->{p.changeGameMode(GameMode.CREATIVE);p.teleport(p.getServerWorld(),3307,1,3302.5,Set.of(),180,10);});}
        if(t>=570&&t<=590){c.player.setYaw(180);c.player.setPitch(10);}
        if(t==590)shot(c,"furnace-burning");
        if(t==600)server(c,p->{p.changeGameMode(GameMode.SURVIVAL);p.getInventory().setStack(0,new ItemStack(Furnaces.SMALL));p.getInventory().selectedSlot=0;p.teleport(p.getServerWorld(),3310,1,3307,Set.of(),180,55);});
        if(t>=605&&t<630){c.player.setYaw(180);c.player.setPitch(55);}if(t==620){shot(c,"furnace-placement-ghost");DeploymentClient.press();}
        if(t==635)server(c,p->{check(p.getMainHandStack().isEmpty(),"actual oven placement consumes item");check(p.getWorld().getEntitiesByClass(RaidEntity.class,new Box(3306,0,3303,3313,4,3309),e->e.kind()==RaidKind.FURNACE).size()==1,"real client placement creates native oven");});
        if(t==640)server(c,p->{p.getInventory().setStack(0,new ItemStack(Furnaces.LADDER));p.teleport(p.getServerWorld(),3300.85,1,3296,Set.of(),0,0);});
        if(t>=645&&t<670){c.player.setYaw(0);c.player.setPitch(0);}if(t==660){shot(c,"ladder-placement-ghost");DeploymentClient.press();}
        if(t==675)server(c,p->{check(p.getMainHandStack().isEmpty(),"actual ladder placement consumes item");check(p.getWorld().getEntitiesByClass(RaidEntity.class,new Box(3298,0,3297,3302,5,3300),e->e.kind()==RaidKind.LADDER).size()==2,"real client placement creates wall ladder");});
        if(t==680)server(c,p->{p.changeGameMode(GameMode.CREATIVE);p.getInventory().setStack(0,new ItemStack(local.rustcraft.survival.Survival.BARRICADE));p.teleport(p.getServerWorld(),3300,4,3300,Set.of(),0,65);});
        if(t>=685&&t<720){c.player.setYaw(0);c.player.setPitch(65);}if(t==705)shot(c,"barricade-rejected-on-ceiling");
        if(t==720){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_MECHANICS_0826_CLIENT_QA_OK: half-wall to full ceiling jump, native models, oven GUI at four sizes, large oven categories and actual ladder climbing");c.scheduleStop();}
    }
}
