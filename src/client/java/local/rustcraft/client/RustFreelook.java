package local.rustcraft.client;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
/** Camera-only offsets: movement, server aim and character facing retain the body direction. */
public final class RustFreelook {
    public static KeyBinding key;public static float yaw,pitch;
    public static boolean held(){var c=MinecraftClient.getInstance();return key!=null&&key.isPressed()&&c.player!=null&&c.currentScreen==null&&!c.player.isSleeping();}
    public static boolean turn(double dx,double dy){if(!held())return false;yaw=MathHelper.clamp(yaw+(float)dx*.15f,-120,120);pitch=MathHelper.clamp(pitch+(float)dy*.15f,-80,80);return true;}
    public static void register(){key=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.freelook",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_LEFT_ALT,"category.rustcraft"));ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.player==null||c.currentScreen!=null){yaw=pitch=0;return;}if(!held()){yaw*=.45f;pitch*=.45f;if(Math.abs(yaw)<.02)yaw=0;if(Math.abs(pitch)<.02)pitch=0;}while(key.wasPressed()){};});}
}
