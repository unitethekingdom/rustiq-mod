package local.rustcraft.client;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.raid.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import org.slf4j.LoggerFactory;

final class RaidClientQA {
    private static BuildPiece base,wall,ghost,decay;
    private static RaidEntity cupboard;
    private static UUID ghostId;
    private static Set<Geometry.Cell> ghostCells;
    private static int beforeShot,clock;private static volatile boolean ready;private static volatile String failure;
    private static void check(boolean ok,String what){if(!ok)throw new IllegalStateException("Rustcraft QA: raid "+what);}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"rustcraft-"+name+".png",c.getFramebuffer(),m->{});}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> task){c.getServer().execute(()->{try{task.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA: raid fixture",e);}});}
    private static void look(MinecraftClient c,double x,double y,double z){var eye=c.player.getEyePos();double dx=x-eye.x,dy=y-eye.y,dz=z-eye.z;c.player.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
    private static RaidEntity clientCupboard(MinecraftClient c){return c.world.getEntitiesByClass(RaidEntity.class,new Box(108,1,2,115,5,10),e->e.kind()==RaidKind.CUPBOARD).stream().findFirst().orElseThrow();}
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);if(clock>=30&&!ready)return;tick=++clock;c.getToastManager().clear();
        switch(tick){
            case 30 -> server(c,RaidClientQA::setup);
            case 60 -> {check(WeaponModels.key(new ItemStack(Raids.LAUNCHER)).equals("rocket_launcher"),"native launcher model binding");c.player.getInventory().selectedSlot=0;}
            case 65 -> {RustInventoryMode.select(true);c.setScreen(new InventoryScreen(c.player));check(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen,"default vanilla creative inventory");}
            case 68 -> {check(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen,"vanilla creative remains open after ticking");shot(c,"creative-inventory");}
            case 70 -> {RustInventoryMode.openRust();check(c.currentScreen instanceof RustInventoryScreen&&c.player.currentScreenHandler==c.player.playerScreenHandler,"creative-to-Rust uses live player handler");}
            case 72 -> {RustInventoryMode.openVanilla();check(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen&&c.player.playerScreenHandler.getSlot(9).x==8,"Rust-to-creative restores native slot positions");}
            case 73 -> check(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen,"restored creative remains open after ticking");
            case 74 -> {RustInventoryMode.openRust();c.setScreen(null);}
            case 75 -> {look(c,111.5,3.1,4);shot(c,"rocket-launcher");}
            case 80 -> {c.setScreen(new InventoryScreen(c.player));check(c.currentScreen instanceof RustInventoryScreen,"inventory replacement");for(int i=0;i<5;i++)check(!c.player.playerScreenHandler.getSlot(i).isEnabled(),"2x2 slots and result disabled");}
            case 83 -> {var inv=(RustInventoryScreen)c.currentScreen;var slot=inv.getScreenHandler().getSlot(37);double mx=(inv.left()+slot.x+5)*inv.uiScale(),my=(inv.top()+slot.y+5)*inv.uiScale();inv.mouseClicked(mx,my,0);inv.mouseReleased(mx,my,0);check(c.player.currentScreenHandler.getCursorStack().isOf(Raids.ROCKET),"Rust inventory click picks actual item");}
            case 84 -> {var inv=(RustInventoryScreen)c.currentScreen;var slot=inv.getScreenHandler().getSlot(9);double mx=(inv.left()+slot.x+5)*inv.uiScale(),my=(inv.top()+slot.y+5)*inv.uiScale();inv.mouseClicked(mx,my,0);inv.mouseReleased(mx,my,0);}
            case 87 -> server(c,p->check(p.getInventory().getStack(9).isOf(Raids.ROCKET)&&p.getInventory().getStack(1).isEmpty(),"Rust item move arrives at authoritative player inventory"));
            case 90 -> shot(c,"rust-inventory");
            case 95 -> {var inv=(RustInventoryScreen)c.currentScreen;float previous=inv.rotation;inv.mouseDragged((inv.left()+80)*inv.uiScale(),(inv.top()+170)*inv.uiScale(),0,35,0);check(inv.rotation!=previous,"Steve rotation by dragging");}
            case 105 -> shot(c,"rust-inventory-rotated");
            case 110 -> {c.setScreen(new RustCraftScreen(c.currentScreen));server(c,p->RustCrafting.craft(p,0));}
            case 115 -> server(c,p->{p.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);var handler=p.playerScreenHandler;handler.getSlot(1).setStack(new ItemStack(Items.OAK_PLANKS));handler.onContentChanged(new net.minecraft.inventory.SimpleInventory(4));check(handler.getSlot(0).getStack().isEmpty(),"vanilla pocket craft has no server output in survival");handler.getSlot(1).setStack(ItemStack.EMPTY);});
            case 120 -> shot(c,"rust-craft");
            case 122 -> server(c,p->p.teleport(p.getServerWorld(),111.5,2,8,Set.of(),180,0));
            case 125 -> {c.setScreen(null);var tc=clientCupboard(c);check(!c.player.isCreative()&&tc.authorized.contains(c.player.getUuid()),"cupboard authorization synced for client placement previews in survival");try{check(Cupboards.privilege(c.world,tc.getPos())==tc&&Cupboards.canBuild(c.world,c.player,tc.getPos()),"authorized survival player can build in own cupboard privilege");tc.authorized.remove(c.player.getUuid());check(!Cupboards.canBuild(c.world,c.player,tc.getPos()),"unauthorized survival preview is denied");}finally{tc.authorized.add(c.player.getUuid());}look(c,tc.getX(),tc.getY()+1,tc.getZ());}
            case 130 -> RaidClient.send(RaidPayload.OPEN_CUPBOARD,clientCupboard(c).getId());
            case 140 -> {check(c.currentScreen instanceof RustCupboardScreen,"live cupboard container opens");shot(c,"rust-upkeep");server(c,p->p.changeGameMode(net.minecraft.world.GameMode.CREATIVE));}
            case 141 -> {var inv=(RustCupboardScreen)c.currentScreen;cupboardLayout(inv);var slot=inv.getScreenHandler().getSlot(0);inv.mouseClicked((inv.left()+slot.x-5)*inv.uiScale(),(inv.top()+slot.y-4)*inv.uiScale(),0);inv.mouseReleased((inv.left()+slot.x-5)*inv.uiScale(),(inv.top()+slot.y-4)*inv.uiScale(),0);check(inv.getScreenHandler().getCursorStack().isOf(Rustcraft.WOOD),"cupboard slot border picks live wood stack");}
            case 148 -> {var inv=(RustCupboardScreen)c.currentScreen;var slot=inv.getScreenHandler().getSlot(0);inv.mouseClicked((inv.left()+slot.x+3)*inv.uiScale(),(inv.top()+slot.y+3)*inv.uiScale(),0);inv.mouseReleased((inv.left()+slot.x+3)*inv.uiScale(),(inv.top()+slot.y+3)*inv.uiScale(),0);inv.mouseScrolled((inv.left()+260)*inv.uiScale(),(inv.top()+220)*inv.uiScale(),0,-1);check(inv.getScreenHandler().getSlot(59).isEnabled()&&!inv.getScreenHandler().getSlot(24).isEnabled(),"cupboard inventory overflow scroll");}
            case 153 -> server(c,p->check(cupboard.getStack(0).isOf(Rustcraft.WOOD)&&cupboard.getStack(0).getCount()==64,"cupboard click round trip preserved server storage"));
            case 150 -> {c.setScreen(null);look(c,111.5,3.1,5.5);shot(c,"cupboard-hud");}
            case 160 -> server(c,p->{
                check(((RustCraftQueue)p).rustcraft$craftQueue().isEmpty()&&p.getInventory().count(Rustcraft.PLAN)==2,"queued craft completes after its timer");
                int before=Cupboards.count(cupboard,1);int cost=cupboard.dailyCost[1];cupboard.lastUpkeepTick=p.getWorld().getTime()-Cupboards.DAY;Cupboards.update(cupboard);
                check(Cupboards.count(cupboard,1)==before-cost,"one real day consumes exact stone upkeep");
                var n=cupboard.writeNbt(new NbtCompound());var saved=new RaidEntity(Raids.ENTITY,p.getWorld());saved.readNbt(n);check(saved.authorized.contains(p.getUuid())&&Cupboards.count(saved,1)==Cupboards.count(cupboard,1)&&saved.building.equals(cupboard.building),"cupboard inventory/auth/attachment persist");
                check(BuildingDamage.melee(wall,new Vec3d(111.5,3,5),20)>BuildingDamage.melee(wall,new Vec3d(111.5,3,3),20)*10,"soft side versus hard side");
                var rotated=BuildPiece.read(wall.nbt());rotated.move(new Geometry.Pose(111.5,2,4,180));check(!BuildingDamage.softSide(rotated,new Vec3d(111.5,3,5)),"flipping wall flips soft side");
                decay.decayLastTick=p.getWorld().getTime()-3600*20;Cupboards.tick(p.getServerWorld());check(decay.health==400,"one hour of unprotected stone decay");
                RaidVerification.verify(p);ghost=new BuildPiece(UUID.randomUUID(),new BlockPos(139,1,10),new Geometry.Pose(140.5,1,11.5,0),PieceKind.FOUNDATION,p.getUuid());ghost.root=Construction.block(ghost.cells().keySet().iterator().next());Construction.install(p.getWorld(),ghost);ghostId=ghost.id;ghostCells=Set.copyOf(ghost.cells().keySet());
            });
            case 180 -> server(c,p->Construction.destroy(p.getWorld(),ghost));
            case 190 -> {for(var cell:ghostCells)if(c.world.getBlockEntity(Construction.block(cell)) instanceof BuildPieceEntity be)check(be.get(ghostId)==null,"demolition leaves no client snapshot");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_GHOST_QA_OK: standalone foundation clears on client without placing another piece");}
            case 200 -> {server(c,p->{p.getInventory().selectedSlot=0;beforeShot=wall.health;cupboard.health(1000);});look(c,110.2,3.3,4);}
            case 205 -> c.options.useKey.setPressed(true);
            case 207 -> shot(c,"rocket-launcher-aim");
            case 210 -> RaidClient.press();
            case 211 -> shot(c,"rocket-launcher-fire");
            case 216 -> shot(c,"rocket-explosion");
            case 235 -> server(c,p->{check(Raids.rounds(p.getMainHandStack())==0,"actual C2S shot consumes launcher round");check(wall.health<beforeShot,"swept rocket impact damages stone");});
            case 236 -> c.options.useKey.setPressed(false);
            case 240 -> RaidClient.reload();
            case 250 -> shot(c,"rocket-launcher-reload");
            case 300 -> server(c,p->check(Raids.rounds(p.getMainHandStack())==0,"rocket reload cannot finish early"));
            case 365 -> server(c,p->{check(Raids.rounds(p.getMainHandStack())==1,"rocket reload finishes");Construction.update(p.getWorld(),wall,Grade.STONE,500);});
            case 366 -> shot(c,"rocket-launcher-loaded");
            case 375 -> server(c,p->{var e=new RaidEntity(Raids.ENTITY,p.getWorld());e.kind(RaidKind.C4);e.owner=p.getUuid();e.attachedPiece=wall.id;e.attached=true;e.setPosition(110.3,3,4.14);e.fuse(20);p.getServerWorld().spawnEntity(e);});
            case 385 -> {look(c,110.3,3,4);shot(c,"c4-attached");}
            case 405 -> server(c,p->{check(wall.health==225,"C4 deals 275 to its stone target");
                var e=new RaidEntity(Raids.ENTITY,p.getWorld());e.kind(RaidKind.SATCHEL);e.setPosition(110.5,3,4.14);e.attached=true;var n=e.writeNbt(new NbtCompound());n.putBoolean("dud",true);e.readNbt(n);check(e.dud(),"satchel dud survives NBT");e.relight();check(!e.dud()&&e.fuse()>=40,"dud can be relit");
                for(var kind:new RaidKind[]{RaidKind.C4,RaidKind.SATCHEL,RaidKind.ROCKET})check(kind.buildingDamage(Grade.STONE)>0,"explosive grade damage");
                check(RaidKind.C4.buildingDamage(Grade.STONE)>RaidKind.ROCKET.buildingDamage(Grade.STONE)&&RaidKind.ROCKET.buildingDamage(Grade.STONE)>RaidKind.SATCHEL.buildingDamage(Grade.STONE),"different explosive damage");
                check(RaidKind.ROCKET.falloff(.1)>RaidKind.ROCKET.falloff(2)&&RaidKind.ROCKET.falloff(5)==0,"splash falloff and limit");
                LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RAID_SYSTEM_QA_OK: authoritative projectile/fire/reload, stone impact, attached C4 fuse/damage, satchel dud/relight/NBT, soft/hard orientation, daily upkeep, real-time stone decay, cupboard inventory/authorization persistence");
            });
            case 415 -> {check(RaidClient.house.cupboard()>=0&&RaidClient.house.authorized(),"live house status packet");check(c.player instanceof RustVitals&&((RustVitals)c.player).rustcraft$water()>0,"synced water status");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RAID_UI_QA_OK: native Rust title/HUD/icons/audio, live inventory moves, rotating Steve, craft page, live cupboard storage and upkeep status");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_INVENTORY_MODE_QA_OK: vanilla creative default, bidirectional toggle, restored slots, live C2S item movement, no 2x2 slots or survival output");}
            case 420 -> {c.getWindow().setWindowedSize(1000,768);c.options.getGuiScale().setValue(3);c.onResolutionChanged();RustInventoryMode.openRust();}
            case 425 -> {check(c.currentScreen instanceof RustInventoryScreen,"inventory at compact GUI scale");var inv=(RustInventoryScreen)c.currentScreen;check(inv.uiScale()<1,"compact viewport uses fitted layout");for(var slot:inv.getScreenHandler().slots)if(slot.isEnabled())check((inv.left()+slot.x)*inv.uiScale()>=0&&(inv.left()+slot.x+16)*inv.uiScale()<=c.getWindow().getScaledWidth(),"compact slot remains inside viewport");shot(c,"rust-inventory-compact");}
            case 429 -> c.setScreen(new RustCraftScreen(c.currentScreen));
            case 440 -> shot(c,"rust-craft-compact");
            case 445 -> {c.setScreen(null);c.getWindow().setWindowedSize(916,611);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->p.teleport(p.getServerWorld(),111.5,2,8,Set.of(),180,0));}
            case 449 -> {var tc=clientCupboard(c);look(c,tc.getX(),tc.getY()+1,tc.getZ());}
            case 454 -> RaidClient.send(RaidPayload.OPEN_CUPBOARD,clientCupboard(c).getId());
            case 460 -> {check(c.currentScreen instanceof RustCupboardScreen,"cupboard opens at medium viewport");cupboardLayout((RustCupboardScreen)c.currentScreen);shot(c,"upkeep-medium");}
            case 462 -> {c.getWindow().setWindowedSize(640,480);c.options.getGuiScale().setValue(3);c.onResolutionChanged();}
            case 468 -> {check(c.currentScreen instanceof RustCupboardScreen,"cupboard remains open after GUI resize");cupboardLayout((RustCupboardScreen)c.currentScreen);shot(c,"upkeep-small");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_CUPBOARD_LAYOUT_QA_OK: six-column player and cupboard storage, six-slot belt, live border clicks and overflow scroll at three viewport sizes");}
            case 475 -> {c.options.hudHidden=false;c.scheduleStop();}
        }
    }
    private static void cupboardLayout(RustCupboardScreen inv){var slots=inv.getScreenHandler().slots.stream().filter(t->t.x>=0).toList();check(slots.size()==59,"cupboard has 24+24 storage, six belt and five equipment slots visible");for(int i=0;i<slots.size();i++){var a=slots.get(i);check((inv.left()+a.x-6)*inv.uiScale()>=0&&(inv.left()+a.x+22)*inv.uiScale()<=MinecraftClient.getInstance().getWindow().getScaledWidth()&&(inv.top()+a.y+23)*inv.uiScale()<=MinecraftClient.getInstance().getWindow().getScaledHeight(),"cupboard slot fits viewport");for(int j=i+1;j<slots.size();j++){var b=slots.get(j);check(a.x+22<=b.x-6||b.x+22<=a.x-6||a.y+23<=b.y-5||b.y+23<=a.y-5,"cupboard slot panels do not overlap");}}}
    private static void setup(ServerPlayerEntity p){
        var world=p.getServerWorld();for(var tc:Cupboards.list(world))tc.discard();
        for(var entity:world.getOtherEntities(p,new Box(99,0,-1,146,10,19),e->!(e instanceof net.minecraft.entity.player.PlayerEntity)))entity.discard();
        for(var pos:BlockPos.iterate(new BlockPos(100,1,0),new BlockPos(145,8,18)))if(world.getBlockState(pos).isOf(Rustcraft.PIECE))world.removeBlock(pos,false);
        for(var pos:BlockPos.iterate(new BlockPos(100,0,0),new BlockPos(145,0,18)))world.setBlockState(pos,Blocks.STONE.getDefaultState());
        base=Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(111.5,1,5.5,0),List.of()),Grade.STONE);
        wall=Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(111.5,2,4,0),List.of(base.link())),Grade.STONE);
        decay=Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(140.5,1,5.5,0),List.of()),Grade.STONE);
        cupboard=new RaidEntity(Raids.ENTITY,world);cupboard.kind(RaidKind.CUPBOARD);cupboard.setPosition(111.5,2.01,5.8);cupboard.setYaw(180);cupboard.building=base.id;cupboard.owner=p.getUuid();cupboard.authorized.add(p.getUuid());cupboard.lastUpkeepTick=world.getTime();cupboard.setStack(0,new ItemStack(Rustcraft.WOOD,64));cupboard.setStack(1,new ItemStack(Rustcraft.STONES,64));cupboard.setStack(2,new ItemStack(Rustcraft.STONES,64));cupboard.setStack(3,new ItemStack(Rustcraft.HQM,64));world.spawnEntity(cupboard);Cupboards.remember(cupboard);Cupboards.update(cupboard);
        p.getInventory().clear();((RustCraftQueue)p).rustcraft$craftQueue().clear();p.getInventory().setStack(0,new ItemStack(Raids.LAUNCHER));p.getInventory().setStack(1,new ItemStack(Raids.ROCKET,3));p.getInventory().setStack(2,new ItemStack(Raids.C4,10));p.getInventory().setStack(3,new ItemStack(Raids.SATCHEL,10));p.getInventory().setStack(4,new ItemStack(Raids.CUPBOARD));p.getInventory().setStack(5,new ItemStack(Rustcraft.PLAN));p.getInventory().setStack(6,new ItemStack(Rustcraft.HAMMER));
        p.getInventory().selectedSlot=0;p.teleport(world,111.5,2,9.5,Set.of(),180,0);p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();ready=true;
    }
}
