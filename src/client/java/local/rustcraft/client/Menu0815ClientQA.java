package local.rustcraft.client;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.network.*;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.server.WorldGenerationProgressTracker;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import org.lwjgl.glfw.GLFW;

/** Runs exclusively in run-qa, never in the player's game session. */
public final class Menu0815ClientQA {
    private static int t,worldTicks,overlayFrames;private static boolean started,realLoading,connectedFailure;private static int variants;
    public static void splashFrame(net.minecraft.client.gui.DrawContext ctx){if(Boolean.getBoolean("rustcraft.menu0815Smoke")&&++overlayFrames==3){ctx.draw();shot(MinecraftClient.getInstance(),"startup-resources");}}
    private static RustiqServersScreen servers;
    private static void check(boolean v,String why){if(!v)throw new IllegalStateException("Rustcraft QA: "+why);}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0815-"+name+".png",c.getFramebuffer(),m->{});}
    private static void press(Screen s,String label){for(var e:s.children())if(e instanceof ButtonWidget b&&b.getMessage().getString().equals(label)){double scale=s instanceof RustiqScreen r?r.scale():1;s.mouseClicked((b.getX()+b.getWidth()/2)*scale,(b.getY()+b.getHeight()/2)*scale,0);s.mouseReleased((b.getX()+b.getWidth()/2)*scale,(b.getY()+b.getHeight()/2)*scale,0);return;}throw new IllegalStateException("Rustcraft QA: missing button "+label);}
    private static void bounds(Screen s){for(var e:s.children())if(e instanceof ClickableWidget w&&w.visible)check(w.getX()>=0&&w.getY()>=0&&w.getRight()<=s.width&&w.getBottom()<=s.height,"widget outside screen "+w.getMessage()+" "+s.getClass());}
    public static void register(){if(!Boolean.getBoolean("rustcraft.menu0815Smoke"))return;
        ScreenEvents.AFTER_INIT.register((c,s,w,h)->{if(s instanceof LevelLoadingScreen)ScreenEvents.afterRender(s).register((screen,ctx,mx,my,d)->{if(!realLoading){realLoading=true;shot(c,"actual-world-loading");}});});
        ClientTickEvents.END_CLIENT_TICK.register(Menu0815ClientQA::tick);
    }
    private static void tick(MinecraftClient c){if(c.getOverlay()!=null)return;c.options.pauseOnLostFocus=false;
        if(!started){if(!(c.currentScreen instanceof RustTitleScreen))return;started=true;}
        t++;
        int v=(t-1)/115,p=(t-1)%115;int[][] sizes={{1280,720,2},{916,611,2},{640,480,3}};
        if(v<3){String suffix="-"+v;
            if(p==0){c.getWindow().setWindowedSize(sizes[v][0],sizes[v][1]);c.options.getGuiScale().setValue(sizes[v][2]);c.onResolutionChanged();c.setScreen(new RustTitleScreen());}
            if(p==12){check(c.currentScreen.children().stream().filter(e->e instanceof ButtonWidget).count()==3,"title has only Play, Settings and Exit");bounds(c.currentScreen);shot(c,"title"+suffix);press(c.currentScreen,"НАСТРОЙКИ");press(c.currentScreen,"СБРОСИТЬ УПРАВЛЕНИЕ");check(c.options.inventoryKey.matchesKey(GLFW.GLFW_KEY_TAB,0)&&RustInteraction.action.matchesKey(GLFW.GLFW_KEY_E,0)&&c.options.attackKey.matchesMouse(0),"reset uses Rust bindings");}
            if(p==17){check(c.currentScreen instanceof RustiqSettingsScreen,"settings button and scaled hitbox");var s=(RustiqSettingsScreen)c.currentScreen;bounds(s);check(s.bindingKeys().size()==25&&!s.bindingKeys().contains("key.swapOffhand")&&!s.bindingKeys().contains("key.advancements"),"only useful Rust bindings");shot(c,"controls"+suffix);}
            if(p==19){var s=(RustiqSettingsScreen)c.currentScreen;var old=KeyBindingHelper.getBoundKeyOf(c.options.forwardKey);s.mouseClicked((s.width/2+40)*s.scale(),96*s.scale(),0);s.mouseReleased((s.width/2+40)*s.scale(),96*s.scale(),0);s.keyPressed(GLFW.GLFW_KEY_Y,0,0);check(c.options.forwardKey.matchesKey(GLFW.GLFW_KEY_Y,0),"key remap through scaled control");c.options.forwardKey.setBoundKey(old);net.minecraft.client.option.KeyBinding.updateKeysByCode();s.selectTab(0);s.mouseScrolled(200*s.scale(),130*s.scale(),0,-1);}
            if(p==23){bounds(c.currentScreen);shot(c,"controls-scrolled"+suffix);((RustiqSettingsScreen)c.currentScreen).selectTab(1);}
            if(p==27){shot(c,"mouse"+suffix);((RustiqSettingsScreen)c.currentScreen).selectTab(2);}
            if(p==32){var s=(RustiqSettingsScreen)c.currentScreen;bounds(s);shot(c,"audio"+suffix);double old=c.options.getSoundVolumeOption(net.minecraft.sound.SoundCategory.MASTER).getValue();s.mouseClicked((s.width-60)*s.scale(),98*s.scale(),0);s.mouseReleased((s.width-60)*s.scale(),98*s.scale(),0);check(c.options.getSoundVolumeOption(net.minecraft.sound.SoundCategory.MASTER).getValue()>.8,"sound slider updates actual option");c.options.getSoundVolumeOption(net.minecraft.sound.SoundCategory.MASTER).setValue(old);s.selectTab(3);}
            if(p==37){bounds(c.currentScreen);shot(c,"graphics"+suffix);((RustiqSettingsScreen)c.currentScreen).selectTab(4);}
            if(p==42){bounds(c.currentScreen);shot(c,"display"+suffix);((RustiqSettingsScreen)c.currentScreen).selectTab(5);}
            if(p==46){shot(c,"chat"+suffix);press(c.currentScreen,"НАЗАД");check(c.currentScreen instanceof RustTitleScreen,"settings return parent");press(c.currentScreen,"ИГРАТЬ");check(c.currentScreen instanceof RustiqServersScreen,"Play opens server browser");servers=(RustiqServersScreen)c.currentScreen;}
            if(p==48&&v==0){servers.save(null,"Rustiq QA · локальный сервер","127.0.0.1:9");servers.save(null,"Rustiq QA · тест рейда","127.0.0.1:10");servers.save(null,"Rustiq QA · тренировочный сервер","127.0.0.1:11");}
            if(p==56){bounds(c.currentScreen);shot(c,"servers"+suffix);press(c.currentScreen,"ПО АДРЕСУ");}
            if(p==61){bounds(c.currentScreen);shot(c,"address"+suffix);var fields=c.currentScreen.children().stream().filter(e->e instanceof TextFieldWidget).map(e->(TextFieldWidget)e).toList();var field=fields.get(1);field.setText("rustiq.example.net:25565");double scale=((RustiqScreen)c.currentScreen).scale();int prefix=c.textRenderer.getWidth(RustUi.text("rusti"));c.currentScreen.mouseClicked((field.getX()+4+prefix+.1)*scale,(field.getY()+10)*scale,0);c.currentScreen.mouseReleased((field.getX()+4+prefix+.1)*scale,(field.getY()+10)*scale,0);check(field.getCursor()==5,"text cursor matches native font at scaled click");field.setText("127.0.0.1:9");check(c.currentScreen.children().stream().anyMatch(e->e instanceof ButtonWidget b&&b.getMessage().getString().equals("ПОДКЛЮЧИТЬСЯ")&&b.active),"address validation");press(c.currentScreen,"ОТМЕНА");}
            if(p==64){press(c.currentScreen,"ДОБАВИТЬ");}
            if(p==68){bounds(c.currentScreen);shot(c,"add-server"+suffix);press(c.currentScreen,"ОТМЕНА");var fields=c.currentScreen.children().stream().filter(e->e instanceof TextFieldWidget).map(e->(TextFieldWidget)e).toList();fields.getFirst().setText("тренировочный");}
            if(p==71){shot(c,"server-search"+suffix);check(c.currentScreen instanceof RustiqServersScreen,"search preserves browser");c.setScreen(new DisconnectedScreen(servers,Text.literal("Connection failed"),Text.literal("Не удалось подключиться к серверу.\nПроверьте адрес и доступность сервера.")));}
            if(p==76){check(c.currentScreen instanceof RustiqDisconnectedScreen,"native failure replaced");bounds(c.currentScreen);shot(c,"disconnected"+suffix);press(c.currentScreen,"НАЗАД");}
            if(p==78){var progress=new ProgressScreen(false);progress.setTitleAndTask(Text.literal("Загрузка данных"));progress.setTask(Text.literal("Подготовка ресурсов"));progress.progressStagePercentage(45);c.setScreen(progress);}
            if(p==82){shot(c,"progress"+suffix);c.setScreen(new DownloadingTerrainScreen(()->false,DownloadingTerrainScreen.WorldEntryReason.OTHER));}
            if(p==87){shot(c,"terrain"+suffix);var tracker=WorldGenerationProgressTracker.create(3);tracker.start();tracker.start(new ChunkPos(0,0));c.setScreen(new LevelLoadingScreen(tracker));}
            if(p==92){shot(c,"world-loading"+suffix);c.setScreen(new MessageScreen(Text.literal("Подготовка подключения")));}
            if(p==98){shot(c,"message"+suffix);variants++;c.setScreen(new RustTitleScreen());}
            return;
        }
        if(t==348){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();servers=new RustiqServersScreen(new RustTitleScreen());c.setScreen(servers);servers.connect(new ServerInfo("Rustiq QA pending","198.51.100.1:25565",ServerInfo.ServerType.OTHER));}
        if(t==351){check(c.currentScreen instanceof ConnectScreen,"real network connecting screen");bounds(c.currentScreen);shot(c,"actual-connecting");press(c.currentScreen,"ОТМЕНА");check(c.currentScreen==servers,"cancel closes real connection");}
        if(t==357)servers.connect(new ServerInfo("Rustiq QA refusal","127.0.0.1:9",ServerInfo.ServerType.OTHER));
        if(t>357&&t<390&&c.currentScreen instanceof RustiqDisconnectedScreen){connectedFailure=true;if(t==375)shot(c,"actual-network-failure");}
        if(t==390){check(connectedFailure,"real socket refusal opens themed disconnect screen");DemoWorld.open(c);}
        if(c.world!=null&&c.player!=null){worldTicks++;
            if(worldTicks==35)c.setScreen(new RustPauseScreen());
            if(worldTicks==40){bounds(c.currentScreen);shot(c,"pause-world");press(c.currentScreen,"НАСТРОЙКИ");}
            if(worldTicks==46){bounds(c.currentScreen);shot(c,"settings-world");press(c.currentScreen,"НАЗАД");}
            if(worldTicks==55){check(variants==3&&realLoading,"three GUI sizes and real world load captured");org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_MENU_0815_QA_OK: three sizes/scales; real controls, options, server ping, connect/cancel/refusal, world load, pause; no vanilla key clutter");c.world.disconnect();c.disconnect();c.scheduleStop();}
        }
        if(t>1200)throw new IllegalStateException("Rustcraft QA: menu test timed out");
    }
}
