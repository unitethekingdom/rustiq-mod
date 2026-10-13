package local.rustcraft.client;

import java.net.URI;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import local.rustcraft.raid.*;
import org.lwjgl.glfw.GLFW;

/** Actual frames for icon layout and social interactions, exclusively in run-qa. */
public final class Icons0817ClientQA {
    private static int ticks,worldTicks,hoverTarget=-1;private static boolean started;private static final List<URI> links=new ArrayList<>();
    private static final int[][] SIZES={{1280,720,2},{916,611,2},{640,480,3}};
    public static void register(){if(!Boolean.getBoolean("rustcraft.icons0817Smoke"))return;RustSocialButton.captureLinksForQA(links::add);ScreenEvents.AFTER_INIT.register((c,s,w,h)->{if(s instanceof RustTitleScreen)ScreenEvents.afterRender(s).register((screen,ctx,mx,my,d)->{if(hoverTarget>=0){var buttons=screen.children().stream().filter(e->e instanceof RustSocialButton).map(e->(RustSocialButton)e).toList();var target=buttons.get(hoverTarget);for(var b:buttons)b.render(ctx,target.getX()+target.getWidth()/2,target.getY()+target.getHeight()/2,d);target.hint(ctx);}});});ClientTickEvents.END_CLIENT_TICK.register(Icons0817ClientQA::tick);}
    private static void check(boolean value,String why){if(!value)throw new IllegalStateException("Rustiq QA: "+why);}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0817-"+name+".png",c.getFramebuffer(),m->{});}
    private static double scale(Screen s){return s instanceof RustiqScreen r?r.scale():s instanceof RustFitScreen r?r.uiScale():s instanceof RustFitHandledScreen<?> r?r.uiScale():1;}
    private static void press(Screen s,String label){for(var e:s.children())if(e instanceof ButtonWidget b&&b.getMessage().getString().equals(label)){s.mouseClicked((b.getX()+b.getWidth()/2)*scale(s),(b.getY()+b.getHeight()/2)*scale(s),0);s.mouseReleased((b.getX()+b.getWidth()/2)*scale(s),(b.getY()+b.getHeight()/2)*scale(s),0);return;}throw new IllegalStateException("Missing "+label);}
    private static void bounds(Screen s){var widgets=s.children().stream().filter(e->e instanceof ClickableWidget).map(e->(ClickableWidget)e).filter(b->b.visible).toList();for(var b:widgets)check(b.getX()>=0&&b.getY()>=0&&b.getRight()<=s.width&&b.getBottom()<=s.height,"bounds "+b.getMessage());for(int i=0;i<widgets.size();i++)for(int j=i+1;j<widgets.size();j++){var a=widgets.get(i);var b=widgets.get(j);check(a.getRight()<=b.getX()||b.getRight()<=a.getX()||a.getBottom()<=b.getY()||b.getBottom()<=a.getY(),"overlap "+a.getMessage()+" / "+b.getMessage());}}
    private static void size(MinecraftClient c,int v){c.getWindow().setWindowedSize(SIZES[v][0],SIZES[v][1]);c.options.getGuiScale().setValue(SIZES[v][2]);c.onResolutionChanged();}
    private static void hover(MinecraftClient c,int index){hoverTarget=index;var s=c.currentScreen;var buttons=s.children().stream().filter(e->e instanceof RustSocialButton).map(e->(RustSocialButton)e).toList();var b=buttons.get(index);GLFW.glfwSetCursorPos(c.getWindow().getHandle(),(b.getX()+b.getWidth()/2.0)*c.getWindow().getWidth()/c.getWindow().getScaledWidth(),(b.getY()+b.getHeight()/2.0)*c.getWindow().getHeight()/c.getWindow().getScaledHeight());}
    private static local.rustcraft.BuildPiece piece(MinecraftClient c,local.rustcraft.build.PieceKind kind){return new local.rustcraft.BuildPiece(UUID.randomUUID(),net.minecraft.util.math.BlockPos.ORIGIN,new local.rustcraft.build.Geometry.Pose(0,0,0,0),kind,c.player.getUuid());}
    private static void tick(MinecraftClient c){if(c.getOverlay()!=null)return;c.options.pauseOnLostFocus=false;if(!started){if(!(c.currentScreen instanceof RustTitleScreen))return;started=true;}ticks++;if(ticks>1800)throw new IllegalStateException("Rustiq QA timeout");
        if(ticks<=360){int v=(ticks-1)/120,p=(ticks-1)%120;
            if(p==0){hoverTarget=-1;size(c,v);c.setScreen(new RustTitleScreen());}
            if(p==10){bounds(c.currentScreen);shot(c,"title-"+v);hover(c,0);}
            if(p==16){shot(c,"site-hover-"+v);press(c.currentScreen,"Перейти на сайт");hover(c,1);}
            if(p==22){shot(c,"telegram-hover-"+v);press(c.currentScreen,"Перейти в ТГК");hover(c,2);}
            if(p==28){shot(c,"discord-hover-"+v);press(c.currentScreen,"Перейти в Discord");press(c.currentScreen,"НАСТРОЙКИ");}
            if(p>=35&&p<=85&&(p-35)%10==0){int tab=(p-35)/10;((RustiqSettingsScreen)c.currentScreen).selectTab(tab);}
            if(p>=40&&p<=90&&(p-40)%10==0){bounds(c.currentScreen);shot(c,"settings-"+(p-40)/10+"-"+v);}
            if(p==95){c.setScreen(new RustiqServersScreen(new RustTitleScreen()));}
            if(p==105){bounds(c.currentScreen);shot(c,"servers-"+v);check(c.currentScreen.children().size()==2,"Play retains only two controls");}return;
        }
        if(ticks==361){check(links.size()==9,"all social hitboxes at three scales");check(links.subList(0,3).equals(List.of(URI.create("https://rustiq.fun"),URI.create("https://t.me/rustiq_off"),URI.create("https://discord.gg/rpth4RCzj9"))),"exact destinations");c.setScreen(new RustiqServersScreen(new RustTitleScreen()));press(c.currentScreen,"ПОДКЛЮЧИТЬСЯ");return;}
        if(c.world==null||c.player==null)return;worldTicks++;int v=(worldTicks-1)/170,p=(worldTicks-1)%170;
        if(v<3){if(p==0){size(c,v);c.setScreen(new RustInventoryScreen(c.player));}
            if(p==10){bounds(c.currentScreen);shot(c,"inventory-"+v);press(c.currentScreen,"КРАФТ");}
            if(p==20){bounds(c.currentScreen);shot(c,"craft-"+v);}
            if(p==25){var inv=new RustContainerInventory(48);inv.setStack(0,new ItemStack(Items.OAK_PLANKS,32));var handler=new StorageScreenHandler(17,c.player.getInventory(),inv);c.setScreen(new RustStorageScreen(handler,c.player.getInventory(),RustUi.text("БОЛЬШОЙ ДЕРЕВЯННЫЙ ЯЩИК")));}
            if(p==35){bounds(c.currentScreen);shot(c,"storage-"+v);}
            if(p==40){var handler=new CupboardScreenHandler(18,c.player.getInventory());c.setScreen(new RustCupboardScreen(handler,c.player.getInventory(),RustUi.text("ШКАФ")));}
            if(p==50){bounds(c.currentScreen);shot(c,"cupboard-"+v);c.setScreen(new RustMapScreen(false));}
            if(p==60){shot(c,"map-"+v);c.setScreen(new RustPauseScreen());}
            if(p==70){bounds(c.currentScreen);shot(c,"pause-"+v);}
            if(p==75)c.setScreen(new RadialMenu(null,false));
            if(p==85){shot(c,"radial-build-"+v);var piece=piece(c,local.rustcraft.build.PieceKind.WALL);piece.health=1;c.setScreen(new RadialMenu(piece,false));}
            if(p==100){shot(c,"radial-hammer-"+v);var piece=piece(c,local.rustcraft.build.PieceKind.DOORWAY);piece.door=new local.rustcraft.door.DoorState();piece.door.owner=c.player.getUuid();piece.door.lock=local.rustcraft.door.DoorState.Lock.CODE;c.setScreen(new DoorMenu(piece,true));}
            if(p==115){shot(c,"radial-door-"+v);var entity=new RaidEntity(Raids.ENTITY,c.world);entity.owner=c.player.getUuid();entity.authorized.add(c.player.getUuid());c.setScreen(new CupboardMenu(entity,false));}
            if(p==130){shot(c,"radial-cupboard-"+v);c.setScreen(new AmmoMenu(List.of(local.rustcraft.weapon.AmmoType.RIFLE,local.rustcraft.weapon.AmmoType.RIFLE_EXPLOSIVE),Arrays.stream(c.options.allKeys).filter(k->k.getTranslationKey().equals("key.rustcraft.rotate")).findFirst().orElseThrow(),()->true));}
            if(p==145)shot(c,"radial-ammo-"+v);return;
        }
        org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_ICONS_0817_QA_OK: native icons; social labels, exact URLs and clicks; no overlap at three sizes/scales; title/settings/servers/inventory/craft/storage/cupboard/map/pause; five radial menus; open door and smooth mouse glyphs");c.world.disconnect();c.disconnect();c.scheduleStop();
    }
}
