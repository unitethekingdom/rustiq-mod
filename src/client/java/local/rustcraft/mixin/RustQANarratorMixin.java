package local.rustcraft.mixin;
import com.mojang.text2speech.Narrator;
import net.minecraft.client.util.NarratorManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
/** Concurrent QA clients do not initialize Windows SAPI; ordinary accessibility is unchanged. */
@Mixin(NarratorManager.class)
public abstract class RustQANarratorMixin {
    @Redirect(method="<init>",at=@At(value="INVOKE",target="Lcom/mojang/text2speech/Narrator;getNarrator()Lcom/mojang/text2speech/Narrator;"))
    private Narrator rustiq$qaNarrator(){return Boolean.getBoolean("rustiq.multiplayerQA")?Narrator.EMPTY:Narrator.getNarrator();}
}
