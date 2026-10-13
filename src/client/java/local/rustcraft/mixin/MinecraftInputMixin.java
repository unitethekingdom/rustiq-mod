package local.rustcraft.mixin;

import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(MinecraftClient.class)
public class MinecraftInputMixin {
    @Inject(method="doAttack",at=@At("HEAD"),cancellable=true)
    private void rustcraft$attack(CallbackInfoReturnable<Boolean> cir) {
        var c=(MinecraftClient)(Object)this;
        if(RustInputGuard.blocked()){cir.setReturnValue(false);return;}
        if(MedicalClient.holding(c)){MedicalClient.press(false);cir.setReturnValue(false);}
        else if(SurvivalClient.holding(c)){SurvivalClient.press();cir.setReturnValue(false);}
        else if(ClientActions.tool(c)) { ClientActions.primary();cir.setReturnValue(false); }
        else if(DeploymentClient.holding(c)){DeploymentClient.press();cir.setReturnValue(false);}
        else if(WeaponClient.holding(c)) { WeaponClient.press();cir.setReturnValue(false); }
        else if(MiningClient.holding(c)){MiningClient.press();cir.setReturnValue(false);}
        else if(RaidClient.holding(c)){RaidClient.press();cir.setReturnValue(false);}
        else if(DeploymentClient.buildingTarget(c))cir.setReturnValue(false);
    }
    @Inject(method="doItemUse",at=@At("HEAD"),cancellable=true)
    private void rustcraft$use(CallbackInfo ci) {
        var c=(MinecraftClient)(Object)this;
        if(RustInputGuard.blocked()){ci.cancel();return;}
        if(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity() instanceof net.minecraft.entity.player.PlayerEntity target&&local.rustcraft.combat.Combat.down(target)){if(MedicalClient.holding(c))MedicalClient.press(true);ci.cancel();return;}
        if(MedicalClient.holding(c)){MedicalClient.press(true);ci.cancel();}
        else if(SurvivalClient.holding(c)){ci.cancel();}
        else if(ClientActions.tool(c)) { ClientActions.open(true);ci.cancel(); }
        else if(MiningClient.holding(c)){MiningClient.use();ci.cancel();}
        else if(WeaponClient.holding(c))ci.cancel();
        else if(RaidClient.launcher(c))ci.cancel();
        else if(RaidClient.holding(c)){RaidClient.send(local.rustcraft.raid.RaidPayload.ATTACH,0);ci.cancel();}
        else if(DeploymentClient.holding(c))ci.cancel();
        else if(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity() instanceof local.rustcraft.raid.RaidEntity)ci.cancel();
        else if(DoorClient.openHeld(c))ci.cancel();
    }
    @Inject(method="handleBlockBreaking",at=@At("HEAD"),cancellable=true)
    private void rustcraft$break(boolean breaking,CallbackInfo ci) {
        var c=(MinecraftClient)(Object)this;if(MedicalClient.holding(c)||SurvivalClient.holding(c)||ClientActions.tool(c)||WeaponClient.holding(c)||RaidClient.holding(c)||MiningClient.holding(c)||DeploymentClient.holding(c)||DeploymentClient.buildingTarget(c))ci.cancel();
    }
}
