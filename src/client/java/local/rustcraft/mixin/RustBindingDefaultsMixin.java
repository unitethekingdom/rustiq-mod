package local.rustcraft.mixin;
import local.rustcraft.client.RustBindings;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(KeyBinding.class)
public abstract class RustBindingDefaultsMixin {
    @ModifyVariable(method="<init>(Ljava/lang/String;Lnet/minecraft/client/util/InputUtil$Type;ILjava/lang/String;)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private static int rustcraft$defaults(int code,String name,InputUtil.Type type,int original,String category){return RustBindings.defaultCode(name,code);}
}
