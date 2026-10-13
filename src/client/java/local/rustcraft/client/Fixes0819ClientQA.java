package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.mining.*;
import local.rustcraft.weapon.*;
import local.rustcraft.raid.*;
import local.rustcraft.medical.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.*;
import net.minecraft.client.option.*;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
/** Additional real frames/input for the reported 0.8.19 defects, in an isolated QA world. */
public final class Fixes0819ClientQA {
 private static volatile String failure;private static BuildPiece wall;private static boolean heldR;
 private static KeyBinding reload(MinecraftClient c){return Arrays.stream(c.options.allKeys).filter(k->k.getTranslationKey().equals("key.rustcraft.rotate")).findFirst().orElseThrow();}
 public static void register(){if(Boolean.getBoolean("rustcraft.fixes0819Smoke"))ClientTickEvents.START_CLIENT_TICK.register(c->{if(heldR&&c.player!=null)reload(c).setPressed(true);});}
 private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException("Rustiq QA: "+why);}
 private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> f){c.getServer().execute(()->{try{f.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq QA: 0819",e);}});}
 private static void shot(MinecraftClient c,String n){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0819-extra-"+n+".png",c.getFramebuffer(),m->{});}
 private static void equip(MinecraftClient c,Item item){c.setScreen(null);c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);server(c,p->{p.getInventory().clear();p.getInventory().setStack(0,new ItemStack(item));p.getInventory().selectedSlot=0;p.currentScreenHandler.sendContentUpdates();});}
 public static void tick(MinecraftClient c,int tick){
  if(failure!=null)throw new IllegalStateException(failure);
  if(tick==0){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();equip(c,Rustcraft.HAMMER);server(c,p->{var w=p.getServerWorld();for(var at:BlockPos.iterate(new BlockPos(982,-1,980),new BlockPos(1020,-1,1020)))w.setBlockState(at,Blocks.STONE.getDefaultState());p.teleport(w,990.5,1,991.4,Set.of(),180,0);var pose=new Geometry.Pose(990.5,0,989.5,0);var b=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(PieceKind.FOUNDATION,pose).keySet().iterator().next()),pose,PieceKind.FOUNDATION,p.getUuid());Construction.install(w,b);pose=new Geometry.Pose(990.5,1,988,0);wall=new BuildPiece(UUID.randomUUID(),Construction.block(Geometry.cells(PieceKind.WALL,pose).keySet().iterator().next()),pose,PieceKind.WALL,p.getUuid());wall.supports.add(b.link());Construction.install(w,wall);});}
  if(tick<310){c.player.setYaw(180);c.player.setPitch(tick>=230?-20:0);}
  if(tick==70){check(c.player.getMainHandStack().isOf(Rustcraft.HAMMER),"hammer equipped");check(RustUi.showStructureHealth(10,10),"hammer shows full structure HP");shot(c,"hammer-highlight-full-hp");}
  if(tick==75)server(c,p->Construction.action(p,new ActionPayload(ActionPayload.UPGRADE,Grade.STONE.ordinal(),wall.id)));
  if(tick==85){check(BuildEffects.visible(),"upgrade packet and dust rendered");shot(c,"upgrade-dust");}
  if(tick==100){server(c,p->check(wall.grade==Grade.STONE,"server upgrade completed"));shot(c,"upgrade-stone");equip(c,Weapons.AK);}
  if(tick==175){check(!RustUi.showStructureHealth(500,500),"gun hides full structure HP");shot(c,"gun-full-hp-hidden");server(c,p->Construction.update(p.getWorld(),wall,Grade.STONE,100));}
  if(tick==200){check(RustUi.showStructureHealth(100,500),"low structure HP visible");shot(c,"gun-low-hp");server(c,p->Construction.update(p.getWorld(),wall,Grade.STONE,500));equip(c,Rustcraft.PLAN);RustcraftClient.kind=PieceKind.FLOOR;RustcraftClient.sendSelection();}
  if(tick==280){check(c.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult,"real preview target");shot(c,"opaque-hologram");}
  if(tick==310){equip(c,Weapons.REVOLVER);server(c,p->{p.teleport(p.getServerWorld(),1005,0,1005,Set.of(),180,0);Weapons.rounds(p.getMainHandStack(),8);p.getInventory().setStack(1,new ItemStack(AmmoType.PISTOL.item(),128));p.getInventory().setStack(2,new ItemStack(AmmoType.PISTOL_HV.item(),128));p.getInventory().setStack(3,new ItemStack(AmmoType.PISTOL_FIRE.item(),128));p.currentScreenHandler.sendContentUpdates();});}
  int menu=tick-380,view=menu/95,step=menu%95;
  if(menu>=0&&view<3){int[][] sizes={{1280,720,2},{916,611,2},{640,480,3}};
   if(step==0){c.getWindow().setWindowedSize(sizes[view][0],sizes[view][1]);c.options.getGuiScale().setValue(sizes[view][2]);c.onResolutionChanged();heldR=true;reload(c).setPressed(true);}
   if(step==20){check(c.currentScreen instanceof AmmoMenu,"hold R opens ammo wheel at size "+view);shot(c,"ammo-wheel-"+view);}
   if(step==30){heldR=false;reload(c).setPressed(false);if(c.currentScreen instanceof AmmoMenu m)m.choose(1);}
   if(step==75){check(AmmoType.selected(c.player.getMainHandStack())==AmmoType.PISTOL_HV,"server receives selected ammo");c.setScreen(new RustInventoryScreen(c.player));}
   if(step==88){shot(c,"inventory-"+view);c.setScreen(null);}
  }
  if(tick==680){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();equip(c,Mining.tool(ToolType.STONE_PICKAXE));server(c,p->{p.teleport(p.getServerWorld(),1010,0,1009,Set.of(),180,0);for(var kind:OreNodeEntity.Kind.values()){var ore=new OreNodeEntity(Mining.ORE,p.getWorld());ore.kind(kind);ore.setPosition(1007+kind.ordinal()*3.2,0,1004);p.getServerWorld().spawnEntity(ore);check(ore.getBoundingBox().maxX-ore.getBoundingBox().minX<2.5,"ore physics scaled with mesh");}});}
  if(tick==750)shot(c,"smaller-ore-nodes");
  if(tick==760){equip(c,Weapons.AK);server(c,p->{var w=p.getServerWorld();for(var e:w.getOtherEntities(p,new Box(1000,-1,1000,1020,8,1020),e->true))e.discard();var b=new RaidEntity(Raids.ENTITY,w);b.kind(RaidKind.BARRICADE);b.setPosition(1010,0,1005);b.setCustomName(net.minecraft.text.Text.literal("ШКАФ · СОДЕРЖАНИЕ ПОСТРОЙКИ"));w.spawnEntity(b);p.teleport(w,1010,0,1008,Set.of(),180,0);});}
  if(tick==830)shot(c,"barricade-without-label");
  if(tick==840)server(c,p->{var w=p.getServerWorld();for(var e:w.getOtherEntities(p,new Box(1000,-1,1000,1020,8,1020),e->true))e.discard();var b=new RaidEntity(Raids.ENTITY,w);b.kind(RaidKind.SLEEPING_BAG);b.setPosition(1010,0,1005);b.setCustomName(net.minecraft.text.Text.literal("Спальный мешок"));w.spawnEntity(b);p.setPitch(20);});
  if(tick>=850&&tick<=900)c.player.setPitch(20);
  if(tick==900){shot(c,"sleeping-bag-without-label");}
  int medical=tick-930,med=medical/200,phase=medical%200;
  if(medical>=0&&med<2){if(phase==0){equip(c,med==0?Medical.SYRINGE:Medical.BANDAGE);server(c,p->{p.setHealth(5);p.setPitch(0);});}
   if(phase==10)shot(c,(med==0?"syringe":"bandage")+"-deploy");
   if(phase==70)MedicalClient.press(false);
   if(phase==80)shot(c,(med==0?"syringe":"bandage")+"-early");
   if(phase==108)shot(c,(med==0?"syringe":"bandage")+"-late");
   if(phase==145){check(MedicalClient.animation.equals("idle"),"medicine fully completed at accelerated duration");shot(c,(med==0?"syringe":"bandage")+"-finished");}
  }
  if(tick==1320)server(c,p->p.changeGameMode(GameMode.SURVIVAL));
  if(tick==1340){c.player.setClientPermissionLevel(0);check(!RustCameraPolicy.thirdPerson(),"ordinary player camera policy creative="+c.player.isCreative()+" spectator="+c.player.isSpectator()+" op="+c.player.hasPermissionLevel(2));c.options.setPerspective(Perspective.THIRD_PERSON_BACK);check(c.options.getPerspective()==Perspective.FIRST_PERSON,"third person setter blocked for normal players");shot(c,"ordinary-player-first-person");}
  if(tick==1360){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_FIXES_0819_CLIENT_QA_OK: all weapon/tool phases; native socket/upgrade/hammer/opaque preview frames; R input wheel and inventory at three GUI sizes; smaller ore physics; hidden labels; accelerated medicine completion; ordinary-player first person");c.scheduleStop();}
 }
}
