package local.rustcraft.mining;
import local.rustcraft.Rustcraft;
import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public final class OreNodeEntity extends Entity {
    public enum Kind {STONE("stone","Камень",1000),SULFUR("sulfur","Серная руда",300),METAL("metal","Металлическая руда",600);public final String id,label;public final int yield;Kind(String id,String label,int yield){this.id=id;this.label=label;this.yield=yield;}}
    private static final TrackedData<Integer> KIND=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.INTEGER),STAGE=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> HEALTH=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.FLOAT),HX=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.FLOAT),HY=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.FLOAT),HZ=DataTracker.registerData(OreNodeEntity.class,TrackedDataHandlerRegistry.FLOAT);
    private int gathered,chain;private float depleted;public int hits;
    public OreNodeEntity(EntityType<? extends OreNodeEntity> type,World world){super(type,world);}
    @Override protected void initDataTracker(DataTracker.Builder b){b.add(KIND,0);b.add(STAGE,1);b.add(HEALTH,500f);b.add(HX,0f);b.add(HY,1f);b.add(HZ,1f);}
    public Kind kind(){return Kind.values()[Math.clamp(dataTracker.get(KIND),0,2)];}public void kind(Kind k){dataTracker.set(KIND,k.ordinal());}
    public int stage(){return dataTracker.get(STAGE);}public float health(){return dataTracker.get(HEALTH);}public Vec3d hotspot(){return getPos().add(dataTracker.get(HX),dataTracker.get(HY),dataTracker.get(HZ));}
    public void newHotspot(Vec3d eye){var p=OreShapes.hotspot(stage(),eye.subtract(getPos()),random);dataTracker.set(HX,(float)p.x);dataTracker.set(HY,(float)p.y);dataTracker.set(HZ,(float)p.z);}
    @Override public EntityDimensions getDimensions(EntityPose pose){float scale=(float)(OreShapes.SCALE/.65);return EntityDimensions.fixed((stage()==1?2.9f:stage()==2?2.8f:stage()==3?2.5f:2.1f)*scale,(stage()==1?2.38f:stage()==2?1.6f:stage()==3?1.43f:.91f)*scale);}
    @Override public void onTrackedDataSet(TrackedData<?> data){super.onTrackedDataSet(data);if(data.equals(STAGE))calculateDimensions();}
    @Override public boolean canHit(){return true;}@Override public boolean isCollidable(){return true;}@Override public boolean isPushable(){return false;}
    public boolean mine(ServerPlayerEntity p,ToolType t,Vec3d hit){if(getWorld().isClient||!isAlive()||t.ore<=0)return false;boolean bonus=hit.squaredDistanceTo(hotspot())<=.23*.23;chain=bonus?Math.min(4,chain+1):0;float multiplier=bonus?1+chain*.5f:1;float amount=t.ore*multiplier;dataTracker.set(HEALTH,Math.max(0,health()-amount));depleted=Math.min(500,depleted+amount);int total=Math.min(kind().yield,(int)(depleted/500*kind().yield));int gain=total-gathered;if(gain>0){p.getInventory().offerOrDrop(new ItemStack(resource(),gain));gathered=total;GatherFeedback.send(p,kind().ordinal(),gain,bonus);}hits++;int stage=health()>375?1:health()>250?2:health()>125?3:4;dataTracker.set(STAGE,stage);newHotspot(p.getEyePos());Mining.sound((ServerWorld)getWorld(),hit,t.id+".hit",.9f);if(bonus)Mining.sound((ServerWorld)getWorld(),hit,"ore.bonus",.9f);if(health()<=0){if(kind()==Kind.METAL){p.getInventory().offerOrDrop(new ItemStack(Mining.HQM_ORE,2));GatherFeedback.send(p,3,2,bonus);}Mining.sound((ServerWorld)getWorld(),getPos(),"ore.break",1.3f);discard();}return bonus;}
    public Item resource(){return switch(kind()){case STONE->Rustcraft.STONES;case SULFUR->Mining.SULFUR_ORE;case METAL->Mining.METAL_ORE;};}
    @Override protected void writeCustomDataToNbt(NbtCompound n){n.putInt("kind",kind().ordinal());n.putFloat("health",health());n.putFloat("depleted",depleted);n.putInt("gathered",gathered);n.putInt("chain",chain);n.putInt("hits",hits);n.putInt("stage",stage());n.putFloat("hx",dataTracker.get(HX));n.putFloat("hy",dataTracker.get(HY));n.putFloat("hz",dataTracker.get(HZ));}
    @Override protected void readCustomDataFromNbt(NbtCompound n){dataTracker.set(KIND,Math.clamp(n.getInt("kind"),0,2));dataTracker.set(HEALTH,MathHelper.clamp(n.getFloat("health"),0,500));depleted=MathHelper.clamp(n.getFloat("depleted"),0,500);gathered=Math.clamp(n.getInt("gathered"),0,kind().yield);chain=Math.clamp(n.getInt("chain"),0,4);hits=n.getInt("hits");dataTracker.set(STAGE,Math.clamp(n.getInt("stage"),1,4));dataTracker.set(HX,n.getFloat("hx"));dataTracker.set(HY,n.getFloat("hy"));dataTracker.set(HZ,n.getFloat("hz"));}
}
