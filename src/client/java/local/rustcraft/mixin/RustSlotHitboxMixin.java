package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(HandledScreen.class)
public abstract class RustSlotHitboxMixin {
    @Inject(method="isPointOverSlot",at=@At("HEAD"),cancellable=true)
    private void rustcraft$slotArea(Slot slot,double mx,double my,CallbackInfoReturnable<Boolean> cir){
        if((Object)this instanceof RustFitHandledScreen<?> screen&&(screen instanceof RustInventoryScreen||screen instanceof RustStorageScreen||screen instanceof RustCupboardScreen))cir.setReturnValue(slot.x>=0&&slot.isEnabled()&&mx>=screen.left()+slot.x-6&&mx<screen.left()+slot.x+22&&my>=screen.top()+slot.y-5&&my<screen.top()+slot.y+23);
    }
    @Inject(method="drawSlotHighlight",at=@At("HEAD"),cancellable=true)
    private static void rustcraft$highlight(net.minecraft.client.gui.DrawContext ctx,int x,int y,int z,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){if(net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof RustFitHandledScreen<?>){ctx.fill(x-6,y-5,x+22,y+23,0x663d98cd);ci.cancel();}}
}
