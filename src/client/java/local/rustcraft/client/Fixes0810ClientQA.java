package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.Survival;
import local.rustcraft.mixin.RustClientActionInvoker;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import org.slf4j.LoggerFactory;

/** Exercise Minecraft's attack/use callbacks after screen transitions, and timed screen input/render. */
final class Fixes0810ClientQA {
    private static volatile String failure;
    private static RaidEntity box,hudLoot;
    private static double lootTime;
    private static boolean held;
    private static int mouseX,mouseY;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustcraft QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA0810",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0810-"+name+".png",c.getFramebuffer(),m->{});}
    private static void prepare(MinecraftClient c,Item item,int x){
        c.setScreen(new RustInventoryScreen(c.player));c.setScreen(null);
        server(c,p->{p.closeHandledScreen();p.getInventory().clear();p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(item));p.currentScreenHandler.sendContentUpdates();p.teleport(p.getServerWorld(),x+.5,0,1500.5,Set.of(),0,35);});
    }
    private static void hover(RustFitHandledScreen<?> s,int id){var slot=s.getScreenHandler().getSlot(id);mouseX=(int)((s.left()+slot.x+4)*s.uiScale());mouseY=(int)((s.top()+slot.y+4)*s.uiScale());s.mouseMoved(mouseX,mouseY);var c=MinecraftClient.getInstance();org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getHandle(),mouseX*c.getWindow().getScaleFactor(),mouseY*c.getWindow().getScaleFactor());}
    public static void tick(MinecraftClient c,int t){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;if(Boolean.getBoolean("rustcraft.hud0810Only")&&t>=90)t+=470;
        if(t==60)server(c,p->{var w=p.getServerWorld();w.setTimeOfDay(6000);for(var pos:BlockPos.iterate(new BlockPos(1480,-1,1480),new BlockPos(1560,-1,1515)))w.setBlockState(pos,Blocks.STONE.getDefaultState());});
        if(t==90)prepare(c,Rustcraft.PLAN,1500);
        if(t==145){check(!RustInputGuard.blocked(),"released screen transition unlocks next world use");((RustClientActionInvoker)c).rustcraft$use();check(c.currentScreen instanceof RadialMenu,"RMB enters building plan wheel through Minecraft use callback");c.currentScreen.mouseReleased(c.getWindow().getScaledWidth()/2.0,c.getWindow().getScaledHeight()/2.0,1);}
        if(t==155){check(!RustInputGuard.blocked(),"screen release allows LMB");check(c.player.getMainHandStack().isOf(Rustcraft.PLAN),"planner still selected");check(EquipClient.ready(),"planner draw ready");((RustClientActionInvoker)c).rustcraft$attack();}
        if(t==166)server(c,p->check(!Construction.nearby(p.getWorld(),new Geometry.Pose(1500.5,0,1501.5,0),4).isEmpty(),"LMB constructs through live input after RMB wheel close; main="+p.getMainHandStack()+" ray="+p.raycast(p.getBlockInteractionRange(),1,false)+" yaw="+p.getYaw()+" pitch="+p.getPitch()));
        if(t==172)shot(c,"foundation-placed");
        if(t==180)prepare(c,Survival.BAG,1508);
        if(t==210)((RustClientActionInvoker)c).rustcraft$attack();
        if(t==224)server(c,p->check(!p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(1505,-1,1498,1512,4,1506),e->e.kind()==RaidKind.SLEEPING_BAG).isEmpty(),"LMB places sleeping bag after closing inventory"));
        if(t==230)shot(c,"bag-placed");
        if(t==240){prepare(c,Raids.CUPBOARD,1516);server(c,p->Construction.install(p.getWorld(),new BuildPiece(UUID.randomUUID(),new BlockPos(1516,0,1502),new Geometry.Pose(1516.5,0,1502.5,0),PieceKind.FOUNDATION,p.getUuid())));}
        if(t==270)((RustClientActionInvoker)c).rustcraft$attack();
        if(t==284)server(c,p->check(!p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(1513,-1,1498,1520,4,1506),e->e.kind()==RaidKind.CUPBOARD).isEmpty(),"LMB places cupboard after closing inventory"));
        if(t==290)shot(c,"cupboard-placed");
        if(t==300)prepare(c,Storage.SMALL,1525);
        if(t==330)((RustClientActionInvoker)c).rustcraft$attack();
        if(t==344)server(c,p->check(!p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(1522,-1,1498,1529,4,1506),e->e.kind()==RaidKind.BOX_SMALL).isEmpty(),"LMB places storage after closing inventory"));
        if(t==350)shot(c,"box-placed");
        if(t==365)server(c,p->{p.teleport(p.getServerWorld(),1540,0,1501,Set.of(),-90,0);box=new RaidEntity(Raids.ENTITY,p.getWorld());box.kind(RaidKind.BOX_LARGE);box.setPosition(1542,0,1501);box.setStack(0,new ItemStack(Rustcraft.WOOD,99));p.getServerWorld().spawnEntity(box);p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(Rustcraft.WOOD,300));p.getInventory().setStack(10,new ItemStack(Rustcraft.STONES,333));p.getInventory().setStack(11,new ItemStack(Rustcraft.METAL,88));p.openHandledScreen(box);});
        if(t==390){check(c.currentScreen instanceof RustStorageScreen,"container screen opens; actual="+c.currentScreen);var s=(RustStorageScreen)c.currentScreen;s.lootInput(()->held,()->lootTime);held=true;lootTime=0;hover(s,48);check(s.mouseClicked(mouseX,mouseY,1),"Shift RMB mouse press consumed");}
        if(t==393){hover((RustStorageScreen)c.currentScreen,49);}
        if(t==396){hover((RustStorageScreen)c.currentScreen,50);lootTime=.1;}
        if(t==400){shot(c,"hover-countdown");server(c,p->check(box.getStack(0).getCount()==99&&p.getInventory().count(Rustcraft.WOOD)==300,"no transfer before countdown"));}
        if(t==406)lootTime=.201;
        if(t==411)server(c,p->check(box.getStack(0).getCount()==399&&p.getInventory().count(Rustcraft.STONES)==333,"first stack transfers once; next stack waits cooldown"));
        if(t==416)lootTime=.402;
        if(t==426)lootTime=.603;
        if(t==436){server(c,p->check(p.getInventory().count(Rustcraft.WOOD)==0&&p.getInventory().count(Rustcraft.STONES)==0&&p.getInventory().count(Rustcraft.METAL)==0,"held cursor sweep transfers all queued stacks"));held=false;c.currentScreen.mouseReleased(mouseX,mouseY,1);shot(c,"hover-complete");}
        int phase=t-445,variant=phase/35,step=phase%35;int[][] sizes={{1280,900,2},{916,611,2},{640,480,3}};
        if(phase>=0&&variant<3){if(step==0){c.getWindow().setWindowedSize(sizes[variant][0],sizes[variant][1]);c.options.getGuiScale().setValue(sizes[variant][2]);c.onResolutionChanged();var s=(RustStorageScreen)c.currentScreen;held=true;lootTime=1+variant;s.lootInput(()->held,()->lootTime);hover(s,0);s.mouseClicked(mouseX,mouseY,1);}if(step==8)lootTime=1+variant+.1;if(step==12)shot(c,"hover-layout-"+variant);if(step==23){held=false;c.currentScreen.mouseReleased(mouseX,mouseY,1);}}
        if(t==560){c.player.closeHandledScreen();c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{p.getInventory().clear();p.currentScreenHandler.sendContentUpdates();p.teleport(p.getServerWorld(),1533,0,1500.5,Set.of(),0,15);hudLoot=LootWorld.create(p.getServerWorld(),RaidKind.BARREL_FUEL,new Vec3d(1533,0,1503.5),0);p.getServerWorld().spawnEntity(hudLoot);});}
        if(t==590)shot(c,"barrel-no-action-text");
        if(t==600)server(c,p->{p.teleport(p.getServerWorld(),1533,0,1500.5,Set.of(),0,23);hudLoot.discard();hudLoot=LootWorld.create(p.getServerWorld(),RaidKind.CRATE_TOOLS,new Vec3d(1533,0,1503.5),0);p.getServerWorld().spawnEntity(hudLoot);});
        if(t==630){check(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult h&&h.getEntity() instanceof RaidEntity e&&e.kind()==RaidKind.CRATE_TOOLS,"no-HP screenshot really targets the loot crate");shot(c,"world-crate-no-hp");}
        if(t==640){LoggerFactory.getLogger("Rustcraft").info(Boolean.getBoolean("rustcraft.hud0810Only")?"RUSTCRAFT_HUD_0810_QA_OK: barrel and targeted loot crate HUD captured":"RUSTCRAFT_0810_QA_OK: Minecraft attack/use callbacks place foundation, sleeping bag, cupboard and storage after menus; hover mouseClicked/mouseMoved/render countdown, queue cadence and authoritative multi-stack transfer; native timer at three viewports");c.scheduleStop();}
    }
}
