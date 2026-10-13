package local.rustcraft.client;
import java.util.function.IntPredicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
public final class RustMenuMovement {
 public static boolean active(MinecraftClient c){var s=c.currentScreen;return (s instanceof RustFitHandledScreen<?>||s instanceof RadialMenu||s instanceof AmmoMenu||s instanceof CupboardMenu||s instanceof DoorMenu||s instanceof PickupMenu||s instanceof RustCraftScreen)&&!(s.getFocused() instanceof net.minecraft.client.gui.widget.TextFieldWidget);}
 public static void sync(MinecraftClient c,IntPredicate pressed){if(!active(c))return;for(var key:new net.minecraft.client.option.KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sneakKey,c.options.sprintKey}){var bound=KeyBindingHelper.getBoundKeyOf(key);if(bound.getCategory()==InputUtil.Type.KEYSYM)key.setPressed(pressed.test(bound.getCode()));}}
}
