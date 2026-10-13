package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import local.rustcraft.door.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class Placement0824ClientQA {
    private static volatile String failure;
    private static RaidEntity item;
    private static BuildPiece door;
    private static Construction.Placement predicted;
    private static Vec3d look;
    private static long maxSelectionNs;
    private static float minPaper=Float.MAX_VALUE,maxPaper;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: placement 0823",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support,Grade grade){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,p.getUuid());b.grade=grade;b.health=grade.maxHealth;if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void aim(MinecraftClient c){var d=look.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0824-"+name+".png",c.getFramebuffer(),m->{});}
    private static void action(boolean down){RustInteraction.action.setPressed(down);if(down)KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
    private static void setup(MinecraftClient c,int index){
        action(false);c.setScreen(null);c.options.sprintKey.setPressed(false);RustcraftClient.kind=PieceKind.WALL;RustcraftClient.rotation=0;RustcraftClient.sendSelection();
        int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3},{1280,720,4}};var size=sizes[index>=5&&index<9?index-5:0];c.getWindow().setWindowedSize(size[0],size[1]);c.options.getGuiScale().setValue(size[2]);c.onResolutionChanged();
        int x=2400+index*24;look=new Vec3d(x,4,2401.4);var camera=new Vec3d(x+.3,4.3,2403.8);
        server(c,p->{var w=p.getServerWorld();p.getInventory().clear();p.getInventory().selectedSlot=0;p.changeGameMode(GameMode.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.sendAbilitiesUpdate();
            for(var at:BlockPos.iterate(new BlockPos(x-9,-1,2391),new BlockPos(x+10,-1,2410)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(x-9,0,2391),new BlockPos(x+10,9,2410)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);w.setWeather(0,0,false,false);
            Vec3d cameraAt=camera;
            if(index<2){var fk=index==0?PieceKind.FOUNDATION:PieceKind.TRIANGLE_FOUNDATION;var f=piece(p,fk,new Geometry.Pose(x,0,2400,0),null,Grade.STONE);var edge=Geometry.edges(fk,f.pose).get(0);var wall=piece(p,PieceKind.WALL,Geometry.adjoining(PieceKind.WALL,fk,f.pose,edge.middle(),0),f,Grade.STONE);piece(p,index==0?PieceKind.FLOOR:PieceKind.TRIANGLE_FLOOR,new Geometry.Pose(x,4,2400,0),wall,Grade.STONE);p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));look=new Vec3d(edge.middle().x(),4,edge.middle().z());cameraAt=look.add(0,1.2,2.7);}
            else if(index==2){var f=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,2400,45),null,Grade.STONE);var edge=Geometry.edges(f.kind,f.pose).get(0);piece(p,PieceKind.WINDOW,Geometry.adjoining(PieceKind.WINDOW,f.kind,f.pose,edge.middle(),0),f,Grade.STONE);p.getInventory().setStack(0,new ItemStack(Storage.LARGE));look=new Vec3d(edge.middle().x(),1.1,edge.middle().z());var normal=edge.outward();cameraAt=look.add(-normal.x()*2.4,.7,-normal.z()*2.4);}
            else if(index==3){var f=piece(p,PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(x,0,2400,0),null,Grade.STONE);var edges=Geometry.edges(f.kind,f.pose);door=piece(p,PieceKind.WALL_FRAME,Geometry.adjoining(PieceKind.WALL_FRAME,f.kind,f.pose,edges.get(0).middle(),0),f,Grade.STONE);for(int i=1;i<3;i++)piece(p,PieceKind.WALL,Geometry.adjoining(PieceKind.WALL,f.kind,f.pose,edges.get(i).middle(),0),f,Grade.STONE);p.getInventory().setStack(0,new ItemStack(Doors.DOUBLE_METAL));look=new Vec3d(x,2.1,2400);cameraAt=new Vec3d(x,1,2397.4);}
            else if(index>=4&&index<9){var f=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,2400,0),null,Grade.STONE);door=piece(p,index==4?PieceKind.WALL_FRAME:PieceKind.DOORWAY,new Geometry.Pose(x,1,2400,0),f,Grade.STONE);look=new Vec3d(x,2.4,2400);cameraAt=new Vec3d(x,1,2402.5);
                if(index==4)p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));
                else {var d=Doors.preview(new ItemStack(Doors.METAL),p);d.lock=index%2==1?DoorState.Lock.KEY:DoorState.Lock.CODE;if(d.lock==DoorState.Lock.CODE)d.code("1234");else d.locked=true;Doors.change(w,door,()->door.door=d);}
            }else {p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));look=new Vec3d(x,2,2400);cameraAt=new Vec3d(x,1,2403);}
            p.teleport(w,cameraAt.x,cameraAt.y,cameraAt.z,Set.of(),0,25);p.currentScreenHandler.sendContentUpdates();
        });
    }
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);c.getToastManager().clear();c.player.setNoGravity(true);c.player.getAbilities().flying=true;c.player.setVelocity(Vec3d.ZERO);
        if(tick<70)return;int index=(tick-70)/240,step=(tick-70)%240;
        if(index>=10){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_PLACEMENT_0824_CLIENT_QA_OK: actual second-storey build, angled wall Shift placement, triangle door, frame aperture hammer wheel, empty-hand key/code unlock/remove/pickup at four scales, native blueprint unfolding frames");c.scheduleStop();return;}
        if(step==0)setup(c,index);if(step>=20&&c.currentScreen==null)aim(c);if(index==2)c.options.sprintKey.setPressed(true);
        if(index<2&&step==60){check(c.crosshairTarget instanceof BlockHitResult h&&h.getType()==HitResult.Type.BLOCK,"actual ceiling ray "+index);predicted=Construction.target(c.world,(BlockHitResult)c.crosshairTarget,RustcraftClient.kind,0);check(Math.abs(predicted.pose().y()-4)<.03&&Construction.rejection(c.world,c.player,predicted)==null,"valid upper-storey ghost "+predicted);shot(c,"second-storey-ghost-"+index);}
        if(index<2&&step==65)((local.rustcraft.mixin.RustClientActionInvoker)c).rustcraft$attack();
        if(index<2&&step==85){var t=predicted;server(c,p->check(Construction.nearby(p.getWorld(),t.pose(),2).stream().anyMatch(b->b.kind==t.kind()&&Math.abs(b.pose.y()-4)<.01),"actual upper storey placed"));shot(c,"second-storey-placed-"+index);}
        if(index==2&&step==60){check(c.crosshairTarget instanceof BlockHitResult,"snap ray");var t=Storage.placement(c.world,c.player,(BlockHitResult)c.crosshairTarget,true);check(Storage.rejection(c.world,c.player,RaidKind.BOX_LARGE,t)==null,"angled wall box ghost: "+Storage.rejection(c.world,c.player,RaidKind.BOX_LARGE,t));shot(c,"shift-box-ghost");((local.rustcraft.mixin.RustClientActionInvoker)c).rustcraft$attack();}
        if(index==2&&step==85){server(c,p->check(!p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(p.getX()-4,0,p.getZ()-4,p.getX()+4,4,p.getZ()+4),e->e.kind()==RaidKind.BOX_LARGE).isEmpty(),"Shift box installed by real LMB packet"));shot(c,"shift-box-placed");}
        if(index==3&&step==60){check(DoorClient.previewFrame!=null&&DoorClient.previewValid,"triangle double-door ghost valid");shot(c,"triangle-door-ghost");((local.rustcraft.mixin.RustClientActionInvoker)c).rustcraft$attack();}
        if(index==3&&step==85){server(c,p->check(door.door!=null,"triangle double door placed"));shot(c,"triangle-door-placed");}
        if(index==4&&step==60){check(Construction.hammerTarget(c.world,c.player)!=null,"empty frame aperture selected");shot(c,"frame-selected");ClientActions.open(false);}
        if(index==4&&step==65){check(c.currentScreen instanceof RadialMenu,"frame wheel without tiny post aiming");shot(c,"frame-upgrade-wheel");c.setScreen(null);}
        if(index>=5&&index<9){
            if(step==40)action(true);
            if(step==65){check(c.currentScreen instanceof DoorMenu m&&m.hasAction(DoorPayload.LOCK),"empty-hand unlock menu "+index);shot(c,"lock-menu-"+(index-5));((DoorMenu)c.currentScreen).qaClick(DoorPayload.LOCK);action(false);}
            if(step==80)server(c,p->check(!door.door.locked,"real wheel click unlocks lock"));
            if(step==90)action(true);
            if(step==110){check(c.currentScreen instanceof DoorMenu m&&m.hasAction(DoorPayload.REMOVE_LOCK),"remove lock visible without hammer");shot(c,"remove-lock-menu-"+(index-5));((DoorMenu)c.currentScreen).qaClick(DoorPayload.REMOVE_LOCK);action(false);}
            if(step==140){server(c,p->check(door.door.lock==DoorState.Lock.NONE,"timed wheel removal succeeds"));DoorClient.send(Doors.target(c.world,c.player),DoorPayload.TOGGLE,"");}
            if(step==160)action(true);
            if(step==180){check(c.currentScreen instanceof DoorMenu m&&m.hasAction(DoorPayload.PICKUP),"unlocked open door pickup menu without hammer");shot(c,"pickup-door-menu-"+(index-5));((DoorMenu)c.currentScreen).qaClick(DoorPayload.PICKUP);action(false);}
            if(step==210){server(c,p->check(door.door==null&&p.getInventory().count(Doors.METAL)==1,"door returns once without hammer"));shot(c,"door-picked-"+(index-5));}
        }
        if(index==9){if(step==30)ToolClient.play("deploy");if(step==32||step==39||step==47||step==56||step==75){float span=WeaponModels.plannerSpan();minPaper=Math.min(minPaper,span);maxPaper=Math.max(maxPaper,span);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_PLANNER_SPAN_0824: {} {}",step,span);shot(c,"blueprint-deploy-"+step);}if(step==100)check(maxPaper-minPaper>.08,"paper deforms inside weapon root, not just rigid animation: "+minPaper+" -> "+maxPaper);}
    }
}
