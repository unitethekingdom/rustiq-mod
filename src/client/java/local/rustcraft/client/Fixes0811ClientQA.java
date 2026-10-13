package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;

/** Natural input on a roof over a half wall, plus real container mouse callbacks. */
public final class Fixes0811ClientQA {
    private static volatile String failure;
    private static double peak,startX,lootTime;
    private static boolean shift,held;
    private static RaidEntity box;
    private static int mx,my;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustcraft QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> action){c.getServer().execute(()->{try{action.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("QA0811",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0811-"+name+".png",c.getFramebuffer(),m->{});}
    private static BuildPiece part(ServerPlayerEntity p,PieceKind kind,double x,double y,double z,double yaw,BuildPiece support){var pose=new Geometry.Pose(x,y,z,yaw);var cell=Geometry.cells(kind,pose).keySet().iterator().next();var b=new BuildPiece(UUID.randomUUID(),Construction.block(cell),pose,kind,p.getUuid());if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void hover(RustFitHandledScreen<?> s,int id){var slot=s.getScreenHandler().getSlot(id);mx=(int)((s.left()+slot.x+4)*s.uiScale());my=(int)((s.top()+slot.y+4)*s.uiScale());s.mouseMoved(mx,my);var c=MinecraftClient.getInstance();org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getHandle(),mx*c.getWindow().getScaleFactor(),my*c.getWindow().getScaleFactor());}
    public static void tick(MinecraftClient c,int t){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;
        if(t==60)server(c,p->{var w=p.getServerWorld();for(var at:BlockPos.iterate(new BlockPos(1680,-1,1680),new BlockPos(1760,-1,1730)))w.setBlockState(at,Blocks.STONE.getDefaultState());w.setTimeOfDay(6000);p.changeGameMode(GameMode.SURVIVAL);p.getInventory().clear();p.teleport(w,1700,0,1700,Set.of(),-90,0);});
        if(t==95){peak=0;c.options.jumpKey.setPressed(true);}if(t==96)c.options.jumpKey.setPressed(false);
        if(t>=95&&t<130)peak=Math.max(peak,c.player.getY());
        if(t==130){check(peak>1.08&&peak<1.17,"short ordinary jump; peak="+peak);shot(c,"ordinary-jump");}
        if(t==135){startX=c.player.getX();c.options.forwardKey.setPressed(true);}if(t==155)c.options.forwardKey.setPressed(false);
        if(t==160){double distance=c.player.getX()-startX;check(distance>3&&distance<3.4,"ordinary walk about 3.2 m/s; distance="+distance);}
        if(t==170)server(c,p->{var front=part(p,PieceKind.FOUNDATION,1710,0,1700,0,null);var base=part(p,PieceKind.FOUNDATION,1713,0,1700,0,null);var half=part(p,PieceKind.HALF_WALL,1714.5,1,1700,90,base);part(p,PieceKind.FLOOR,1713,2.5,1700,0,half);part(p,PieceKind.WALL,1713,1,1698.5,0,base);part(p,PieceKind.WALL,1713,1,1701.5,0,base);p.teleport(p.getServerWorld(),1710.65,1,1700,Set.of(),-90,0);});
        if(t==190)shot(c,"half-wall-roof-before");
        if(t==195){c.options.forwardKey.setPressed(true);c.options.jumpKey.setPressed(true);}if(t==196)c.options.jumpKey.setPressed(false);if(t==214)c.options.forwardKey.setPressed(false);
        if(t==235){check(c.player.isOnGround()&&Math.abs(c.player.getY()-2.5)<.01,"natural jump lands on roof over half wall; pos="+c.player.getPos());shot(c,"half-wall-roof-landed");server(c,p->check(p.isOnGround()&&Math.abs(p.getY()-2.5)<.01,"server confirms roof landing without clipping"));}
        if(t==250)server(c,p->{p.teleport(p.getServerWorld(),1740,0,1700,Set.of(),0,0);box=new RaidEntity(Raids.ENTITY,p.getWorld());box.kind(RaidKind.BOX_LARGE);box.setPosition(1742,0,1700);p.getServerWorld().spawnEntity(box);p.getInventory().clear();p.getInventory().setStack(9,new ItemStack(Rustcraft.WOOD,77));p.getInventory().setStack(10,new ItemStack(Rustcraft.STONES,43));p.getInventory().setStack(11,new ItemStack(Rustcraft.METAL,29));p.openHandledScreen(box);});
        if(t==280){check(c.currentScreen instanceof RustStorageScreen,"storage opens");var s=(RustStorageScreen)c.currentScreen;s.shiftInput(()->shift);s.lootInput(()->held,()->lootTime);shift=true;hover(s,48);s.mouseClicked(mx,my,0);s.mouseReleased(mx,my,0);}
        if(t==290){server(c,p->check(p.getInventory().getStack(9).getCount()==77&&box.isEmpty(),"Shift LMB leaves inventory and container unchanged"));var s=(RustStorageScreen)c.currentScreen;shift=false;s.mouseClicked(mx,my,1);s.mouseReleased(mx,my,1);}
        if(t==302){server(c,p->check(p.getInventory().getStack(9).isEmpty()&&box.getStack(0).getCount()==77&&p.currentScreenHandler.getCursorStack().isEmpty(),"RMB transfers entire stack with no half pickup"));var s=(RustStorageScreen)c.currentScreen;shift=true;held=true;lootTime=0;hover(s,49);s.mouseClicked(mx,my,1);}
        if(t==305){hover((RustStorageScreen)c.currentScreen,50);lootTime=.1;}
        if(t==310){server(c,p->check(p.getInventory().getStack(10).getCount()==43,"no early hover transfer"));shot(c,"hover-delay");}
        if(t==312)lootTime=.201;if(t==321)lootTime=.402;
        if(t==335){held=false;shift=false;c.currentScreen.mouseReleased(mx,my,1);server(c,p->check(p.getInventory().getStack(10).isEmpty()&&p.getInventory().getStack(11).isEmpty()&&box.getStack(1).getCount()==43&&box.getStack(2).getCount()==29,"timed hover moves each queued whole stack once"));shot(c,"hover-transferred");}
        if(t==345){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_0811_CLIENT_QA_OK: short natural jump, faster walk, roof over half-wall landing confirmed by server, Shift LMB disabled, RMB full stack, timed native hover circle and transfer");c.scheduleStop();}
    }
}
