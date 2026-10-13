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
public final class Placement0823ClientQA {
    private static volatile String failure;
    private static RaidEntity item;
    private static BuildPiece door;
    private static Construction.Placement predicted;
    private static Vec3d look;
    private static long maxSelectionNs;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: placement 0823",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support,Grade grade){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,p.getUuid());b.grade=grade;b.health=grade.maxHealth;if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void aim(MinecraftClient c){var d=look.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0823-"+name+".png",c.getFramebuffer(),m->{});}
    private static void action(boolean down){RustInteraction.action.setPressed(down);if(down)KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
    private static void setup(MinecraftClient c,int index){
        action(false);c.setScreen(null);RustcraftClient.kind=index==2||index==3?PieceKind.TRIANGLE_FLOOR:PieceKind.FOUNDATION;RustcraftClient.rotation=0;RustcraftClient.sendSelection();
        int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3},{1280,720,4}};var size=sizes[index>=5?index-5:0];c.getWindow().setWindowedSize(size[0],size[1]);c.options.getGuiScale().setValue(size[2]);c.onResolutionChanged();
        int x=1900+index*24;var camera=new Vec3d(x+1.2,1.8,1903.2);look=new Vec3d(x,1,1900.1);
        server(c,p->{var w=p.getServerWorld();p.getInventory().clear();p.getInventory().selectedSlot=0;p.changeGameMode(GameMode.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.sendAbilitiesUpdate();
            for(var at:BlockPos.iterate(new BlockPos(x-9,-1,1891),new BlockPos(x+10,-1,1910)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(x-9,0,1891),new BlockPos(x+10,9,1910)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);
            Vec3d cameraAt=camera;
            if(index<2){var tri=piece(p,PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(x,0,1900,0),null,Grade.TWIG);var edges=Geometry.edges(tri.kind,tri.pose);piece(p,PieceKind.FOUNDATION,Geometry.adjoining(PieceKind.FOUNDATION,tri.kind,tri.pose,edges.get(0).middle(),0),tri,Grade.TWIG);if(index==1)piece(p,PieceKind.FOUNDATION,Geometry.adjoining(PieceKind.FOUNDATION,tri.kind,tri.pose,edges.get(1).middle(),0),tri,Grade.TWIG);p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));}
            else{var f=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,1900,0),null,Grade.STONE);
                if(index==2||index==3){var wall=piece(p,index==2?PieceKind.WALL:PieceKind.HALF_WALL,new Geometry.Pose(x,1,1901.5,0),f,Grade.STONE);piece(p,PieceKind.FLOOR,new Geometry.Pose(x,index==2?4:2.5,1900,0),wall,Grade.STONE);p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));look=new Vec3d(x,index==2?3.9:2.4,1901.58);cameraAt=new Vec3d(x+1.2,index==2?3.5:2,1904);}
                if(index==4){door=piece(p,PieceKind.DOORWAY,new Geometry.Pose(x,1,1900,0),f,Grade.STONE);door.door=Doors.preview(new ItemStack(Doors.METAL),p);Construction.refresh(w,door);var bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.SLEEPING_BAG);bag.owner=p.getUuid();bag.setPosition(x-.5,1.01,1900.6);bag.setBoundingBox(DeployablePlacement.bounds(bag.kind(),bag.getPos(),0));w.spawnEntity(bag);look=new Vec3d(x,2.2,1900);cameraAt=new Vec3d(x,1,1902.5);}
                if(index>=5){item=new RaidEntity(Raids.ENTITY,w);item.kind(RaidKind.BOX_SMALL);item.owner=p.getUuid();item.setPosition(x,1.012,1900);item.health(70);item.setBoundingBox(DeployablePlacement.bounds(item.kind(),item.getPos(),0));w.spawnEntity(item);p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));look=item.getBoundingBox().getCenter();cameraAt=new Vec3d(x,1,1898);}
            }
            p.teleport(w,cameraAt.x,cameraAt.y,cameraAt.z,Set.of(),0,25);p.currentScreenHandler.sendContentUpdates();
        });
    }
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);c.options.sprintKey.setPressed(false);c.getToastManager().clear();c.player.setNoGravity(true);c.player.getAbilities().flying=true;c.player.setVelocity(Vec3d.ZERO);
        if(tick<70)return;int index=(tick-70)/160,step=(tick-70)%160;
        if(index>=9){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_PLACEMENT_0823_CLIENT_QA_OK: free full-edge square/triangle ghosts, both full/half wall ceiling sides, real C2S build pose match, door E toggles over bag, native pickup circle/time at four GUI/window sizes and direct server pickup; max warmed selection {} ms",maxSelectionNs/1e6);c.scheduleStop();return;}
        if(step==0)setup(c,index);if(step>=20&&c.currentScreen==null)aim(c);
        if(index<4&&step==60){check(c.crosshairTarget instanceof BlockHitResult h&&h.getType()==HitResult.Type.BLOCK,"actual construction ray "+index);var h=(BlockHitResult)c.crosshairTarget;long start=System.nanoTime();predicted=Construction.target(c.world,h,RustcraftClient.kind,0);maxSelectionNs=Math.max(maxSelectionNs,System.nanoTime()-start);check(Construction.rejection(c.world,c.player,predicted)==null,"free valid ghost "+index+" "+predicted+" reason="+Construction.rejection(c.world,c.player,predicted));shot(c,new String[]{"square-triangle-free-edge","two-occupied-free-edge","triangle-ceiling-opposite","half-wall-ceiling-opposite"}[index]);}
        if(index<4&&step==70)net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new ActionPayload(ActionPayload.BUILD,0,new UUID(0,0)));
        if(index<4&&step==95){var saved=predicted;server(c,p->check(Construction.nearby(p.getWorld(),saved.pose(),2).stream().anyMatch(b->b.kind==saved.kind()&&Math.abs(b.pose.x()-saved.pose().x())<.001&&Math.abs(b.pose.y()-saved.pose().y())<.001&&Math.abs(b.pose.z()-saved.pose().z())<.001),"server installs actual preview after build packet "+index));shot(c,"placed-"+index);}
        if(index==4){if(step==50)action(true);if(step==52)action(false);if(step==75){server(c,p->check(door.door.open,"actual E opens door over sleeping bag"));shot(c,"door-open-over-bag");}if(step==90)action(true);if(step==92)action(false);if(step==115){server(c,p->check(!door.door.open,"actual E closes beside sleeping bag"));shot(c,"door-close-over-bag");}}
        if(index>=5){
            if(step==50){check(c.crosshairTarget instanceof EntityHitResult h&&h.getEntity() instanceof RaidEntity,"pickup ray "+index);action(true);}
            if(step==55){check(c.currentScreen==null&&RustInteraction.pickingUp()&&RustInteraction.pickupProgress(0)>0,"hold progress visible before pickup "+index);shot(c,"pickup-progress-"+(index-5));}
            if(step==80){check(c.currentScreen==null&&!RustInteraction.pickingUp(),"no wheel and progress completes "+index);server(c,p->check(!item.isAlive()&&p.getInventory().count(Storage.SMALL)==1,"one item returned through real held E "+index));shot(c,"pickup-complete-"+(index-5));action(false);}
        }
    }
}
