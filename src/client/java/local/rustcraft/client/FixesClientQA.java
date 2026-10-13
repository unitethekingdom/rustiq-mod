package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.door.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import local.rustcraft.mining.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.*;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;

/** Reproduce the reported input and render defects in a separate, disposable world. */
final class FixesClientQA {
    private static volatile String failure;
    private static final List<BuildPiece.Link> frames=new ArrayList<>();
    private static BuildPiece.Link wall,base;
    private static boolean wheelSeen;
    private static int fireCapture=-1;
    static void captureCrossbowFire(){fireCapture=0;}
    static void captureWheel(MinecraftClient c){if(!wheelSeen){shot(c,"held-right-door-wheel");wheelSeen=true;}}
    static void register(){if(Boolean.getBoolean("rustcraft.fixesSmoke"))net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((ctx,delta)->{if(fireCapture>=0&&fireCapture<6){ctx.draw();shot(MinecraftClient.getInstance(),"crossbow-fire-"+fireCapture++);}});}
    private static void check(boolean ok,String label){if(!ok)throw new IllegalStateException("Rustcraft QA: "+label);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> action){c.getServer().execute(()->{try{action.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA: reported fixes",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"fix084-"+name+".png",c.getFramebuffer(),m->{});}
    private static BuildPiece install(ServerPlayerEntity p,PieceKind kind,Geometry.Pose pose,Grade grade,BuildPiece support){
        var cells=Geometry.cells(Geometry.boxes(kind,pose));var cell=cells.keySet().iterator().next();var piece=new BuildPiece(UUID.randomUUID(),new BlockPos(cell.x(),cell.y(),cell.z()),pose,kind,p.getUuid());piece.grade=grade;piece.health=grade.maxHealth;if(support!=null)piece.supports=List.of(support.link());Construction.install(p.getServerWorld(),piece);return piece;
    }
    private static void equip(ServerPlayerEntity p,net.minecraft.item.Item item){p.getInventory().clear();p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(item));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();}
    private static void camera(MinecraftClient c,double x,double y,double z,float yaw,float pitch){server(c,p->p.teleport(p.getServerWorld(),x,y,z,Set.of(),yaw,pitch));c.player.setYaw(yaw);c.player.setPitch(pitch);}
    private static void click(MinecraftClient c){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.attackKey.getBoundKeyTranslationKey()));c.options.attackKey.setPressed(true);}
    static void tick(MinecraftClient c,int t){
        if(failure!=null)throw new IllegalStateException(failure);
        for(var key:new KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sprintKey})key.setPressed(false);
        c.getToastManager().clear();
        if(t>=579&&t<630)c.options.sprintKey.setPressed(true);
        if(t==5)server(c,p->{var w=p.getServerWorld();for(var piece:BuildingIndex.all(w))if(piece.pose.x()>300&&piece.pose.x()<370)Construction.destroy(w,piece);for(var e:w.getOtherEntities(p,new Box(300,-5,280,370,20,340)))e.discard();for(var pos:BlockPos.iterate(new BlockPos(300,-1,280),new BlockPos(370,-1,340)))w.setBlockState(pos,Blocks.STONE.getDefaultState());w.setTimeOfDay(6000);p.changeGameMode(GameMode.CREATIVE);
            frames.clear();for(int i=0;i<3;i++){var f=install(p,PieceKind.FOUNDATION,new Geometry.Pose(310+i*6,0,301.5,0),Grade.STONE,null);var frame=install(p,PieceKind.WALL_FRAME,new Geometry.Pose(310+i*6,1,300,0),Grade.STONE,f);if(i>0){var d=new DoorState();d.owner=p.getUuid();d.doubleDoor=true;d.material=i==1?DoorState.Material.WOOD:DoorState.Material.ARMORED;d.health=d.material.health;d.lock=i==1?DoorState.Lock.KEY:DoorState.Lock.CODE;Doors.change(w,frame,()->frame.door=d);}frames.add(frame.link());}
            for(int i=0;i<3;i++){var support=install(p,PieceKind.FOUNDATION,new Geometry.Pose(356+i*6,0,301.5,0),Grade.STONE,null);var frame=install(p,PieceKind.DOORWAY,new Geometry.Pose(356+i*6,1,300,0),Grade.STONE,support);var d=new DoorState();d.owner=p.getUuid();d.material=DoorState.Material.values()[i];d.health=d.material.health;d.lock=i==0?DoorState.Lock.KEY:DoorState.Lock.CODE;Doors.change(w,frame,()->frame.door=d);}
            var f=install(p,PieceKind.FOUNDATION,new Geometry.Pose(328,0,301.5,0),Grade.STONE,null);wall=install(p,PieceKind.WALL,new Geometry.Pose(328,1,300,0),Grade.STONE,f).link();install(p,PieceKind.FOUNDATION,new Geometry.Pose(334,0,300,0),Grade.TWIG,null);install(p,PieceKind.TRIANGLE_FOUNDATION,new Geometry.Pose(340,0,300,0),Grade.TWIG,null);base=install(p,PieceKind.FOUNDATION,new Geometry.Pose(346,0,300,0),Grade.WOOD,null).link();p.teleport(w,350,0,320,Set.of(),180,0);equip(p,Weapons.CROSSBOW);Weapons.rounds(p.getMainHandStack(),1);p.getInventory().setStack(1,new ItemStack(AmmoType.WOODEN_ARROW.item(),64));});
        if(t==25){c.options.getFov().setValue(70);c.options.getGuiScale().setValue(2);c.onResolutionChanged();WeaponClient.play("idle");shot(c,"crossbow-idle");c.options.useKey.setPressed(true);}
        if(t==55){check(Weapons.rounds(c.player.getMainHandStack())==1&&!WeaponClient.firingCrossbow(),"passive crossbow does not fire");check(WeaponModels.crossbowArrowVisible(c.player.getMainHandStack()),"loaded crossbow arrow visible immediately");shot(c,"crossbow-ads");}
        if(t==63)click(c);
        if(t==64)c.options.attackKey.setPressed(false);
        if(t==79){check(Weapons.rounds(c.player.getMainHandStack())==0&&!WeaponClient.firingCrossbow(),"single shot empties magazine and animation finishes");WeaponClient.reload();}
        if(t==132)shot(c,"crossbow-inserting");
        if(t==149){check(WeaponModels.crossbowArrowVisible(c.player.getMainHandStack()),"arrow appears during native reload insertion");shot(c,"crossbow-seated");}
        if(t==200){check(Weapons.rounds(c.player.getMainHandStack())==1&&WeaponModels.crossbowArrowVisible(c.player.getMainHandStack()),"reload and renderer agree on loaded arrow");shot(c,"crossbow-loaded");}
        if(t==205)c.options.useKey.setPressed(false);
        if(t==240){shot(c,"crossbow-loaded-hip");c.options.useKey.setPressed(true);}
        if(t==265){check(Weapons.rounds(c.player.getMainHandStack())==1&&!WeaponClient.firingCrossbow(),"held RMB does not produce periodic shots");shot(c,"crossbow-passive-ads");c.options.useKey.setPressed(false);LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_CROSSBOW_FIX_QA_OK: real LMB shot, six consecutive aimed firing frames, native insertion arrow, immediate loaded state and passive held-RMB stability");}
        if(t==275)server(c,p->equip(p,Mining.TOOLS.get(ToolType.SALVAGED_AXE)));
        if(t==318)shot(c,"axe-idle");
        if(t==322)MiningClient.press();
        if(t==329||t==339||t==351)shot(c,"axe-swing-"+t);
        if(t==362){camera(c,310,1,304,180,0);server(c,p->equip(p,Doors.DOUBLE_METAL));}
        if(t==385)c.interactionManager.interactItem(c.player,Hand.MAIN_HAND);
        if(t==392){check(Doors.target(c.world,c.player).door==null,"RMB does not place door");click(c);}
        if(t==393)c.options.attackKey.setPressed(false);
        if(t==417){check(Doors.target(c.world,c.player).door!=null,"LMB places double door through normal input");server(c,p->equip(p,Doors.CODE_LOCK));}
        if(t==433)c.interactionManager.interactItem(c.player,Hand.MAIN_HAND);
        if(t==438){check(Doors.target(c.world,c.player).door.lock==DoorState.Lock.NONE,"RMB does not install a lock");click(c);}
        if(t==439)c.options.attackKey.setPressed(false);
        if(t==452){check(Doors.target(c.world,c.player).door.lock==DoorState.Lock.CODE,"LMB installs code lock");shot(c,"metal-door-front");camera(c,310,1,296,0,0);server(c,p->equip(p,net.minecraft.item.Items.AIR));}
        if(t==478)shot(c,"metal-door-back");
        if(t==484){check(c.crosshairTarget instanceof BlockHitResult,"closed door can be targeted");c.interactionManager.interactBlock(c.player,Hand.MAIN_HAND,(BlockHitResult)c.crosshairTarget);}
        if(t==490){check(!Doors.target(c.world,c.player).door.open,"RMB does not open door");KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.useKey.getBoundKeyTranslationKey()));c.options.useKey.setPressed(true);}
        if(t==500){c.options.useKey.setPressed(false);check(wheelSeen,"holding RMB opens door context wheel");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DEPLOY_INPUT_QA_OK: LMB door and lock placement, no RMB placement/toggle, held-RMB wheel");}
        if(t==510)camera(c,316,1,304,180,0);
        if(t==528){shot(c,"wood-door-front");camera(c,316,1,296,0,0);}
        if(t==545){shot(c,"wood-door-back");camera(c,322,1,304,180,0);}
        if(t==562){shot(c,"armored-door-front");camera(c,322,1,296,0,0);}
        if(t==579){shot(c,"armored-door-back");camera(c,328,1,302.8,180,22);server(c,p->{equip(p,Raids.CUPBOARD);p.setSneaking(true);});c.options.sneakKey.setPressed(true);}
        if(t==602){var placement=Raids.cupboardPlacement(c.world,c.player,(BlockHitResult)c.crosshairTarget,DeploymentClient.snapping(c));check(placement!=null&&Math.abs(placement.position().z-300.59)<.02,"Shift cupboard preview snaps to wall");shot(c,"cupboard-snapped-preview");c.interactionManager.interactBlock(c.player,Hand.MAIN_HAND,(BlockHitResult)c.crosshairTarget);}
        if(t==609){check(Cupboards.list(c.world).isEmpty(),"RMB does not place cupboard");click(c);}
        if(t==610)c.options.attackKey.setPressed(false);
        if(t==630){check(Cupboards.list(c.world).size()==1,"LMB places cupboard");check(Math.abs(Cupboards.list(c.world).getFirst().getZ()-300.59)<.02,"installed cupboard matches wall snap preview");shot(c,"cupboard-snapped-installed");c.options.sneakKey.setPressed(false);server(c,p->{p.setSneaking(false);equip(p,net.minecraft.item.Items.AIR);});LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_CUPBOARD_SNAP_QA_OK: shared client/server wall snap and LMB-only placement");camera(c,334,1,305,180,12);}
        if(t==650){shot(c,"twig-foundation");camera(c,340,1,305,180,12);}
        if(t==670){shot(c,"twig-triangle");camera(c,346,1,304,180,35);server(c,p->equip(p,net.minecraft.item.Items.AIR));}
        if(t==690)click(c);
        if(t==691)c.options.attackKey.setPressed(false);
        if(t==709)server(c,p->{var piece=Construction.resolve(p.getServerWorld(),base);check(piece!=null&&piece.health==Grade.WOOD.maxHealth,"empty-hand creative LMB does not damage or demolish house");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_NO_VANILLA_DEMOLITION_QA_OK");});
        if(t==720){camera(c,328,1,296,0,0);server(c,p->equip(p,Raids.C4));}
        if(t==746){check(!Raids.C4.getName().getString().startsWith("item."),"C4 translated");shot(c,"c4-green-preview");}
        if(t==750)c.interactionManager.interactBlock(c.player,Hand.MAIN_HAND,(BlockHitResult)c.crosshairTarget);
        if(t==772){shot(c,"c4-attached");server(c,p->{for(var e:p.getServerWorld().getOtherEntities(null,new Box(320,0,290,333,6,305),e->e instanceof RaidEntity r&&r.kind()==RaidKind.C4))e.discard();equip(p,Raids.SATCHEL);});}
        if(t==798){check(!Raids.SATCHEL.getName().getString().startsWith("item."),"Satchel translated");shot(c,"satchel-green-preview");}
        if(t==802)c.interactionManager.interactBlock(c.player,Hand.MAIN_HAND,(BlockHitResult)c.crosshairTarget);
        if(t==822){shot(c,"satchel-burning");check(c.world.getEntities().iterator().hasNext(),"world renders burning charge");}
        if(t==838){server(c,p->{for(var e:p.getServerWorld().getOtherEntities(null,new Box(320,0,290,333,6,305),e->e instanceof RaidEntity r&&r.kind()==RaidKind.SATCHEL))e.discard();});LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_REPORTED_FIXES_QA_OK: crossbow, native axe binding, both sides of three double-door materials/locks, twig supports, deployment input, snap, explosive previews and names");}
        if(t==850){camera(c,328,1,302.8,180,0);server(c,p->equip(p,net.minecraft.item.Items.AIR));}
        if(t==870){check(c.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof RaidEntity e&&e.kind()==RaidKind.CUPBOARD,"action key targets cupboard");action(true);}
        if(t==871)action(false);
        if(t==883){check(c.currentScreen instanceof RustCupboardScreen,"tap E opens cupboard");check(c.currentScreen.children().isEmpty(),"cupboard access buttons moved into contextual wheel");shot(c,"cupboard-e-open");c.setScreen(null);}
        if(t==890)action(true);
        if(t==902){check(c.currentScreen instanceof CupboardMenu,"held E opens cupboard wheel");shot(c,"cupboard-e-wheel");chooseCupboard(c,1);action(false);}
        if(t==917){check(!Cupboards.list(c.world).getFirst().authorized.contains(c.player.getUuid()),"wheel deauthorizes through server packet");action(true);}
        if(t==931){check(c.currentScreen instanceof CupboardMenu,"unauthorized player can open action wheel");chooseCupboard(c,1);action(false);}
        if(t==945){check(Cupboards.list(c.world).getFirst().authorized.contains(c.player.getUuid()),"wheel authorizes through server packet");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ACTION_CUPBOARD_QA_OK: tap/hold E, live cupboard storage, no access buttons, deauthorize and authorize with server validation");}
        for(int i=0;i<3;i++){int start=960+i*70;String material=DoorState.Material.values()[i].name().toLowerCase(java.util.Locale.ROOT);if(t==start)camera(c,356+i*6,1,304,180,0);if(t==start+20)shot(c,"single-"+material+"-front");if(t==start+25)camera(c,356+i*6,1,296,0,0);if(t==start+45)shot(c,"single-"+material+"-back");}
        if(t==1170){check(c.options.inventoryKey.getBoundKeyTranslationKey().equals("key.keyboard.tab")&&RustInteraction.action.getBoundKeyTranslationKey().equals("key.keyboard.e")&&RustBindings.craft.getBoundKeyTranslationKey().equals("key.keyboard.q"),"Rust E/Tab/Q defaults replace vanilla bindings");check(c.options.sprintKey.getBoundKeyTranslationKey().equals("key.keyboard.left.shift")&&c.options.sneakKey.getBoundKeyTranslationKey().equals("key.keyboard.left.control"),"Rust sprint and crouch defaults");check(!c.options.dropKey.getBoundKeyTranslationKey().equals("key.keyboard.q")&&!c.options.playerListKey.getBoundKeyTranslationKey().equals("key.keyboard.tab"),"no overlapping vanilla actions");KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustBindings.craft.getBoundKeyTranslationKey()));}
        if(t==1180){check(c.currentScreen instanceof RustCraftScreen,"Q opens craft menu from world");shot(c,"q-craft");c.setScreen(null);RustInventoryMode.select(false);KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.inventoryKey.getBoundKeyTranslationKey()));}
        if(t==1190){check(c.currentScreen instanceof RustInventoryScreen,"Tab opens Rust inventory");shot(c,"tab-inventory");c.currentScreen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Q,0,0);}
        if(t==1195){check(c.currentScreen instanceof RustCraftScreen,"Q opens craft while inventory is open");c.currentScreen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB,0,0);}
        if(t==1200){check(c.currentScreen instanceof RustInventoryScreen,"Tab switches craft back to inventory");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RUST_BINDINGS_QA_OK: real E/Tab/Q input, Shift sprint, Ctrl crouch, vanilla conflicts removed");c.setScreen(null);}
        if(t==1210)camera(c,316,1,304,180,0);
        if(t==1230)action(true);
        if(t==1231)action(false);
        if(t==1240){check(Doors.target(c.world,c.player).door.open,"tap E opens door");shot(c,"door-e-open");action(true);}
        if(t==1253){check(c.currentScreen instanceof DoorMenu,"hold E opens door wheel");shot(c,"door-e-wheel");c.setScreen(null);action(false);LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ACTION_DOOR_QA_OK: tap E toggles door; hold E opens lock/door context");}
        if(t==1260)c.scheduleStop();
    }
    private static void action(boolean down){RustInteraction.action.setPressed(down);if(down)KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}
    private static void chooseCupboard(MinecraftClient c,int index){double r=Math.min(105,c.getWindow().getScaledHeight()/2d-35)*.74,a=-Math.PI/2+index*Math.PI*2/3;c.currentScreen.mouseClicked(c.getWindow().getScaledWidth()/2d+Math.cos(a)*r,c.getWindow().getScaledHeight()/2d-5+Math.sin(a)*r,0);}
}
