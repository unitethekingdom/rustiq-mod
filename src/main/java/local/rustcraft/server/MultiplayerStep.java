package local.rustcraft.server;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
/** Only registered in explicitly isolated network QA launches. */
public record MultiplayerStep(int stage,boolean acknowledgement) implements CustomPayload {
    public static final Id<MultiplayerStep> ID=new Id<>(Rustcraft.id("multiplayer_qa"));
    public static final PacketCodec<RegistryByteBuf,MultiplayerStep> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.stage);b.writeBoolean(p.acknowledgement);},b->new MultiplayerStep(b.readVarInt(),b.readBoolean()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
