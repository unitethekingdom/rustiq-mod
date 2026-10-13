package local.rustcraft.medical;

import java.util.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.combat.Combat;
import local.rustcraft.weapon.HeldActionGate;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/** Native MedicalTool timings and ItemModConsumable health values; only the server consumes medicine. */
public final class Medical {
    public static final Item SYRINGE=Registry.register(Registries.ITEM,Rustcraft.id("medical_syringe"),new Item(new Item.Settings().maxCount(2)));
    public static final Item BANDAGE=Registry.register(Registries.ITEM,Rustcraft.id("bandage"),new Item(new Item.Settings().maxCount(3)));
    public static String key(ItemStack s){return s.isOf(SYRINGE)?"medical_syringe":s.isOf(BANDAGE)?"bandage":null;}
    public record Request(int target) implements CustomPayload {
        public static final Id<Request> ID=new Id<>(Rustcraft.id("medical_use"));
        public static final PacketCodec<RegistryByteBuf,Request> CODEC=new PacketCodec<>(){public Request decode(RegistryByteBuf b){return new Request(b.readVarInt());}public void encode(RegistryByteBuf b,Request p){b.writeVarInt(p.target);}};
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record Status(int duration,boolean other,boolean wounded,long startedAt) implements CustomPayload {
        public static final Id<Status> ID=new Id<>(Rustcraft.id("medical_status"));
        public static final PacketCodec<RegistryByteBuf,Status> CODEC=new PacketCodec<>(){public Status decode(RegistryByteBuf b){return new Status(b.readVarInt(),b.readBoolean(),b.readBoolean(),b.readLong());}public void encode(RegistryByteBuf b,Status p){b.writeVarInt(p.duration);b.writeBoolean(p.other);b.writeBoolean(p.wounded);b.writeLong(p.startedAt);}};
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    private record Use(ItemStack stack,int slot,UUID target,long due,boolean other,boolean wounded){}
    private static final Map<UUID,Use> uses=new HashMap<>();
    private record Regeneration(float remaining,long nextTick){}
    private static final Map<UUID,Regeneration> healing=new HashMap<>();
    public static void register(){
        PayloadTypeRegistry.playC2S().register(Request.ID,Request.CODEC);PayloadTypeRegistry.playS2C().register(Status.ID,Status.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.ID,(r,c)->c.server().execute(()->begin(c.player(),r)));
        ServerTickEvents.END_SERVER_TICK.register(server->{for(var p:server.getPlayerManager().getPlayerList())tick(p);});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{uses.remove(h.player.getUuid());healing.remove(h.player.getUuid());});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{uses.clear();healing.clear();});
    }
    private static void status(ServerPlayerEntity p,Status s){if(ServerPlayNetworking.canSend(p,Status.ID))ServerPlayNetworking.send(p,s);}
    public static void sound(ServerPlayerEntity p,String event){p.getServerWorld().playSound(null,p.getX(),p.getY(),p.getZ(),SoundEvent.of(Rustcraft.id("medical."+event)),SoundCategory.PLAYERS,.8f,(float)local.rustcraft.weapon.AnimationPace.MEDICAL);}
    public static int durationTicks(ItemStack stack,boolean wounded){
        if(wounded)return (int)Math.ceil((stack.isOf(BANDAGE)?60:80)/local.rustcraft.weapon.AnimationPace.MEDICAL);
        return (int)Math.ceil(80/local.rustcraft.weapon.AnimationPace.MEDICAL);
    }
    public static int durationTicks(boolean wounded){return durationTicks(ItemStack.EMPTY,wounded);}
    private static boolean usable(ServerPlayerEntity p){return p.isAlive()&&!p.isSpectator()&&!Combat.down(p)&&p.currentScreenHandler==p.playerScreenHandler;}
    private static boolean near(ServerPlayerEntity p,ServerPlayerEntity target){
        if(p==target)return true;
        if(p.getWorld()!=target.getWorld()||p.squaredDistanceTo(target)>4)return false;
        var eye=p.getEyePos();var end=target.getBoundingBox().getCenter();
        return p.getWorld().raycast(new RaycastContext(eye,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getType()==HitResult.Type.MISS&&!local.rustcraft.survival.Survival.occluded(p.getWorld(),eye,end,p);
    }
    public static boolean busy(ServerPlayerEntity p){return uses.containsKey(p.getUuid());}
    public static void begin(ServerPlayerEntity p,Request r){
        var stack=p.getMainHandStack();if(!usable(p)||key(stack)==null||uses.containsKey(p.getUuid())||!HeldActionGate.ready(p))return;
        ServerPlayerEntity target=p;
        if(r.target>=0){var e=p.getServerWorld().getEntityById(r.target);if(!(e instanceof ServerPlayerEntity other)||other==p)return;target=other;
            var eye=p.getEyePos();var end=eye.add(p.getRotationVec(1).multiply(2.5));if(target.getBoundingBox().expand(.12).raycast(eye,end).isEmpty())return;}
        if(!target.isAlive()||target.isSpectator()||!near(p,target))return;
        boolean wounded=Combat.down(target);int duration=durationTicks(stack,wounded);
        uses.put(p.getUuid(),new Use(stack,p.getInventory().selectedSlot,target.getUuid(),p.getServerWorld().getTime()+duration,target!=p,wounded));
        status(p,new Status(duration,target!=p,wounded,p.getServerWorld().getTime()));sound(p,(stack.isOf(SYRINGE)?"syringe":"bandage")+(target==p?".self":".other"));
    }
    private static void tick(ServerPlayerEntity p){
        var use=uses.get(p.getUuid());
        if(use!=null){var target=p.getServer().getPlayerManager().getPlayer(use.target);
            if(!usable(p)||p.getMainHandStack()!=use.stack||p.getInventory().selectedSlot!=use.slot||use.stack.isEmpty()||target==null||!target.isAlive()||target.isSpectator()||!near(p,target)||Combat.down(target)!=use.wounded){uses.remove(p.getUuid());status(p,new Status(0,false,false,0));}
            else if(p.getServerWorld().getTime()>=use.due){uses.remove(p.getUuid());boolean syringe=use.stack.isOf(SYRINGE);if(!p.isCreative())use.stack.decrement(1);
                if(use.wounded)Combat.revive(target,syringe?2f:.6f);else {target.heal(syringe?3:.6f);if(syringe){var previous=healing.get(target.getUuid());healing.put(target.getUuid(),new Regeneration(4+(previous==null?0:previous.remaining),target.getServerWorld().getTime()+20));}}
                p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();status(p,new Status(0,false,false,0));}
        }
        if(!p.isAlive()||Combat.down(p)){healing.remove(p.getUuid());return;}
        var regeneration=healing.get(p.getUuid());long now=p.getServerWorld().getTime();
        if(regeneration!=null&&now>=regeneration.nextTick){float left=regeneration.remaining,amount=Math.min(left,.7f);p.heal(amount);left-=amount;if(left<=.001f||p.getHealth()>=p.getMaxHealth())healing.remove(p.getUuid());else healing.put(p.getUuid(),new Regeneration(left,now+20));}
    }
}
