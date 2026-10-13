package local.rustcraft.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import local.rustcraft.weapon.HeldActionGate;

public final class EquipClient {
    public static void deployed(){var c=MinecraftClient.getInstance();if(c.player!=null)ready=Math.max(ready,WeaponClient.now()+HeldActionGate.ticks(c.player.getMainHandStack())/20d);}
    private static Item item;private static int slot=-1;private static double ready;
    public static boolean ready(){var c=MinecraftClient.getInstance();return c.player!=null&&WeaponClient.now()>=ready&&c.player.getMainHandStack().getItem()==item&&c.player.getInventory().selectedSlot==slot;}
    public static void register(){ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{item=null;slot=-1;ready=0;});ClientTickEvents.START_CLIENT_TICK.register(c->{if(c.player==null)return;var stack=c.player.getMainHandStack();int next=c.player.getInventory().selectedSlot;if(item!=stack.getItem()||slot!=next){item=stack.getItem();slot=next;ready=WeaponClient.now()+HeldActionGate.ticks(stack)/20d;}});}
}
