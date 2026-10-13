package local.rustcraft.input;

import java.util.*;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;

/** Whole-stack transfers; hover deadlines and the source stack are checked by the server. */
public final class InventoryTransfer {
    public static final int SINGLE=0,START=1,FINISH=2;
    public record Request(int syncId,int slot,int mode) implements CustomPayload {
        public static final Id<Request> ID=new Id<>(Rustcraft.id("inventory_transfer"));
        public static final PacketCodec<RegistryByteBuf,Request> CODEC=new PacketCodec<>() {
            public Request decode(RegistryByteBuf b){return new Request(b.readVarInt(),b.readVarInt(),b.readVarInt());}
            public void encode(RegistryByteBuf b,Request r){b.writeVarInt(r.syncId);b.writeVarInt(r.slot);b.writeVarInt(r.mode);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    private record Pending(ScreenHandler handler,int slot,ItemStack stack,long due,boolean committed) {}
    private static final Map<UUID,Pending> pending=new HashMap<>();
    public static void register(){
        PayloadTypeRegistry.playC2S().register(Request.ID,Request.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.ID,(r,c)->c.server().execute(()->input(c.player(),r)));
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->pending.remove(h.player.getUuid()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->pending.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s->{
            for(var id:List.copyOf(pending.keySet())){var job=pending.get(id);var p=s.getPlayerManager().getPlayer(id);
                if(p==null||p.currentScreenHandler!=job.handler||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p)||!job.handler.canUse(p)){pending.remove(id);continue;}
                if(!job.handler.getCursorStack().isEmpty()||!ItemStack.areEqual(job.stack,job.handler.getSlot(job.slot).getStack())){pending.remove(id);continue;}
                long now=p.getServerWorld().getTime();if(now>job.due+40){pending.remove(id);continue;}
                if(job.committed&&now>=job.due){pending.remove(id);var slot=job.handler.getSlot(job.slot);if(job.handler.getCursorStack().isEmpty()&&slot.canTakeItems(p)&&ItemStack.areEqual(job.stack,slot.getStack())){move(p,job.handler,job.slot);}}
            }
        });
    }
    private static void move(ServerPlayerEntity p,ScreenHandler h,int index){
        if(!h.quickMove(p,index).isEmpty())p.playSoundToPlayer(net.minecraft.sound.SoundEvent.of(Rustcraft.id("ui.pickup")),net.minecraft.sound.SoundCategory.PLAYERS,.55f,1);
        h.sendContentUpdates();
    }
    public static void input(ServerPlayerEntity p,Request r){
        var h=p.currentScreenHandler;
        if(!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p)||r.syncId!=h.syncId||!h.canUse(p)||!h.getCursorStack().isEmpty()||r.slot<0||r.slot>=h.slots.size())return;
        if(!(h instanceof net.minecraft.screen.PlayerScreenHandler||h instanceof local.rustcraft.raid.StorageScreenHandler||h instanceof local.rustcraft.raid.FurnaceScreenHandler||h instanceof local.rustcraft.raid.CupboardScreenHandler))return;
        var slot=h.getSlot(r.slot);if(!slot.hasStack()||!slot.canTakeItems(p))return;
        long now=p.getServerWorld().getTime();var id=p.getUuid();var old=pending.get(id);
        if(r.mode==START||r.mode==SINGLE){
            if(old==null||old.handler!=h||now>old.due+40)pending.put(id,new Pending(h,r.slot,slot.getStack().copy(),now+4,r.mode==SINGLE));
            return;
        }
        if(r.mode==FINISH){
            if(old==null||old.handler!=h||old.slot!=r.slot||!ItemStack.areEqual(old.stack,slot.getStack()))return;
            if(now<old.due){pending.put(id,new Pending(h,r.slot,old.stack,old.due,true));return;}
            pending.remove(id);
        }else return;
        move(p,h,r.slot);
    }
}
