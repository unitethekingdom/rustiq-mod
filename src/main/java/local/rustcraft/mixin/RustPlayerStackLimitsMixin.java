package local.rustcraft.mixin;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
/** Item-specific Rust limits apply; vanilla items retain their own original item limits. */
@Mixin(PlayerInventory.class)
public abstract class RustPlayerStackLimitsMixin {
    public int getMaxCountPerStack(){return 10000;}
}
