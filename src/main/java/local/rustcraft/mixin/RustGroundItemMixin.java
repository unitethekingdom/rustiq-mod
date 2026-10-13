package local.rustcraft.mixin;

import local.rustcraft.loot.GroundLoot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class RustGroundItemMixin implements GroundLoot.Pickup {
    @Shadow private int pickupDelay;
    @Inject(method="onPlayerCollision",at=@At("HEAD"),cancellable=true)
    private void rust$manualPickup(PlayerEntity player,CallbackInfo ci){ci.cancel();}
    @Inject(method="tick",at=@At("HEAD"))
    private void rust$bagBounds(CallbackInfo ci){var e=(ItemEntity)(Object)this;e.setBoundingBox(new net.minecraft.util.math.Box(e.getX()-.14441,e.getY(),e.getZ()-.14441,e.getX()+.14441,e.getY()+.40812,e.getZ()+.14441));}
    public boolean rust$take(ServerPlayerEntity player){
        var e=(ItemEntity)(Object)this;if(pickupDelay>0)return false;
        var stack=e.getStack().copy();int before=stack.getCount();player.getInventory().insertStack(stack);
        if(stack.getCount()==before)return false;
        if(stack.isEmpty())e.discard();else e.setStack(stack);
        player.getInventory().markDirty();return true;
    }
}
