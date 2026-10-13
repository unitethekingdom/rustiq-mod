package local.rustcraft.mixin;
import net.minecraft.client.gui.screen.*;
import net.minecraft.network.DisconnectionInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(DisconnectedScreen.class)
public interface RustiqDisconnectedAccessor {
    @Accessor("parent") Screen rustiq$parent();
    @Accessor("info") DisconnectionInfo rustiq$info();
}
