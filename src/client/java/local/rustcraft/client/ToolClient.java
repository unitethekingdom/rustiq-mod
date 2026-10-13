package local.rustcraft.client;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import local.rustcraft.weapon.Weapons;
import local.rustcraft.weapon.AnimationPace;
import net.minecraft.client.MinecraftClient;
public final class ToolClient {
    public static String animation="idle",previous;
    public static double start;
    private static double busyUntil;
    private static int previousSlot=-1;
    public static boolean ready(){return EquipClient.ready()&&WeaponClient.now()>=busyUntil;}
    public static void play(String name){
        if(name.endsWith("deploy"))EquipClient.deployed();animation=name;start=WeaponClient.now();
        var c=MinecraftClient.getInstance();String key=c.player==null?null:WeaponModels.key(c.player.getMainHandStack());
        if(key!=null&&(name.endsWith("deploy")||name.contains("fire")||name.equals("ignite")||name.equals("extinguish")))busyUntil=Math.max(busyUntil,start+AnimationPace.duration(key,name));
    }
    public static void register(){ClientTickEvents.END_CLIENT_TICK.register(c->{
        String key=c.player==null?null:WeaponModels.key(c.player.getMainHandStack());
        int slot=c.player==null?-1:c.player.getInventory().selectedSlot;
        if(!java.util.Objects.equals(key,previous)||slot!=previousSlot){busyUntil=0;if(key!=null&&Weapons.type(c.player.getMainHandStack())==null)play(local.rustcraft.mining.Mining.lit(c.player.getMainHandStack())?"lit_deploy":"deploy");}
        previous=key;previousSlot=slot;
    });}
}
