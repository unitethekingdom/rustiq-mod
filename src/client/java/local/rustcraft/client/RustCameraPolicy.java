package local.rustcraft.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
/** The normal server mode is always first person. Creative, spectators and admins can inspect models. */
public final class RustCameraPolicy {
    public static boolean thirdPerson(){var p=MinecraftClient.getInstance().player;return p==null||p.isCreative()||p.isSpectator()||p.hasPermissionLevel(2);}
    public static void tick(MinecraftClient c){if(!thirdPerson()&&c.options.getPerspective()!=Perspective.FIRST_PERSON)c.options.setPerspective(Perspective.FIRST_PERSON);}
}
