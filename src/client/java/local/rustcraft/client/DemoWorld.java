package local.rustcraft.client;

import local.rustcraft.*;
import local.rustcraft.build.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.text.Text;
import net.minecraft.world.*;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import java.nio.file.Files;
import org.slf4j.LoggerFactory;

public final class DemoWorld {
    public static final String NAME="Rustcraft Sandbox";
    private static boolean launched;
    private static int titleTicks;
    private static int titleFrame=-1;
    private static int worldTicks;
    private static Construction.Placement predicted;
    private static BlockHitResult clicked;
    private static BuildPiece menuPiece;
    private static Geometry.Pose menuBefore;
    private static double jumpPeak;
    private static int automaticBefore;
    public static void open(MinecraftClient client) {
        String name=Boolean.getBoolean("rustcraft.fixes0810Smoke")?"Rustcraft QA0810-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.fixes089Smoke")?"Rustcraft QA089-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.survivalSmoke")?"Rustcraft Survival QA088-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.combatSmoke")?"Rustcraft Combat QA087-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.storageSmoke")?"Rustcraft Storage QA086-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.fixesSmoke")?"Rustcraft Fixes QA084-"+Long.toString(System.currentTimeMillis(),36):Boolean.getBoolean("rustcraft.archeryOnly")?"Rustcraft Archery QA082":Boolean.getBoolean("rustcraft.expansionSmoke")||Boolean.getBoolean("rustcraft.viewSmoke")?"Rustcraft Expansion QA8":Boolean.getBoolean("rustcraft.migrationSmoke")?"Rustcraft Migration QA7":Boolean.getBoolean("rustcraft.smoke")?"Rustcraft QA v2":NAME;
        if(Boolean.getBoolean("rustcraft.fixes0811Smoke"))name="Rustcraft QA0811-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.fixes0812Smoke"))name="Rustcraft QA0812-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.fixes0813Smoke"))name="Rustcraft QA0813-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.menu0815Smoke"))name="Rustiq QA0815-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.fixes0820Smoke"))name="Rustiq QA0820-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.donor0827Smoke"))name="Rustiq QA0827-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.fixes0828Smoke"))name="Rustiq QA0828-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.mechanics0826Smoke"))name="Rustiq QA0826-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.movement0825Smoke"))name="Rustiq QA0825-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.placement0824Smoke"))name="Rustiq QA0824-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.placement0823Smoke"))name="Rustiq QA0823-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.placement0822Smoke"))name="Rustiq QA0822-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.tools0821Smoke"))name="Rustiq QA0821-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.fixes0819Smoke"))name="Rustiq QA0819-"+Long.toString(System.currentTimeMillis(),36);
        if(Boolean.getBoolean("rustcraft.animations0818Smoke"))name="Rustiq QA0818-"+Long.toString(System.currentTimeMillis(),36);
        var loader=client.createIntegratedServerLoader();
        if(Files.exists(client.runDirectory.toPath().resolve("saves").resolve(name).resolve("level.dat"))) {
            loader.start(name,() -> client.setScreen(new TitleScreen())); return;
        }
        var rules=new GameRules(); rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false,null); rules.get(GameRules.DO_MOB_SPAWNING).set(false,null);
        var info=new LevelInfo(name,GameMode.CREATIVE,false,Difficulty.PEACEFUL,true,rules,DataConfiguration.SAFE_MODE);
        loader.createAndStart(name,info,new GeneratorOptions(420L,false,false),registries -> registries.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createDimensionsRegistryHolder(),new TitleScreen());
    }
    public static void register() {
        ScreenEvents.AFTER_INIT.register((client,screen,width,height) -> {
            if(screen instanceof TitleScreen&&!(screen instanceof RustTitleScreen))Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Rustcraft: песочница"),button -> open(client)).dimensions(6,6,190,20).build());
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if(!Boolean.getBoolean("rustcraft.smoke")||Boolean.getBoolean("rustcraft.menu0815Smoke"))return;
            client.options.pauseOnLostFocus=false;
            if(!launched && client.getOverlay()==null && client.currentScreen instanceof TitleScreen) {
                client.getWindow().setWindowedSize(1280,720);
                if(Boolean.getBoolean("rustcraft.raidSmoke")){
                    titleTicks++;if(titleTicks==10){titleFrame=((RustTitleScreen)client.currentScreen).panoramaFrame();ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-title-first.png",client.getFramebuffer(),m->{});}
                    if(titleTicks==40){int current=((RustTitleScreen)client.currentScreen).panoramaFrame();if(titleFrame<0||current==titleFrame||!RustUiAudio.musicPlaying())throw new IllegalStateException("Rustcraft QA: native menu moving video or Rust music missing");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_MENU_QA_OK: original Outpost video moves, native Rust music plays");}
                }
                if(!Boolean.getBoolean("rustcraft.raidSmoke")||titleTicks>=45){
                    if(Boolean.getBoolean("rustcraft.raidSmoke"))ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-title.png",client.getFramebuffer(),m->{});
                    launched=true;open(client);
                }
            }
            if(client.world!=null && client.player!=null) {
                if(client.currentScreen instanceof GameMenuScreen)client.setScreen(null);
                worldTicks++;
                if(Boolean.getBoolean("rustcraft.fixes0828Smoke")){Fixes0828ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.donor0827Smoke")){Donor0827ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.mechanics0826Smoke")){Mechanics0826ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.movement0825Smoke")){Movement0825ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.placement0824Smoke")){Placement0824ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.placement0823Smoke")){Placement0823ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.placement0822Smoke")){Placement0822ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.tools0821Smoke")){Tools0821ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0820Smoke")){Fixes0820ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0819Smoke")){Animations0819ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.animations0818Smoke")){Animations0818ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0813Smoke")){Fixes0813ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0812Smoke")){Fixes0812ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0811Smoke")){Fixes0811ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes0810Smoke")){Fixes0810ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixes089Smoke")){Fixes089ClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.survivalSmoke")){SurvivalClientQA.tick(client);return;}
                if(Boolean.getBoolean("rustcraft.combatSmoke")){CombatClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.storageSmoke")){StorageClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.fixesSmoke")){FixesClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.viewSmoke")){ViewClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.expansionSmoke")){ExpansionClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.raidSmoke")){RaidClientQA.tick(client,worldTicks);return;}
                if(Boolean.getBoolean("rustcraft.migrationSmoke")) {
                    if(worldTicks==120) {
                        client.getServer().execute(Sandbox::verifyMigratedWorld);
                        ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-migrated.png",client.getFramebuffer(),m -> {});
                    }
                    if(worldTicks==150)client.scheduleStop();
                    return;
                }
                if(worldTicks<150) { client.player.setYaw(180); client.player.setPitch(22); }
                if(worldTicks==120) {
                    for(var kind:PieceKind.values())for(var grade:Grade.values())if(RustModels.model(kind,grade)==null)throw new IllegalStateException("Rustcraft QA: model loader "+kind+" "+grade);
                    LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_MODELS_QA_OK: all 45 source models loaded");
                    ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-smoke.png",client.getFramebuffer(),message -> LoggerFactory.getLogger("Rustcraft").info("QA screenshot: {}",message.getString()));
                    if(Boolean.getBoolean("rustcraft.nativeSmoke"))worldTicks=1419;
                }
                if(worldTicks==150) {
                    client.player.getInventory().selectedSlot=0;
                    client.getServer().execute(() -> {
                        var player=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
                        player.teleport(player.getServerWorld(),14.5,2,5.5,java.util.Set.of(),140,30);
                    });
                    RustcraftClient.rotation=1;RustcraftClient.sendSelection();
                }
                if(worldTicks>=160&&worldTicks<280) {
                    var eye=client.player.getEyePos();double dx=11.5-eye.x,dy=1-eye.y,dz=2.9-eye.z;
                    client.player.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));
                    client.player.setPitch((float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));
                }
                if(worldTicks==210) {
                    if(!(client.crosshairTarget instanceof BlockHitResult hit))throw new IllegalStateException("Rustcraft QA: preview has no ray hit");
                    clicked=hit;predicted=Construction.target(client.world,hit,RustcraftClient.kind,RustcraftClient.rotation);
                    String reason=Construction.rejection(client.world,client.player,predicted);
                    if(reason!=null)throw new IllegalStateException("Rustcraft QA: preview is invalid: "+reason+" "+predicted+" hit="+hit.getPos());
                    ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-preview.png",client.getFramebuffer(),m -> {});
                }
                if(worldTicks==220)client.interactionManager.interactBlock(client.player,Hand.MAIN_HAND,clicked);
                if(worldTicks==250) {
                    var cell=Construction.cells(predicted).keySet().iterator().next();
                    boolean matches=Construction.at(client.world,Construction.block(cell)).stream().anyMatch(p -> p.kind==predicted.kind()&&p.pose.equals(predicted.pose()));
                    if(!matches)throw new IllegalStateException("Rustcraft QA: ordinary right click differs from preview");
                    client.player.getInventory().selectedSlot=1;
                    menuPiece=Construction.at(client.world,Construction.block(cell)).stream().filter(p -> p.pose.equals(predicted.pose())).findFirst().orElseThrow();menuBefore=menuPiece.pose;
                    LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_PREVIEW_QA_OK: ordinary interactBlock, client/server pose {}, visible mesh preview",predicted.pose());
                }
                if(worldTicks==270)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-placed.png",client.getFramebuffer(),m -> {});
                if(worldTicks==280)client.getServer().execute(()->{var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.teleport(p.getServerWorld(),menuPiece.pose.x(),2,menuPiece.pose.z()+2,java.util.Set.of(),180,60);});
                if(worldTicks>=285&&worldTicks<420)look(client,menuPiece.pose.x(),.7,menuPiece.pose.z());
                if(worldTicks==300){client.setScreen(new RadialMenu(menuPiece,false));cursor(client,3,7);}
                if(worldTicks==310)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-hammer-wheel.png",client.getFramebuffer(),m->{});
                if(worldTicks==315)choose(client,3,7);
                if(worldTicks==345){var p=Construction.resolve(client.world,menuPiece.link());if(p==null||p.grade!=Grade.ARMORED)throw new IllegalStateException("Rustcraft QA: radial upgrade packet");menuPiece=p;client.setScreen(new RadialMenu(p,false));choose(client,4,7);}
                if(worldTicks==375){var p=Construction.nearby(client.world,menuBefore,5).stream().filter(v->v.id.equals(menuPiece.id)).findFirst().orElseThrow();if(p.pose.equals(menuBefore))throw new IllegalStateException("Rustcraft QA: radial rotation packet");menuPiece=p;client.setScreen(new RadialMenu(p,false));choose(client,5,7);}
                if(worldTicks==410){if(Construction.resolve(client.world,menuPiece.link())!=null)throw new IllegalStateException("Rustcraft QA: radial demolition packet");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RADIAL_QA_OK: actual sector selection and upgrade/rotate/demolish C2S actions");client.getServer().execute(()->{
                    var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
                    for(var piece:Construction.nearby(p.getWorld(),new Geometry.Pose(30.5,1,13,0),4))if(piece.kind==PieceKind.FLOOR)Construction.destroy(p.getWorld(),piece);
                    p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),30.5,1,13.5,java.util.Set.of(),180,0);
                });}
                if(worldTicks==430){client.player.jump();jumpPeak=client.player.getY();}
                if(worldTicks>430&&worldTicks<455){jumpPeak=Math.max(jumpPeak,client.player.getY());if(client.player.getY()>2.52)client.player.setVelocity(0,client.player.getVelocity().y,client.player.getZ()>13.03?-.10:0);}
                if(worldTicks==460){if(jumpPeak<2.5||client.player.getY()<2.45)throw new IllegalStateException("Rustcraft QA: cannot jump onto half wall peak="+jumpPeak+" landed="+client.player.getY());LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_JUMP_QA_OK: real player collision, peak {}, half-wall landing {}",jumpPeak,client.player.getY());client.getServer().execute(()->local.rustcraft.weapon.WeaponQA.start(client.getServer().getPlayerManager().getPlayer(client.player.getUuid())));}
                if(worldTicks==815){WeaponModels.load(local.rustcraft.weapon.WeaponType.AK);WeaponModels.load(local.rustcraft.weapon.WeaponType.SAR);client.player.getInventory().selectedSlot=2;client.player.setYaw(180);client.player.setPitch(10);}
                if(worldTicks==850)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-ak.png",client.getFramebuffer(),m->{});
                if(worldTicks==855)client.options.useKey.setPressed(true);
                if(worldTicks==865)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-ak-ads.png",client.getFramebuffer(),m->{});
                if(worldTicks==870){client.options.useKey.setPressed(false);WeaponClient.press();}
                if(worldTicks==880)WeaponClient.reload();
                if(worldTicks==925)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-ak-reload.png",client.getFramebuffer(),m->{});
                if(worldTicks==1005){int count=local.rustcraft.weapon.Weapons.rounds(client.player.getMainHandStack());if(count!=30)throw new IllegalStateException("Rustcraft QA: AK client reload did not finish, rounds="+count);}
                if(worldTicks==1010)client.player.getInventory().selectedSlot=3;
                if(worldTicks==1060)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-sar.png",client.getFramebuffer(),m->{});
                if(worldTicks==1061)client.options.useKey.setPressed(true);
                if(worldTicks==1080)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-sar-ads.png",client.getFramebuffer(),m->{});
                if(worldTicks==1085)client.options.attackKey.setPressed(true);
                if(worldTicks==1110){client.options.attackKey.setPressed(false);client.options.useKey.setPressed(false);if(local.rustcraft.weapon.Weapons.rounds(client.player.getMainHandStack())!=15)throw new IllegalStateException("Rustcraft QA: SAR must fire once per held click");}
                if(worldTicks==1120)WeaponClient.reload();
                if(worldTicks==1155)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-sar-reload.png",client.getFramebuffer(),m->{});
                if(worldTicks==1235){if(local.rustcraft.weapon.Weapons.rounds(client.player.getMainHandStack())!=16)throw new IllegalStateException("Rustcraft QA: client reload feedback");client.player.getInventory().selectedSlot=2;}
                if(worldTicks==1250){automaticBefore=local.rustcraft.weapon.Weapons.rounds(client.player.getMainHandStack());if(local.rustcraft.weapon.Weapons.type(client.player.getMainHandStack())!=local.rustcraft.weapon.WeaponType.AK)throw new IllegalStateException("Rustcraft QA: AK slot selection");client.options.attackKey.setPressed(true);}
                if(worldTicks==1280){client.options.attackKey.setPressed(false);int spent=automaticBefore-local.rustcraft.weapon.Weapons.rounds(client.player.getMainHandStack());if(spent<5||spent>30)throw new IllegalStateException("Rustcraft QA: AK continuous input count="+spent+" before="+automaticBefore);LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_GUN_INPUT_QA_OK: actual held attack key, SAR single shot, AK {} shots (initial {}), C2S/S2C feedback and reload",spent,automaticBefore);}
                if(worldTicks==1300){if(!local.rustcraft.weapon.WeaponQA.complete)throw new IllegalStateException("Rustcraft QA: weapons unfinished");client.player.getInventory().selectedSlot=0;client.getServer().execute(()->{
                    var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),30.5,1,16.6,java.util.Set.of(),180,0);
                    Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(30.5,0,17.5,0),java.util.List.of()),Grade.WOOD);
                    var support=Construction.nearby(p.getWorld(),new Geometry.Pose(30.5,1,14.5,0),4).stream().filter(v->v.kind==PieceKind.HALF_WALL).findFirst().orElseThrow();
                    Sandbox.add(p,new Construction.Placement(PieceKind.FLOOR,new Geometry.Pose(30.5,2.5,14.5,0),java.util.List.of(support.link())),Grade.WOOD);
                });}
                if(worldTicks==1320){client.options.sneakKey.setPressed(true);client.options.forwardKey.setPressed(true);}
                if(worldTicks==1375){client.options.forwardKey.setPressed(false);if(client.player.getZ()>15.6||client.player.getDimensions(net.minecraft.entity.EntityPose.CROUCHING).height()>1.3)throw new IllegalStateException("Rustcraft QA: crouch passage z="+client.player.getZ()+" y="+client.player.getY()+" pose="+client.player.getPose()+" height="+client.player.getHeight());LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_CROUCH_QA_OK: actual shift+forward through 1.30m gap, z {}, height {}",client.player.getZ(),client.player.getHeight());ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-crouch.png",client.getFramebuffer(),m->{});}
                if(worldTicks==1380){client.options.sneakKey.setPressed(false);client.player.getInventory().selectedSlot=1;}
                if(worldTicks==1410)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-hammer-3d.png",client.getFramebuffer(),m->{});
                if(worldTicks==1420){for(String key:new String[]{"door_wood","door_metal","door_armored","key_lock","code_lock"})AddonModels.model(key);client.getServer().execute(()->{var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.getAbilities().flying=true;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),88.5,2,30,java.util.Set.of(),180,10);});}
                if(worldTicks==1440)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-doors.png",client.getFramebuffer(),m->{});
                if(worldTicks==1460)client.getServer().execute(()->{var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.getInventory().setStack(4,new net.minecraft.item.ItemStack(local.rustcraft.door.Doors.DOUBLE_METAL,8));p.getInventory().setStack(5,new net.minecraft.item.ItemStack(local.rustcraft.door.Doors.CODE_LOCK,8));p.teleport(p.getServerWorld(),82.5,1,29.5,java.util.Set.of(),180,0);});
                if(worldTicks>=1470&&worldTicks<1555){client.player.getInventory().selectedSlot=worldTicks<1520?4:5;look(client,82.5,2.1,25);}
                if(worldTicks==1480){if(DoorClient.previewFrame==null||!DoorClient.previewValid)throw new IllegalStateException("Rustcraft QA: double door green preview");ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-door-green.png",client.getFramebuffer(),m->{});}
                if(worldTicks==1490)DeploymentClient.press();
                if(worldTicks==1510){var p=local.rustcraft.door.Doors.target(client.world,client.player);if(p==null||p.door==null||!p.door.doubleDoor||DoorClient.previewValid)throw new IllegalStateException("Rustcraft QA: ordinary double door use and occupied red preview");ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-door-red.png",client.getFramebuffer(),m->{});}
                if(worldTicks==1525){if(!(client.crosshairTarget instanceof BlockHitResult h))throw new IllegalStateException("Rustcraft QA: double door lock ray");DeploymentClient.press();}
                if(worldTicks==1540){var p=local.rustcraft.door.Doors.target(client.world,client.player);if(p==null||p.door.lock!=local.rustcraft.door.DoorState.Lock.CODE)throw new IllegalStateException("Rustcraft QA: code lock item installation");ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-double-metal-lock.png",client.getFramebuffer(),m->{});}
                if(worldTicks==1550){var p=local.rustcraft.door.Doors.target(client.world,client.player);DoorClient.send(p,local.rustcraft.door.DoorPayload.SET_CODE,"1357");DoorClient.send(p,local.rustcraft.door.DoorPayload.TOGGLE,"");}
                if(worldTicks==1570){var p=Construction.nearby(client.world,new Geometry.Pose(82.5,1,25,0),2).stream().filter(v->v.kind==PieceKind.WALL_FRAME).findFirst().orElseThrow();if(!p.door.open||p.door.hit(p.pose,new Vec3d(82.5,2,25)))throw new IllegalStateException("Rustcraft QA: double opening collision");ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-double-open.png",client.getFramebuffer(),m->{});LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOUBLE_DOORS_QA_OK: left click into empty frame, green/red preview, lock interactBlock, PIN packet, both animated leaves and collision");}
                if(worldTicks==1590)client.getServer().execute(()->{var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.teleport(p.getServerWorld(),60.5,1,29.5,java.util.Set.of(),180,5);});
                if(worldTicks==1610)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-double-wood.png",client.getFramebuffer(),m->{});
                if(worldTicks==1630)client.getServer().execute(()->{var p=client.getServer().getPlayerManager().getPlayer(client.player.getUuid());p.teleport(p.getServerWorld(),66.5,1,29.5,java.util.Set.of(),180,5);});
                if(worldTicks==1650)ScreenshotRecorder.saveScreenshot(client.runDirectory,"rustcraft-double-armored.png",client.getFramebuffer(),m->{});
                DoorClientQA.tick(client,worldTicks-1670);
            }
        });
    }
    private static void look(MinecraftClient c,double x,double y,double z){var eye=c.player.getEyePos();double dx=x-eye.x,dy=y-eye.y,dz=z-eye.z;c.player.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
    private static double[] sector(MinecraftClient c,int i,int count){double r=Math.min(105,c.getWindow().getScaledHeight()/2d-35)*.74,a=-Math.PI/2+i*Math.PI*2/count;return new double[]{c.getWindow().getScaledWidth()/2d+Math.cos(a)*r,c.getWindow().getScaledHeight()/2d-5+Math.sin(a)*r};}
    private static void cursor(MinecraftClient c,int i,int count){var v=sector(c,i,count);double s=c.getWindow().getScaleFactor();org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getHandle(),v[0]*s,v[1]*s);}
    private static void choose(MinecraftClient c,int i,int count){var v=sector(c,i,count);if(c.currentScreen instanceof RadialMenu m)m.mouseClicked(v[0],v[1],0);else throw new IllegalStateException("Rustcraft QA: missing radial screen");}
}
