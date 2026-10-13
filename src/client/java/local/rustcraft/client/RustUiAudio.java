package local.rustcraft.client;

import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.*;
import net.minecraft.sound.*;

/** Native Rust UI clips; Minecraft music and button clicks are suppressed by their own mixins. */
public final class RustUiAudio {
    private static SoundInstance music;
    private static long lastHover;
    public static void play(String event){
        var c=MinecraftClient.getInstance();if(c.getOverlay()!=null)return;
        if(event.equals("hover")){long now=System.nanoTime();if(now-lastHover<80_000_000)return;lastHover=now;}
        c.getSoundManager().play(PositionedSoundInstance.master(SoundEvent.of(Rustcraft.id("ui."+event)),1,.35f));
    }
    public static boolean musicPlaying(){return music!=null&&MinecraftClient.getInstance().getSoundManager().isPlaying(music);}
    public static void register(){ClientTickEvents.END_CLIENT_TICK.register(c->{
        boolean menu=c.world==null&&c.currentScreen!=null&&c.getOverlay()==null;
        if(!menu){if(music!=null)c.getSoundManager().stop(music);music=null;return;}
        if(!musicPlaying()){
            music=new PositionedSoundInstance(Rustcraft.id("ui.music.menu"),SoundCategory.MUSIC,.7f,1,
                SoundInstance.createRandom(),true,0,SoundInstance.AttenuationType.NONE,0,0,0,true);
            c.getSoundManager().play(music);
        }
    });}
}
