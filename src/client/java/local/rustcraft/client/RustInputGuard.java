package local.rustcraft.client;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import local.rustcraft.input.MouseReleaseGate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
/** Closing a menu cannot turn the same mouse hold into a build, shot or melee action. */
public final class RustInputGuard {
    private static final MouseReleaseGate gate=new MouseReleaseGate();
    public static void register(){ClientTickEvents.START_CLIENT_TICK.register(c->sample());}
    public static void sample(){var c=MinecraftClient.getInstance();long w=c.getWindow().getHandle();gate.sample(GLFW.glfwGetMouseButton(w,0)==GLFW.GLFW_PRESS,GLFW.glfwGetMouseButton(w,1)==GLFW.GLFW_PRESS);}
    public static void released(int button){if(button==0||button==1)sample();}
    public static void screenChanged(){var c=MinecraftClient.getInstance();gate.requireRelease();sample();c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);while(c.options.attackKey.wasPressed()){}while(c.options.useKey.wasPressed()){};}
    public static boolean blocked(){var c=MinecraftClient.getInstance();sample();return gate.blocked(c.currentScreen!=null);}
}
