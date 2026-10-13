package local.rustcraft.mixin;
import local.rustcraft.combat.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class RustWoundedPlayerLabelMixin {
    @Inject(method="renderLabelIfPresent(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",at=@At("HEAD"),cancellable=true)
    private void label(AbstractClientPlayerEntity p,Text text,MatrixStack matrices,VertexConsumerProvider consumers,int light,float delta,CallbackInfo ci){
        if(local.rustcraft.client.TeamClient.member(p.getUuid())||p.getUuid().equals(new java.util.UUID(0,0))||p.getPose()==net.minecraft.entity.EntityPose.SLEEPING||Combat.down(p)||Combat.down(MinecraftClient.getInstance().player))ci.cancel();
    }
}
