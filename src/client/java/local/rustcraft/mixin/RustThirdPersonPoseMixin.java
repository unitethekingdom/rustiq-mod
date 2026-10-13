package local.rustcraft.mixin;
import local.rustcraft.weapon.Weapons;
import local.rustcraft.raid.Raids;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerEntityRenderer.class)
public class RustThirdPersonPoseMixin {
    @Inject(method="getArmPose",at=@At("HEAD"),cancellable=true)
    private static void rustcraft$pose(AbstractClientPlayerEntity p,Hand hand,CallbackInfoReturnable<BipedEntityModel.ArmPose> cir){
        var stack=p.getStackInHand(hand);if(hand==Hand.MAIN_HAND&&(Weapons.type(stack)!=null||stack.isOf(Raids.LAUNCHER)))cir.setReturnValue(BipedEntityModel.ArmPose.CROSSBOW_HOLD);
    }
}
