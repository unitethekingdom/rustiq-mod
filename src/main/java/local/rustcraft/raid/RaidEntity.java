package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.survival.Survival;
import local.rustcraft.*;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.player.*;
import net.minecraft.screen.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class RaidEntity extends Entity implements Inventory,NamedScreenHandlerFactory {
    private static final TrackedData<Optional<UUID>> BUILDING=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<String> AUTHORIZED=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Integer> KIND=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> FUSE=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> HEALTH=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> DUD=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.BOOLEAN);
    public UUID owner,attachedPiece,building;
    public boolean attached;
    public final Set<UUID> authorized=new HashSet<>();
    private final SimpleInventory inventory=new RustContainerInventory(48);
    public UUID attachedEntity;public Vec3d attachmentOffset=Vec3d.ZERO;
    public long readyAt,lastUsed,decayChecked;public NbtCompound sleepData=new NbtCompound();public long despawnAt;private int viewers;
    private static final TrackedData<Optional<UUID>> OWNER=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Boolean> OPEN=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> LIT=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.BOOLEAN);
    public boolean lit(){return dataTracker.get(LIT);}public void lit(boolean v){boolean changed=lit()!=v;dataTracker.set(LIT,v);if(changed&&!getWorld().isClient&&Furnaces.oven(kind()))Raids.sound((ServerWorld)getWorld(),getPos(),Furnaces.sound(kind(),v?"ignite":"extinguish"),1);}
    public boolean opened(){return dataTracker.get(OPEN);}
    public long lastUpkeepTick;
    public final double[] consumption=new double[4];
    public long protectedSeconds;
    public int[] dailyCost=new int[4];
    public RaidEntity(EntityType<? extends RaidEntity> type,World world){super(type,world);inventory.addListener(i->dirty=true);}
    public boolean dirty;
    public final double[] cookLeft=new double[5],fuelLeft=new double[2];public final ItemStack[] cookItems=new ItemStack[5],fuelItems=new ItemStack[2];
    @Override protected void initDataTracker(DataTracker.Builder builder){builder.add(LIT,false);builder.add(BUILDING,Optional.empty());builder.add(AUTHORIZED,"");builder.add(KIND,0);builder.add(FUSE,200);builder.add(HEALTH,100f);builder.add(DUD,false);builder.add(OPEN,false);builder.add(OWNER,Optional.empty());}
    public RaidKind kind(){return RaidKind.values()[Math.clamp(dataTracker.get(KIND),0,RaidKind.values().length-1)];}
    public void kind(RaidKind kind){dataTracker.set(KIND,kind.ordinal());calculateDimensions();}
    public int fuse(){return dataTracker.get(FUSE);}
    public void fuse(int ticks){dataTracker.set(FUSE,ticks);}
    public boolean dud(){return dataTracker.get(DUD);}
    public float health(){return dataTracker.get(HEALTH);}
    public void health(float health){dataTracker.set(HEALTH,health);}
    @Override public void onTrackedDataSet(TrackedData<?> data){super.onTrackedDataSet(data);if(data.equals(OWNER))owner=dataTracker.get(OWNER).orElse(null);if(data.equals(KIND))calculateDimensions();if(data.equals(BUILDING)){building=dataTracker.get(BUILDING).orElse(null);Cupboards.invalidate(getWorld());}if(data.equals(AUTHORIZED)&&getWorld().isClient){authorized.clear();for(var id:dataTracker.get(AUTHORIZED).split(","))try{authorized.add(UUID.fromString(id));}catch(IllegalArgumentException ignored){}}}
    @Override public EntityDimensions getDimensions(EntityPose pose){if(kind().worldLoot()){var b=LootWorld.bounds(kind(),Vec3d.ZERO,0);return EntityDimensions.fixed((float)Math.max(b.getLengthX(),b.getLengthZ()),(float)b.getLengthY());}return switch(kind()){case FURNACE->EntityDimensions.fixed(1.04f,1.6f);case FURNACE_LARGE->EntityDimensions.fixed(4.33f,5.6f);case LADDER->EntityDimensions.fixed(.58f,3.213f);case CUPBOARD->EntityDimensions.fixed(1.12f,1.9f);case BOX_SMALL->EntityDimensions.fixed(.97f,.553f);case BOX_LARGE->EntityDimensions.fixed(1.872f,.790f);case SLEEPING_BAG->EntityDimensions.fixed(1.1f*Survival.BAG_SCALE,.355f*Survival.BAG_SCALE);case BARRICADE->EntityDimensions.fixed(1.963f,2.613f);case SLEEPER->EntityDimensions.fixed(1.8f,.45f);case CORPSE->EntityDimensions.fixed(1.8f,.45f);case LOOT_BAG->EntityDimensions.fixed(.6725f,.2761f);default->EntityDimensions.fixed(.24f,.24f);};}
    @Override public boolean canHit(){return true;}
    @Override public boolean isCollidable(){return kind().container()&&kind()!=RaidKind.LOOT_BAG&&kind()!=RaidKind.CORPSE&&kind()!=RaidKind.SLEEPER&&kind()!=RaidKind.SLEEPING_BAG&&kind()!=RaidKind.BARRICADE&&!Furnaces.oven(kind())&&kind()!=RaidKind.LADDER;}
    @Override public boolean isPushable(){return false;}
    @Override public void tick(){
        super.tick();if(kind()==RaidKind.ROCKET){local.rustcraft.donor.DonorRocket.tick(this);return;}if(Furnaces.oven(kind())){if(!getWorld().isClient)dataTracker.set(OWNER,Optional.ofNullable(owner));Furnaces.tick(this);return;}if(kind()==RaidKind.LADDER){if(!getWorld().isClient)dataTracker.set(OWNER,Optional.ofNullable(owner));RustDeployables.tickLadder(this);return;}if(kind().worldLoot()){LootWorld.tick(this);return;}if(!getWorld().isClient)dataTracker.set(OWNER,Optional.ofNullable(owner));if(local.rustcraft.survival.Survival.managed(kind())){local.rustcraft.survival.Survival.tick(this);return;}if(kind()==RaidKind.BOX_SMALL||kind()==RaidKind.BOX_LARGE)setBoundingBox(Storage.bounds(kind(),getPos(),getYaw()));if(kind()==RaidKind.CUPBOARD){setBoundingBox(DeployablePlacement.bounds(kind(),getPos(),getYaw()));Cupboards.remember(this);}if(getWorld().isClient)return;
        var world=(ServerWorld)getWorld();
        if(kind().storage()){
            if((kind()==RaidKind.LOOT_BAG||kind()==RaidKind.CORPSE)){if(kind()==RaidKind.LOOT_BAG&&isEmpty()||despawnAt>0&&world.getTime()>=despawnAt){discard();return;}setVelocity(getVelocity().add(0,-.04,0));move(MovementType.SELF,getVelocity());setVelocity(getVelocity().multiply(.7));}
            else if(age>40&&building!=null&&BuildingIndex.missing(world,building)){Storage.dropBag(this);discard();}
            return;
        }
        if(attachedEntity!=null){var target=world.getEntity(attachedEntity);if(target!=null&&target.isAlive())setPosition(target.getPos().add(attachmentOffset));else{attachedEntity=null;attached=false;}}
        if(kind()==RaidKind.CUPBOARD){dataTracker.set(BUILDING,Optional.ofNullable(building));dataTracker.set(AUTHORIZED,String.join(",",authorized.stream().map(UUID::toString).sorted().toList()));if(age>40&&building!=null&&BuildingIndex.missing(world,building)){Cupboards.destroy(this);discard();}return;}
        if(attachedPiece!=null&&BuildingIndex.missing(world,attachedPiece)){attached=false;attachedPiece=null;}
        if(!attached){
            var start=getPos();var velocity=getVelocity();var end=start.add(velocity);var shooter=owner==null?null:world.getPlayerByUuid(owner);
            var block=world.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,this));
            if(kind()==RaidKind.ROCKET){
                Vec3d impact=block.getType()==HitResult.Type.MISS?end:block.getPos();double nearest=start.squaredDistanceTo(impact);Entity victim=null;
                for(var e:world.getOtherEntities(this,new Box(start,end).expand(.25),e->e!=shooter&&e.canHit()&&e.isAlive())){var ray=e.getBoundingBox().expand(.08).raycast(start,end);if(ray.isPresent()&&start.squaredDistanceTo(ray.get())<nearest){nearest=start.squaredDistanceTo(ray.get());impact=ray.get();victim=e;}}
                if(block.getType()!=HitResult.Type.MISS||victim!=null){setPosition(impact);BuildPiece hit=block.getType()==HitResult.Type.MISS?null:Construction.pick(world,block.getBlockPos(),impact);Raids.explode(world,kind(),impact,owner,hit==null?null:hit.id);discard();return;}
                setPosition(end);setVelocity(velocity.add(0,-.008,0));world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,getX(),getY(),getZ(),2,.02,.02,.02,0);
                if(age>200){discard();return;}
            }else {
                var target=Raids.chargeTarget(world,this,start,end,shooter);
                if(kind()==RaidKind.BEANCAN){
                    if(target!=null||block.getType()!=HitResult.Type.MISS){
                        var point=target!=null?target.point():block.getPos();var side=target!=null?target.side():block.getSide();var normal=Vec3d.of(side.getVector());
                        setPosition(point.add(normal.multiply(.13)));setVelocity(velocity.subtract(normal.multiply(2*velocity.dotProduct(normal))).multiply(.45));
                        if(velocity.lengthSquared()>.005)Raids.sound(world,getPos(),"raid.beancan.bounce",.7f);
                    }else{move(MovementType.SELF,velocity);setVelocity(velocity.multiply(.98).add(0,-.03,0));}
                }
                else if(target!=null){attachedEntity=target.entity().getUuid();attachmentOffset=target.point().subtract(target.entity().getPos());setPosition(target.point());setVelocity(Vec3d.ZERO);attached=true;setYaw(target.side().asRotation());setPitch(target.side()==Direction.UP?90:target.side()==Direction.DOWN?-90:0);}
                else if(block.getType()!=HitResult.Type.MISS){setPosition(block.getPos().add(Vec3d.of(block.getSide().getVector()).multiply(.025)));setVelocity(Vec3d.ZERO);attached=true;var hit=Construction.pick(world,block.getBlockPos(),block.getPos());attachedPiece=hit==null?null:hit.id;setYaw(block.getSide().asRotation());setPitch(block.getSide()==Direction.UP?90:block.getSide()==Direction.DOWN?-90:0);if(kind()==RaidKind.C4)Raids.sound(world,getPos(),"raid.c4.place",.8f);}
                else {setPosition(end);setVelocity(velocity.multiply(.99).add(0,-.03,0));}
            }
        }
        if(kind()==RaidKind.BEANCAN&&isTouchingWater()){dataTracker.set(DUD,true);fuse(0);}
        if(kind()!=RaidKind.ROCKET&&!dud()){
            fuse(fuse()-1);if(kind()==RaidKind.C4&&age%20==0)Raids.sound(world,getPos(),"raid.c4.beep",.6f);
            if(fuse()<=0){
                if(kind().wick()&&random.nextFloat()<(kind()==RaidKind.BEANCAN?.15f:.2f)){dataTracker.set(DUD,true);fuse(0);return;}
                Raids.explode(world,kind(),getPos(),owner,attachedEntity!=null?attachedEntity:attachedPiece);discard();return;
            }
            if(kind()==RaidKind.SATCHEL&&age%4==0)world.spawnParticles(ParticleTypes.SMALL_FLAME,getX(),getY()+.12,getZ(),1,0,0,0,0);
        }
    }
    @Override public ActionResult interact(PlayerEntity player,Hand hand){
        return ActionResult.PASS;
    }
    public void relight(){if(!getWorld().isClient&&kind().wick()&&dud()&&!isTouchingWater()){dataTracker.set(DUD,false);fuse(kind()==RaidKind.BEANCAN?kind().fuseTicks(random):40+random.nextInt(80));if(kind()==RaidKind.BEANCAN)Raids.sound((ServerWorld)getWorld(),getPos(),"raid.beancan.light",.8f);}}
    @Override public boolean damage(DamageSource source,float amount){
        if(getWorld().isClient||!kind().container()||(kind()==RaidKind.LOOT_BAG||kind()==RaidKind.CORPSE))return false;
        if(kind()==RaidKind.SLEEPER)return local.rustcraft.survival.Survival.hitSleeper(this,amount*5);if(source.getSource() instanceof local.rustcraft.weapon.RustProjectileEntity)return damageRust(amount*5*(kind()==RaidKind.SLEEPING_BAG||kind().worldLoot()?1:.1));if(source.getAttacker() instanceof PlayerEntity player){var tool=local.rustcraft.mining.Mining.type(player.getMainHandStack());if(tool==null)return false;return damageRust(RaidDamage.containerMelee(kind(),tool));}
        return false;
    }
    /** Callers pass protected damage in Rust structure HP. */
    public boolean damageRust(double damage){
        if(getWorld().isClient||!isAlive()||!kind().container()||(kind()==RaidKind.LOOT_BAG||kind()==RaidKind.CORPSE)||kind().worldLoot()&&!kind().barrel()||damage<=0)return false;
        if(kind()==RaidKind.SLEEPER)return local.rustcraft.survival.Survival.hitSleeper(this,(float)damage);if(kind().barrel())Raids.sound((ServerWorld)getWorld(),getPos(),"loot.barrel.hit",.8f);health((float)Math.max(0,health()-damage));if(health()<=0){if(local.rustcraft.survival.Survival.managed(kind()))local.rustcraft.survival.Survival.forget(this);if(kind().worldLoot())LootWorld.destroy(this);else if(kind()==RaidKind.CUPBOARD)Cupboards.destroy(this);else Storage.dropBag(this);discard();}return true;
    }
    @Override protected void writeCustomDataToNbt(NbtCompound n){
        for(int i=0;i<5;i++)n.putDouble("cookLeft"+i,cookLeft[i]);for(int i=0;i<2;i++)n.putDouble("fuelLeft"+i,fuelLeft[i]);n.putBoolean("lit",lit());n.putLong("readyAt",readyAt);n.putLong("lastUsed",lastUsed);n.putLong("decayChecked",decayChecked);n.put("sleepData",sleepData);n.putInt("kind",kind().ordinal());n.putInt("fuse",fuse());n.putFloat("health",health());n.putBoolean("dud",dud());n.putBoolean("attached",attached);
        if(attachedEntity!=null)n.putUuid("attachedEntity",attachedEntity);n.putDouble("attachmentX",attachmentOffset.x);n.putDouble("attachmentY",attachmentOffset.y);n.putDouble("attachmentZ",attachmentOffset.z);n.putLong("despawnAt",despawnAt);
        if(owner!=null)n.putUuid("owner",owner);if(attachedPiece!=null)n.putUuid("attachedPiece",attachedPiece);if(building!=null)n.putUuid("building",building);
        var auth=new NbtList();for(var id:authorized)auth.add(NbtString.of(id.toString()));n.put("authorized",auth);
        var items=new NbtList();for(int i=0;i<size();i++)if(!getStack(i).isEmpty()){var entry=new NbtCompound();entry.putInt("slot",i);entry.put("item",getStack(i).encode(getRegistryManager()));items.add(entry);}n.put("inventory",items);
        n.putLong("lastUpkeepTick",lastUpkeepTick);for(int i=0;i<4;i++){n.putDouble("consumption"+i,consumption[i]);n.putInt("dailyCost"+i,dailyCost[i]);}
    }
    @Override protected void readCustomDataFromNbt(NbtCompound n){
        dataTracker.set(LIT,n.getBoolean("lit"));readyAt=n.getLong("readyAt");lastUsed=n.getLong("lastUsed");decayChecked=n.getLong("decayChecked");sleepData=n.getCompound("sleepData");kind(RaidKind.values()[Math.clamp(n.getInt("kind"),0,RaidKind.values().length-1)]);fuse(n.getInt("fuse"));health(n.getFloat("health"));dataTracker.set(DUD,n.getBoolean("dud"));attached=n.getBoolean("attached");
        owner=n.containsUuid("owner")?n.getUuid("owner"):null;attachedPiece=n.containsUuid("attachedPiece")?n.getUuid("attachedPiece"):null;building=n.containsUuid("building")?n.getUuid("building"):null;
        attachedEntity=n.containsUuid("attachedEntity")?n.getUuid("attachedEntity"):null;attachmentOffset=new Vec3d(n.getDouble("attachmentX"),n.getDouble("attachmentY"),n.getDouble("attachmentZ"));despawnAt=n.getLong("despawnAt");
        authorized.clear();for(var value:n.getList("authorized",NbtElement.STRING_TYPE))try{authorized.add(UUID.fromString(value.asString()));}catch(IllegalArgumentException ignored){}
        inventory.clear();var items=n.getList("inventory",NbtElement.COMPOUND_TYPE);for(int i=0;i<items.size();i++){var entry=items.getCompound(i);int slot=entry.getInt("slot");if(slot>=0&&slot<size())ItemStack.fromNbt(getRegistryManager(),entry.get("item")).ifPresent(s->setStack(slot,s));}
        if(Furnaces.oven(kind())){for(int i=0;i<Furnaces.inputs(kind());i++){cookLeft[i]=n.getDouble("cookLeft"+i);cookItems[i]=getStack(Furnaces.fuels(kind())+i);}for(int i=0;i<Furnaces.fuels(kind());i++){fuelLeft[i]=n.getDouble("fuelLeft"+i);fuelItems[i]=getStack(i);}}
        lastUpkeepTick=n.getLong("lastUpkeepTick");for(int i=0;i<4;i++){consumption[i]=n.getDouble("consumption"+i);dailyCost[i]=Math.max(0,n.getInt("dailyCost"+i));}
    }
    @Override public void onOpen(PlayerEntity p){if(!getWorld().isClient&&kind().storage()&&(Furnaces.oven(kind())||kind()==RaidKind.BOX_SMALL||kind()==RaidKind.BOX_LARGE)){if(viewers++==0){dataTracker.set(OPEN,true);Raids.sound((ServerWorld)getWorld(),getPos(),Furnaces.oven(kind())?Furnaces.sound(kind(),"open"):"storage."+(kind()==RaidKind.BOX_SMALL?"small":"large")+".open",1);}}}
    @Override public void onClose(PlayerEntity p){if(!getWorld().isClient&&kind().storage()&&(Furnaces.oven(kind())||kind()==RaidKind.BOX_SMALL||kind()==RaidKind.BOX_LARGE)&&viewers>0&&--viewers==0){dataTracker.set(OPEN,false);Raids.sound((ServerWorld)getWorld(),getPos(),Furnaces.oven(kind())?Furnaces.sound(kind(),"close"):"storage."+(kind()==RaidKind.BOX_SMALL?"small":"large")+".close",1);}}
    @Override public int getMaxCountPerStack(){return 10000;}
    public int size(){return kind().slots();}public boolean isEmpty(){return inventory.isEmpty();}public ItemStack getStack(int slot){return inventory.getStack(slot);}
    public ItemStack removeStack(int slot,int count){return inventory.removeStack(slot,count);}public ItemStack removeStack(int slot){return inventory.removeStack(slot);}
    public void setStack(int slot,ItemStack stack){inventory.setStack(slot,stack);}public void markDirty(){inventory.markDirty();dirty=true;local.rustcraft.survival.Survival.remember(this);}
    public boolean canPlayerUse(PlayerEntity p){return isAlive()&&squaredDistanceTo(p)<64;}public void clear(){inventory.clear();}
    public Text getDisplayName(){return Text.literal(switch(kind()){case FURNACE->"ПЕЧЬ";case FURNACE_LARGE->"БОЛЬШАЯ ПЕЧЬ";case LADDER->"ДЕРЕВЯННАЯ ЛЕСТНИЦА";case BOX_SMALL->"МАЛЕНЬКИЙ ДЕРЕВЯННЫЙ ЯЩИК";case BOX_LARGE->"БОЛЬШОЙ ДЕРЕВЯННЫЙ ЯЩИК";case LOOT_BAG->"МЕШОК С ДОБЫЧЕЙ";case SLEEPER->getCustomName()==null?"СПЯЩИЙ ИГРОК":getCustomName().getString();case CORPSE->"ТРУП";case SLEEPING_BAG->getCustomName()==null?"СПАЛЬНЫЙ МЕШОК":getCustomName().getString();case BARREL_FUEL->"ТОПЛИВНАЯ БОЧКА";case BARREL_BLUE,BARREL_YELLOW->"БОЧКА С КОМПОНЕНТАМИ";case CRATE_TOOLS->"ЯЩИК С ИНСТРУМЕНТАМИ";case CRATE_WOOD->"ДЕРЕВЯННЫЙ ЯЩИК";case CRATE_MILITARY->"МИЛИТАРИ ЯЩИК";case CRATE_ELITE->"ЭЛИТНЫЙ ВОЕННЫЙ ЯЩИК";default->"ШКАФ · СОДЕРЖАНИЕ ПОСТРОЙКИ";});}
    public ScreenHandler createMenu(int syncId,PlayerInventory player,PlayerEntity p){return Furnaces.oven(kind())?new FurnaceScreenHandler(syncId,player,this,kind()==RaidKind.FURNACE_LARGE):kind()==RaidKind.CUPBOARD?new CupboardScreenHandler(syncId,player,this):new StorageScreenHandler(syncId,player,this);}
}
