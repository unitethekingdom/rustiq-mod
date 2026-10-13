package local.rustcraft.weapon;
import java.util.UUID;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.*;import net.minecraft.entity.data.*;import net.minecraft.entity.damage.DamageSource;
import net.minecraft.nbt.NbtCompound;import net.minecraft.registry.*;import net.minecraft.server.network.ServerPlayerEntity;import net.minecraft.server.world.ServerWorld;import net.minecraft.util.hit.HitResult;import net.minecraft.util.math.*;import net.minecraft.world.*;
/** Tracked server bullet: continuous segment collision, ammo-dependent speed, gravity and drag. */
public final class BulletEntity extends Entity {
 public static final EntityType<BulletEntity> TYPE=Registry.register(Registries.ENTITY_TYPE,Rustcraft.id("bullet"),FabricEntityTypeBuilder.create(SpawnGroup.MISC,BulletEntity::new).dimensions(EntityDimensions.fixed(.025f,.025f)).trackRangeBlocks(128).trackedUpdateRate(1).build());
 private static final TrackedData<Integer> AMMO=DataTracker.registerData(BulletEntity.class,TrackedDataHandlerRegistry.INTEGER);
 private UUID shooter;private WeaponType type=WeaponType.AK;private AmmoType ammo=AmmoType.RIFLE;private double distance;private boolean aimed;
 public BulletEntity(EntityType<? extends BulletEntity> type,World world){super(type,world);}
 public static void register(){}
 protected void initDataTracker(DataTracker.Builder b){b.add(AMMO,0);}
 public AmmoType ammo(){return AmmoType.values()[dataTracker.get(AMMO)];}
 public static BulletEntity shoot(ServerPlayerEntity p,WeaponType type,AmmoType ammo,Vec3d direction,boolean aimed){var e=new BulletEntity(TYPE,p.getWorld());e.shooter=p.getUuid();e.type=type;e.ammo=ammo;e.aimed=aimed;e.dataTracker.set(AMMO,ammo.ordinal());e.setPosition(p.getEyePos());e.setVelocity(direction.multiply(type.velocity*ammo.speed/20));p.getServerWorld().spawnEntity(e);return e;}
 @Override public void tick(){super.tick();if(getWorld().isClient){setPosition(getPos().add(getVelocity()));return;}if(!step())discard();}
 protected void writeCustomDataToNbt(NbtCompound n){if(shooter!=null)n.putUuid("owner",shooter);n.putInt("weapon",type.ordinal());n.putInt("ammo",ammo.ordinal());n.putDouble("distance",distance);n.putInt("age",age);n.putBoolean("aimed",aimed);var v=getVelocity();n.putDouble("bulletVx",v.x);n.putDouble("bulletVy",v.y);n.putDouble("bulletVz",v.z);}
 protected void readCustomDataFromNbt(NbtCompound n){shooter=n.containsUuid("owner")?n.getUuid("owner"):null;type=WeaponType.values()[Math.clamp(n.getInt("weapon"),0,WeaponType.values().length-1)];ammo=AmmoType.values()[Math.clamp(n.getInt("ammo"),0,AmmoType.values().length-1)];dataTracker.set(AMMO,ammo.ordinal());distance=n.getDouble("distance");age=n.getInt("age");aimed=n.getBoolean("aimed");if(n.contains("bulletVx"))setVelocity(n.getDouble("bulletVx"),n.getDouble("bulletVy"),n.getDouble("bulletVz"));}
    private boolean step(){var world=(ServerWorld)getWorld();var pos=getPos();var velocity=getVelocity();
            var player=world.getPlayerByUuid(shooter);if(age>80)return false;ServerPlayerEntity p=player instanceof ServerPlayerEntity sp?sp:null;
            Vec3d end=pos.add(velocity);var block=world.raycast(new RaycastContext(pos,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,this));
            if(block.getType()!=HitResult.Type.MISS)end=block.getPos();double nearest=pos.squaredDistanceTo(end);Entity victim=null;Vec3d impact=end;
            for(var e:world.getOtherEntities(p,new Box(pos,end).expand(.4),e->(e instanceof LivingEntity||e instanceof local.rustcraft.mining.OreNodeEntity||e instanceof local.rustcraft.raid.RaidEntity raid&&raid.kind().container()&&raid.kind()!=local.rustcraft.raid.RaidKind.LOOT_BAG&&raid.kind()!=local.rustcraft.raid.RaidKind.LADDER&&raid.kind()!=local.rustcraft.raid.RaidKind.LADDER)&&e.isAlive()&&!e.isSpectator())){
                var hit=local.rustcraft.survival.Survival.ray(e,pos,end);if(hit.isPresent()){double d=pos.squaredDistanceTo(hit.get());if(d<nearest){nearest=d;victim=e;impact=hit.get();}}
            }
            // Trace collision from the eye, but start the visible first streak at the gun.
            var visibleStart=pos;if(age==1){var forward=velocity.normalize();var right=new Vec3d(-forward.z,0,forward.x).normalize();double lead=Math.min(.75,pos.distanceTo(impact)*.5);visibleStart=pos.add(forward.multiply(lead)).add(right.multiply(aimed?.02:.16)).add(0,aimed?-.045:-.15,0);}
            local.rustcraft.combat.Combat.visual(world,new local.rustcraft.combat.CombatVisual(0,visibleStart.x,visibleStart.y,visibleStart.z,impact.x,impact.y,impact.z));
            double segment=pos.distanceTo(impact);
            distance+=segment;
            if(victim!=null){boolean head=impact.y>victim.getBoundingBox().maxY-victim.getHeight()*.22;float falloff=(float)MathHelper.clamp(1-distance/350,.55,1);victim.timeUntilRegen=0;boolean hurt=victim instanceof local.rustcraft.raid.RaidEntity sleeper&&sleeper.kind()==local.rustcraft.raid.RaidKind.SLEEPER?local.rustcraft.survival.Survival.hitSleeper(sleeper,type.damage*ammo.damage*5*falloff*(head?type.headMultiplier:1)):victim instanceof local.rustcraft.raid.RaidEntity container?container.damageRust(type.damage*ammo.damage*5*(container.kind().worldLoot()?1:.1)):victim.damage(new DamageSource(world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(RegistryKey.of(RegistryKeys.DAMAGE_TYPE,Rustcraft.id("bullet"))),p,p),type.damage*ammo.damage*falloff*(head?type.headMultiplier:1));if(ammo==AmmoType.RIFLE_EXPLOSIVE)local.rustcraft.raid.Raids.explosiveBullet(world,impact,p,null,victim instanceof local.rustcraft.raid.RaidEntity container?container:null);if(hurt){if(p!=null&&local.rustcraft.combat.Combat.hitmarkerTarget(victim))Weapons.hitFeedback(p,type,head);local.rustcraft.combat.Combat.hit(world,victim,impact,head);}return false;}
            if(block.getType()!=HitResult.Type.MISS){var piece=local.rustcraft.Construction.pick(world,block.getBlockPos(),end);if(ammo==AmmoType.RIFLE_EXPLOSIVE)local.rustcraft.raid.Raids.explosiveBullet(world,end,p,piece,null);else if(piece!=null&&p!=null&&world.canPlayerModifyAt(p,block.getBlockPos())){if(piece.door!=null&&piece.door.hit(piece.pose,end))local.rustcraft.door.Doors.damage(world,piece,local.rustcraft.raid.RaidDamage.doorBullet(piece.door.material,type.damage*5));else local.rustcraft.raid.BuildingDamage.hit(world,piece,local.rustcraft.raid.BuildingDamage.bullet(piece,p.getEyePos(),type.damage*5));}return false;}
            setPosition(end);setVelocity(velocity.multiply(.999).add(0,-.024525,0));return distance<350;
        }
}
