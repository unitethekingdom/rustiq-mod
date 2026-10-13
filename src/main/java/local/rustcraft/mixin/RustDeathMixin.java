package local.rustcraft.mixin;
import local.rustcraft.combat.Combat;import net.minecraft.server.network.ServerPlayerEntity;import net.minecraft.entity.damage.DamageSource;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerPlayerEntity.class)public abstract class RustDeathMixin {
 @org.spongepowered.asm.mixin.Unique private boolean rustcraft$corpseTransferred;
 @Inject(method="onDeath",at=@At("HEAD"),cancellable=true)private void death(DamageSource source,CallbackInfo ci){var p=(ServerPlayerEntity)(Object)this;if(rustcraft$corpseTransferred){ci.cancel();return;}if(local.rustcraft.survival.Survival.consumeOfflineDeath(p)){rustcraft$corpseTransferred=true;return;}if(Combat.wound(p,source)){ci.cancel();return;}if(!rustcraft$corpseTransferred){Combat.corpse(p);rustcraft$corpseTransferred=true;}}
}
