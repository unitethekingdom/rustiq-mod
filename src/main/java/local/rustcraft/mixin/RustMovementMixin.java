package local.rustcraft.mixin;

import local.rustcraft.movement.RustMovement;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class RustMovementMixin {
    @Unique private double rustcraft$launchY;
    @Unique private int rustcraft$airborneTicks=100;
    @Inject(method="jump",at=@At("HEAD"),cancellable=true)
    private void rustcraft$jump(CallbackInfo ci){
        if(!((Object)this instanceof PlayerEntity p)||p.isTouchingWater()||p.isInLava()||p.getAbilities().flying)return;
        if(local.rustcraft.combat.Combat.down(p)){ci.cancel();return;}
        rustcraft$launchY=p.getY();rustcraft$airborneTicks=0;
        var v=p.getVelocity();p.setVelocity(v.x,RustMovement.JUMP,v.z);p.velocityDirty=true;ci.cancel();
    }
    @Inject(method="travel",at=@At("HEAD"),cancellable=true)
    private void rustcraft$travel(Vec3d input,CallbackInfo ci){
        if(!((Object)this instanceof PlayerEntity p)||!p.isLogicalSideForUpdatingMovement()||p.getAbilities().flying||p.isSpectator()||p.isTouchingWater()||p.isInLava()||p.isFallFlying()||p.isClimbing()||p.hasVehicle())return;
        var ladder=local.rustcraft.raid.RustDeployables.ladder(p);
        if(ladder!=null){double y=p.isSneaking()?0:input.z>0?.16:input.z<0?-.14:Math.max(-.12,p.getVelocity().y);var v=RustMovement.horizontal(p.getVelocity(),input,p.getYaw(),true,false,p.isSneaking());p.fallDistance=0;p.setVelocity(v.x*.35,y,v.z*.35);p.move(MovementType.SELF,p.getVelocity());p.updateLimbs(false);ci.cancel();return;}
        boolean ground=p.isOnGround()&&p.getVelocity().y<=0;if(ground)rustcraft$airborneTicks=100;else rustcraft$airborneTicks++;
        var v=RustMovement.horizontal(p.getVelocity(),input,p.getYaw(),ground,p.isSprinting(),p.isSneaking());
        if(local.rustcraft.combat.Combat.down(p))v=new Vec3d(v.x*.2,v.y,v.z*.2);
        double step=RustMovement.roofStep(p,v,rustcraft$launchY,rustcraft$airborneTicks);
        if(step>0){p.move(MovementType.SELF,new Vec3d(0,step,0));v=new Vec3d(v.x,0,v.z);}
        p.setVelocity(v);p.move(MovementType.SELF,v);
        // Keep a downward contact probe even while grounded, otherwise zero vertical movement
        // makes Minecraft alternate onGround each tick and swallow short jump presses.
        var actual=p.getVelocity();p.setVelocity(actual.x,actual.y-RustMovement.GRAVITY,actual.z);
        p.updateLimbs(false);ci.cancel();
    }
}
