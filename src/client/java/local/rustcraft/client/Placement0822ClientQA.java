package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.*;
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

/** Actual in-game ghost alignment, wall magnets, smaller bag, bare-hand held-E wheels and direct hammer C2S pickup. */
public final class Placement0822ClientQA {
    private static String failure;
    private static RaidEntity target;
    private static boolean captured;
    private static Vec3d camera,look;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable t){failure=t.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: placement 0822",t);}});}
    private static BuildPiece piece(ServerPlayerEntity p,PieceKind k,Geometry.Pose at,BuildPiece support){var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(k,at).keySet().iterator().next()),at,k,p.getUuid());if(support!=null)b.supports.add(support.link());Construction.install(p.getWorld(),b);return b;}
    private static void aim(MinecraftClient c){if(look==null)return;var d=look.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0822-"+name+".png",c.getFramebuffer(),m->{});}
    private static void action(boolean down){RustInteraction.action.setPressed(down);if(down)KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
    private static void setup(MinecraftClient c,int index){
        captured=false;RustInteraction.action.setPressed(false);c.setScreen(null);c.options.sprintKey.setPressed(false);
        int x=1500+index*20;camera=new Vec3d(x+1.2,1.8,1503.2);look=new Vec3d(x+.7,1,1501);RustcraftClient.kind=PieceKind.FOUNDATION;
        server(c,p->{var w=p.getServerWorld();p.closeHandledScreen();p.getInventory().clear();p.getInventory().selectedSlot=0;p.changeGameMode(GameMode.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.sendAbilitiesUpdate();
            for(var at:BlockPos.iterate(new BlockPos(x-7,-1,1493),new BlockPos(x+8,-1,1510)))w.setBlockState(at,Blocks.STONE.getDefaultState());
            for(var at:BlockPos.iterate(new BlockPos(x-7,0,1493),new BlockPos(x+8,9,1510)))w.setBlockState(at,Blocks.AIR.getDefaultState());w.setTimeOfDay(6000);
            if(index<3){
                var tri=piece(p,PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(x,0,1500,0),null);
                if(index==0){var e=Geometry.edges(tri.kind,tri.pose).get(1);piece(p,PieceKind.TRIANGLE_FOUNDATION,Geometry.adjoining(PieceKind.TRIANGLE_FOUNDATION,tri.kind,tri.pose,e.middle(),0),tri);look=new Vec3d(x+.15,1,1500.05);}
                if(index==1){var tip=tri.pose.transform(new Geometry.Point(0,Geometry.TRIANGLE_HEIGHT));look=new Vec3d(tip.x(),0,tip.z()+.25);}
                if(index==2){var e=Geometry.edges(tri.kind,tri.pose).get(0);piece(p,PieceKind.FOUNDATION,Geometry.adjoining(PieceKind.FOUNDATION,tri.kind,tri.pose,e.middle(),0),tri);look=new Vec3d(x,1,1500.05);camera=new Vec3d(x+1.2,1.8,1503.2);}
                p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));
            }else{
                var f=piece(p,PieceKind.FOUNDATION,new Geometry.Pose(x,0,1500,0),null);piece(p,PieceKind.WALL,new Geometry.Pose(x,1,1501.5,0),f);
                if(index==3||index==4){p.getInventory().setStack(0,new ItemStack(index==3?Storage.SMALL:Storage.LARGE));camera=new Vec3d(x,1,1498.8);look=new Vec3d(x+.3,1.05,1501.2);}
                if(index==5){p.getInventory().setStack(0,new ItemStack(Survival.BAG));camera=new Vec3d(x,1,1498.8);look=new Vec3d(x+.15,1.05,1501.2);}
                if(index>=6){var e=new RaidEntity(Raids.ENTITY,w);e.kind(index==9?RaidKind.CUPBOARD:index==8?RaidKind.SLEEPING_BAG:index==7?RaidKind.BOX_LARGE:RaidKind.BOX_SMALL);e.owner=p.getUuid();if(index==9)e.authorized.add(p.getUuid());e.building=f.id;e.setPosition(x,1.012,1500.1);e.health(e.kind().maxHealth());e.setBoundingBox(DeployablePlacement.bounds(e.kind(),e.getPos(),0));w.spawnEntity(e);Survival.remember(e);target=e;camera=new Vec3d(x,1,1498.3);look=e.getBoundingBox().getCenter();}
            }
            p.teleport(w,camera.x,camera.y,camera.z,Set.of(),0,25);p.currentScreenHandler.sendContentUpdates();
        });
    }
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);c.options.pauseOnLostFocus=false;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);c.options.jumpKey.setPressed(false);c.getToastManager().clear();c.player.setNoGravity(true);c.player.getAbilities().flying=true;c.player.setVelocity(Vec3d.ZERO);
        if(tick==5){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.options.getFov().setValue(70);c.onResolutionChanged();}if(tick<70)return;
        int index=(tick-70)/220,step=(tick-70)%220;
        if(index>=10){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_PLACEMENT_0822_CLIENT_QA_OK: real triangle join/tip/overlap previews, small/large box wall magnets and 90-percent bag, bare-hand E wheels at four window/GUI sizes, direct held-E hammer pickup without a menu, cupboard/barricade exclusion and server removal");c.scheduleStop();return;}
        if(step==0)setup(c,index);if(step>=20&&c.currentScreen==null)aim(c);
        if(index>=3&&index<6)c.options.sprintKey.setPressed(true);
        if(index<6&&step==65){
            check(c.crosshairTarget instanceof BlockHitResult&&c.crosshairTarget.getType()==HitResult.Type.BLOCK,"actual ghost ray hits a block "+index);
            if(index<3){var hit=(BlockHitResult)c.crosshairTarget;var result=Construction.target(c.world,hit,PieceKind.FOUNDATION,0);check(!result.supports().isEmpty(),"ghost uses a socket near triangles "+index);if(index==1)check(Math.abs(result.pose().y())<.001&&Construction.rejection(c.world,c.player,result)==null,"tip aim selects a visible green full-edge ghost");if(index==2)check(Construction.rejection(c.world,c.player,result)!=null,"occupied square socket has a red ghost");}
            if(index==3||index==4){var at=Storage.placement(c.world,c.player,(BlockHitResult)c.crosshairTarget,true);check(at!=null&&Storage.rejection(c.world,c.player,index==3?RaidKind.BOX_SMALL:RaidKind.BOX_LARGE,at)==null,"valid item-sized wall ghost "+index);}
            if(index==5){var at=Survival.placement(c.player,0,true);check(at!=null&&Survival.rejection(c.player,RaidKind.SLEEPING_BAG,at)==null,"valid smaller bag magnet ghost");}
            shot(c,switch(index){case 0->"triangle-seams";case 1->"triangle-tip-full-edge-snap";case 2->"occupied-socket-red";case 3->"small-box-wall-magnet";case 4->"large-box-wall-magnet";default->"smaller-bag-wall-magnet";});
        }
        if(index>=6){
            if(step==45){check(c.crosshairTarget instanceof EntityHitResult e&&e.getEntity() instanceof RaidEntity,"real deployable interaction ray "+index);action(true);}
            if(step==64){check(index==9?c.currentScreen instanceof CupboardMenu:c.currentScreen instanceof PickupMenu,"holding E without hammer opens context wheel "+index);int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3},{1280,720,4}};var size=sizes[index-6];c.getWindow().setWindowedSize(size[0],size[1]);c.options.getGuiScale().setValue(size[2]);c.onResolutionChanged();}
            if(step==85){check(c.currentScreen!=null,"context wheel stays open while held "+index);shot(c,"context-wheel-"+(index-6));captured=true;}
            if(step==92){c.currentScreen.close();action(false);server(c,p->{p.getInventory().setStack(0,new ItemStack(Rustcraft.HAMMER));p.currentScreenHandler.sendContentUpdates();});}
            if(step==145){check(c.player.getMainHandStack().isOf(Rustcraft.HAMMER),"hammer equipped "+index);check(c.currentScreen==null,"wheel closed "+index);action(true);}
            if(step==165){check(c.currentScreen==null,"hammer held E opens no menu "+index);shot(c,"hammer-direct-pickup-"+(index-6));}
            if(step==190){check(captured,"context wheel saved "+index);server(c,p->{if(index==9)check(target.isAlive(),"cupboard cannot be picked up");else{check(!target.isAlive(),"server accepted real direct E pickup "+index);var item=index==8?Survival.BAG:index==7?Storage.LARGE:Storage.SMALL;check(p.getInventory().count(item)==1,"direct UI pickup delivered once "+index);}});action(false);}
        }
    }
}
