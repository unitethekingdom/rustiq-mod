package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.ingame.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MinecraftClient.class)
public abstract class RustScreenMixin {
    @Inject(method="setScreen",at=@At("HEAD"),cancellable=true)
    private void rustcraft$screen(Screen screen,CallbackInfo ci){
        var c=(MinecraftClient)(Object)this;
        if(c.currentScreen!=null&&screen!=c.currentScreen)RustInputGuard.screenChanged();
        if(screen instanceof TitleScreen&&!(screen instanceof RustTitleScreen)){c.setScreen(new RustTitleScreen());ci.cancel();}
        else if(screen instanceof GameMenuScreen&&!(screen instanceof RustPauseScreen)){c.setScreen(new RustPauseScreen());ci.cancel();}
        else if(screen instanceof net.minecraft.client.gui.screen.option.OptionsScreen){c.setScreen(new RustiqSettingsScreen(((RustiqOptionsAccessor)screen).rustiq$parent()));ci.cancel();}
        else if(screen instanceof net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen){c.setScreen(new RustiqServersScreen(new RustTitleScreen()));ci.cancel();}
        else if(screen instanceof DisconnectedScreen){var a=(RustiqDisconnectedAccessor)screen;c.setScreen(new RustiqDisconnectedScreen(a.rustiq$parent(),a.rustiq$info()));ci.cancel();}
        else if((screen instanceof InventoryScreen||screen instanceof CreativeInventoryScreen)&&c.player!=null){
            if(c.player.isCreative()&&RustInventoryMode.vanilla()){
                RustInventoryMode.restoreVanillaSlots();
                if(screen instanceof InventoryScreen){c.setScreen(new CreativeInventoryScreen(c.player,c.player.networkHandler.getEnabledFeatures(),c.options.getOperatorItemsTab().getValue()));ci.cancel();}
            }else{c.setScreen(new RustInventoryScreen(c.player));ci.cancel();}
        }
    }
    @Inject(method="getWindowTitle",at=@At("RETURN"),cancellable=true)
    private void rustiq$title(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<String> ci){ci.setReturnValue("Rustiq");}
}
