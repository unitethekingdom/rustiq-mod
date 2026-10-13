package local.rustcraft.client;
import local.rustcraft.raid.RustVitals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
public final class RustVitalsClient {
    public static int water=250;
    public static void register(){ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.player instanceof RustVitals v)water=Math.round(v.rustcraft$water());});}
}
