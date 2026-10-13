package local.rustcraft.client;
import local.rustcraft.server.MultiplayerStep;
import local.rustcraft.team.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
/** Drives two independent clients through the real socket and visible Rust widgets. */
public final class MultiplayerClientQA {
    private static int stage,age,offlineTicks,connectedTicks;private static boolean sent,hasConnected,reconnecting;private static final boolean FIRST="A".equals(System.getProperty("rustiq.qaRole"));
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq network client QA: "+why);}
    private static void ack(){if(!sent){sent=true;ClientPlayNetworking.send(new MultiplayerStep(stage,true));}}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0829-"+(FIRST?"a-":"b-")+name+".png",c.getFramebuffer(),m->{});}
    private static void click(MinecraftClient c,String title){var screen=c.currentScreen;check(screen instanceof RustiqScreen||screen instanceof RustFitHandledScreen<?>,"expected Rust screen");var b=screen.children().stream().filter(e->e instanceof RustButton button&&button.getMessage().getString().equals(title)).map(e->(RustButton)e).findFirst().orElseThrow();double scale=screen instanceof RustFitHandledScreen<?> fit?fit.uiScale():((RustiqScreen)screen).scale();check(screen.mouseClicked((b.getX()+b.getWidth()/2.0)*scale,(b.getY()+b.getHeight()/2.0)*scale,0),"visible widget responds to click "+title);screen.mouseReleased((b.getX()+b.getWidth()/2.0)*scale,(b.getY()+b.getHeight()/2.0)*scale,0);}
    private static void aim(MinecraftClient c,Vec3d at){var d=at.subtract(c.player.getEyePos());c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z))));}
    public static void register(){if(!Boolean.getBoolean("rustiq.multiplayerQA"))return;ClientPlayNetworking.registerGlobalReceiver(MultiplayerStep.ID,(p,ctx)->ctx.client().execute(()->{stage=p.stage();age=0;sent=false;}));ClientTickEvents.END_CLIENT_TICK.register(c->{try{tick(c);}catch(Throwable e){org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq network client QA: failed",e);c.scheduleStop();}});}
    private static void tick(MinecraftClient c){c.options.pauseOnLostFocus=false;if(c.getOverlay()!=null)return;
        if(c.player==null||c.world==null){if(stage==9){c.scheduleStop();return;}if(++offlineTicks<40)return;if(c.currentScreen instanceof RustiqServersScreen servers){if(servers.localOnline()){shot(c,"server-browser");click(c,"ПОДКЛЮЧИТЬСЯ");offlineTicks=0;}}else if(offlineTicks==40||offlineTicks>200){c.getWindow().setWindowedSize(1280,720);c.options.getGuiScale().setValue(2);c.onResolutionChanged();c.setScreen(new RustiqServersScreen(new TitleScreen()));offlineTicks=40;}return;}
        offlineTicks=0;hasConnected=true;connectedTicks++;if(stage==0)return;age++;c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);c.options.forwardKey.setPressed(false);
        if(stage==1&&FIRST&&age==20){c.setScreen(new RustInventoryScreen(c.player));var screen=(RustInventoryScreen)c.currentScreen;check(screen.mouseClicked((screen.left()+80)*screen.uiScale(),(screen.top()+371)*screen.uiScale(),0),"inventory create team click");screen.mouseReleased((screen.left()+80)*screen.uiScale(),(screen.top()+371)*screen.uiScale(),0);shot(c,"create-team");}
        if(stage==2&&FIRST){c.setScreen(null);var target=c.world.getPlayers().stream().filter(p->!p.getUuid().equals(c.player.getUuid())).findFirst().orElseThrow();aim(c,target.getEyePos());if(age==20){RustInteraction.action.setPressed(true);KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(RustInteraction.action.getBoundKeyTranslationKey()));}if(age==22)RustInteraction.action.setPressed(false);}
        if(stage==3&&!FIRST&&age==20){check(!TeamClient.status.invitation().equals(TeamModel.NONE),"invitation reached only intended client");c.setScreen(new RustInventoryScreen(c.player));shot(c,"invitation");click(c,"ПРИНЯТЬ");}
        if(stage==4){if(age==10){c.setScreen(null);check(TeamClient.status.members().size()==2,"two synchronized members");shot(c,"team-hud");}
            if(age==12&&FIRST){var chat=new net.minecraft.client.gui.screen.ChatScreen("");c.setScreen(chat);chat.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB,0,0);check(TeamClient.teamChat,"Tab selects team chat");chat.sendMessage("TEAM_QA_MESSAGE",true);c.setScreen(null);}if(age==20)c.setScreen(new RustMapScreen(false));if(age==35)shot(c,"team-map");int[][] sizes={{1280,720,2},{960,540,2},{1600,900,3}};for(int i=0;i<3;i++){if(age==45+i*25){var size=sizes[i];c.getWindow().setWindowedSize(size[0],size[1]);c.options.getGuiScale().setValue(size[2]);c.onResolutionChanged();c.setScreen(new RustInventoryScreen(c.player));}if(age==60+i*25)shot(c,"team-panel-"+i);}if(age==120){check(TeamClient.lastTeamMessage.equals("TEAM_QA_MESSAGE"),"team chat delivered to both clients");c.setScreen(null);ack();}}
        if(stage==5){if(age==20){check(c.currentScreen instanceof RustStorageScreen,"both clients opened same container");var screen=(RustStorageScreen)c.currentScreen;var slot=c.player.currentScreenHandler.getSlot(0);screen.mouseClicked((screen.left()+slot.x+5)*screen.uiScale(),(screen.top()+slot.y+5)*screen.uiScale(),1);screen.mouseReleased((screen.left()+slot.x+5)*screen.uiScale(),(screen.top()+slot.y+5)*screen.uiScale(),1);shot(c,"simultaneous-loot");}if(age==55){check(!c.player.currentScreenHandler.getSlot(0).hasStack(),"shared slot cleared on both clients");ack();}}
        if(stage==6){c.setScreen(null);if(FIRST){var target=c.world.getPlayers().stream().filter(p->!p.getUuid().equals(c.player.getUuid())).findFirst().orElseThrow();aim(c,target.getPos().add(0,1.2,0));if(age==70)WeaponClient.press();}if(age==65)shot(c,"before-friendly-shot");}
        if(stage==7&&!FIRST&&age==20&&!reconnecting){reconnecting=true;c.getNetworkHandler().getConnection().disconnect(Text.literal("QA: sleeper reconnect"));c.disconnect(new TitleScreen());}
        if(stage==8&&age==30){check(TeamClient.status.members().size()==2,"team restored on reconnect");check(TeamClient.status.members().stream().allMatch(TeamStatus.Member::online),"both teammates online again");shot(c,"team-after-reconnect");ack();}
        if(stage==9&&age==10){org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TEAMS_0829_CLIENT_{}_QA_OK",FIRST?"A":"B");c.scheduleStop();}
        if(age>590)throw new IllegalStateException("QA client timed out at stage "+stage);
    }
}
