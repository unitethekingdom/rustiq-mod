package local.rustcraft.client;

import java.util.*;
import local.rustcraft.weapon.*;
import local.rustcraft.Rustcraft;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;

/** Screenshots and real input/container checks in the dedicated QA directory. */
final class ViewClientQA {
    private static final WeaponType[] TYPES=Boolean.getBoolean("rustcraft.viewUiOnly")?new WeaponType[0]:Boolean.getBoolean("rustcraft.adjustedViewsOnly")?new WeaponType[]{WeaponType.THOMPSON,WeaponType.REVOLVER}:Boolean.getBoolean("rustcraft.allViewsOnly")?WeaponType.values():Boolean.getBoolean("rustcraft.rifleOnly")?new WeaponType[]{WeaponType.AK,WeaponType.SAR}:Boolean.getBoolean("rustcraft.archeryOnly")?new WeaponType[]{WeaponType.CROSSBOW,WeaponType.BOW}:new WeaponType[]{WeaponType.CROSSBOW,WeaponType.BOW,WeaponType.THOMPSON,WeaponType.REVOLVER,WeaponType.NAILGUN};
    private static volatile String failure;
    private static double firstDraw;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException("Rustcraft QA: "+message);}
    private static void server(MinecraftClient c,java.util.function.Consumer<ServerPlayerEntity> action){c.getServer().execute(()->{try{action.accept(c.getServer().getPlayerManager().getPlayer(c.player.getUuid()));}catch(Throwable e){failure=e.toString();LoggerFactory.getLogger("Rustcraft").error("Rustcraft QA: view",e);}});}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"view-"+name+".png",c.getFramebuffer(),m->{});}
    static void tick(MinecraftClient c,int tick){
        if(failure!=null)throw new IllegalStateException(failure);
        for(var key:new net.minecraft.client.option.KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sprintKey})key.setPressed(false);
        c.getToastManager().clear();
        if(tick==5)server(c,p->{var w=p.getServerWorld();for(var pos:BlockPos.iterate(new BlockPos(195,-1,190),new BlockPos(230,-1,230)))w.setBlockState(pos,Blocks.STONE.getDefaultState());for(var e:w.getOtherEntities(p,new Box(195,-3,190,230,8,230),e->e instanceof RustProjectileEntity||e instanceof net.minecraft.entity.ItemEntity||e instanceof net.minecraft.entity.LivingEntity))e.discard();w.setTimeOfDay(6000);p.changeGameMode(GameMode.CREATIVE);p.teleport(w,208.5,0,216,Set.of(),180,0);});
        if(tick<20)return;
        int frame=tick-20,index=frame/260,local=frame%260-40;
        if(index<TYPES.length){
            var t=TYPES[index];c.player.setYaw(180);c.player.setPitch(0);if(local>=25&&local<(t==WeaponType.BOW?130:100))c.options.useKey.setPressed(true);
            if(frame%260==0){c.setScreen(null);c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);c.options.getFov().setValue(70);c.options.getGuiScale().setValue(2);c.onResolutionChanged();server(c,p->{for(var e:p.getServerWorld().getOtherEntities(p,new Box(-1000,-1000,-1000,1000,1000,1000),e->e instanceof RustProjectileEntity))e.discard();p.getInventory().clear();var gun=Weapons.ALL.stream().filter(g->g.type==t).findFirst().orElseThrow();var stack=new ItemStack(gun);Weapons.rounds(stack,t.capacity);p.getInventory().setStack(0,stack);p.getInventory().setStack(1,new ItemStack(AmmoType.initial(t).item(),64));p.getInventory().selectedSlot=0;p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});}
            if(local==-28)shot(c,t.id+"-deploy");if(local==24)shot(c,t.id+"-hip");
            if(local==25)c.options.useKey.setPressed(true);
            if(local==35&&t==WeaponType.BOW)shot(c,"bow-draw-start");
            if(local==45&&t==WeaponType.BOW)shot(c,"bow-draw-middle");
            if(local==63){check(WeaponClient.ads>.98,"ADS camera is fully settled for "+t);shot(c,t.id+"-aim");if(t==WeaponType.BOW){check(WeaponClient.drawing,"RMB draws bow");firstDraw=WeaponClient.drawStart;}}
            if(local==65)c.options.attackKey.setPressed(true);
            if(local==66)c.options.attackKey.setPressed(false);
            if(local==70)shot(c,t.id+"-fire");
            if(local==100){if(t==WeaponType.BOW){check(WeaponClient.drawing&&WeaponClient.drawStart>firstDraw,"held RMB automatically starts a new draw");shot(c,"bow-redraw");}else {c.options.useKey.setPressed(false);WeaponClient.reload();}}
            if(local==106&&t==WeaponType.BOW)c.options.attackKey.setPressed(true);
            if(local==107)c.options.attackKey.setPressed(false);
            if(local==110){shot(c,t.id+"-reload");if(t==WeaponType.BOW)server(c,p->{long arrows=p.getServerWorld().getOtherEntities(null,new Box(160,-100,0,260,30,225),e->e instanceof RustProjectileEntity a&&a.ammo()==AmmoType.WOODEN_ARROW).size();check(arrows>=2,"second bow shot works without releasing RMB");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_BOW_REDRAW_QA_OK: held RMB draws and fires two arrows without a new press");});}
            if(local==130){c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);}
            if(local==132&&t==WeaponType.CROSSBOW)server(c,p->{Weapons.input(p,new GunPayload(GunPayload.CANCEL_DRAW,true));LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ARCHERY_CANCEL_QA_OK: a stale bow cancellation packet on a crossbow does not request an unregistered sound");});
            if(local==206){if(t!=WeaponType.BOW)check(Weapons.rounds(c.player.getMainHandStack())>0,"reload restores actual magazine "+t);shot(c,t.id+"-loaded-again");}
            return;
        }
        if(Boolean.getBoolean("rustcraft.allViewsOnly")){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ALL_WEAPON_VIEW_QA_OK: seven weapons, idle, ADS, fire, reload, held RMB bow redraw and loaded again");c.scheduleStop();return;}
        if(Boolean.getBoolean("rustcraft.rifleOnly")){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RIFLE_VIEW_QA_OK: AK and SAR idle, ADS, fire, reload and loaded-again frames captured with the shared weapon distance");c.scheduleStop();return;}
        if(Boolean.getBoolean("rustcraft.archeryOnly")){
            int extra=frame-TYPES.length*260,variant=extra/60,step=extra%60;
            if(variant>=8){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_ARCHERY_QA_OK: idle, draw, ADS, fire, held-RMB redraw, empty crossbow and reload; four arrow types at FOV 90 in a wide viewport");c.scheduleStop();return;}
            var t=variant<4?WeaponType.BOW:WeaponType.CROSSBOW;var ammo=new AmmoType[]{AmmoType.WOODEN_ARROW,AmmoType.BONE_ARROW,AmmoType.FIRE_ARROW,AmmoType.HV_ARROW}[variant%4];
            if(step==0){c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);c.getWindow().setWindowedSize(1440,600);c.options.getFov().setValue(90);c.onResolutionChanged();server(c,p->{p.getInventory().clear();var gun=Weapons.ALL.stream().filter(g->g.type==t).findFirst().orElseThrow();var s=new ItemStack(gun);Weapons.rounds(s,t.capacity);AmmoType.selected(s,ammo);p.getInventory().setStack(0,s);p.getInventory().setStack(1,new ItemStack(ammo.item(),64));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});}
            if(step==10)c.options.useKey.setPressed(true);
            if(step==52)shot(c,t.id+"-wide-"+ammo.id);
            return;
        }
        int ui=frame-TYPES.length*260,variant=ui/85,step=ui%85;
        int[][] sizes={{1280,720,2},{916,611,2},{640,480,3}};
        if(variant>=sizes.length){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_VIEW_UI_QA_OK: weapon idle/ADS/fire/reload screenshots, nonoverlapping live slots, bounded craft grid and scrolling at three viewport/GUI scales");c.scheduleStop();return;}
        if(step==0){c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);c.setScreen(null);c.player.playerScreenHandler.setCursorStack(ItemStack.EMPTY);c.getWindow().setWindowedSize(sizes[variant][0],sizes[variant][1]);c.options.getGuiScale().setValue(sizes[variant][2]);c.onResolutionChanged();server(c,p->{p.getInventory().clear();p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);for(int i=0;i<36;i++)p.getInventory().setStack(i,new ItemStack(i%2==0?Rustcraft.STONES:Weapons.REVOLVER));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();if(variant==0)muzzleChecks(p);});}
        if(step==8)RustInventoryMode.openRust();
        if(step==14){var inv=(RustInventoryScreen)c.currentScreen;var slots=inv.getScreenHandler().slots.stream().filter(s->s.x>=0).toList();for(int i=0;i<slots.size();i++){var a=slots.get(i);for(int j=i+1;j<slots.size();j++){var b=slots.get(j);check(a.x+22<=b.x-6||b.x+22<=a.x-6||a.y+23<=b.y-5||b.y+23<=a.y-5,"inventory slot panels overlap "+a.id+"/"+b.id);}check((inv.left()+a.x-6)*inv.uiScale()>=0&&(inv.left()+a.x+22)*inv.uiScale()<=c.getWindow().getScaledWidth()&&(inv.top()+a.y+23)*inv.uiScale()<=c.getWindow().getScaledHeight(),"inventory slots fit viewport");}shot(c,"inventory-"+variant);}
        if(step==15){var inv=(RustInventoryScreen)c.currentScreen;inv.mouseScrolled((inv.left()+460)*inv.uiScale(),(inv.top()+240)*inv.uiScale(),0,-1);check(inv.quickCraftPage()>0,"quick craft page scroll works at scaled coordinates");}
        if(step==17){var inv=(RustInventoryScreen)c.currentScreen;check(inv.getScreenHandler().slots.stream().filter(s->s.x>=215&&s.y>=177&&s.y<337).count()==30,"all five storage rows visible");inv.mouseScrolled((inv.left()+260)*inv.uiScale(),(inv.top()+220)*inv.uiScale(),0,-1);check(inv.storageRow()==0&&inv.getScreenHandler().getSlot(44).isEnabled()&&inv.getScreenHandler().getSlot(9).isEnabled(),"inventory has no row scrolling");}
        if(step==18)shot(c,"inventory-quick-page-"+variant);
        if(step==22)c.setScreen(new RustCraftScreen(c.currentScreen));
        if(step==29){((RustCraftScreen)c.currentScreen).verifyLayout();shot(c,"craft-top-"+variant);}
        if(step==31){var craft=(RustCraftScreen)c.currentScreen;for(int i=0;i<30;i++)craft.mouseScrolled(((craft.width-360)/2+130)*craft.uiScale(),((craft.height-230)/2+100)*craft.uiScale(),0,-1);}
        if(step==40){var craft=(RustCraftScreen)c.currentScreen;craft.verifyLayout();shot(c,"craft-bottom-"+variant);}
        if(step==44){var craft=(RustCraftScreen)c.currentScreen;craft.mouseClicked(((craft.width-360)/2+84)*craft.uiScale(),((craft.height-230)/2+164)*craft.uiScale(),0);check(craft.selectedRecipe()>=RustCraftingSize()-4,"click scrolled recipe uses visible row");}
        if(step==50){((RustCraftScreen)c.currentScreen).close();var inv=(RustInventoryScreen)c.currentScreen;check(!inv.getScreenHandler().getSlot(45).isEnabled(),"offhand is disabled");}
        if(step==70)c.setScreen(null);
    }
    private static int RustCraftingSize(){return local.rustcraft.raid.RustCrafting.RECIPES.size();}
    private static void muzzleChecks(ServerPlayerEntity p){var w=p.getServerWorld();var eye=p.getEyePos();var direction=p.getRotationVec(1);for(var t:new WeaponType[]{WeaponType.BOW,WeaponType.NAILGUN}){var e=RustProjectileEntity.shoot(p,t,AmmoType.initial(t),direction);check(e.getPos().distanceTo(eye)>.6,"projectile starts at muzzle rather than eye");e.discard();}var wall=BlockPos.ofFloored(eye.add(direction.multiply(.4)));w.setBlockState(wall,Blocks.STONE.getDefaultState());var e=RustProjectileEntity.shoot(p,WeaponType.BOW,AmmoType.WOODEN_ARROW,direction);check(e.getPos().squaredDistanceTo(eye)<.4,"muzzle offset cannot shoot through nearby wall");e.discard();w.removeBlock(wall,false);var cow=net.minecraft.entity.EntityType.COW.create(w);cow.setPosition(eye.add(direction.multiply(.5)).add(0,-1,0));cow.setAiDisabled(true);w.spawnEntity(cow);e=RustProjectileEntity.shoot(p,WeaponType.NAILGUN,AmmoType.NAILS,direction);check(e.getPos().distanceTo(eye)<.5,"muzzle offset cannot skip a nearby mob");e.discard();cow.discard();LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_MUZZLE_QA_OK: forward muzzle offsets preserve close-wall and close-mob obstruction");}
}
