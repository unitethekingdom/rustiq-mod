package local.rustcraft.mixin;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerScreenHandler.class)
public abstract class RustPlayerCraftingMixin {
    @Shadow @Final private PlayerEntity owner;
    @Inject(method="onContentChanged",at=@At("HEAD"),cancellable=true)
    private void rustcraft$disablePocketCrafting(Inventory inventory,CallbackInfo ci){
        if(!owner.isCreative()){((PlayerScreenHandler)(Object)this).getSlot(0).setStack(ItemStack.EMPTY);ci.cancel();}
    }
}
