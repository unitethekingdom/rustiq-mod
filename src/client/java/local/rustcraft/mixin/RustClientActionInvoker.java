package local.rustcraft.mixin;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(MinecraftClient.class)
public interface RustClientActionInvoker {
    @Invoker("doAttack") boolean rustcraft$attack();
    @Invoker("doItemUse") void rustcraft$use();
}
