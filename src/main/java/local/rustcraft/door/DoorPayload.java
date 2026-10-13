package local.rustcraft.door;
import java.util.UUID;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record DoorPayload(UUID target,int action,String code) implements CustomPayload {
    public static final int TOGGLE=0,SET_CODE=1,AUTHORIZE=2,LOCK=3,REMOVE_LOCK=4,CREATE_KEY=5,PICKUP=6,PLACE=7,INSTALL_LOCK=8;
    public static final Id<DoorPayload> ID=new Id<>(Rustcraft.id("door_action"));
    public static final PacketCodec<RegistryByteBuf,DoorPayload> CODEC=PacketCodec.of((p,b)->{b.writeUuid(p.target);b.writeVarInt(p.action);b.writeString(p.code,4);},b->new DoorPayload(b.readUuid(),b.readVarInt(),b.readString(4)));
    @Override public Id<? extends CustomPayload> getId(){return ID;}
}
