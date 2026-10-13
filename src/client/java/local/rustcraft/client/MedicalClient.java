package local.rustcraft.client;
import local.rustcraft.medical.Medical;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.EntityHitResult;
public final class MedicalClient {
    public static String animation="idle";public static double start,duration;private static double busyUntil;private static net.minecraft.item.Item previous;
    public static boolean holding(MinecraftClient c){return c.player!=null&&Medical.key(c.player.getMainHandStack())!=null;}
    public static void press(boolean other){var c=MinecraftClient.getInstance();if(!holding(c)||RustInputGuard.blocked()||!EquipClient.ready()||WeaponClient.now()<busyUntil||local.rustcraft.combat.Combat.down(c.player))return;
        int target=-1;if(other){if(!(c.crosshairTarget instanceof EntityHitResult hit)||!(hit.getEntity() instanceof net.minecraft.entity.player.PlayerEntity)||c.player.squaredDistanceTo(hit.getEntity())>4)return;target=hit.getEntity().getId();}
        if(ClientPlayNetworking.canSend(Medical.Request.ID)){busyUntil=WeaponClient.now()+.5;ClientPlayNetworking.send(new Medical.Request(target));}}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(Medical.Status.ID,(p,c)->c.client().execute(()->{duration=p.duration()/20d;double elapsed=p.duration()==0||c.client().world==null?0:Math.max(0,Math.min(duration,(c.client().world.getTime()-p.startedAt())/20d));start=WeaponClient.now()-elapsed;busyUntil=start+duration;animation=p.duration()==0?"idle":p.wounded()?"heal_wounded":p.other()?"heal_other":"heal";}));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{previous=null;busyUntil=0;animation="idle";});
        ClientTickEvents.END_CLIENT_TICK.register(c->{var item=holding(c)?c.player.getMainHandStack().getItem():null;if(item!=previous){previous=item;busyUntil=0;animation=item==null?"idle":"deploy";start=WeaponClient.now();}});
    }
}
