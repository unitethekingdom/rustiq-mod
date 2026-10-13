package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HandledScreen.class)
public abstract class RustInventorySoundMixin {
    @Inject(method="onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",at=@At("HEAD"))
    private void rustcraft$itemSound(Slot slot,int slotId,int button,SlotActionType action,CallbackInfo ci){
        if((Object)this instanceof RustInventoryScreen||(Object)this instanceof RustStorageScreen||(Object)this instanceof RustCupboardScreen){var c=net.minecraft.client.MinecraftClient.getInstance();if(slot!=null&&!slot.getStack().isEmpty()||c.player!=null&&!c.player.currentScreenHandler.getCursorStack().isEmpty())RustUiAudio.play(action==SlotActionType.THROW||!c.player.currentScreenHandler.getCursorStack().isEmpty()?"drop":"pickup");}
    }
}
