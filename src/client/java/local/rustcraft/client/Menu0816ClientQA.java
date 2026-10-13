package local.rustcraft.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.Blocks;
import net.minecraft.world.gen.chunk.FlatChunkGenerator;

/** Isolated Play UI and persistent flat-world verification in run-qa. */
public final class Menu0816ClientQA {
    private static int ticks,phase,worldTicks;private static boolean started;
    private static final BlockPos MARKER=new BlockPos(0,10,0);
    public static void register(){if(Boolean.getBoolean("rustcraft.menu0816Smoke"))ClientTickEvents.END_CLIENT_TICK.register(Menu0816ClientQA::tick);}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException("Rustiq QA: "+message);}
    private static void press(Screen s,String label){for(var e:s.children())if(e instanceof ButtonWidget b&&b.getMessage().getString().equals(label)){double scale=s instanceof RustiqScreen r?r.scale():1;s.mouseClicked((b.getX()+b.getWidth()/2)*scale,(b.getY()+b.getHeight()/2)*scale,0);return;}throw new IllegalStateException("Missing button "+label);}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"0816-"+name+".png",c.getFramebuffer(),m->{});}
    private static void tick(MinecraftClient c){if(c.getOverlay()!=null)return;c.options.pauseOnLostFocus=false;
        if(!started){if(!(c.currentScreen instanceof RustTitleScreen))return;started=true;}
        ticks++;if(ticks>1800)throw new IllegalStateException("Rustiq QA timeout");
        if(phase==0){int v=(ticks-1)/40,p=(ticks-1)%40;int[][] sizes={{1280,720,2},{916,611,2},{640,480,3}};
            if(v<3){if(p==0){c.getWindow().setWindowedSize(sizes[v][0],sizes[v][1]);c.options.getGuiScale().setValue(sizes[v][2]);c.onResolutionChanged();c.setScreen(new RustTitleScreen());press(c.currentScreen,"ИГРАТЬ");}
                if(p==12){var s=c.currentScreen;check(s instanceof RustiqServersScreen,"Play opens catalog");check(s.children().size()==2&&s.children().stream().allMatch(e->e instanceof ButtonWidget),"exactly two controls");for(var e:s.children()){var b=(ButtonWidget)e;check(b.getX()>=0&&b.getY()>=0&&b.getRight()<=s.width&&b.getBottom()<=s.height,"button bounds");}shot(c,"play-"+v);press(s,"ОБНОВИТЬ");}
                if(p==22){shot(c,"refresh-"+v);c.currentScreen.close();check(c.currentScreen instanceof RustTitleScreen,"Escape return");}return;
            }
            c.setScreen(new RustiqServersScreen(new RustTitleScreen()));press(c.currentScreen,"ПОДКЛЮЧИТЬСЯ");phase=1;return;
        }
        if(c.world==null||c.player==null)return;
        worldTicks++;
        if(phase==1&&worldTicks==25){check(c.getServer().getOverworld().getChunkManager().getChunkGenerator() instanceof FlatChunkGenerator,"flat generator");check(c.getServer().getSaveProperties().getLevelName().equals(RustiqTestWorld.NAME),"isolated persistent world");shot(c,"flat-world");c.getServer().execute(()->c.getServer().getOverworld().setBlockState(MARKER,Blocks.DIAMOND_BLOCK.getDefaultState()));}
        if(phase==1&&worldTicks==45){c.world.disconnect();c.disconnect();c.setScreen(new RustiqServersScreen(new RustTitleScreen()));press(c.currentScreen,"ПОДКЛЮЧИТЬСЯ");phase=2;worldTicks=0;return;}
        if(phase==2&&worldTicks==35){check(c.getServer().getOverworld().getBlockState(MARKER).isOf(Blocks.DIAMOND_BLOCK),"Connect reloads saved world without recreating it");shot(c,"rejoined-world");org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_MENU_0816_QA_OK: exactly Refresh and Connect; three sizes/scales; flat world creation and persistent rejoin");c.world.disconnect();c.disconnect();c.scheduleStop();}
    }
}
