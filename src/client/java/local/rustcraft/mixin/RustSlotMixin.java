package local.rustcraft.mixin;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Slot.class)
public interface RustSlotMixin {
    @Mutable @Accessor("x") void rustcraft$x(int x);
    @Mutable @Accessor("y") void rustcraft$y(int y);
}
