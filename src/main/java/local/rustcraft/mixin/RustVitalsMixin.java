package local.rustcraft.mixin;
import local.rustcraft.raid.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.entity.data.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerEntity.class)
public abstract class RustVitalsMixin implements RustVitals,RustCraftQueue {
    @Unique private final List<RustCrafting.Job> rustcraft$jobs=new ArrayList<>();
    public List<RustCrafting.Job> rustcraft$craftQueue(){return rustcraft$jobs;}
    @Unique private static final TrackedData<Float> RUST_WATER=DataTracker.registerData(PlayerEntity.class,TrackedDataHandlerRegistry.FLOAT);
    public float rustcraft$water(){return ((PlayerEntity)(Object)this).getDataTracker().get(RUST_WATER);}
    public void rustcraft$water(float value){((PlayerEntity)(Object)this).getDataTracker().set(RUST_WATER,MathHelper.clamp(value,0,250));}
    @Inject(method="initDataTracker",at=@At("TAIL"))private void rustcraft$init(DataTracker.Builder b,CallbackInfo ci){b.add(RUST_WATER,250f);}
    @Inject(method="writeCustomDataToNbt",at=@At("TAIL"))private void rustcraft$save(NbtCompound n,CallbackInfo ci){n.putFloat("rustWater",rustcraft$water());var jobs=new NbtList();for(var job:rustcraft$jobs)jobs.add(job.nbt());n.put("rustCraftQueue",jobs);}
    @Inject(method="readCustomDataFromNbt",at=@At("TAIL"))private void rustcraft$load(NbtCompound n,CallbackInfo ci){if(n.contains("rustWater"))rustcraft$water(n.getFloat("rustWater"));rustcraft$jobs.clear();for(var data:n.getList("rustCraftQueue",NbtElement.COMPOUND_TYPE)){var job=(NbtCompound)data;int recipe=job.getInt("recipe");if(recipe>=0&&recipe<RustCrafting.RECIPES.size()&&rustcraft$jobs.size()<32)rustcraft$jobs.add(RustCrafting.Job.read(job));}}
    @Inject(method="tick",at=@At("TAIL"))private void rustcraft$thirst(CallbackInfo ci){
        var p=(PlayerEntity)(Object)this;if(p.getWorld().isClient)return;
        if(p.isUsingItem()&&p.getItemUseTimeLeft()==1&&p.getActiveItem().isOf(Items.POTION)&&p.getActiveItem().getOrDefault(net.minecraft.component.DataComponentTypes.POTION_CONTENTS,net.minecraft.component.type.PotionContentsComponent.DEFAULT).matches(net.minecraft.potion.Potions.WATER))rustcraft$water(rustcraft$water()+75);
        if(!p.isCreative()&&!p.isSpectator()&&p.age%120==0)rustcraft$water(rustcraft$water()-(p.isSprinting()?.6f:.25f));
        if(rustcraft$water()==0&&p.age%200==0&&!p.isCreative())p.damage(p.getDamageSources().starve(),1);
    }
}
