package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.raid.*;
import local.rustcraft.medical.Medical;
import local.rustcraft.weapon.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class Fixes0813ClientQA {
    private static volatile String failure;private static ItemEntity drop;private static RaidEntity bag,box;private static double clock;private static boolean held;private static int mx,my;
    private static void check(boolean v,String why){if(!v)throw new IllegalStateException("Rustcraft QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0813-"+name+".png",c.getFramebuffer(),m->{});}
    private static void aim(MinecraftClient c,Vec3d point){var d=point.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    private static void cursor(RustFitHandledScreen<?> s,int id){var slot=s.getScreenHandler().getSlot(id);mx=(int)((s.left()+slot.x+4)*s.uiScale());my=(int)((s.top()+slot.y+4)*s.uiScale());s.mouseMoved(mx,my);org.lwjgl.glfw.GLFW.glfwSetCursorPos(MinecraftClient.getInstance().getWindow().getHandle(),mx*MinecraftClient.getInstance().getWindow().getScaleFactor(),my*MinecraftClient.getInstance().getWindow().getScaleFactor());}
    public static void tick(MinecraftClient c,int t){
        if(failure!=null)throw new IllegalStateException(failure);
        if(t==50)server(c,p->{var w=p.getServerWorld();for(var pos:BlockPos.iterate(new BlockPos(2000,-1,2000),new BlockPos(2050,-1,2040)))w.setBlockState(pos,Blocks.STONE.getDefaultState());w.setTimeOfDay(6000);p.changeGameMode(GameMode.SURVIVAL);p.getInventory().clear();p.teleport(w,2010,0,2010,Set.of(),0,48);drop=new ItemEntity(w,2010,.7,2011.55,new ItemStack(Rustcraft.WOOD,77));drop.setVelocity(.01,0,.01);drop.resetPickupDelay();w.spawnEntity(drop);bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.LOOT_BAG);bag.setPosition(2012,0,2011);bag.setStack(0,new ItemStack(Rustcraft.STONES,50));w.spawnEntity(bag);});
        if(t==95)aim(c,c.world.getEntityById(drop.getId()).getBoundingBox().getCenter());
        if(t==100){check(GroundLootClient.target()!=null&&c.hasOutline(GroundLootClient.target()),"single-item sack retains white outline");check(AddonModels.model("ground_item_bag")!=AddonModels.model("loot_bag"),"ground and container bags are distinct native assets");shot(c,"ground-item-sack");}
        if(t==110)aim(c,c.world.getEntityById(bag.getId()).getBoundingBox().getCenter());
        if(t==115){check(!c.hasOutline(c.world.getEntityById(bag.getId())),"container loot bag has no outline");shot(c,"container-bag-no-outline");}
        if(t==125)server(c,p->{box=new RaidEntity(Raids.ENTITY,p.getWorld());box.kind(RaidKind.BOX_LARGE);box.setPosition(2010,0,2012);p.getServerWorld().spawnEntity(box);p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(Rustcraft.WOOD,77));p.getInventory().setStack(10,new ItemStack(Rustcraft.STONES,43));p.getInventory().setStack(11,new ItemStack(Rustcraft.METAL,29));p.openHandledScreen(box);});
        if(t==145){check(c.currentScreen instanceof RustStorageScreen,"storage opens");var s=(RustStorageScreen)c.currentScreen;clock=0;held=false;s.lootInput(()->held,()->clock);cursor(s,48);s.mouseClicked(mx,my,1);s.mouseReleased(mx,my,1);}
        if(t==148){clock=.1;shot(c,"ordinary-rmb-circle");server(c,p->check(p.getInventory().getStack(9).getCount()==77&&box.isEmpty(),"ordinary RMB waits for timer"));}
        if(t==154)clock=.201;
        if(t==163){server(c,p->check(p.getInventory().getStack(9).isEmpty()&&box.getStack(0).getCount()==77,"single RMB transfers full stack once"));held=true;clock=1;var s=(RustStorageScreen)c.currentScreen;cursor(s,49);s.mouseClicked(mx,my,1);}
        if(t==167){cursor((RustStorageScreen)c.currentScreen,50);clock=1.1;shot(c,"shift-rmb-circle");}
        if(t==173)clock=1.201;if(t==181)clock=1.402;
        if(t==190){held=false;c.currentScreen.mouseReleased(mx,my,1);server(c,p->check(p.getInventory().getStack(10).isEmpty()&&p.getInventory().getStack(11).isEmpty()&&box.getStack(1).getCount()==43&&box.getStack(2).getCount()==29,"hover moves both stacks with same delay"));c.player.closeHandledScreen();}
        int layout=t-205,variant=layout/30,phase=layout%30;int[][] sizes={{1280,900,2},{916,611,2},{640,480,3}};
        if(layout>=0&&variant<3){
            if(phase==0){c.getWindow().setWindowedSize(sizes[variant][0],sizes[variant][1]);c.options.getGuiScale().setValue(sizes[variant][2]);c.onResolutionChanged();server(c,p->{p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(Rustcraft.STONES,33));p.currentScreenHandler.sendContentUpdates();});c.setScreen(new RustInventoryScreen(c.player));}
            if(phase==5){var s=(RustInventoryScreen)c.currentScreen;held=false;clock=5+variant;s.lootInput(()->held,()->clock);cursor(s,9);s.mouseClicked(mx,my,1);s.mouseReleased(mx,my,1);}
            if(phase==9){clock=5+variant+.1;shot(c,"inventory-rmb-layout-"+variant);}
            if(phase==12)clock=5+variant+.201;
            if(phase==23){server(c,p->check(p.getInventory().getStack(9).isEmpty()&&p.getInventory().getStack(0).getCount()==33,"inventory RMB uses delayed full-stack hotbar move"));c.setScreen(null);}
        }
        if(t==300){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        int gunTime=t-330,g=gunTime/110,gp=gunTime%110;
        if(gunTime>=0&&g<2){boolean launcher=g==1;String name=launcher?"launcher":"revolver";
            if(gp==0)server(c,p->{p.teleport(p.getServerWorld(),2020,0,2010,Set.of(),0,0);p.getInventory().clear();p.getInventory().selectedSlot=0;var s=new ItemStack(launcher?Raids.LAUNCHER:Weapons.REVOLVER);if(launcher)Raids.rounds(s,1);else Weapons.rounds(s,8);p.getInventory().setStack(0,s);p.getInventory().setStack(9,new ItemStack(launcher?Raids.ROCKET:AmmoType.PISTOL.item(),20));});
            if(gp==55)shot(c,name+"-idle");if(gp>=58&&gp<=82){c.options.useKey.setPressed(true);RustFreelook.key.setPressed(false);}if(gp==74){check((launcher?RaidClient.ads:WeaponClient.ads)>.9,"ADS fully active for "+name+" ads="+(launcher?RaidClient.ads:WeaponClient.ads)+" ready="+EquipClient.ready()+" use="+c.options.useKey.isPressed()+" reload="+(launcher?RaidClient.reloading:WeaponClient.reloading)+" held="+c.player.getMainHandStack()+" age="+(WeaponClient.now()-WeaponClient.animationStart));shot(c,name+"-ads");}
            if(gp==78){if(launcher)RaidClient.press();else WeaponClient.press();}if(gp==80)shot(c,name+"-fire");
            if(gp==83){c.options.useKey.setPressed(false);if(launcher)RaidClient.reload();else WeaponClient.reload();}if(gp==94)shot(c,name+"-reload");
        }
        int medTime=t-560,m=medTime/170,mp=medTime%170;
        if(medTime>=0&&m<2){String name=m==0?"syringe":"bandage";
            if(mp==0)server(c,p->{p.getInventory().clear();p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(m==0?Medical.SYRINGE:Medical.BANDAGE,2));p.setHealth(8);});
            if(mp==12)shot(c,name+"-deploy");if(mp==65)shot(c,name+"-idle");if(mp==66)c.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);if(mp==68)shot(c,name+"-third-person");if(mp==69)c.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);if(mp==70)MedicalClient.press(false);
            if(mp==90)shot(c,name+"-heal-start");if(mp==125)shot(c,name+"-heal-end");
            if(mp==160)server(c,p->check(p.getMainHandStack().getCount()==1&&p.getHealth()>8,"medicine consumes exactly once and heals through packet"));
        }
        if(t==905)server(c,p->{p.getInventory().setStack(9,new ItemStack(Medical.SYRINGE,2));p.getInventory().setStack(10,new ItemStack(Medical.BANDAGE,3));p.currentScreenHandler.sendContentUpdates();});
        if(t==910){c.setScreen(new RustInventoryScreen(c.player));var s=(RustInventoryScreen)c.currentScreen;cursor(s,9);s.mouseClicked(mx,my,0);s.mouseReleased(mx,my,0);}
        if(t==915)shot(c,"medicine-item-details");
        if(t==920){var s=new RustCraftScreen(c.currentScreen);c.setScreen(s);double x=(s.width-360)/2d,y=(s.height-230)/2d,scale=s.uiScale();s.mouseClicked((x+30)*scale,(y+34+7*22+8)*scale,0);s.mouseReleased((x+30)*scale,(y+34+7*22+8)*scale,0);s.mouseClicked((x+86)*scale,(y+40)*scale,0);check(s.selectedRecipe()==49,"native bandage recipe category is clickable");s.verifyLayout();}
        if(t==925)shot(c,"medical-craft-category");
        if(t==935){check(WeaponModels.coldLoads==0,"native models preloaded");org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0813_CLIENT_QA_OK: distinct sacks/outline, ordinary and hover timed whole-stack transfers, three inventory scales, revolver/launcher idle ADS fire reload, native medicine draw/use and actual C2S healing");c.scheduleStop();}
    }
}
