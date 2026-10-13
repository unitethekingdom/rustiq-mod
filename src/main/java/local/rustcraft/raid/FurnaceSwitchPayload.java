package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
/** A sync-id-bound desired state makes repeated switch packets idempotent. */
public record FurnaceSwitchPayload(int syncId,boolean on) implements CustomPayload {
    public static final Id<FurnaceSwitchPayload> ID=new Id<>(Rustcraft.id("furnace_screen_switch"));
    public static final PacketCodec<RegistryByteBuf,FurnaceSwitchPayload> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.syncId);b.writeBoolean(p.on);},b->new FurnaceSwitchPayload(b.readVarInt(),b.readBoolean()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
