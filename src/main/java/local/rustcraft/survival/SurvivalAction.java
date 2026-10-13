package local.rustcraft.survival;
import local.rustcraft.Rustcraft;
import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record SurvivalAction(int action,UUID id,int x,int z,int span,String text) implements CustomPayload {
    public static final int PLACE=0,MAP=2,RESPAWN=3,RENAME=4,UNCLAIM=5,REPAIR=6;
    public static final UUID NONE=new UUID(0,0);
    public static final Id<SurvivalAction> ID=new Id<>(Rustcraft.id("survival_action"));
    public static final PacketCodec<RegistryByteBuf,SurvivalAction> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.action);b.writeUuid(p.id);b.writeInt(p.x);b.writeInt(p.z);b.writeVarInt(p.span);b.writeString(p.text,48);},b->new SurvivalAction(b.readVarInt(),b.readUuid(),b.readInt(),b.readInt(),b.readVarInt(),b.readString(48)));
    public Id<? extends CustomPayload> getId(){return ID;}
}
