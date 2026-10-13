package local.rustcraft.client;
import java.util.*;
import local.rustcraft.weapon.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
public final class ReloadInput {
    private static boolean previous,opened;private static double start;
    private static boolean physicalDown(MinecraftClient c,KeyBinding binding){if(!c.isWindowFocused())return false;var key=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(binding);return key.getCategory()==net.minecraft.client.util.InputUtil.Type.KEYSYM&&key.getCode()>=0&&net.minecraft.client.util.InputUtil.isKeyPressed(c.getWindow().getHandle(),key.getCode());}
    public static void tick(MinecraftClient c,KeyBinding key){
        if(!WeaponClient.holding(c)&&!RaidClient.launcher(c)){previous=opened=false;return;}
        boolean down=key.isPressed()||physicalDown(c,key);if(c.currentScreen instanceof AmmoMenu){previous=false;opened=true;return;}if(c.currentScreen!=null){previous=false;return;}
        if(down&&!previous){start=WeaponClient.now();opened=false;}
        if(down&&!opened&&WeaponClient.now()-start>.25&&WeaponClient.holding(c)&&EquipClient.ready()){
            var type=Weapons.type(c.player.getMainHandStack());var choices=Arrays.stream(AmmoType.values()).filter(a->a.fits(type)&&c.player.getInventory().count(a.item())>0).toList();
            if(!choices.isEmpty()){WeaponClient.cancelDraw();opened=true;c.setScreen(new AmmoMenu(choices,key,()->key.isPressed()||physicalDown(c,key)));}
        }
        if(!down&&previous&&!opened){if(WeaponClient.holding(c))WeaponClient.reload();else RaidClient.reload();}previous=down;
    }
}
