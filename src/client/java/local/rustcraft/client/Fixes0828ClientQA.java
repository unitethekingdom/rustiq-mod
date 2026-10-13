package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import local.rustcraft.donor.building.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class Fixes0828ClientQA {
    private static volatile String failure;
    private static RaidEntity bag;private static Vec3d look;private static double lastY,peak;private static boolean climbing;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: fixes 0828",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support){var b=new BuildPiece(UUID.randomUUID(),BlockPos.ofFloored(at.x(),at.y(),at.z()),at,k,p.getUuid());b.grade=Grade.STONE;b.health=500;if(support!=null)b.supports.add(support.link());b.root=Construction.block(b.cells().keySet().iterator().next());Construction.install(p.getWorld(),b);return b;}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0828-"+name+".png",c.getFramebuffer(),m->{});}
    private static void aim(MinecraftClient c){var d=look.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    private static void action(boolean down){RustInteraction.action.setPressed(down);if(down)KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
    public static void tick(MinecraftClient c,int t){if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.sprintKey.setPressed(false);c.getToastManager().clear();if(t<70)return;
        if(t==70){c.setScreen(null);c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{var w=p.getServerWorld();p.changeGameMode(GameMode.CREATIVE);p.getInventory().clear();for(var at:BlockPos.iterate(new BlockPos(3900,-1,3900),new BlockPos(3940,0,3920)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(3900,1,3900),new BlockPos(3940,10,3920)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);w.setWeather(0,0,false,false);
            for(int i=0;i<4;i++){float yaw=i*60;double x=3905+i*8,z=3905;var base=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,z,yaw),null);var wall=piece(p,PieceKind.WALL,Geometry.adjoining(PieceKind.WALL,base.kind,base.pose,Geometry.edges(base.kind,base.pose).get(2).middle(),0),base);double a=Math.toRadians(wall.pose.yaw()),nx=-Math.sin(a),nz=Math.cos(a);var e=new RaidEntity(Raids.ENTITY,w);e.kind(RaidKind.LADDER);e.building=wall.id;e.owner=p.getUuid();e.setPosition(wall.pose.x()-nx*.175,1,wall.pose.z()-nz*.175);e.setYaw((float)wall.pose.yaw()+180);e.setBoundingBox(DeployablePlacement.bounds(e.kind(),e.getPos(),e.getYaw()));w.spawnEntity(e);piece(p,PieceKind.FLOOR,new Geometry.Pose(x,4,z,yaw),wall);}
            bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.SLEEPING_BAG);bag.owner=p.getUuid();bag.setPosition(3905,1,3913);w.spawnEntity(bag);p.teleport(w,3905,1,3915,Set.of(),180,45);
        });}
        // Repeat immediate pickup after equipping a fresh hammer, with the actual bound E.
        for(int i=0;i<3;i++){int start=110+i*40;if(t==start){server(c,p->{if(iIndex(t)>0){bag=new RaidEntity(Raids.ENTITY,p.getWorld());bag.kind(RaidKind.SLEEPING_BAG);bag.owner=p.getUuid();bag.setPosition(3905,1,3913);p.getServerWorld().spawnEntity(bag);}p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));p.getInventory().selectedSlot=0;});look=new Vec3d(3905,1.15,3913);}
            if(t>=start&&t<start+30)aim(c);if(t==start+5)action(true);if(t==start+10){check(RustInteraction.pickingUp(),"pickup progress visible during draw");shot(c,"hammer-pickup-progress-"+i);}if(t==start+25){action(false);server(c,p->check(bag.isRemoved(),"direct timed pickup after equip"));check(c.currentScreen==null,"hammer pickup opens no wheel");}
        }
        for(int i=0;i<4;i++){int start=250+i*90;float yaw=i*60;
            if(t==start)server(c,p->{p.changeGameMode(GameMode.SURVIVAL);var base=new Geometry.Pose(3905+iIndexLadder(t)*8,0,3905,yaw);var wall=Geometry.adjoining(PieceKind.WALL,PieceKind.FOUNDATION,base,Geometry.edges(PieceKind.FOUNDATION,base).get(2).middle(),0);double a=Math.toRadians(wall.yaw());p.teleport(p.getServerWorld(),wall.x()+Math.sin(a)*.53,1,wall.z()-Math.cos(a)*.53,Set.of(),(float)wall.yaw(),0);});
            if(t==start+20){lastY=c.player.getY();peak=lastY;climbing=true;c.options.forwardKey.setPressed(true);}
            if(t>=start+20&&t<start+65){double y=c.player.getY();if(RustDeployables.ladder(c.player)!=null&&climbing)check(y>=lastY-.01,"ladder has no downward jitter yaw="+yaw+" "+lastY+" -> "+y);lastY=y;peak=Math.max(peak,y);if(y>=4&&c.player.isOnGround()){c.options.forwardKey.setPressed(false);climbing=false;}if(t==start+32)shot(c,"ladder-climbing-"+i);}
            if(t==start+65){c.options.forwardKey.setPressed(false);check(peak>4,"ladder exits onto ceiling yaw="+yaw+" peak="+peak);shot(c,"ladder-top-"+i);}
        }
        if(t==620){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_FIXES_0828_CLIENT_QA_OK: repeat hammer pickup during deploy and smooth ladder climbing at four angles");c.scheduleStop();}
    }
    private static int iIndex(int t){return (t-110)/40;}
    private static int iIndexLadder(int t){return (t-250)/90;}
}
