package local.rustcraft.client;

import com.google.gson.*;
import java.nio.file.*;
import local.rustcraft.mixin.RustSlotMixin;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.screen.PlayerScreenHandler;

/** Creative defaults to its native menu; Rust mode is an explicit, persistent toggle. */
public final class RustInventoryMode {
    private static boolean loaded;
    public static boolean vanillaCreative=true;
    private static Path config(){return MinecraftClient.getInstance().runDirectory.toPath().resolve("config/rustcraft-ui.json");}
    public static boolean vanilla(){
        if(!loaded){loaded=true;try{if(Files.exists(config()))vanillaCreative=JsonParser.parseString(Files.readString(config())).getAsJsonObject().get("vanillaCreativeInventory").getAsBoolean();}catch(Exception e){org.slf4j.LoggerFactory.getLogger("Rustcraft").warn("Could not read inventory preference",e);}}
        return vanillaCreative;
    }
    public static void select(boolean vanilla){vanillaCreative=vanilla;loaded=true;try{Files.createDirectories(config().getParent());Files.writeString(config(),"{\"vanillaCreativeInventory\":"+vanilla+"}");}catch(Exception e){org.slf4j.LoggerFactory.getLogger("Rustcraft").warn("Could not save inventory preference",e);}}
    public static void restoreVanillaSlots(){
        var c=MinecraftClient.getInstance();if(c.player==null)return;
        var original=new PlayerScreenHandler(c.player.getInventory(),false,c.player);
        for(int i=0;i<original.slots.size();i++){var copy=original.slots.get(i);var slot=(RustSlotMixin)(Object)c.player.playerScreenHandler.slots.get(i);slot.rustcraft$x(copy.x);slot.rustcraft$y(copy.y);}
    }
    public static void openVanilla(){var c=MinecraftClient.getInstance();if(c.player==null||!c.player.isCreative())return;select(true);restoreVanillaSlots();c.setScreen(new CreativeInventoryScreen(c.player,c.player.networkHandler.getEnabledFeatures(),c.options.getOperatorItemsTab().getValue()));}
    public static void openRust(){var c=MinecraftClient.getInstance();if(c.player==null)return;if(c.player.isCreative())select(false);c.setScreen(new RustInventoryScreen(c.player));}
    public static void register(){ScreenEvents.AFTER_INIT.register((c,screen,w,h)->{
        if(screen instanceof CreativeInventoryScreen)Screens.getButtons(screen).add(new RustButton(Math.max(4,w/2-80),Math.max(4,h/2-142),160,20,"ИНВЕНТАРЬ RUST",true,b->openRust()));
    });}
}
