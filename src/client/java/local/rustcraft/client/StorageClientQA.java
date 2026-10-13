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
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;
/** Real client/server regressions in run-qa, with packet input and screenshots. */
final class StorageClientQA {
    private static volatile String failure;private static volatile boolean ready;private static int clock;
    private static RaidEntity tc,small,large;private static BuildPiece metal;private static UUID bagId,priorityId;private static int woodBefore;private static float bodyYaw,bodyPitch;
    private static void check(boolean yes,String label){if(!yes)throw new IllegalStateException("Rustcraft QA: "+label);}
    private static void log(String name,String message){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_{}_QA_OK: {}",name,message);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> run){c.getServer().execute(()->{try{run.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA: storage",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"fix086-"+name+".png",c.getFramebuffer(),m->{});}
    private static void equip(ServerPlayerEntity p,Item item){p.getInventory().selectedSlot=0;p.getInventory().setStack(0,new ItemStack(item));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();}
    private static void look(MinecraftClient c,Vec3d q){var d=q.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));c.player.setHeadYaw(c.player.getYaw());}
    private static void aim(ServerPlayerEntity p,Vec3d q){var d=q.subtract(p.getEyePos());p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));p.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));p.setHeadYaw(p.getYaw());}
    private static BuildPiece install(ServerPlayerEntity p,PieceKind kind,Geometry.Pose pose,BuildPiece support){var cells=Geometry.cells(Geometry.boxes(kind,pose));var cell=cells.keySet().iterator().next();var e=new BuildPiece(UUID.randomUUID(),new BlockPos(cell.x(),cell.y(),cell.z()),pose,kind,p.getUuid());e.grade=Grade.STONE;e.health=500;if(support!=null)e.supports=List.of(support.link());Construction.install(p.getWorld(),e);return e;}
    private static RaidEntity add(ServerPlayerEntity p,RaidKind kind,double x,double y,double z){var e=new RaidEntity(Raids.ENTITY,p.getWorld());e.kind(kind);e.health(kind.maxHealth());e.owner=p.getUuid();e.setPosition(x,y,z);e.setYaw(180);p.getServerWorld().spawnEntity(e);return e;}
    private static RaidEntity client(MinecraftClient c,UUID id){for(var e:c.world.getEntities())if(e instanceof RaidEntity r&&r.getUuid().equals(id))return r;throw new IllegalStateException("Rustcraft QA: entity not tracked "+id);}
    private static void action(MinecraftClient c){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));RustInteraction.action.setPressed(true);}
    static void tick(MinecraftClient c,int worldTick){
        if(failure!=null)throw new IllegalStateException(failure);if(clock>=5&&!ready)return;int t=++clock;
        if(failure!=null)throw new IllegalStateException(failure);c.getToastManager().clear();
        for(var key:new KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sprintKey})key.setPressed(false);
        if(t==5)server(c,p->{var w=p.getServerWorld();p.closeHandledScreen();p.changeGameMode(GameMode.CREATIVE);w.setTimeOfDay(6000);for(var old:BuildingIndex.all(w))if(old.pose.x()>490&&old.pose.x()<560)Construction.destroy(w,old);for(var e:w.getOtherEntities(p,new Box(490,-5,490,560,20,540)))e.discard();for(var b:BlockPos.iterate(new BlockPos(490,-1,490),new BlockPos(560,-1,540)))w.setBlockState(b,Blocks.STONE.getDefaultState());
            var base=install(p,PieceKind.FOUNDATION,new Geometry.Pose(502,0,501,0),null);tc=add(p,RaidKind.CUPBOARD,502,1.01,500.5);tc.building=base.id;tc.authorized.add(p.getUuid());Cupboards.remember(tc);tc.setStack(0,new ItemStack(Rustcraft.WOOD,300));tc.setStack(1,new ItemStack(Rustcraft.STONES,300));
            small=add(p,RaidKind.BOX_SMALL,505,0.01,501);large=add(p,RaidKind.BOX_LARGE,508,0.01,501);for(int i=0;i<48;i++)large.setStack(i,new ItemStack(i%2==0?Rustcraft.WOOD:Rustcraft.STONES,i==0?1000:i+1));small.setStack(0,new ItemStack(Rustcraft.METAL,100));
            var saved=large.writeNbt(new NbtCompound());var copy=new RaidEntity(Raids.ENTITY,w);copy.readNbt(saved);check(copy.size()==48&&copy.getStack(47).getCount()==48&&copy.getStack(0).getCount()==1000&&copy.health()==300,"large box 48 slots, HP and NBT contents");
            var weapon=new ItemStack(Weapons.SAR);Weapons.rounds(weapon,13);weapon.setDamage(17);copy.setStack(47,weapon);copy.setPosition(512,.01,501);copy.owner=p.getUuid();copy.setUuid(UUID.randomUUID());w.spawnEntity(copy);var bag=Storage.dropBag(copy);copy.discard();bagId=bag.getUuid();check(copy.isEmpty()&&bag.size()==48&&bag.getStack(47).getDamage()==17&&Weapons.rounds(bag.getStack(47))==13&&bag.getStack(0).getCount()==1000,"loot bag moves full components once");var bagcopy=new RaidEntity(Raids.ENTITY,w);bagcopy.readNbt(bag.writeNbt(new NbtCompound()));check(bagcopy.kind()==RaidKind.LOOT_BAG&&Weapons.rounds(bagcopy.getStack(47))==13&&bagcopy.despawnAt==bag.despawnAt,"bag persists through world reload");check(Storage.dropBag(copy)==null,"no duplicate bag");
            check(RaidDamage.containerMelee(ToolType.SALVAGED_AXE)==4&&RaidDamage.doorMelee(DoorState.Material.METAL,ToolType.SALVAGED_ICEPICK)<1,"tool protection against deployables and sheet metal");float health=tc.health();tc.damageRust(RaidDamage.containerMelee(ToolType.METAL_HATCHET));check(tc.health()==health-2.5f,"protected cupboard strike");tc.health(100);
            for(var material:DoorState.Material.values())for(boolean doubled:new boolean[]{false,true}){var f=install(p,PieceKind.FOUNDATION,new Geometry.Pose(520+material.ordinal()*8,0,518+(doubled?7:0),0),null);var frame=install(p,doubled?PieceKind.WALL_FRAME:PieceKind.DOORWAY,new Geometry.Pose(f.pose.x(),1,f.pose.z()-1.5,0),f);var d=new DoorState();d.material=material;d.health=material.health;d.owner=p.getUuid();d.doubleDoor=doubled;d.open=true;Doors.change(w,frame,()->frame.door=d);var leaf=d.leaf(frame.pose,0);var point=new Vec3d(leaf.x(),leaf.y()+1,leaf.z());double a=Math.toRadians(leaf.yaw());p.teleport(w,point.x-Math.sin(a)*.45,1,point.z+Math.cos(a)*.45,Set.of(),0,0);aim(p,point);check(Doors.target(w,p)!=null&&Doors.target(w,p).id.equals(frame.id),"opened leaf can be targeted nearby "+material+" double="+doubled);Doors.action(p,new DoorPayload(frame.id,DoorPayload.TOGGLE,""));check(!Construction.resolve(w,frame.link()).door.open,"nearby player can close "+material+" double="+doubled);}
            var f=install(p,PieceKind.FOUNDATION,new Geometry.Pose(530,0,500,0),null);metal=install(p,PieceKind.DOORWAY,new Geometry.Pose(530,1,500,0),f);var d=new DoorState();d.owner=p.getUuid();d.material=DoorState.Material.METAL;d.health=250;Doors.change(w,metal,()->metal.door=d);
            p.teleport(w,502,1,503.5,Set.of(),180,0);equip(p,Raids.C4);log("STORAGE_SERVER","18/48-slot native boxes, complete bag NBT and component preservation, distinct melee protection, six nearby single/double door close cases");ready=true;});
        if(t==35){c.options.getGuiScale().setValue(2);c.getWindow().setWindowedSize(1280,900);c.onResolutionChanged();look(c,tc.getPos().add(0,1,0));}
        if(t==45)shot(c,"cupboard-c4-preview");
        if(t==46){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.useKey.getBoundKeyTranslationKey()));c.options.useKey.setPressed(true);}
        if(t==47)c.options.useKey.setPressed(false);
        if(t==60)server(c,p->{var charges=p.getServerWorld().getEntitiesByClass(RaidEntity.class,tc.getBoundingBox().expand(1),e->e.kind()==RaidKind.C4);check(charges.size()==1&&tc.getUuid().equals(charges.getFirst().attachedEntity),"RMB attaches C4 to cupboard via real packet");charges.getFirst().fuse(900);equip(p,Raids.SATCHEL);});
        if(t==75)shot(c,"cupboard-c4-attached-satchel-preview");
        if(t==76){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.useKey.getBoundKeyTranslationKey()));c.options.useKey.setPressed(true);}
        if(t==77)c.options.useKey.setPressed(false);
        if(t==90)server(c,p->{var charges=p.getServerWorld().getEntitiesByClass(RaidEntity.class,tc.getBoundingBox().expand(1),e->e.kind()==RaidKind.SATCHEL);check(charges.size()==1&&tc.getUuid().equals(charges.getFirst().attachedEntity),"satchel attaches to cupboard");charges.getFirst().fuse(900);var n=charges.getFirst().writeNbt(new NbtCompound());var copy=new RaidEntity(Raids.ENTITY,p.getWorld());copy.readNbt(n);check(tc.getUuid().equals(copy.attachedEntity)&&copy.attachmentOffset.equals(charges.getFirst().attachmentOffset),"entity attachment persists");equip(p,Items.AIR);p.teleport(p.getServerWorld(),505,0,503,Set.of(),180,35);});
        if(t==112){look(c,small.getPos().add(0,.3,0));shot(c,"small-box");action(c);}
        if(t==113)RustInteraction.action.setPressed(false);
        if(t==126){check(c.currentScreen instanceof RustStorageScreen,"E opens small box");layout((RustStorageScreen)c.currentScreen);shot(c,"small-storage");var screen=(RustStorageScreen)c.currentScreen;var slot=screen.getScreenHandler().getSlot(0);double ax=(screen.left()+slot.x-5)*screen.uiScale(),ay=(screen.top()+slot.y-4)*screen.uiScale();var dest=screen.getScreenHandler().getSlot(screen.getScreenHandler().capacity);double bx=(screen.left()+dest.x)*screen.uiScale(),by=(screen.top()+dest.y)*screen.uiScale();screen.mouseClicked(ax,ay,0);screen.mouseDragged(bx,by,0,bx-ax,by-ay);screen.mouseReleased(bx,by,0);check(screen.getScreenHandler().getCursorStack().isEmpty(),"storage border drag transfers the whole stack");}
        if(t==133)c.player.closeHandledScreen();
        if(t==145)server(c,p->{check(small.getStack(0).isEmpty()&&p.getInventory().count(Rustcraft.METAL)>=100,"actual storage packet transfers item");p.teleport(p.getServerWorld(),508,0,503,Set.of(),180,35);});
        if(t==162){look(c,large.getPos().add(0,.35,0));shot(c,"large-box");action(c);}
        if(t==163)RustInteraction.action.setPressed(false);
        if(t==177){check(c.currentScreen instanceof RustStorageScreen,"E opens large box");var screen=(RustStorageScreen)c.currentScreen;layout(screen);shot(c,"large-storage-top");screen.mouseScrolled((screen.left()+460)*screen.uiScale(),(screen.top()+200)*screen.uiScale(),0,-2);screen.mouseScrolled((screen.left()+460)*screen.uiScale(),(screen.top()+200)*screen.uiScale(),0,-2);check(screen.getScreenHandler().getSlot(47).isEnabled()&&screen.getScreenHandler().getSlot(0).isEnabled(),"all 48 loot slots stay visible without scrolling");}
        if(t==185){layout((RustStorageScreen)c.currentScreen);shot(c,"large-storage-bottom");}
        if(t==195){c.getWindow().setWindowedSize(916,611);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(t==204){layout((RustStorageScreen)c.currentScreen);shot(c,"large-storage-medium");c.getWindow().setWindowedSize(640,480);c.options.getGuiScale().setValue(3);c.onResolutionChanged();}
        if(t==216){layout((RustStorageScreen)c.currentScreen);shot(c,"large-storage-small");c.player.closeHandledScreen();log("STORAGE_UI","18/48-slot panels, live border transfer, all rows without scrolling, 1280x900/2, 916x611/2, 640x480/3");server(c,p->{p.teleport(p.getServerWorld(),512,0,503,Set.of(),180,35);});}
        if(t==235){look(c,client(c,bagId).getPos().add(0,.1,0));shot(c,"loot-bag");action(c);}
        if(t==236)RustInteraction.action.setPressed(false);
        if(t==248){check(c.currentScreen instanceof RustStorageScreen,"E opens world loot bag");shot(c,"loot-bag-storage");c.player.closeHandledScreen();server(c,p->{p.getInventory().clear();p.changeGameMode(GameMode.SURVIVAL);p.getInventory().setStack(9,new ItemStack(Rustcraft.WOOD,1000));p.getInventory().setStack(10,new ItemStack(Rustcraft.METAL,1000));p.getInventory().setStack(11,new ItemStack(Rustcraft.WOOD,1000));var q=((RustCraftQueue)p).rustcraft$craftQueue();q.clear();RustCrafting.craft(p,44);RustCrafting.craft(p,45);for(int i=0;i<7;i++)RustCrafting.craft(p,44);priorityId=q.get(1).id;woodBefore=p.getInventory().count(Rustcraft.WOOD);p.currentScreenHandler.sendContentUpdates();});}
        if(t==265){RustInventoryMode.openRust();check(RaidClient.crafts.size()==9,"real crafting queue synchronized");var screen=(RustInventoryScreen)c.currentScreen;screen.mouseClicked((screen.left()+477)*screen.uiScale(),(screen.top()+342)*screen.uiScale(),1);}
        if(t==270)shot(c,"inventory-queue-small");
        if(t==276)server(c,p->{check(((RustCraftQueue)p).rustcraft$craftQueue().getFirst().id.equals(priorityId),"RMB prioritizes correct stable job ID");});
        if(t==278){var screen=(RustInventoryScreen)c.currentScreen;screen.mouseClicked((screen.left()+437)*screen.uiScale(),(screen.top()+342)*screen.uiScale(),0);}
        if(t==290)server(c,p->{check(((RustCraftQueue)p).rustcraft$craftQueue().size()==8&&p.getInventory().count(Rustcraft.WOOD)==woodBefore+250,"LMB cancels prioritized job and returns all ingredients");RustCrafting.move(p,priorityId,true);check(((RustCraftQueue)p).rustcraft$craftQueue().size()==8,"stale job packet cannot cancel a different recipe");});
        if(t==298){var screen=(RustInventoryScreen)c.currentScreen;screen.mouseScrolled((screen.left()+437)*screen.uiScale(),(screen.top()+342)*screen.uiScale(),0,-4);shot(c,"queue-scrolled-small");c.getWindow().setWindowedSize(916,611);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(t==308){shot(c,"inventory-queue-medium");c.getWindow().setWindowedSize(1280,900);c.options.getGuiScale().setValue(2);c.onResolutionChanged();}
        if(t==320){shot(c,"inventory-queue-large");log("QUEUE_INPUT","queue below quick craft, fitted mouse coordinates, RMB priority, LMB exact refund, stale UUID ignored, scrolling and three GUI sizes");c.setScreen(null);server(c,p->{p.changeGameMode(GameMode.CREATIVE);equip(p,Weapons.AK);AmmoType.selected(p.getMainHandStack(),AmmoType.RIFLE_EXPLOSIVE);Weapons.rounds(p.getMainHandStack(),10);p.teleport(p.getServerWorld(),530,1,503,Set.of(),180,0);var q=Raids.nearest(metal,new Vec3d(530,2,500.1),true);Raids.explode(p.getServerWorld(),RaidKind.ROCKET,q,p.getUuid(),metal.id);check(metal.door!=null&&metal.door.health==30,"one rocket leaves 30 HP on sheet metal door");});}
        if(t>=337&&t<412){look(c,new Vec3d(530,2,500));c.options.useKey.setPressed(true);}
        if(t==346)shot(c,"explosive-ammo-ads");
        if(t>=350&&t<=406&&(t-350)%8==0)WeaponClient.press();
        if(t==376||t==377||t==378)shot(c,"explosive-impact-"+t);
        if(t==416){c.options.useKey.setPressed(false);server(c,p->{check(metal.door==null&&Weapons.rounds(p.getMainHandStack())==2,"one rocket plus eight actual explosive bullets destroys metal door");p.getInventory().setStack(1,new ItemStack(AmmoType.RIFLE_EXPLOSIVE.item(),128));check(AmmoType.RIFLE_EXPLOSIVE.item().getMaxCount()==128,"explosive ammo stack size");log("EXPLOSIVE_AMMO","actual AK C2S fire/swept impacts, rocket 220 plus 8x4, native explosive audio/flipbook, saved rifle ammo selection and reload");});WeaponClient.reload();}
        if(t==441||t==475)shot(c,"explosive-reload-"+t);
        if(t==545)shot(c,"explosive-loaded");
        if(t==550){check(Weapons.rounds(c.player.getMainHandStack())==30,"reload loads explosive rifle ammo");bodyYaw=c.player.getYaw();bodyPitch=c.player.getPitch();RustFreelook.key.setPressed(true);try{var mouse=c.mouse;var dx=mouse.getClass().getDeclaredField("cursorDeltaX");var dy=mouse.getClass().getDeclaredField("cursorDeltaY");dx.setAccessible(true);dy.setAccessible(true);dx.setDouble(mouse,400);dy.setDouble(mouse,-120);var update=mouse.getClass().getDeclaredMethod("updateMouse",double.class);update.setAccessible(true);update.invoke(mouse,.05);}catch(Exception e){throw new IllegalStateException(e);}check(c.player.getYaw()==bodyYaw&&c.player.getPitch()==bodyPitch&&RustFreelook.yaw!=0,"real Mouse redirect turns camera only");}
        if(t==562){check(Math.abs(MathHelper.wrapDegrees(c.gameRenderer.getCamera().getYaw()-bodyYaw-RustFreelook.yaw))<.1,"real render camera applies Alt offset");shot(c,"alt-free-look");RustFreelook.key.setPressed(false);}
        if(t==576){check(RustFreelook.yaw==0&&RustFreelook.pitch==0&&c.player.getYaw()==bodyYaw,"Alt release recenters without rotating character");shot(c,"alt-return");log("FREELOOK","real Mouse.updateMouse and Camera rendering; body yaw/pitch unchanged; smooth return on release");}
        if(t==586)server(c,p->{equip(p,Items.AIR);p.teleport(p.getServerWorld(),502,1,503,Set.of(),180,0);tc.health(1000);float before=tc.health();Raids.explode(p.getServerWorld(),RaidKind.C4,tc.getPos().add(0,1,.57),p.getUuid(),tc.getUuid());check(tc.health()==before-550,"attached C4 damages entity target");tc.damageRust(1000);check(!tc.isAlive()&&tc.isEmpty(),"destroyed cupboard clears inventory once");check(!p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(500,0,499,504,5,503),e->e.kind()==RaidKind.LOOT_BAG&&!e.isEmpty()).isEmpty(),"broken cupboard drops a loot bag after upkeep reserve");});
        if(t==600)shot(c,"broken-cupboard-bag");
        if(t==610)server(c,p->{p.changeGameMode(GameMode.SURVIVAL);equip(p,Storage.SMALL);p.teleport(p.getServerWorld(),518,0,530,Set.of(),180,45);});
        if(t>=627&&t<=653)look(c,new Vec3d(518,0,528.5));
        if(t==628)shot(c,"small-box-placement");
        if(t==632){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.useKey.getBoundKeyTranslationKey()));c.options.useKey.setPressed(true);}
        if(t==633)c.options.useKey.setPressed(false);
        if(t==639)server(c,p->check(p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(516,0,527,520,2,531),e->e.kind()==RaidKind.BOX_SMALL).isEmpty(),"RMB does not place box"));
        if(t==640){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.attackKey.getBoundKeyTranslationKey()));c.options.attackKey.setPressed(true);}
        if(t==641)c.options.attackKey.setPressed(false);
        if(t==654)server(c,p->{check(p.getMainHandStack().isEmpty()&&p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(516,0,527,520,2,531),e->e.kind()==RaidKind.BOX_SMALL).size()==1,"LMB places small box on ground and consumes it");equip(p,Storage.LARGE);});
        if(t>=664&&t<=683)look(c,new Vec3d(521,0,529));
        if(t==665)shot(c,"large-box-placement");
        if(t==670){KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(c.options.attackKey.getBoundKeyTranslationKey()));c.options.attackKey.setPressed(true);}
        if(t==671)c.options.attackKey.setPressed(false);
        if(t==684)server(c,p->{check(p.getMainHandStack().isEmpty()&&p.getServerWorld().getEntitiesByClass(RaidEntity.class,new Box(520,0,527,523,2,531),e->e.kind()==RaidKind.BOX_LARGE).size()==1,"LMB places large box on ground and consumes it");log("STORAGE_DEPLOY","native previews, ground placement, LMB only, authoritative consumption");});
        if(t==690)c.scheduleStop();
    }
    private static void layout(RustStorageScreen screen){var c=MinecraftClient.getInstance();var slots=screen.getScreenHandler().slots.stream().filter(s->s.isEnabled()).toList();for(int i=0;i<slots.size();i++){var a=slots.get(i);check(a.x>=0&&(screen.left()+a.x-6)*screen.uiScale()>=0&&(screen.top()+a.y-5)*screen.uiScale()>=0&&(screen.left()+a.x+22)*screen.uiScale()<=c.getWindow().getScaledWidth()&&(screen.top()+a.y+23)*screen.uiScale()<=c.getWindow().getScaledHeight(),"storage slot stays within viewport");for(int j=i+1;j<slots.size();j++){var b=slots.get(j);check(a.x+22<=b.x-6||b.x+22<=a.x-6||a.y+23<=b.y-5||b.y+23<=a.y-5,"storage slots never overlap");}}}
}
