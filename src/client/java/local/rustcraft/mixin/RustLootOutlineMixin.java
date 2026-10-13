package local.rustcraft.mixin;
import local.rustcraft.client.GroundLootClient;
import local.rustcraft.raid.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(MinecraftClient.class)
public abstract class RustLootOutlineMixin {
    @Inject(method="hasOutline",at=@At("HEAD"),cancellable=true)
    private void rust$lootOutline(Entity e,CallbackInfoReturnable<Boolean> cir){
        if(e instanceof net.minecraft.entity.ItemEntity){cir.setReturnValue(e==GroundLootClient.outlined);}
        else if(e instanceof RaidEntity bag&&bag.kind()==RaidKind.LOOT_BAG)cir.setReturnValue(false);
    }
}
