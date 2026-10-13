package local.rustcraft.weapon;

import java.util.*;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;


/** The server owns magazines, fire rate, reloads and swept projectile hits. */
public final class Weapons {
    public static final GunItem AK=Registry.register(Registries.ITEM,Rustcraft.id("ak"),new GunItem(WeaponType.AK));
    public static final GunItem SAR=Registry.register(Registries.ITEM,Rustcraft.id("sar"),new GunItem(WeaponType.SAR));
    public static final GunItem BOW=gun(WeaponType.BOW),REVOLVER=gun(WeaponType.REVOLVER),THOMPSON=gun(WeaponType.THOMPSON),CROSSBOW=gun(WeaponType.CROSSBOW),NAILGUN=gun(WeaponType.NAILGUN);
    public static final List<GunItem> ALL=List.of(AK,SAR,BOW,REVOLVER,THOMPSON,CROSSBOW,NAILGUN);
    private static GunItem gun(WeaponType type){return Registry.register(Registries.ITEM,Rustcraft.id(type.id),new GunItem(type));}
    public static final Item AMMO=Registry.register(Registries.ITEM,Rustcraft.id("rifle_ammo"),new Item(new Item.Settings().maxCount(local.rustcraft.NativeItemLimits.of("rifle_ammo"))));
    private static final Map<String,SoundEvent> sounds=new HashMap<>();
    private static final Map<UUID,State> states=new HashMap<>();
    private static final RegistryKey<net.minecraft.entity.damage.DamageType> DAMAGE=RegistryKey.of(RegistryKeys.DAMAGE_TYPE,Rustcraft.id("bullet"));
    private static final class State {
        double nextShot; long lastShot=-100,reloadEnd; int burst;
        ItemStack reloadStack,drawStack; WeaponType reloadType;AmmoType reloadAmmo;long drawStart;
    }
    public static WeaponType type(ItemStack stack){return stack.getItem() instanceof GunItem gun?gun.type:null;}
    public static int rounds(ItemStack stack){var t=type(stack);if(t==null)return 0;var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();return MathHelper.clamp(n.contains("rounds")?n.getInt("rounds"):t.ordinal()<2?t.capacity:0,0,t.capacity);}
    public static void rounds(ItemStack stack,int count){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();n.putInt("rounds",MathHelper.clamp(count,0,type(stack).capacity));stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));}
    public static int ammo(ServerPlayerEntity p){return AmmoType.selected(p.getMainHandStack()).count(p);}
    public static void register(){
        AmmoType.register();RustProjectileEntity.register();BulletEntity.register();
        WeaponQA.register();
        for(var t:WeaponType.values())for(String event:t==WeaponType.BOW?new String[]{"fire","reload","deploy","draw","dry","cancel"}:new String[]{"fire","reload","deploy","dry"}){String id=t.id+"."+event;sounds.put(id,Registry.register(Registries.SOUND_EVENT,Rustcraft.id(id),SoundEvent.of(Rustcraft.id(id))));}
        PayloadTypeRegistry.playC2S().register(GunPayload.ID,GunPayload.CODEC);PayloadTypeRegistry.playS2C().register(GunFeedback.ID,GunFeedback.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GunPayload.ID,(payload,ctx)->ctx.server().execute(()->input(ctx.player(),payload)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->states.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{states.clear();});
        ServerTickEvents.END_SERVER_TICK.register(server->{for(var p:server.getPlayerManager().getPlayerList()){tickReload(p);var s=states.get(p.getUuid());if(s!=null&&s.drawStack!=null&&p.getMainHandStack()!=s.drawStack)s.drawStack=null;}});
    }
    private static void feedback(ServerPlayerEntity p,int event,WeaponType t,int ticks,float yaw,float pitch){if(ServerPlayNetworking.canSend(p,GunFeedback.ID))ServerPlayNetworking.send(p,new GunFeedback(event,t.ordinal(),rounds(p.getMainHandStack()),ticks,yaw,pitch));}
    public static void hitFeedback(ServerPlayerEntity p,WeaponType t,boolean head){feedback(p,GunFeedback.HIT,t,head?1:0,0,0);}
    public static boolean grounded(ServerPlayerEntity p){if(!p.isOnGround())return false;var b=p.getBoundingBox();var feet=new Box(b.minX+.02,b.minY-.08,b.minZ+.02,b.maxX-.02,b.minY+.001,b.maxZ-.02);return p.getWorld().getCollisions(p,feet).iterator().hasNext();}
    public static void input(ServerPlayerEntity p,GunPayload input){
        var stack=p.getMainHandStack();var t=type(stack);if(t==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;
        if(input.action()==GunPayload.FIRE)fire(p,input.aimed());else if(input.action()==GunPayload.RELOAD)reload(p);
        else if(input.action()==GunPayload.EQUIP){HeldActionGate.ready(p);}
        else if(input.action()==GunPayload.DRAW&&t==WeaponType.BOW)draw(p);
        else if(input.action()==GunPayload.CANCEL_DRAW){var s=states.get(p.getUuid());if(t==WeaponType.BOW&&s!=null&&s.drawStack==stack){s.drawStack=null;sound(p,WeaponType.BOW,"cancel",.6f);}}
        else if(input.action()==GunPayload.SELECT_AMMO)selectAmmo(p,input.ammo());
    }
    public static void equipped(ServerPlayerEntity p){var t=type(p.getMainHandStack());if(t!=null){feedback(p,GunFeedback.EQUIP,t,HeldActionGate.ticks(p.getMainHandStack()),0,0);sound(p,t,"deploy",.8f);}}
    public static void selectAmmo(ServerPlayerEntity p,int index){if(index<0||index>=AmmoType.values().length||!HeldActionGate.ready(p))return;var stack=p.getMainHandStack();var t=type(stack);var next=AmmoType.values()[index];if(t==null||!next.fits(t)||next.count(p)==0&&!p.isCreative())return;var state=states.computeIfAbsent(p.getUuid(),id->new State());state.reloadStack=null;state.drawStack=null;var old=AmmoType.selected(stack);int loaded=rounds(stack);if(next!=old){if(loaded>0&&!p.isCreative())p.getInventory().offerOrDrop(new ItemStack(old.item(),loaded));rounds(stack,0);AmmoType.selected(stack,next);p.getInventory().markDirty();}reload(p);}
    public static void draw(ServerPlayerEntity p){var stack=p.getMainHandStack();if(type(stack)!=WeaponType.BOW||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;var s=states.computeIfAbsent(p.getUuid(),id->new State());if(!HeldActionGate.ready(p)||s.reloadStack!=null||s.drawStack==stack)return;if(!p.isCreative()&&ammo(p)==0)return;s.drawStack=stack;s.drawStart=p.getWorld().getTime();sound(p,WeaponType.BOW,"draw",.8f);}
    public static void cycleAmmo(ServerPlayerEntity p){var stack=p.getMainHandStack();var t=type(stack);if(t==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;var s=states.computeIfAbsent(p.getUuid(),id->new State());if(s.reloadStack!=null)return;var old=AmmoType.selected(stack);var choices=Arrays.stream(AmmoType.values()).filter(a->a.fits(t)&&(p.isCreative()||a.count(p)>0||a==old)).toList();if(choices.size()<2)return;var next=choices.get((choices.indexOf(old)+1)%choices.size());int loaded=rounds(stack);if(loaded>0&&!p.isCreative())p.getInventory().offerOrDrop(new ItemStack(old.item(),loaded));rounds(stack,0);AmmoType.selected(stack,next);s.drawStack=null;p.getInventory().markDirty();p.sendMessage(Text.literal(next.label+" · R: зарядить"),true);}
    private static void sound(ServerPlayerEntity p,WeaponType t,String event,float volume){p.getServerWorld().playSound(null,p.getX(),p.getY(),p.getZ(),sounds.get(t.id+"."+event),SoundCategory.PLAYERS,volume,1);}
    public static void fire(ServerPlayerEntity p,boolean aimed){
        var stack=p.getMainHandStack();var t=type(stack);if(t==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;var s=states.computeIfAbsent(p.getUuid(),id->new State());long now=p.getWorld().getTime();
        if(!HeldActionGate.ready(p)||!grounded(p)||s.reloadStack!=null||now+1e-6<s.nextShot)return;
        var ammoType=AmmoType.selected(stack);
        int count=rounds(stack);if(t==WeaponType.BOW){if(s.drawStack!=stack||now-s.drawStart<AnimationPace.scaledTicks("bow",26))return;if(!p.isCreative()&&ammoType.take(p,1)!=1){s.drawStack=null;return;}count=1;s.drawStack=null;}
        if(count==0){s.nextShot=now+8;feedback(p,GunFeedback.EMPTY,t,0,0,0);sound(p,t,"dry",.6f);return;}
        // Preserve fractional cadence during a burst, start a fresh interval after
        // a pause. An old deadline must not shorten the first cooldown by a tick.
        if(now-s.lastShot>12){s.burst=0;s.nextShot=now+t.interval*20;}
        else s.nextShot=Math.max(s.nextShot,now-1)+t.interval*20;
        s.lastShot=now;s.burst++;
        rounds(stack,count-1);p.getInventory().markDirty();
        var random=p.getRandom();double spread=Math.toRadians((aimed?.12:t==WeaponType.AK?1.1:.8)*(p.isSneaking()?.7:1));
        // LivingEntity.getRotationVec uses smoothed headYaw. Use the actual received look
        // rotation so a quick multiplayer turn cannot send the shot along yesterday's head pose.
        var direction=p.getRotationVector(p.getPitch(),p.getYaw()).add(random.nextGaussian()*spread,random.nextGaussian()*spread,random.nextGaussian()*spread).normalize();
        if(t.recoverable())RustProjectileEntity.shoot(p,t,ammoType,direction);else BulletEntity.shoot(p,t,ammoType,direction,aimed);
        sound(p,t,"fire",t.recoverable()?1:2.3f);
        if(!t.recoverable()){
            // Short native muzzle flash at the barrel, never a vanilla billboard at the eye.
            var right=new Vec3d(-direction.z,0,direction.x).normalize();
            var muzzle=p.getEyePos().add(direction.multiply(1.1)).add(right.multiply(aimed?.02:.19)).add(0,aimed?-.045:-.18,0);
            for(var viewer:p.getServerWorld().getPlayers())if(viewer.squaredDistanceTo(muzzle)<96*96&&ServerPlayNetworking.canSend(viewer,local.rustcraft.raid.BlastVisual.ID))ServerPlayNetworking.send(viewer,new local.rustcraft.raid.BlastVisual(4,muzzle.x,muzzle.y,muzzle.z));
        }
        float stance=p.isSneaking()?.6f:1f;
        float horizontal=t==WeaponType.AK?1.3f:t==WeaponType.THOMPSON?.7f:.45f;
        float yaw=(float)(Math.sin(s.burst*.72)*horizontal+(random.nextDouble()-.5)*.7)*stance;
        float vertical=t.recoil*(1.25f+Math.min(s.burst,12)*.035f)*(aimed?.85f:1)*stance;
        feedback(p,GunFeedback.SHOT,t,0,yaw,vertical);
        if(!p.isCreative())stack.damage(1,p,EquipmentSlot.MAINHAND);
    }
    public static void reload(ServerPlayerEntity p){
        var stack=p.getMainHandStack();var t=type(stack);if(t==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;var s=states.computeIfAbsent(p.getUuid(),id->new State());
        if(!HeldActionGate.ready(p))return;if(t==WeaponType.BOW){draw(p);return;}if(s.reloadStack!=null||rounds(stack)==t.capacity||(!p.isCreative()&&ammo(p)==0))return;
        s.reloadStack=stack;s.reloadType=t;s.reloadAmmo=AmmoType.selected(stack);s.reloadEnd=p.getWorld().getTime()+AnimationPace.scaledTicks(t.id,t.reloadTicks);feedback(p,GunFeedback.RELOAD,t,AnimationPace.scaledTicks(t.id,t.reloadTicks),0,0);sound(p,t,"reload",1);
    }
    private static void tickReload(ServerPlayerEntity p){
        var s=states.get(p.getUuid());if(s==null||s.reloadStack==null)return;
        if(!p.isAlive()||local.rustcraft.combat.Combat.down(p)||p.getMainHandStack()!=s.reloadStack){feedback(p,GunFeedback.CANCEL,s.reloadType,0,0,0);s.reloadStack=null;return;}
        if(p.getWorld().getTime()<s.reloadEnd)return;
        int need=s.reloadType.capacity-rounds(s.reloadStack),load=p.isCreative()?need:s.reloadAmmo.take(p,need);
        rounds(s.reloadStack,rounds(s.reloadStack)+load);p.getInventory().markDirty();feedback(p,GunFeedback.LOADED,s.reloadType,0,0,0);s.reloadStack=null;
    }
}
