package local.rustcraft.weapon;

import java.util.*;
import com.google.gson.*;
import local.rustcraft.*;
import local.rustcraft.mining.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/** Actual server-held stack changes start the native draw duration; packets cannot shorten it. */
public final class HeldActionGate {
    private record Held(ItemStack stack,int slot,long ready) {}
    private static final Map<UUID,Held> held=new HashMap<>();
    private static final Map<String,Integer> times=new HashMap<>();
    public static String key(ItemStack stack){var gun=Weapons.type(stack);var tool=Mining.type(stack);return local.rustcraft.medical.Medical.key(stack)!=null?local.rustcraft.medical.Medical.key(stack):gun!=null?gun.id:tool!=null?tool.id:stack.isOf(local.rustcraft.raid.RustResources.BEANCAN)?"beancan":stack.isOf(Raids.LAUNCHER)?"rocket_launcher":stack.isOf(Rustcraft.HAMMER)?"hammer":stack.isOf(Rustcraft.PLAN)?"building_plan":null;}
    public static int ticks(ItemStack stack){String key=key(stack);if(key==null)return 0;if(stack.isOf(local.rustcraft.raid.RustResources.BEANCAN))return 10;int base=times.getOrDefault(key,0);if(AnimationPace.rate(key)==1)return base;String event=Mining.lit(stack)?"lit_deploy":"deploy";return Math.max(AnimationPace.ticks(key,event),AnimationPace.scaledTicks(key,event,base));}
    static {loadTimes();}
    private static void loadTimes(){
        try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(HeldActionGate.class.getResourceAsStream("/assets/rustcraft/rust/action-timings.json")),java.nio.charset.StandardCharsets.UTF_8)){JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(e->times.put(e.getKey(),e.getValue().getAsInt()));}catch(Exception e){throw new IllegalStateException("Native draw durations unavailable",e);}
    }
    public static void lock(ServerPlayerEntity p,int ticks){var old=observe(p);held.put(p.getUuid(),new Held(old.stack,old.slot,Math.max(old.ready,p.getWorld().getTime()+ticks)));}
    public static void unlock(ServerPlayerEntity p){var stack=p.getMainHandStack();held.put(p.getUuid(),new Held(stack,p.getInventory().selectedSlot,0));}
    public static void register(){
        ServerTickEvents.START_SERVER_TICK.register(server->server.getPlayerManager().getPlayerList().forEach(HeldActionGate::observe));
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->held.remove(h.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(s->held.clear());
    }
    private static Held observe(ServerPlayerEntity p){
        var stack=p.getMainHandStack();var old=held.get(p.getUuid());int slot=p.getInventory().selectedSlot;
        if(old!=null&&old.stack==stack&&old.slot==slot)return old;
        var next=new Held(stack,slot,p.getWorld().getTime()+ticks(stack));held.put(p.getUuid(),next);
        if(p.isAlive()&&!local.rustcraft.combat.Combat.down(p)){
            if(Weapons.type(stack)!=null)Weapons.equipped(p);
            else if(local.rustcraft.medical.Medical.key(stack)!=null)local.rustcraft.medical.Medical.sound(p,stack.isOf(local.rustcraft.medical.Medical.SYRINGE)?"syringe.deploy":"bandage.deploy");
            else if(Mining.type(stack)!=null)Mining.sound(p.getServerWorld(),p.getPos(),Mining.type(stack).id+".deploy",.8f);
            else if(stack.isOf(local.rustcraft.raid.RustResources.BEANCAN))Raids.sound(p.getServerWorld(),p.getPos(),"raid.beancan.deploy",.8f);
            else if(stack.isOf(Raids.LAUNCHER))Raids.sound(p.getServerWorld(),p.getPos(),"raid.deploy",.8f);
        }
        return next;
    }
    public static boolean ready(ServerPlayerEntity p){return p.getWorld().getTime()>=observe(p).ready;}
}
