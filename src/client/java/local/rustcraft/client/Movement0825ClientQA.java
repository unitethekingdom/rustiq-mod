package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.weapon.HeldActionGate;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
/** Real client input/physics, packets and HUD; exclusively an isolated run-qa world. */
public final class Movement0825ClientQA {
    private static volatile String failure;
    private static BuildPiece wall;
    private static double maxY;
    private static boolean landed,captured;
    private static int x;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: movement 0825",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,p.getUuid());b.grade=Grade.STONE;b.health=500;if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0825-"+name+".png",c.getFramebuffer(),m->{});}
    private static void setup(MinecraftClient c,int index){
        c.setScreen(null);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);maxY=1;landed=false;captured=false;x=2800+index*24;
        int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3},{1280,720,4}};var size=sizes[index>=6&&index<10?index-6:0];c.getWindow().setWindowedSize(size[0],size[1]);c.options.getGuiScale().setValue(size[2]);c.onResolutionChanged();
        server(c,p->{var w=p.getServerWorld();p.getInventory().clear();p.getInventory().selectedSlot=0;p.changeGameMode(index<6?GameMode.SURVIVAL:GameMode.CREATIVE);p.getAbilities().flying=false;p.setNoGravity(false);p.sendAbilitiesUpdate();
            for(var at:BlockPos.iterate(new BlockPos(x-8,-1,2792),new BlockPos(x+8,0,2808)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(x-8,1,2792),new BlockPos(x+8,9,2808)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);w.setWeather(0,0,false,false);
            var base=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,2800,0),null);double yaw=index==3?45:0;wall=piece(p,index<5?PieceKind.HALF_WALL:PieceKind.WALL,new Geometry.Pose(x,1,2800,yaw),base);
            if(index==1)piece(p,PieceKind.FLOOR,new Geometry.Pose(x,2.5,2798.5,0),wall);
            if(index==2)piece(p,PieceKind.TRIANGLE_FLOOR,new Geometry.Pose(x,2.5,2800,180),wall);
            if(index==4)w.setBlockState(new BlockPos(x,4,2800),Blocks.STONE.getDefaultState());
            if(index>=6)Construction.update(w,wall,Grade.STONE,400);
            var offset=wall.pose.transform(new Geometry.Point(0,index<6?.55:2.3));p.teleport(w,offset.x(),1,offset.z(),Set.of(),(float)(180+yaw),index>=6?0:12);p.currentScreenHandler.sendContentUpdates();
        });
    }
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.sprintKey.setPressed(false);c.getToastManager().clear();
        if(tick<70)return;int index=(tick-70)/160,step=(tick-70)%160;
        if(index>=11){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_MOVEMENT_0825_CLIENT_QA_OK: actual jumps onto bare/angled half walls and square/triangle ceilings; overhead/full wall blocked; 80/81 percent HP at four scales; real hammer upgrade/demolish during draw");c.scheduleStop();return;}
        if(step==0)setup(c,index);
        if(step>=20&&c.currentScreen==null){c.player.setYaw(index==3?225:180);c.player.setPitch(index>=6?0:step>=70?55:12);}
        if(index<6){
            if(step==30)shot(c,"jump-before-"+index);
            if(step==35){c.options.forwardKey.setPressed(true);c.options.jumpKey.setPressed(true);}
            if(step==37)c.options.jumpKey.setPressed(false);
            if(step>=35&&step<75){maxY=Math.max(maxY,c.player.getY());if(c.player.getY()>2.49&&c.player.isOnGround()){landed=true;c.options.forwardKey.setPressed(false);if(!captured){captured=true;shot(c,"jump-landed-"+index);}}}
            if(step==75){c.options.forwardKey.setPressed(false);check(index<4?landed&&maxY>=2.5:maxY<2.5,"jump outcome "+index+": top="+maxY+" landed="+landed);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_JUMP_0825: {} top={} landed={}",index,maxY,landed);shot(c,"jump-result-"+index);}
        }else if(index<10){
            if(step==55){check(RustUi.showStructureHealth(400,500)&&!RustUi.showStructureHealth(405,500),"80% inclusive HP threshold");check(c.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult h&&Construction.pick(c.world,h.getBlockPos(),h.getPos()).id.equals(wall.id),"actual wall HUD ray");shot(c,"hp-80-"+(index-6));server(c,p->Construction.update(p.getWorld(),wall,Grade.STONE,405));}
            if(step==80){shot(c,"hp-81-"+(index-6));server(c,p->Construction.update(p.getWorld(),wall,Grade.STONE,400));}
        }else{
            // Switch stack locally and send the wheel action immediately, before draw expiry.
            if(step==40)server(c,p->{p.getInventory().setStack(1,new ItemStack(Rustcraft.HAMMER));p.currentScreenHandler.sendContentUpdates();});
            if(step==50){c.player.getInventory().selectedSlot=1;ClientActions.open(false);check(c.currentScreen instanceof RadialMenu,"fresh hammer opens wheel");shot(c,"hammer-draw-upgrade");((RadialMenu)c.currentScreen).qaClick(ActionPayload.UPGRADE,Grade.ARMORED.ordinal());}
            if(step==53)server(c,p->{check(!HeldActionGate.ready(p),"upgrade before draw completes");check(wall.grade==Grade.ARMORED,"real upgrade packet during draw");});
            if(step==54){ClientActions.open(false);check(c.currentScreen instanceof RadialMenu,"demolition wheel during draw");((RadialMenu)c.currentScreen).qaClick(ActionPayload.DEMOLISH,0);}
            if(step==57){server(c,p->{check(!HeldActionGate.ready(p),"demolish before draw completes");check(Construction.nearby(p.getWorld(),wall.pose,1).stream().noneMatch(b->b.id.equals(wall.id)),"real demolition during draw");});shot(c,"hammer-draw-demolished");}
        }
    }
}
