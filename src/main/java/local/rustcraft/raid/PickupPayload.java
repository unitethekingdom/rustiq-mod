package local.rustcraft.raid;
import java.util.UUID;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record PickupPayload(UUID target,int kind,int action) implements CustomPayload {
    public static final int ENTITY=0,DOOR=1,BEGIN=0,FINISH=1,CANCEL=2;
    public static final Id<PickupPayload> ID=new Id<>(Rustcraft.id("deployable_pickup"));
    public static final PacketCodec<RegistryByteBuf,PickupPayload> CODEC=PacketCodec.of((p,b)->{b.writeUuid(p.target);b.writeVarInt(p.kind);b.writeVarInt(p.action);},b->new PickupPayload(b.readUuid(),b.readVarInt(),b.readVarInt()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
