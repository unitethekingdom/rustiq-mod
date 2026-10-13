package local.rustcraft.mixin;
import java.util.*;
import local.rustcraft.raid.*;
import local.rustcraft.survival.Survival;
import net.minecraft.entity.Entity;
import net.minecraft.world.EntityView;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityView.class)
public interface SurvivalCollisionMixin {
    @Inject(method="getEntityCollisions",at=@At("RETURN"),cancellable=true)
    default void rustcraft$barricades(Entity entity,Box box,CallbackInfoReturnable<List<VoxelShape>> ci){
        var result=new ArrayList<>(ci.getReturnValue());
        for(var e:((EntityView)this).getOtherEntities(entity,box.expand(4),e->e instanceof RaidEntity r&&(r.kind()==RaidKind.BARRICADE||Furnaces.oven(r.kind())||r.kind()==RaidKind.LADDER))){
            // A climb sensor cannot also push the climbing player off itself each tick.
            // Keep the real ladder footprint for placement, projectiles and interaction rays.
            if(entity instanceof net.minecraft.entity.player.PlayerEntity&&((RaidEntity)e).kind()==RaidKind.LADDER)continue;
            for(var wall:((RaidEntity)e).kind()==RaidKind.BARRICADE?Survival.collision((RaidEntity)e):DeployablePlacement.collision(((RaidEntity)e).kind(),e.getPos(),e.getYaw()))if(wall.intersects(box))result.add(VoxelShapes.cuboid(wall));
        }
        ci.setReturnValue(List.copyOf(result));
    }
}
