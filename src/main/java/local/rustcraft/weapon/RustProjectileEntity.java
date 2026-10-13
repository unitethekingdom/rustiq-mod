package local.rustcraft.weapon;

import java.util.UUID;
import local.rustcraft.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Recoverable native arrows and nails, with continuous server collision. */
public final class RustProjectileEntity extends Entity {
    public static final EntityType<RustProjectileEntity> TYPE=Registry.register(Registries.ENTITY_TYPE,Rustcraft.id("projectile"),FabricEntityTypeBuilder.create(SpawnGroup.MISC,RustProjectileEntity::new).dimensions(EntityDimensions.fixed(.08f,.08f)).trackRangeBlocks(96).trackedUpdateRate(1).build());
    private static final TrackedData<Integer> AMMO=DataTracker.registerData(RustProjectileEntity.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> STUCK=DataTracker.registerData(RustProjectileEntity.class,TrackedDataHandlerRegistry.BOOLEAN);
    public UUID owner;private UUID attached;private Vec3d offset=Vec3d.ZERO;private WeaponType weapon=WeaponType.BOW;private boolean recover=true;
    public RustProjectileEntity(EntityType<? extends RustProjectileEntity> type,World world){super(type,world);}
    public static void register(){}
    @Override protected void initDataTracker(DataTracker.Builder b){b.add(AMMO,AmmoType.WOODEN_ARROW.ordinal());b.add(STUCK,false);}
    public AmmoType ammo(){return AmmoType.values()[Math.clamp(dataTracker.get(AMMO),0,AmmoType.values().length-1)];}
    public boolean stuck(){return dataTracker.get(STUCK);}
    @Override public boolean canHit(){return stuck();}
    public static RustProjectileEntity shoot(ServerPlayerEntity p,WeaponType type,AmmoType ammo,Vec3d direction){
        var e=new RustProjectileEntity(TYPE,p.getWorld());e.owner=p.getUuid();e.weapon=type;e.dataTracker.set(AMMO,ammo.ordinal());e.recover=!p.isCreative();
        var eye=p.getEyePos();var right=new Vec3d(direction.z,0,-direction.x).normalize();var muzzle=eye.add(direction.multiply(type==WeaponType.NAILGUN?.65:.8)).add(right.multiply(type==WeaponType.BOW?-.08:.08)).add(0,-.10,0);
        // The eye-to-muzzle segment must remain collidable when firing by a wall.
        var obstruction=p.getWorld().raycast(new RaycastContext(eye,muzzle,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
        var origin=obstruction.getType()==HitResult.Type.MISS?muzzle:eye.add(obstruction.getPos().subtract(eye).multiply(.98));
        for(var targetEntity:p.getWorld().getOtherEntities(p,new Box(eye,origin).expand(.15),targetEntity->!(targetEntity instanceof RustProjectileEntity)&&targetEntity.canHit()&&targetEntity.isAlive()&&!targetEntity.isSpectator())){
            var entry=targetEntity.getBoundingBox().expand(.015).raycast(eye,origin);if(entry.isPresent()&&entry.get().squaredDistanceTo(eye)<origin.squaredDistanceTo(eye))origin=eye.add(entry.get().subtract(eye).multiply(.98));
        }
        e.setPosition(origin);
        var target=p.getWorld().raycast(new RaycastContext(eye,eye.add(direction.multiply(60)),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
        var aimPoint=target.getType()==HitResult.Type.MISS?eye.add(direction.multiply(60)):target.getPos();var trajectory=aimPoint.subtract(e.getPos()).normalize();
        e.setVelocity(trajectory.multiply(type.velocity*ammo.speed*(type.ammoFamily==2?1.10:1)/20));e.orient();p.getServerWorld().spawnEntity(e);return e;
    }
    private void orient(){var v=getVelocity();setYaw((float)Math.toDegrees(Math.atan2(v.x,v.z)));setPitch((float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));}
    @Override public void tick(){
        super.tick();if(getWorld().isClient)return;var w=(ServerWorld)getWorld();if(age>6000){discard();return;}
        if(stuck()){if(attached!=null){var target=w.getEntity(attached);if(target!=null&&target.isAlive())setPosition(target.getPos().add(offset));else attached=null;}return;}
        var start=getPos();var end=start.add(getVelocity());var block=w.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,this));if(block.getType()!=HitResult.Type.MISS)end=block.getPos();double near=start.squaredDistanceTo(end);Entity victim=null;Vec3d impact=end;
        for(var e:w.getOtherEntities(this,new Box(start,end).expand(.3),e->!(e instanceof RustProjectileEntity)&&!e.getUuid().equals(owner)&&!(e instanceof local.rustcraft.raid.RaidEntity r&&r.kind()==local.rustcraft.raid.RaidKind.LADDER)&&!(e instanceof local.rustcraft.raid.RaidEntity r&&r.kind()==local.rustcraft.raid.RaidKind.LADDER)&&e.canHit()&&e.isAlive()&&!e.isSpectator())){var ray=local.rustcraft.survival.Survival.ray(e,start,end);if(ray.isPresent()&&start.squaredDistanceTo(ray.get())<near){near=start.squaredDistanceTo(ray.get());impact=ray.get();victim=e;}}
        if(victim!=null){var p=owner==null?null:w.getPlayerByUuid(owner);boolean head=impact.y>victim.getBoundingBox().maxY-victim.getHeight()*.22;victim.timeUntilRegen=0;var damageKey=RegistryKey.of(RegistryKeys.DAMAGE_TYPE,Rustcraft.id("bullet"));boolean hurt=victim.damage(new DamageSource(w.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(damageKey),this,p),weapon.damage*ammo().damage*(head?weapon.headMultiplier:1));if(ammo()==AmmoType.FIRE_ARROW)victim.setOnFireFor(3);if(hurt){if(p instanceof ServerPlayerEntity sp&&local.rustcraft.combat.Combat.hitmarkerTarget(victim))Weapons.hitFeedback(sp,weapon,head);local.rustcraft.combat.Combat.hit(w,victim,impact,head);}attached=victim.getUuid();offset=impact.subtract(victim.getPos());stick(impact);}
        else if(block.getType()!=HitResult.Type.MISS){var piece=Construction.pick(w,block.getBlockPos(),impact);if(piece!=null){if(piece.door!=null&&piece.door.hit(piece.pose,impact))local.rustcraft.door.Doors.damage(w,piece,Math.max(1,(int)(weapon.damage*5*.1)));else local.rustcraft.raid.BuildingDamage.hit(w,piece,local.rustcraft.raid.BuildingDamage.bullet(piece,start,weapon.damage*5*ammo().damage));}stick(impact.subtract(getVelocity().normalize().multiply(.04)));}
        else{setPosition(end);setVelocity(getVelocity().multiply(.999).add(0,-.024525,0));orient();if(age>400)discard();}
    }
    private void stick(Vec3d point){setPosition(point);setVelocity(Vec3d.ZERO);dataTracker.set(STUCK,true);if(ammo()==AmmoType.FIRE_ARROW)recover=false;}
    @Override public ActionResult interact(PlayerEntity p,Hand hand){if(isRemoved()||!stuck()||squaredDistanceTo(p)>9)return ActionResult.PASS;if(!getWorld().isClient){if(recover)p.getInventory().offerOrDrop(new ItemStack(ammo().item()));recover=false;discard();}return ActionResult.SUCCESS;}
    @Override protected void writeCustomDataToNbt(NbtCompound n){n.putInt("ammo",ammo().ordinal());n.putInt("weapon",weapon.ordinal());n.putBoolean("stuck",stuck());n.putBoolean("recover",recover);n.putInt("life",age);if(owner!=null)n.putUuid("owner",owner);if(attached!=null)n.putUuid("attached",attached);n.putDouble("ox",offset.x);n.putDouble("oy",offset.y);n.putDouble("oz",offset.z);}
    @Override protected void readCustomDataFromNbt(NbtCompound n){dataTracker.set(AMMO,Math.clamp(n.getInt("ammo"),0,AmmoType.values().length-1));weapon=WeaponType.values()[Math.clamp(n.getInt("weapon"),0,WeaponType.values().length-1)];dataTracker.set(STUCK,n.getBoolean("stuck"));recover=n.getBoolean("recover");age=n.getInt("life");owner=n.containsUuid("owner")?n.getUuid("owner"):null;attached=n.containsUuid("attached")?n.getUuid("attached"):null;offset=new Vec3d(n.getDouble("ox"),n.getDouble("oy"),n.getDouble("oz"));}
}
