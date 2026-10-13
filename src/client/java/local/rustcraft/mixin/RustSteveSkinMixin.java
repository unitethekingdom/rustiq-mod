package local.rustcraft.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class RustSteveSkinMixin {
    @Inject(method="getSkinTextures",at=@At("HEAD"),cancellable=true)
    private void skin(CallbackInfoReturnable<SkinTextures> ci){
        ci.setReturnValue(new SkinTextures(Identifier.ofVanilla("textures/entity/player/wide/steve.png"),null,null,null,SkinTextures.Model.WIDE,true));
    }
}
