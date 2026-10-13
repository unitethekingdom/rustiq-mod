package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.door.Doors;
import local.rustcraft.survival.Survival;
import local.rustcraft.weapon.HeldActionGate;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Pickup authorization is time/hand/target bound and consumed before changing the world. */
public final class DeployablePickup {
    public static final int HOLD_TICKS=8;
    private record Pending(UUID target,int kind,long tick,int slot,ItemStack hammer){}
    private static final Map<UUID,Pending> pending=new HashMap<>();
    public static void register(){
        PayloadTypeRegistry.playC2S().register(PickupPayload.ID,PickupPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PickupPayload.ID,(a,c)->c.server().execute(()->input(c.player(),a)));
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->pending.remove(h.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(s->pending.clear());
        ServerTickEvents.END_SERVER_TICK.register(s->pending.entrySet().removeIf(e->{var p=s.getPlayerManager().getPlayer(e.getKey());return p==null||!handAllowed(p,e.getValue().kind)||p.getMainHandStack()!=e.getValue().hammer||p.getInventory().selectedSlot!=e.getValue().slot||s.getTicks()-e.getValue().tick>100;}));
    }
    public static boolean eligible(RaidKind k){return Furnaces.oven(k)||k==RaidKind.LADDER||k==RaidKind.BOX_SMALL||k==RaidKind.BOX_LARGE||k==RaidKind.SLEEPING_BAG;}
    public static boolean holding(net.minecraft.entity.player.PlayerEntity p){return p.isAlive()&&!p.isSpectator()&&!local.rustcraft.combat.Combat.down(p)&&p.getMainHandStack().isOf(Rustcraft.HAMMER);}
    private static boolean handAllowed(ServerPlayerEntity p,int kind){return kind==PickupPayload.DOOR?p.isAlive()&&!p.isSpectator()&&!local.rustcraft.combat.Combat.down(p):holding(p);}
    private static boolean access(ServerPlayerEntity p,RaidEntity e){
        if(!eligible(e.kind())||!Raids.reachable(p,e)||!Cupboards.canBuild(p.getWorld(),p,e.getPos()))return false;
        var tc=Cupboards.privilege(p.getWorld(),e.getPos());return p.isCreative()||p.getUuid().equals(e.owner)||tc!=null&&tc.authorized.contains(p.getUuid());
    }
    private static boolean target(ServerPlayerEntity p,UUID id,int kind){
        if(kind==PickupPayload.ENTITY)return p.getServerWorld().getEntity(id) instanceof RaidEntity e&&access(p,e);
        if(kind==PickupPayload.DOOR){var d=Doors.target(p.getWorld(),p);return d!=null&&d.id.equals(id)&&d.door!=null&&p.getWorld().canPlayerModifyAt(p,d.root)&&(p.isCreative()||p.getUuid().equals(d.door.owner));}
        return false;
    }
    public static void input(ServerPlayerEntity p,PickupPayload a){
        if(a.action()==PickupPayload.CANCEL){pending.remove(p.getUuid());return;}
        if(!handAllowed(p,a.kind())||!target(p,a.target(),a.kind())){pending.remove(p.getUuid());return;}
        if(a.action()==PickupPayload.BEGIN){
            var old=pending.get(p.getUuid());if(old==null||!old.target.equals(a.target())||old.kind!=a.kind()||old.hammer!=p.getMainHandStack())pending.put(p.getUuid(),new Pending(a.target(),a.kind(),p.getServer().getTicks(),p.getInventory().selectedSlot,p.getMainHandStack()));
        }else if(a.action()==PickupPayload.FINISH&&a.kind()==PickupPayload.ENTITY&&consume(p,a.target(),a.kind())){
            var e=(RaidEntity)p.getServerWorld().getEntity(a.target());
            if(!e.isEmpty()||e.opened()||e.lit()){p.sendMessage(Text.literal("Сначала забери содержимое и закрой ящик"),true);return;}
            Item item=switch(e.kind()){case FURNACE,FURNACE_LARGE,LADDER->Furnaces.item(e.kind());case BOX_SMALL->Storage.SMALL;case BOX_LARGE->Storage.LARGE;case SLEEPING_BAG->Survival.BAG;case BARRICADE->Survival.BARRICADE;default->throw new IllegalStateException();};
            var stack=withCondition(new ItemStack(item),e.health());
            if(e.kind()==RaidKind.SLEEPING_BAG&&e.hasCustomName())stack.set(DataComponentTypes.CUSTOM_NAME,e.getCustomName());
            Survival.forget(e);e.discard();p.getInventory().offerOrDrop(stack);p.getInventory().markDirty();
            if(e.kind()==RaidKind.SLEEPING_BAG)Survival.sendMap(p,(int)p.getX(),(int)p.getZ(),1024,true);
        }
    }
    public static boolean consume(ServerPlayerEntity p,UUID id,int kind){
        var request=pending.remove(p.getUuid());if(request==null)return false;
        long age=p.getServer().getTicks()-request.tick;
        return age>=HOLD_TICKS&&age<=100&&handAllowed(p,kind)&&(holding(p)||HeldActionGate.ready(p))&&p.getMainHandStack()==request.hammer&&p.getInventory().selectedSlot==request.slot&&request.target.equals(id)&&request.kind==kind&&target(p,id,kind);
    }
    public static ItemStack withCondition(ItemStack stack,float hp){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();n.putFloat("rustDeployableHealth",hp);stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));return stack;}
    public static float condition(ItemStack stack,float max){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();return n.contains("rustDeployableHealth")?Math.clamp(n.getFloat("rustDeployableHealth"),1,max):max;}
}
