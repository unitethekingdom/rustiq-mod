package local.rustcraft.mixin;
import local.rustcraft.client.*;
import local.rustcraft.weapon.Weapons;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HeldItemRenderer.class)
public abstract class HeldWeaponMixin {
    @Inject(method="renderFirstPersonItem",at=@At("HEAD"),cancellable=true)
    private void rustcraft$weapon(AbstractClientPlayerEntity player,float delta,float pitch,Hand hand,float swing,ItemStack stack,float equip,MatrixStack matrices,VertexConsumerProvider consumers,int light,CallbackInfo ci){
        if(!player.isAlive()||local.rustcraft.combat.Combat.down(player)){ci.cancel();return;}
        var screen=net.minecraft.client.MinecraftClient.getInstance().currentScreen;
        if(screen instanceof RustMapScreen||screen instanceof CombatClient.WoundMenu||screen instanceof RustInventoryScreen||screen instanceof RustCraftScreen||screen instanceof RustStorageScreen||screen instanceof RustCupboardScreen){ci.cancel();return;}
        var live=player.getMainHandStack();
        if(hand!=Hand.MAIN_HAND){ci.cancel();return;}
        if(WeaponModels.key(live)==null){if(!HeldVisuals.nativeModel(live))ci.cancel();return;}
        // Rust owns equip/reload animation; the vanilla cached stack can retain
        // the previous magazine or become empty during its equip transition.
        if(hand==Hand.MAIN_HAND){matrices.push();matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(RustFreelook.pitch));matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(RustFreelook.yaw));WeaponModels.firstPerson(live,delta,matrices,consumers,light);matrices.pop();}ci.cancel();
    }
}
