package local.rustcraft.weapon;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
/** Delayed hammer contacts. Every tick checks the exact held stack and slot; completion rechecks the target. */
public final class ToolActions {
    private record Pending(ItemStack stack,int slot,long due,Consumer<ServerPlayerEntity> contact){}
    private static final Map<UUID,Pending> pending=new HashMap<>();
    public static void defer(ServerPlayerEntity p,Consumer<ServerPlayerEntity> contact){if(pending.containsKey(p.getUuid()))return;int ticks=AnimationPace.ticks("hammer","fire");pending.put(p.getUuid(),new Pending(p.getMainHandStack(),p.getInventory().selectedSlot,p.getWorld().getTime()+ticks,contact));HeldActionGate.lock(p,ticks);}
    public static void register(){
        ServerTickEvents.END_SERVER_TICK.register(s->{for(var id:List.copyOf(pending.keySet())){var job=pending.get(id);var p=s.getPlayerManager().getPlayer(id);if(p==null||!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p)||p.getMainHandStack()!=job.stack||p.getInventory().selectedSlot!=job.slot){pending.remove(id);continue;}if(p.getWorld().getTime()>=job.due){pending.remove(id);job.contact.accept(p);}}});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->pending.remove(h.player.getUuid()));ServerLifecycleEvents.SERVER_STOPPED.register(s->pending.clear());
    }
}
